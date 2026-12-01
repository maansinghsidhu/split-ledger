package io.appfactory.splitledger.platform

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import io.appfactory.splitledger.BuildConfig
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private val Context.playAuthDataStore by preferencesDataStore(name = "play_google_auth_prefs")

/**
 * Google Play flavor account repository:
 * - When `google-services.json` is present (`FirebaseApp.getApps(context).isNotEmpty()`) AND
 *   `BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()`, uses Android Credential Manager (`GoogleIdTokenCredential`)
 *   and exchanges the token with `FirebaseAuth.getInstance().signInWithCredential(...)`.
 * - When `google-services.json` or `GOOGLE_WEB_CLIENT_ID` is absent (pre-console local dev & QA),
 *   seamlessly falls back to Local Google OAuth Preview mode so the entire UX is 100% testable.
 */
class PlayCredentialAccountRepository(
    private val context: Context,
    scope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }),
) : AccountAuthRepository {
    private object Keys {
        val signedIn = booleanPreferencesKey("signed_in")
        val userId = stringPreferencesKey("user_id")
        val displayName = stringPreferencesKey("display_name")
        val email = stringPreferencesKey("email")
        val isPreview = booleanPreferencesKey("is_preview")
        val lastSynced = longPreferencesKey("last_synced_ms")
        val lastSummary = stringPreferencesKey("last_sync_summary")
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val hasFirebaseApp: Boolean
        get() = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
            return BuildConfig.GOOGLE_WEB_CLIENT_ID
        }
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    private val isRobolectricHost: Boolean
        get() = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

    private val isLiveConfigured: Boolean
        get() = resolveWebClientId().isNotBlank() && hasFirebaseApp

    override val capabilities: AccountAuthCapabilities
        get() {
            val live = isLiveConfigured
            val desc =
                if (live) {
                    "Sign in with Credential Manager & Firebase Auth for optional encrypted ledger backup."
                } else {
                    "Credential Manager + Firebase Auth wired. Using local preview mode until " +
                        "src/play/google-services.json and GOOGLE_WEB_CLIENT_ID are configured."
                }
            return AccountAuthCapabilities(
                supportsGoogleSignIn = true,
                isLiveGoogleFirebaseConfigured = live,
                modeTitle = if (live) "Google + Firebase Auth (Live)" else "Google OAuth Preview (Local)",
                modeDescription = desc,
            )
        }

    init {
        scope.launch { runCatching { restoreAuthState() } }
    }

    override suspend fun signInWithGoogle(activity: Activity?): AuthResult {
        val webClientId = resolveWebClientId()
        if (isRobolectricHost || webClientId.isBlank() || !hasFirebaseApp || activity == null) {
            return signInPreview()
        }

        _authState.value = AuthState.SigningIn
        return runCatching {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption =
                GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()
            val request =
                GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

            val response = credentialManager.getCredential(activity, request)
            val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val firebaseUser =
                withTimeoutOrNull(10_000L) {
                    awaitFirebaseSignIn(firebaseCred)
                } ?: error("Firebase authentication timed out")

            val user =
                buildAuthUser(
                    id = firebaseUser?.uid ?: googleCred.id,
                    displayName = firebaseUser?.displayName ?: googleCred.displayName ?: "Google User",
                    email = firebaseUser?.email ?: googleCred.id,
                    isPreview = false,
                    providerLabel = "Google + Firebase Auth",
                )
            persistSignedInUser(user)
            _authState.value = AuthState.SignedIn(user = user)
            AuthResult.Success(user)
        }.getOrElse { error ->
            _authState.value = AuthState.SignedOut
            if (error is GetCredentialCancellationException) {
                AuthResult.Cancelled
            } else {
                AuthResult.Error(error.message ?: "Google Sign-In failed")
            }
        }
    }

    override suspend fun signInPreview(
        displayName: String,
        email: String,
    ): AuthResult {
        val cleanName = displayName.trim().ifBlank { "Alex Rivera" }
        val cleanEmail = email.trim().ifBlank { "alex.rivera@gmail.com" }
        val user =
            buildAuthUser(
                id = "preview-${cleanEmail.lowercase()}",
                displayName = cleanName,
                email = cleanEmail,
                isPreview = true,
                providerLabel = "Google OAuth Preview",
            )
        persistSignedInUser(user)
        val existingSync = (_authState.value as? AuthState.SignedIn)
        _authState.value =
            AuthState.SignedIn(
                user = user,
                lastSyncedAtMs = existingSync?.lastSyncedAtMs,
                lastSyncSummary = existingSync?.lastSyncSummary,
            )
        return AuthResult.Success(user)
    }

    override suspend fun updateSyncTimestamp(summary: String) {
        val now = System.currentTimeMillis()
        context.playAuthDataStore.edit { prefs ->
            prefs[Keys.lastSynced] = now
            prefs[Keys.lastSummary] = summary
        }
        val current = _authState.value
        if (current is AuthState.SignedIn) {
            _authState.value = current.copy(lastSyncedAtMs = now, lastSyncSummary = summary)
        }
    }

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    override suspend fun signOut() {
        if (!isRobolectricHost && hasFirebaseApp) {
            runCatching { tenantAuth().signOut() }
        }
        if (!isRobolectricHost && isLiveConfigured) {
            withTimeoutOrNull(2_000L) {
                runCatching {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
            }
        }
        context.playAuthDataStore.edit { prefs ->
            prefs[Keys.signedIn] = false
        }
        _authState.value = AuthState.SignedOut
    }

    private suspend fun restoreAuthState() {
        val prefs =
            context.playAuthDataStore.data
                .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                .first()
        if (!isRobolectricHost && hasFirebaseApp) {
            val fbUser = runCatching { tenantAuth().currentUser }.getOrNull()
            if (fbUser != null) {
                val user =
                    buildAuthUser(
                        id = fbUser.uid,
                        displayName = fbUser.displayName ?: "Google User",
                        email = fbUser.email ?: fbUser.uid,
                        isPreview = false,
                        providerLabel = "Google + Firebase Auth",
                    )
                _authState.value =
                    AuthState.SignedIn(
                        user = user,
                        lastSyncedAtMs = prefs[Keys.lastSynced],
                        lastSyncSummary = prefs[Keys.lastSummary],
                    )
                return
            }
        }

        if (prefs[Keys.signedIn] == true) {
            val isPreview = prefs[Keys.isPreview] ?: true
            val user =
                buildAuthUser(
                    id = prefs[Keys.userId] ?: "preview-user",
                    displayName = prefs[Keys.displayName] ?: "Alex Rivera",
                    email = prefs[Keys.email] ?: "alex.rivera@gmail.com",
                    isPreview = isPreview,
                    providerLabel = if (isPreview) "Google OAuth Preview" else "Google + Firebase Auth",
                )
            _authState.value =
                AuthState.SignedIn(
                    user = user,
                    lastSyncedAtMs = prefs[Keys.lastSynced],
                    lastSyncSummary = prefs[Keys.lastSummary],
                )
        }
    }

    private suspend fun persistSignedInUser(user: AuthUser) {
        context.playAuthDataStore.edit { prefs ->
            prefs[Keys.signedIn] = true
            prefs[Keys.userId] = user.id
            prefs[Keys.displayName] = user.displayName
            prefs[Keys.email] = user.email
            prefs[Keys.isPreview] = user.isPreviewMode
        }
    }

    private suspend fun awaitFirebaseSignIn(
        credential: com.google.firebase.auth.AuthCredential,
    ): com.google.firebase.auth.FirebaseUser? = suspendCancellableCoroutine { cont ->
        tenantAuth()
            .signInWithCredential(credential)
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result.user)
            }
            .addOnFailureListener { error ->
                if (cont.isActive) cont.resumeWithException(error)
            }
            .addOnCanceledListener {
                if (cont.isActive) cont.cancel()
            }
    }

    private fun buildAuthUser(
        id: String,
        displayName: String,
        email: String,
        isPreview: Boolean,
        providerLabel: String,
    ): AuthUser {
        val initials =
            displayName.split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "G" }
        return AuthUser(
            id = id,
            displayName = displayName,
            email = email,
            initials = initials,
            isPreviewMode = isPreview,
            providerLabel = providerLabel,
        )
    }
}
