package io.appfactory.splitledger.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

data class AuthUser(
    val id: String,
    val displayName: String,
    val email: String,
    val initials: String,
    val isPreviewMode: Boolean,
    val providerLabel: String,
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

data class AccountAuthCapabilities(
    val supportsGoogleSignIn: Boolean,
    val isLiveGoogleFirebaseConfigured: Boolean,
    val modeTitle: String,
    val modeDescription: String,
)

/**
 * Optional authentication & snapshot-sync abstraction.
 * Core expense logging and splitting work 100% offline without signing in.
 */
interface AccountAuthRepository {
    val authState: StateFlow<AuthState>
    val capabilities: AccountAuthCapabilities

    suspend fun signInWithGoogle(activity: Activity?): AuthResult

    suspend fun signInPreview(
        displayName: String = "Alex Rivera",
        email: String = "alex.rivera@gmail.com",
    ): AuthResult

    suspend fun updateSyncTimestamp(summary: String)

    suspend fun signOut()
}
