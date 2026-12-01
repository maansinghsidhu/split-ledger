package io.appfactory.splitledger.platform

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import io.appfactory.splitledger.BuildConfig
import kotlinx.coroutines.CancellationException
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
import java.io.IOException

private val Context.playAuthDataStore by preferencesDataStore(name = "play_google_auth_prefs")

/**
 * Google Play flavor account repository strictly bound to tenant `BuildConfig.FIREBASE_TENANT_ID`.
 * Supports 1-tap Credential Manager Google Sign-In, Email/Password sign-in & sign-up,
 * password reset, re-authentication, and Play-compliant account deletion with clean
 * Local Preview fallback when `google-services.json` is absent in public CI.
 */
@Suppress("TooManyFunctions")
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
        val providerKind = stringPreferencesKey("provider_kind")
        val lastAuthMs = longPreferencesKey("last_auth_ms")
        val lastSynced = longPreferencesKey("last_synced_ms")
        val lastSummary = stringPreferencesKey("last_sync_summary")
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    @Volatile
    private var lastAuthTimestampMs: Long = 0L

    @Volatile
    private var previewForceRecentLogin: Boolean = false

    private val configuredTenantId: String
        get() = BuildConfig.FIREBASE_TENANT_ID.trim()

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
        get() = configuredTenantId.isNotEmpty() && resolveWebClientId().isNotBlank() && hasFirebaseApp

    override val capabilities: AccountAuthCapabilities
        get() {
            val live = isLiveConfigured
            val desc =
                if (live) {
                    "Back up ledgers across devices with Google or email. " +
                        "Core splitting and receipts always work offline."
                } else {
                    "Offline preview mode: test sign-in, sync, and account controls locally " +
                        "while cloud servers are disconnected."
                }
            return AccountAuthCapabilities(
                supportsGoogleSignIn = true,
                supportsEmailPasswordAuth = true,
                supportsCloudSync = true,
                supportsAccountDeletion = true,
                isLiveGoogleFirebaseConfigured = live,
                modeTitle = if (live) "Cloud Account & Backup" else "Cloud Account (Offline Preview)",
                modeDescription = desc,
            )
        }

    init {
        scope.launch { runCatching { restoreAuthState() } }
    }

    internal fun simulateStaleSessionForTest(stale: Boolean) {
        previewForceRecentLogin = stale
    }

    private fun tenantAuth(): FirebaseAuth {
        val tenant = configuredTenantId
        require(tenant.isNotEmpty()) { "Firebase tenant isolation requires a non-blank tenant ID." }
        return FirebaseAuth.getInstance().apply {
            if (tenantId != tenant) {
                setTenantId(tenant)
            }
        }
    }

    override suspend fun signInWithGoogle(activity: Activity?): AuthResult {
        val webClientId = resolveWebClientId()
        return if (isRobolectricHost || webClientId.isBlank() || !hasFirebaseApp || activity == null) {
            signInPreviewInternal(
                displayName = "Alex Rivera",
                email = "alex.rivera@gmail.com",
                providerKind = AuthProviderKind.GOOGLE,
            )
        } else {
            signInWithLiveGoogle(activity, webClientId)
        }
    }

    private suspend fun signInWithLiveGoogle(
        activity: Activity,
        webClientId: String,
    ): AuthResult {
        _authState.value = AuthState.SigningIn
        return runCatching {
            val googleCred = PlayFirebaseAuthHelper.fetchGoogleCredential(activity, webClientId)
            val firebaseCred = com.google.firebase.auth.GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val fbUser = PlayFirebaseAuthHelper.signInWithCredential(tenantAuth(), firebaseCred)
            val now = System.currentTimeMillis()
            val user =
                buildAuthUser(
                    id = fbUser.uid,
                    displayName = fbUser.displayName ?: googleCred.displayName ?: "Google User",
                    email = fbUser.email ?: googleCred.id,
                    isPreview = false,
                    providerLabel = "Google Account",
                    providerKind = AuthProviderKind.GOOGLE,
                )
            completeSignIn(user, now)
            AuthResult.Success(user)
        }.getOrElse { error ->
            if (error is CancellationException && error !is GetCredentialCancellationException) throw error
            _authState.value = AuthState.SignedOut
            if (error is GetCredentialCancellationException) {
                AuthResult.Cancelled
            } else {
                AuthResult.Error(PlayAuthErrorMapper.toFriendlyMessage(error, "Google sign-in failed."))
            }
        }
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): AuthResult {
        val validationError = PlayAuthValidator.validateSignIn(email, password)
        if (validationError != null) return AuthResult.Error(validationError)
        val cleanEmail = email.trim()
        return if (isRobolectricHost || !hasFirebaseApp) {
            signInPreviewInternal(
                displayName = PlayAuthValidator.inferDisplayName("", cleanEmail),
                email = cleanEmail,
                providerKind = AuthProviderKind.EMAIL,
            )
        } else {
            signInWithLiveEmail(cleanEmail, password)
        }
    }

    private suspend fun signInWithLiveEmail(
        cleanEmail: String,
        password: String,
    ): AuthResult {
        _authState.value = AuthState.SigningIn
        return runCatching {
            val fbUser = PlayFirebaseAuthHelper.signInWithEmail(tenantAuth(), cleanEmail, password)
            val now = System.currentTimeMillis()
            val user =
                buildAuthUser(
                    id = fbUser.uid,
                    displayName = fbUser.displayName ?: PlayAuthValidator.inferDisplayName("", cleanEmail),
                    email = fbUser.email ?: cleanEmail,
                    isPreview = false,
                    providerLabel = "Email Account",
                    providerKind = AuthProviderKind.EMAIL,
                )
            completeSignIn(user, now)
            AuthResult.Success(user)
        }.getOrElse { error ->
            _authState.value = AuthState.SignedOut
            AuthResult.Error(PlayAuthErrorMapper.toFriendlyMessage(error, "Could not sign in. Please try again."))
        }
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): AuthResult {
        val validationError = PlayAuthValidator.validateSignUp(email, password)
        if (validationError != null) return AuthResult.Error(validationError)
        val cleanEmail = email.trim()
        val resolvedName = PlayAuthValidator.inferDisplayName(displayName, cleanEmail)
        return if (isRobolectricHost || !hasFirebaseApp) {
            signInPreviewInternal(
                displayName = resolvedName,
                email = cleanEmail,
                providerKind = AuthProviderKind.EMAIL,
            )
        } else {
            createLiveEmailAccount(resolvedName, cleanEmail, password)
        }
    }

    private suspend fun createLiveEmailAccount(
        resolvedName: String,
        cleanEmail: String,
        password: String,
    ): AuthResult {
        _authState.value = AuthState.SigningIn
        return runCatching {
            val fbUser =
                PlayFirebaseAuthHelper.createUserWithEmail(
                    auth = tenantAuth(),
                    email = cleanEmail,
                    password = password,
                    displayName = resolvedName,
                )
            val now = System.currentTimeMillis()
            val user =
                buildAuthUser(
                    id = fbUser.uid,
                    displayName = fbUser.displayName ?: resolvedName,
                    email = fbUser.email ?: cleanEmail,
                    isPreview = false,
                    providerLabel = "Email Account",
                    providerKind = AuthProviderKind.EMAIL,
                )
            completeSignIn(user, now)
            AuthResult.Success(user)
        }.getOrElse { error ->
            _authState.value = AuthState.SignedOut
            AuthResult.Error(
                PlayAuthErrorMapper.toFriendlyMessage(error, "Could not create account. Please try again."),
            )
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<String> {
        val validationError = PlayAuthValidator.validateEmail(email)
        if (validationError != null) return Result.failure(IllegalArgumentException(validationError))
        val cleanEmail = email.trim()
        return if (isRobolectricHost || !hasFirebaseApp) {
            Result.success("Preview reset link sent to $cleanEmail.")
        } else {
            runCatching {
                PlayFirebaseAuthHelper.sendPasswordReset(tenantAuth(), cleanEmail)
                "Password reset link sent to $cleanEmail. Check your inbox."
            }.recoverCatching { error ->
                throw IllegalStateException(
                    PlayAuthErrorMapper.toFriendlyMessage(error, "Could not send password reset email."),
                )
            }
        }
    }

    override suspend fun signInPreview(
        displayName: String,
        email: String,
    ): AuthResult {
        val kind = AuthProviderKind.LOCAL_PREVIEW
        return signInPreviewInternal(displayName, email, kind)
    }

    private suspend fun signInPreviewInternal(
        displayName: String,
        email: String,
        providerKind: AuthProviderKind,
    ): AuthResult {
        val cleanName = displayName.trim().ifBlank { "Alex Rivera" }
        val cleanEmail = email.trim().ifBlank { "alex.rivera@gmail.com" }
        val label = if (providerKind == AuthProviderKind.EMAIL) "Email Preview" else "Local Preview"
        val user =
            buildAuthUser(
                id = "preview-${cleanEmail.lowercase()}",
                displayName = cleanName,
                email = cleanEmail,
                isPreview = true,
                providerLabel = label,
                providerKind = providerKind,
            )
        val now = System.currentTimeMillis()
        previewForceRecentLogin = false
        completeSignIn(user, now)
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

    override suspend fun signOut() {
        if (!isRobolectricHost && hasFirebaseApp) {
            runCatching { tenantAuth().signOut() }
        }
        if (!isRobolectricHost && isLiveConfigured) {
            PlayFirebaseAuthHelper.clearCredentialState(context)
        }
        lastAuthTimestampMs = 0L
        previewForceRecentLogin = false
        context.playAuthDataStore.edit { it.clear() }
        _authState.value = AuthState.SignedOut
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): AuthResult {
        val current = (_authState.value as? AuthState.SignedIn)?.user
        if (current == null) return AuthResult.Error("No active account session.")
        val webClientId = resolveWebClientId()
        val canPreviewReauth =
            isRobolectricHost || !hasFirebaseApp || current.isPreviewMode || webClientId.isBlank() || activity == null
        return if (canPreviewReauth) {
            lastAuthTimestampMs = System.currentTimeMillis()
            previewForceRecentLogin = false
            persistAuthTimestamp(lastAuthTimestampMs)
            AuthResult.Success(current)
        } else {
            runCatching {
                val fbUser = tenantAuth().currentUser ?: error("Session expired. Please sign in again.")
                val googleCred = PlayFirebaseAuthHelper.fetchGoogleCredential(activity, webClientId)
                PlayFirebaseAuthHelper.reauthenticateGoogle(fbUser, googleCred.idToken)
                lastAuthTimestampMs = System.currentTimeMillis()
                persistAuthTimestamp(lastAuthTimestampMs)
                AuthResult.Success(current)
            }.getOrElse { error ->
                if (error is GetCredentialCancellationException) {
                    AuthResult.Cancelled
                } else {
                    AuthResult.Error(
                        PlayAuthErrorMapper.toFriendlyMessage(error, "Could not verify Google account."),
                    )
                }
            }
        }
    }

    override suspend fun reauthenticateWithPassword(password: String): AuthResult {
        val current = (_authState.value as? AuthState.SignedIn)?.user
            ?: return AuthResult.Error("No active account session.")
        if (password.isBlank()) return AuthResult.Error("Enter your current password to continue.")
        return if (isRobolectricHost || !hasFirebaseApp || current.isPreviewMode) {
            lastAuthTimestampMs = System.currentTimeMillis()
            previewForceRecentLogin = false
            persistAuthTimestamp(lastAuthTimestampMs)
            AuthResult.Success(current)
        } else {
            runCatching {
                val fbUser = tenantAuth().currentUser ?: error("Session expired. Please sign in again.")
                val email = fbUser.email?.takeIf { it.isNotBlank() } ?: current.email
                PlayFirebaseAuthHelper.reauthenticateEmail(fbUser, email, password)
                lastAuthTimestampMs = System.currentTimeMillis()
                persistAuthTimestamp(lastAuthTimestampMs)
                AuthResult.Success(current)
            }.getOrElse { error ->
                AuthResult.Error(
                    PlayAuthErrorMapper.toFriendlyMessage(error, "Incorrect password. Please try again."),
                )
            }
        }
    }

    override suspend fun deleteAccount(
        deleteCloudBackup: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val signedIn = _authState.value as? AuthState.SignedIn
            ?: return DeleteAccountResult.Error("No signed-in account found.")
        val user = signedIn.user

        return if (!isRobolectricHost && hasFirebaseApp && !user.isPreviewMode) {
            deleteLiveAccount(user, deleteCloudBackup)
        } else {
            deletePreviewAccount(user, deleteCloudBackup)
        }
    }

    private suspend fun deletePreviewAccount(
        user: AuthUser,
        deleteCloudBackup: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val stale = previewForceRecentLogin || isAuthTimestampStale(lastAuthTimestampMs)
        if (stale) {
            return DeleteAccountResult.RequiresRecentLogin(
                providerKind = user.providerKind,
                email = user.email,
                message = "Please verify your sign-in before deleting your account.",
            )
        }
        val backupRes = deleteCloudBackup(user.id)
        if (backupRes.isFailure) {
            return DeleteAccountResult.Error("Could not remove cloud snapshot. Please try again.")
        }
        lastAuthTimestampMs = 0L
        previewForceRecentLogin = false
        context.playAuthDataStore.edit { it.clear() }
        _authState.value = AuthState.SignedOut
        return DeleteAccountResult.Success
    }

    private suspend fun deleteLiveAccount(
        user: AuthUser,
        deleteCloudBackup: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val fbUser = tenantAuth().currentUser
            ?: return DeleteAccountResult.Error("Session expired. Please sign in again to delete your account.")
        val providerKind = PlayFirebaseAuthHelper.detectProviderKind(fbUser)
        val email = fbUser.email ?: user.email
        val recentTs = maxOf(lastAuthTimestampMs, fbUser.metadata?.lastSignInTimestamp ?: 0L)
        if (isAuthTimestampStale(recentTs)) {
            return DeleteAccountResult.RequiresRecentLogin(
                providerKind = providerKind,
                email = email,
                message = "For security, confirm your identity before permanently deleting your account.",
            )
        }

        val cloudDelete = deleteCloudBackup(fbUser.uid)
        if (cloudDelete.isFailure) {
            return DeleteAccountResult.Error(
                "Could not remove synced cloud backup. Check your connection and try again.",
            )
        }

        return runCatching {
            PlayFirebaseAuthHelper.deleteUser(fbUser)
            PlayFirebaseAuthHelper.clearCredentialState(context)
            lastAuthTimestampMs = 0L
            context.playAuthDataStore.edit { it.clear() }
            _authState.value = AuthState.SignedOut
            DeleteAccountResult.Success
        }.getOrElse { error ->
            if (PlayAuthErrorMapper.isRecentLoginError(error)) {
                DeleteAccountResult.RequiresRecentLogin(
                    providerKind = providerKind,
                    email = email,
                    message = "Please confirm your recent sign-in to complete account deletion.",
                )
            } else {
                DeleteAccountResult.Error(
                    PlayAuthErrorMapper.toFriendlyMessage(error, "Could not delete account. Please try again."),
                )
            }
        }
    }

    private fun isAuthTimestampStale(timestampMs: Long): Boolean {
        val elapsedMs = System.currentTimeMillis() - timestampMs
        return timestampMs <= 0L || elapsedMs > RECENT_LOGIN_WINDOW_MS
    }

    private suspend fun restoreAuthState() {
        val prefs =
            context.playAuthDataStore.data
                .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                .first()
        if (!isRobolectricHost && hasFirebaseApp) {
            val fbUser = runCatching { tenantAuth().currentUser }.getOrNull()
            if (fbUser != null) {
                val kind = PlayFirebaseAuthHelper.detectProviderKind(fbUser)
                val user =
                    buildAuthUser(
                        id = fbUser.uid,
                        displayName = fbUser.displayName ?: "SplitLedger User",
                        email = fbUser.email ?: fbUser.uid,
                        isPreview = false,
                        providerLabel = if (kind == AuthProviderKind.GOOGLE) "Google Account" else "Email Account",
                        providerKind = kind,
                    )
                lastAuthTimestampMs =
                    maxOf(prefs[Keys.lastAuthMs] ?: 0L, fbUser.metadata?.lastSignInTimestamp ?: 0L)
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
            val kind =
                runCatching { AuthProviderKind.valueOf(prefs[Keys.providerKind] ?: "") }
                    .getOrDefault(AuthProviderKind.LOCAL_PREVIEW)
            val user =
                buildAuthUser(
                    id = prefs[Keys.userId] ?: "preview-user",
                    displayName = prefs[Keys.displayName] ?: "Alex Rivera",
                    email = prefs[Keys.email] ?: "alex.rivera@gmail.com",
                    isPreview = isPreview,
                    providerLabel =
                    when {
                        !isPreview && kind == AuthProviderKind.EMAIL -> "Email Account"
                        !isPreview -> "Google Account"
                        kind == AuthProviderKind.EMAIL -> "Email Preview"
                        else -> "Local Preview"
                    },
                    providerKind = kind,
                )
            lastAuthTimestampMs = prefs[Keys.lastAuthMs] ?: System.currentTimeMillis()
            _authState.value =
                AuthState.SignedIn(
                    user = user,
                    lastSyncedAtMs = prefs[Keys.lastSynced],
                    lastSyncSummary = prefs[Keys.lastSummary],
                )
        }
    }

    private suspend fun completeSignIn(
        user: AuthUser,
        authTimestampMs: Long,
    ) {
        lastAuthTimestampMs = authTimestampMs
        val existingSync = (_authState.value as? AuthState.SignedIn)
        context.playAuthDataStore.edit { prefs ->
            prefs[Keys.signedIn] = true
            prefs[Keys.userId] = user.id
            prefs[Keys.displayName] = user.displayName
            prefs[Keys.email] = user.email
            prefs[Keys.isPreview] = user.isPreviewMode
            prefs[Keys.providerKind] = user.providerKind.name
            prefs[Keys.lastAuthMs] = authTimestampMs
        }
        _authState.value =
            AuthState.SignedIn(
                user = user,
                lastSyncedAtMs = existingSync?.lastSyncedAtMs,
                lastSyncSummary = existingSync?.lastSyncSummary,
            )
    }

    private suspend fun persistAuthTimestamp(authTimestampMs: Long) {
        context.playAuthDataStore.edit { prefs ->
            prefs[Keys.lastAuthMs] = authTimestampMs
        }
    }

    private fun buildAuthUser(
        id: String,
        displayName: String,
        email: String,
        isPreview: Boolean,
        providerLabel: String,
        providerKind: AuthProviderKind,
    ): AuthUser {
        val initials = PlayAuthValidator.buildInitials(displayName, "SL")
        return AuthUser(
            id = id,
            displayName = displayName,
            email = email,
            initials = initials,
            isPreviewMode = isPreview,
            providerLabel = providerLabel,
            providerKind = providerKind,
        )
    }

    private companion object {
        const val RECENT_LOGIN_WINDOW_MS = 4 * 60 * 1000L
    }
}
