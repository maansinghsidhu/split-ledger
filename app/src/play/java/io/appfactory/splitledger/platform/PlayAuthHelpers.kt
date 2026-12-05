package io.appfactory.splitledger.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal object PlayAuthValidator {
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateEmail(rawEmail: String): String? {
        val clean = rawEmail.trim()
        return when {
            clean.isBlank() -> "Enter your email address."
            !emailRegex.matches(clean) -> "Enter a valid email address."
            else -> null
        }
    }

    fun validateSignIn(
        email: String,
        password: String,
    ): String? = validateEmail(email) ?: if (password.isBlank()) "Enter your password." else null

    fun validateSignUp(
        email: String,
        password: String,
    ): String? = validateEmail(email) ?: when {
        password.isBlank() -> "Create a password."
        password.length < 6 -> "Password must be at least 6 characters."
        else -> null
    }

    fun inferDisplayName(
        displayName: String,
        email: String,
    ): String {
        val trimmed = displayName.trim()
        if (trimmed.isNotEmpty()) return trimmed
        val localPart = email.substringBefore('@').replace('.', ' ').replace('_', ' ').trim()
        return localPart
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.titlecase() } }
            .ifBlank { "SplitLedger User" }
    }

    fun buildInitials(
        displayName: String,
        fallback: String = "SL",
    ): String = displayName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { fallback }
}

internal object PlayAuthErrorMapper {
    fun toFriendlyMessage(
        error: Throwable,
        fallback: String,
    ): String {
        val authCode = (error as? FirebaseAuthException)?.errorCode.orEmpty()
        val className = error.javaClass.simpleName
        return when {
            error is GetCredentialCancellationException -> "Sign-in was cancelled."
            error is NoCredentialException ->
                "No Google account is available on this device. Add one in Settings or use email."
            error is FirebaseAuthRecentLoginRequiredException || authCode == "ERROR_REQUIRES_RECENT_LOGIN" ->
                "For security, please confirm your sign-in before continuing."
            error is FirebaseAuthWeakPasswordException || authCode == "ERROR_WEAK_PASSWORD" ->
                "Choose a stronger password with at least 6 characters."
            error is FirebaseAuthUserCollisionException || authCode == "ERROR_EMAIL_ALREADY_IN_USE" ->
                "An account already exists with this email. Try signing in instead."
            error is FirebaseAuthInvalidUserException || authCode == "ERROR_USER_NOT_FOUND" ->
                "No account matches this email address."
            authCode == "ERROR_USER_DISABLED" ->
                "This account has been disabled. Contact support for help."
            error is FirebaseAuthInvalidCredentialsException ||
                authCode in setOf("ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_EMAIL") ->
                "Incorrect email or password. Please check and try again."
            authCode == "ERROR_TOO_MANY_REQUESTS" || className.contains("TooManyRequests", ignoreCase = true) ->
                "Too many attempts. Please wait a moment and try again."
            authCode == "ERROR_NETWORK_REQUEST_FAILED" || className.contains("Network", ignoreCase = true) ->
                "No internet connection. You can continue offline and sync later."
            authCode == "ERROR_TENANT_ID_MISMATCH" ->
                "Account belongs to a different app workspace."
            error.message?.contains("timed out", ignoreCase = true) == true ->
                "Request timed out. Check your connection and try again."
            else -> fallback
        }
    }

    fun isRecentLoginError(error: Throwable): Boolean = error is FirebaseAuthRecentLoginRequiredException ||
        (error as? FirebaseAuthException)?.errorCode == "ERROR_REQUIRES_RECENT_LOGIN"
}

internal object PlayFirebaseAuthHelper {
    private const val TIMEOUT_MS = 12_000L

    suspend fun fetchGoogleCredential(
        activity: Activity,
        webClientId: String,
    ): GoogleIdTokenCredential {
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
        return GoogleIdTokenCredential.createFrom(response.credential.data)
    }

    suspend fun clearCredentialState(context: Context) {
        withTimeoutOrNull(2_000L) {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    suspend fun signInWithCredential(
        auth: FirebaseAuth,
        credential: AuthCredential,
    ): FirebaseUser = awaitTaskWithTimeout(
        task = auth.signInWithCredential(credential),
        timeoutMessage = "Google sign-in timed out.",
    ).user ?: error("Missing signed-in user")

    suspend fun signInWithEmail(
        auth: FirebaseAuth,
        email: String,
        password: String,
    ): FirebaseUser = awaitTaskWithTimeout(
        task = auth.signInWithEmailAndPassword(email, password),
        timeoutMessage = "Sign-in timed out.",
    ).user ?: error("Missing signed-in user")

    suspend fun createUserWithEmail(
        auth: FirebaseAuth,
        email: String,
        password: String,
        displayName: String,
    ): FirebaseUser {
        val user =
            awaitTaskWithTimeout(
                task = auth.createUserWithEmailAndPassword(email, password),
                timeoutMessage = "Account creation timed out.",
            ).user ?: error("Missing created user")
        if (displayName.isNotBlank()) {
            val profileReq = UserProfileChangeRequest.Builder().setDisplayName(displayName).build()
            runCatching {
                awaitVoidTaskWithTimeout(user.updateProfile(profileReq), "Profile update timed out.")
            }
        }
        return user
    }

    suspend fun sendPasswordReset(
        auth: FirebaseAuth,
        email: String,
    ) {
        awaitVoidTaskWithTimeout(
            task = auth.sendPasswordResetEmail(email),
            timeoutMessage = "Password reset timed out.",
        )
    }

    suspend fun reauthenticateGoogle(
        user: FirebaseUser,
        idToken: String,
    ) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        awaitVoidTaskWithTimeout(
            task = user.reauthenticate(credential),
            timeoutMessage = "Re-authentication timed out.",
        )
    }

    suspend fun reauthenticateEmail(
        user: FirebaseUser,
        email: String,
        password: String,
    ) {
        val credential = EmailAuthProvider.getCredential(email, password)
        awaitVoidTaskWithTimeout(
            task = user.reauthenticate(credential),
            timeoutMessage = "Re-authentication timed out.",
        )
    }

    suspend fun deleteUser(user: FirebaseUser) {
        awaitVoidTaskWithTimeout(
            task = user.delete(),
            timeoutMessage = "Account deletion timed out.",
        )
    }

    fun detectProviderKind(user: FirebaseUser): AuthProviderKind {
        val providers = user.providerData.map { it.providerId }
        return if (GoogleAuthProvider.PROVIDER_ID in providers) {
            AuthProviderKind.GOOGLE
        } else {
            AuthProviderKind.EMAIL
        }
    }

    private suspend fun <T> awaitTaskWithTimeout(
        task: com.google.android.gms.tasks.Task<T>,
        timeoutMessage: String,
    ): T = withTimeoutOrNull(TIMEOUT_MS) {
        suspendCancellableCoroutine { cont ->
            task
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) cont.resumeWithException(error)
                }
                .addOnCanceledListener {
                    if (cont.isActive) cont.cancel()
                }
        }
    } ?: throw java.util.concurrent.TimeoutException(timeoutMessage)

    private suspend fun awaitVoidTaskWithTimeout(
        task: com.google.android.gms.tasks.Task<Void>,
        timeoutMessage: String,
    ) {
        withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine<Unit> { cont ->
                task
                    .addOnSuccessListener {
                        if (cont.isActive) cont.resume(Unit)
                    }
                    .addOnFailureListener { error ->
                        if (cont.isActive) cont.resumeWithException(error)
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) cont.cancel()
                    }
            }
        } ?: throw java.util.concurrent.TimeoutException(timeoutMessage)
    }
}
