package io.appfactory.axlelog.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthMethod {
    GOOGLE,
    EMAIL_PASSWORD,
    LOCAL_PREVIEW,
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val isPreviewSession: Boolean = false,
        val authMethod: AuthMethod = AuthMethod.GOOGLE,
    ) : AccountState {
        fun initials(): String {
            val words = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            return when {
                words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
                words.size == 1 -> words[0].take(2).uppercase()
                email.isNotBlank() -> email.take(2).uppercase()
                else -> "AX"
            }
        }
    }
}

data class AuthCapabilities(
    val isGoogleSignInSupported: Boolean,
    val isEmailAuthSupported: Boolean,
    val isCloudSyncSupported: Boolean,
)

sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult

    data object RequiresRecentLogin : DeleteAccountResult

    data class Failure(val message: String) : DeleteAccountResult
}

/**
 * Optional Google OAuth + Email/Password Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile storage and
 * `play` uses Credential Manager + tenant-isolated Firebase Auth (with preview fallback until configured).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val isFirebaseConfigured: Boolean
    val capabilities: AuthCapabilities

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn> = signInWithGoogle(activity)

    suspend fun signInWithGoogle(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String? = null,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activity: Activity? = null): Result<Unit>

    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    suspend fun deleteAccount(deleteCloudData: suspend (uid: String) -> Result<Unit>): DeleteAccountResult

    suspend fun signOut()
}
