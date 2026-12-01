package io.appfactory.splitledger.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthProviderKind {
    GOOGLE,
    EMAIL,
    LOCAL_PREVIEW,
    FOSS_LOCAL,
}

data class AuthUser(
    val id: String,
    val displayName: String,
    val email: String,
    val initials: String,
    val isPreviewMode: Boolean,
    val providerLabel: String,
    val providerKind: AuthProviderKind = AuthProviderKind.LOCAL_PREVIEW,
)

sealed interface AuthState {
    data object SignedOut : AuthState

    data object SigningIn : AuthState

    data class SignedIn(
        val user: AuthUser,
        val lastSyncedAtMs: Long? = null,
        val lastSyncSummary: String? = null,
    ) : AuthState
}

sealed interface AuthResult {
    data class Success(val user: AuthUser) : AuthResult

    data object Cancelled : AuthResult

    data class Error(val message: String) : AuthResult
}

sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult

    data class RequiresRecentLogin(
        val providerKind: AuthProviderKind,
        val email: String,
        val message: String,
    ) : DeleteAccountResult

    data class Error(val message: String) : DeleteAccountResult
}

data class AccountAuthCapabilities(
    val supportsGoogleSignIn: Boolean,
    val supportsEmailPasswordAuth: Boolean = false,
    val supportsCloudSync: Boolean = false,
    val supportsAccountDeletion: Boolean = false,
    val isLiveGoogleFirebaseConfigured: Boolean = false,
    val modeTitle: String,
    val modeDescription: String,
)

/**
 * Optional authentication, account deletion, & snapshot-sync abstraction.
 * Core expense logging and splitting work 100% offline without signing in.
 */
interface AccountAuthRepository {
    val authState: StateFlow<AuthState>
    val capabilities: AccountAuthCapabilities

    suspend fun signInWithGoogle(activity: Activity?): AuthResult

    suspend fun signInWithEmail(
        email: String,
        password: String,
    ): AuthResult

    suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): AuthResult

    suspend fun sendPasswordResetEmail(email: String): Result<String>

    suspend fun signInPreview(
        displayName: String = "Alex Rivera",
        email: String = "alex.rivera@gmail.com",
    ): AuthResult

    suspend fun updateSyncTimestamp(summary: String)

    suspend fun signOut()

    suspend fun reauthenticateWithGoogle(activity: Activity?): AuthResult

    suspend fun reauthenticateWithPassword(password: String): AuthResult

    suspend fun deleteAccount(deleteCloudBackup: suspend (uid: String) -> Result<Unit>): DeleteAccountResult
}
