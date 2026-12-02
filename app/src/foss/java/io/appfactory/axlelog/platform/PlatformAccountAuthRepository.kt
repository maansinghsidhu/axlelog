package io.appfactory.axlelog.platform

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isGoogleSignInSupported = false,
            isEmailAuthSupported = false,
            isCloudSyncSupported = false,
        )

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = "Local Profile",
                email = "offline@local.device",
                provider = "Local Device (FOSS)",
                isPreviewSession = true,
                authMethod = AuthMethod.LOCAL_PREVIEW,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are not included in the offline FOSS build."))

    override suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String?,
    ): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are not included in the offline FOSS build."))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Cloud accounts are not included in the offline FOSS build."))

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun deleteAccount(deleteCloudData: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Success
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }
}
