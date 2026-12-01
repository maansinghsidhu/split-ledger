package io.appfactory.splitledger.platform

import android.app.Activity
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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

private val Context.fossAccountDataStore by preferencesDataStore(name = "foss_account_profile")

/**
 * 100% open-source, zero-GMS local account & snapshot state for F-Droid / FOSS builds.
 * Never touches Google Play Services, Credential Manager, or Firebase.
 */
@Suppress("TooManyFunctions")
class FossLocalAccountRepository(
    private val context: Context,
    scope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }),
) : AccountAuthRepository {
    private object Keys {
        val signedIn = booleanPreferencesKey("foss_profile_active")
        val name = stringPreferencesKey("foss_profile_name")
        val email = stringPreferencesKey("foss_profile_email")
        val lastSynced = longPreferencesKey("foss_last_synced_ms")
        val lastSummary = stringPreferencesKey("foss_last_sync_summary")
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    override val capabilities: AccountAuthCapabilities =
        AccountAuthCapabilities(
            supportsGoogleSignIn = false,
            supportsEmailPasswordAuth = false,
            supportsCloudSync = false,
            supportsAccountDeletion = false,
            isLiveGoogleFirebaseConfigured = false,
            modeTitle = "Offline FOSS Mode",
            modeDescription = "Zero network permissions and zero cloud dependencies. " +
                "Create an optional local profile to label exports and track on-device snapshots.",
        )

    init {
        scope.launch { runCatching { restoreState() } }
    }

    override suspend fun signInWithGoogle(activity: Activity?): AuthResult {
        val label = "Local FOSS Profile"
        return signInPreview(displayName = label, email = "offline@device.local")
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): AuthResult = AuthResult.Error("Cloud sign-in is disabled in the 100% offline FOSS edition.")

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): AuthResult = AuthResult.Error("Cloud accounts are disabled in the 100% offline FOSS edition.")

    override suspend fun sendPasswordResetEmail(email: String): Result<String> = Result.failure(
        IllegalStateException("Cloud accounts are disabled in the 100% offline FOSS edition."),
    )

    override suspend fun signInPreview(
        displayName: String,
        email: String,
    ): AuthResult {
        val cleanName = displayName.trim().ifBlank { "Local FOSS Profile" }
        val cleanEmail = email.trim().ifBlank { "offline@device.local" }
        val user = buildLocalUser(cleanName, cleanEmail)
        context.fossAccountDataStore.edit { prefs ->
            prefs[Keys.signedIn] = true
            prefs[Keys.name] = cleanName
            prefs[Keys.email] = cleanEmail
        }
        val currentSync = (_authState.value as? AuthState.SignedIn)
        _authState.value =
            AuthState.SignedIn(
                user = user,
                lastSyncedAtMs = currentSync?.lastSyncedAtMs,
                lastSyncSummary = currentSync?.lastSyncSummary,
            )
        return AuthResult.Success(user)
    }

    override suspend fun updateSyncTimestamp(summary: String) {
        val now = System.currentTimeMillis()
        context.fossAccountDataStore.edit { prefs ->
            prefs[Keys.lastSynced] = now
            prefs[Keys.lastSummary] = summary
        }
        val current = _authState.value
        if (current is AuthState.SignedIn) {
            _authState.value = current.copy(lastSyncedAtMs = now, lastSyncSummary = summary)
        }
    }

    override suspend fun signOut() {
        context.fossAccountDataStore.edit { it.clear() }
        _authState.value = AuthState.SignedOut
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): AuthResult {
        val reason = "Cloud accounts are disabled in the FOSS edition."
        return AuthResult.Error(reason)
    }

    override suspend fun reauthenticateWithPassword(password: String): AuthResult {
        val reason = "Cloud accounts are disabled in the FOSS edition."
        return AuthResult.Error(reason)
    }

    override suspend fun deleteAccount(
        deleteCloudBackup: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        deleteCloudBackup("foss-local")
        signOut()
        return DeleteAccountResult.Success
    }

    private suspend fun restoreState() {
        val prefs =
            context.fossAccountDataStore.data
                .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                .first()
        if (prefs[Keys.signedIn] == true) {
            val name = prefs[Keys.name] ?: "Local FOSS Profile"
            val email = prefs[Keys.email] ?: "offline@device.local"
            _authState.value =
                AuthState.SignedIn(
                    user = buildLocalUser(name, email),
                    lastSyncedAtMs = prefs[Keys.lastSynced],
                    lastSyncSummary = prefs[Keys.lastSummary],
                )
        }
    }

    private fun buildLocalUser(
        name: String,
        email: String,
    ): AuthUser {
        val initials =
            name.split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "SL" }
        return AuthUser(
            id = "foss-local",
            displayName = name,
            email = email,
            initials = initials,
            isPreviewMode = false,
            providerLabel = "Offline FOSS Profile (Zero GMS)",
            providerKind = AuthProviderKind.FOSS_LOCAL,
        )
    }
}
