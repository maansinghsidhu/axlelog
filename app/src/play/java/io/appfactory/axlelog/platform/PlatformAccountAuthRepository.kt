package io.appfactory.axlelog.platform

import android.app.Activity
import android.content.Context
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Play-flavor Google OAuth (Credential Manager) + Email/Password Firebase Auth repository.
 * Enforces Identity Platform tenant isolation (`axlelog-ywrox`) and falls back cleanly
 * to local preview mode under Robolectric or unprovisioned CI builds without `google-services.json`.
 */
@Suppress("TooManyFunctions")
class PlatformAccountAuthRepository internal constructor(
    private val context: Context,
    private val gateway: PlayAuthGateway,
    private val nowMsProvider: () -> Long = { System.currentTimeMillis() },
) : AccountAuthRepository {
    constructor(context: Context) : this(
        context = context,
        gateway = FirebasePlayAuthGateway(context),
    )

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val isFirebaseConfigured: Boolean
        get() = gateway.isConfigured

    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isGoogleSignInSupported = true,
            isEmailAuthSupported = true,
            isCloudSyncSupported = true,
        )

    private var previewLastSignInMs: Long? = null

    init {
        gateway.currentUser()?.let { user ->
            _accountState.value = user.toSignedIn()
        }
    }

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val resolvedActivity = activity ?: PlayFirebaseEnv.unwrapActivity(context)
        if (!gateway.isGoogleSignInConfigured || resolvedActivity == null) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-${TenantConfig.APP_TENANT_ID}-google",
                    displayName = "Alex Mercer",
                    email = "alex.mercer@axlelog.local",
                    provider = "Google Account",
                    isPreviewSession = true,
                    authMethod = AuthMethod.GOOGLE,
                )
            previewLastSignInMs = nowMsProvider()
            _accountState.value = preview
            return Result.success(preview)
        }

        return runGatewayAuth {
            gateway.signInWithGoogle(resolvedActivity).toSignedIn()
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        validateEmailAndPassword(cleanEmail, password)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }
        if (!gateway.isConfigured) {
            val name = cleanEmail.substringBefore('@').replace('.', ' ').replaceFirstChar { it.uppercase() }
            val preview =
                AccountState.SignedIn(
                    uid = "preview-${TenantConfig.APP_TENANT_ID}-email",
                    displayName = name.ifBlank { "AxleLog Driver" },
                    email = cleanEmail,
                    provider = "Email Account",
                    isPreviewSession = true,
                    authMethod = AuthMethod.EMAIL_PASSWORD,
                )
            previewLastSignInMs = nowMsProvider()
            _accountState.value = preview
            return Result.success(preview)
        }
        return runGatewayAuth {
            gateway.signInWithEmail(cleanEmail, password).toSignedIn()
        }
    }

    override suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String?,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        validateEmailAndPassword(cleanEmail, password, requireStrongLength = true)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }
        if (!gateway.isConfigured) {
            val resolvedName =
                displayName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: cleanEmail.substringBefore('@').replaceFirstChar { it.uppercase() }
            val preview =
                AccountState.SignedIn(
                    uid = "preview-${TenantConfig.APP_TENANT_ID}-email",
                    displayName = resolvedName.ifBlank { "AxleLog Driver" },
                    email = cleanEmail,
                    provider = "Email Account",
                    isPreviewSession = true,
                    authMethod = AuthMethod.EMAIL_PASSWORD,
                )
            previewLastSignInMs = nowMsProvider()
            _accountState.value = preview
            return Result.success(preview)
        }
        return runGatewayAuth {
            gateway.createAccountWithEmail(cleanEmail, password, displayName).toSignedIn()
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address first."))
        }
        if (!gateway.isConfigured) {
            return Result.success(Unit)
        }
        return try {
            gateway.sendPasswordReset(cleanEmail)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            Result.failure(IllegalStateException(PlayAuthErrorMapper.map(err), err))
        }
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        val resolvedActivity = activity ?: PlayFirebaseEnv.unwrapActivity(context)
        if (!gateway.isGoogleSignInConfigured || resolvedActivity == null) {
            previewLastSignInMs = nowMsProvider()
            return Result.success(Unit)
        }
        return try {
            gateway.reauthenticateWithGoogle(resolvedActivity)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            Result.failure(IllegalStateException(PlayAuthErrorMapper.map(err), err))
        }
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your password to verify your account."))
        }
        if (!gateway.isConfigured) {
            previewLastSignInMs = nowMsProvider()
            return Result.success(Unit)
        }
        return try {
            gateway.reauthenticateWithPassword(password)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            Result.failure(IllegalStateException(PlayAuthErrorMapper.map(err), err))
        }
    }

    override suspend fun deleteAccount(deleteCloudData: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return DeleteAccountResult.Failure("No signed-in account to delete.")

        if (!gateway.isConfigured || current.isPreviewSession) {
            val wipeResult = deleteCloudData(current.uid)
            if (wipeResult.isFailure) {
                val err = wipeResult.exceptionOrNull()
                return DeleteAccountResult.Failure(err?.let { PlayAuthErrorMapper.map(it) } ?: "Delete failed.")
            }
            previewLastSignInMs = null
            _accountState.value = AccountState.SignedOut
            return DeleteAccountResult.Success
        }

        return executeLiveAccountDeletion(current.uid, deleteCloudData)
    }

    private suspend fun executeLiveAccountDeletion(
        uid: String,
        deleteCloudData: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        return try {
            // Step 1: Verify recent login BEFORE touching Firestore documents.
            gateway.refreshToken()
            val liveUser = gateway.currentUser()
            val lastSignIn = liveUser?.lastSignInTimestampMs ?: 0L
            val ageMs = nowMsProvider() - lastSignIn
            if (lastSignIn <= 0L || ageMs > RECENT_LOGIN_WINDOW_MS) {
                return DeleteAccountResult.RequiresRecentLogin
            }

            // Step 2: Wipe user's isolated Firestore documents.
            val wipeResult = deleteCloudData(uid)
            if (wipeResult.isFailure) {
                val err = wipeResult.exceptionOrNull()
                return DeleteAccountResult.Failure(
                    err?.let { PlayAuthErrorMapper.map(it) } ?: "Could not delete cloud backup data.",
                )
            }

            // Step 3: Delete the Firebase Auth user.
            gateway.deleteCurrentUser()

            // Step 4: Clear local auth state.
            _accountState.value = AccountState.SignedOut
            DeleteAccountResult.Success
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            DeleteAccountResult.RequiresRecentLogin
        } catch (err: Throwable) {
            if (isRecentLoginRequiredError(err)) {
                DeleteAccountResult.RequiresRecentLogin
            } else {
                DeleteAccountResult.Failure(PlayAuthErrorMapper.map(err))
            }
        }
    }

    override suspend fun signOut() {
        gateway.signOut()
        previewLastSignInMs = null
        _accountState.value = AccountState.SignedOut
    }

    private suspend fun runGatewayAuth(block: suspend () -> AccountState.SignedIn): Result<AccountState.SignedIn> =
        try {
            val signedIn = block()
            _accountState.value = signedIn
            Result.success(signedIn)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            Result.failure(IllegalStateException(PlayAuthErrorMapper.map(err), err))
        }

    private fun PlayUserProfile.toSignedIn(): AccountState.SignedIn = AccountState.SignedIn(
        uid = uid,
        displayName = displayName,
        email = email,
        provider = if (isGoogleProvider) "Google Account" else "Email Account",
        isPreviewSession = false,
        authMethod = if (isGoogleProvider) AuthMethod.GOOGLE else AuthMethod.EMAIL_PASSWORD,
    )

    private fun validateEmailAndPassword(
        email: String,
        password: String,
        requireStrongLength: Boolean = false,
    ): String? = when {
        !isValidEmail(email) -> "Enter a valid email address."
        password.isBlank() -> "Enter your password."
        requireStrongLength && password.length < MIN_PASSWORD_LEN ->
            "Password must be at least $MIN_PASSWORD_LEN characters."
        else -> null
    }

    private fun isValidEmail(email: String): Boolean =
        EMAIL_REGEX.matches(email)

    private fun isRecentLoginRequiredError(err: Throwable): Boolean =
        err is FirebaseAuthRecentLoginRequiredException ||
            err.message?.contains("REQUIRES_RECENT_LOGIN", ignoreCase = true) == true ||
            err.message?.contains("requires-recent-login", ignoreCase = true) == true

    private companion object {
        const val MIN_PASSWORD_LEN = 6
        const val RECENT_LOGIN_WINDOW_MS = 270_000L
        val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}
