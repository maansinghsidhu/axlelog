package io.appfactory.axlelog.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import io.appfactory.axlelog.BuildConfig
import kotlinx.coroutines.tasks.await

internal object PlayFirebaseEnv {
    const val DEFAULT_TENANT_ID = "axlelog-ywrox"
    const val DEFAULT_DATABASE_ID = "axlelog"

    fun isRobolectricHost(): Boolean =
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.HARDWARE.contains("robolectric", ignoreCase = true) ||
            runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess

    fun configuredTenantId(): String = BuildConfig.FIREBASE_TENANT_ID
        .trim()
        .ifEmpty { BuildConfig.FIREBASE_AUTH_TENANT_ID.trim() }
        .ifEmpty { DEFAULT_TENANT_ID }

    fun configuredDatabaseId(): String =
        BuildConfig.FIRESTORE_DATABASE_ID.trim().ifEmpty { DEFAULT_DATABASE_ID }

    fun ensureFirebaseInitialized(context: Context): Boolean = when {
        isRobolectricHost() -> false
        FirebaseApp.getApps(context).isNotEmpty() -> true
        else -> runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)
    }

    fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val tenant = configuredTenantId()
        if (tenant.isNotEmpty() && tenantId != tenant) {
            setTenantId(tenant)
        }
    }

    fun isolatedFirestore(): FirebaseFirestore =
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), configuredDatabaseId())

    fun resolveWebClientId(context: Context): String {
        val explicit = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (explicit.isNotEmpty()) return explicit
        return listOf(
            context.packageName,
            BuildConfig.APPLICATION_ID,
            BuildConfig.APPLICATION_ID.removeSuffix(".debug"),
        ).distinct().firstNotNullOfOrNull { pkg ->
            val resId = context.resources.getIdentifier("default_web_client_id", "string", pkg)
            if (resId != 0) context.getString(resId).trim().ifEmpty { null } else null
        }.orEmpty()
    }

    tailrec fun unwrapActivity(context: Context?): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> unwrapActivity(context.baseContext)
        else -> null
    }
}

internal object PlayAuthErrorMapper {
    fun map(error: Throwable): String = when (error) {
        is GetCredentialCancellationException -> "Google Sign-In was canceled."
        is NoCredentialException ->
            "No Google account was found on this device. Try Email Sign-In or continue offline."
        is GetCredentialException ->
            "Unable to sign in with Google right now. Try Email Sign-In or continue offline."
        is FirebaseAuthWeakPasswordException ->
            "Choose a stronger password with at least 6 characters."
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Try signing in instead."
        is FirebaseAuthInvalidUserException ->
            "No AxleLog account was found for that email address."
        is FirebaseAuthInvalidCredentialsException ->
            "That email or password didn't match. Please double-check and try again."
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please verify your sign-in again before deleting your account."
        is FirebaseAuthException -> mapAuthCode(error.errorCode)
        is FirebaseNetworkException ->
            "You appear to be offline. Connect to the internet or continue offline."
        is FirebaseTooManyRequestsException ->
            "Too many attempts right now. Please wait a minute and try again."
        is FirebaseFirestoreException -> mapFirestoreCode(error.code)
        is FirebaseException ->
            "Cloud backup is temporarily unavailable. Your local garage remains safe on-device."
        is IllegalArgumentException ->
            error.message?.takeIf { it.isNotBlank() } ?: "Please check your details and try again."
        else -> "Unable to complete request right now. Please try again or continue offline."
    }

    private fun mapAuthCode(code: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_WRONG_PASSWORD" -> "That password didn't match. Try again or reset your password."
        "ERROR_USER_NOT_FOUND" -> "No account was found for that email address."
        "ERROR_USER_DISABLED" -> "This account has been disabled."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists. Try signing in instead."
        "ERROR_REQUIRES_RECENT_LOGIN" ->
            "For your security, please verify your sign-in again before deleting your account."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "You appear to be offline. Connect to the internet or continue offline."
        else -> "Authentication could not be completed. Please try again."
    }

    private fun mapFirestoreCode(code: FirebaseFirestoreException.Code): String = when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud backup is unreachable while offline. Your local garage is safe on-device."
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Cloud backup permission check failed. Please sign out and sign back in."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "Cloud backup timed out. Please try again on a stronger connection."
        else -> "Cloud backup couldn't finish right now. Please try again shortly."
    }
}

internal data class PlayUserProfile(
    val uid: String,
    val displayName: String,
    val email: String,
    val isGoogleProvider: Boolean,
    val lastSignInTimestampMs: Long?,
)

internal interface PlayAuthGateway {
    val isConfigured: Boolean
    val isGoogleSignInConfigured: Boolean

    fun currentUser(): PlayUserProfile?

    suspend fun signInWithGoogle(activity: Activity): PlayUserProfile

    suspend fun signInWithEmail(email: String, password: String): PlayUserProfile

    suspend fun createAccountWithEmail(email: String, password: String, displayName: String?): PlayUserProfile

    suspend fun sendPasswordReset(email: String)

    suspend fun refreshToken()

    suspend fun reauthenticateWithGoogle(activity: Activity)

    suspend fun reauthenticateWithPassword(password: String)

    suspend fun deleteCurrentUser()

    fun signOut()
}

internal class FirebasePlayAuthGateway(private val context: Context) : PlayAuthGateway {
    override val isConfigured: Boolean
        get() = PlayFirebaseEnv.configuredTenantId().isNotEmpty() && PlayFirebaseEnv.ensureFirebaseInitialized(context)

    override val isGoogleSignInConfigured: Boolean
        get() = isConfigured && PlayFirebaseEnv.resolveWebClientId(context).isNotBlank()

    override fun currentUser(): PlayUserProfile? {
        if (!isConfigured) return null
        val user = PlayFirebaseEnv.tenantAuth().currentUser ?: return null
        return user.toProfile()
    }

    override suspend fun signInWithGoogle(activity: Activity): PlayUserProfile {
        val cred = fetchGoogleCredential(activity)
        val result = PlayFirebaseEnv.tenantAuth().signInWithCredential(cred).await()
        val user = checkNotNull(result.user) { "Sign-in returned no user." }
        return user.toProfile()
    }

    override suspend fun signInWithEmail(email: String, password: String): PlayUserProfile {
        val result = PlayFirebaseEnv.tenantAuth().signInWithEmailAndPassword(email, password).await()
        val user = checkNotNull(result.user) { "Sign-in returned no user." }
        return user.toProfile()
    }

    override suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String?,
    ): PlayUserProfile {
        val auth = PlayFirebaseEnv.tenantAuth()
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val user = checkNotNull(result.user) { "Account creation returned no user." }
        val cleanName = displayName?.trim().orEmpty()
        if (cleanName.isNotEmpty()) {
            runCatching {
                user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()).await()
            }
        }
        return user.toProfile(fallbackName = cleanName)
    }

    override suspend fun sendPasswordReset(email: String) {
        PlayFirebaseEnv.tenantAuth().sendPasswordResetEmail(email).await()
    }

    override suspend fun refreshToken() {
        val user = PlayFirebaseEnv.tenantAuth().currentUser ?: return
        user.getIdToken(true).await()
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity) {
        val user = checkNotNull(PlayFirebaseEnv.tenantAuth().currentUser) { "Not signed in." }
        val cred = fetchGoogleCredential(activity)
        user.reauthenticate(cred).await()
    }

    override suspend fun reauthenticateWithPassword(password: String) {
        val user = checkNotNull(PlayFirebaseEnv.tenantAuth().currentUser) { "Not signed in." }
        val email = checkNotNull(user.email?.takeIf { it.isNotBlank() }) { "No email on account." }
        val cred = EmailAuthProvider.getCredential(email, password)
        user.reauthenticate(cred).await()
    }

    override suspend fun deleteCurrentUser() {
        val user = checkNotNull(PlayFirebaseEnv.tenantAuth().currentUser) { "Not signed in." }
        user.delete().await()
    }

    override fun signOut() {
        if (isConfigured) {
            runCatching { PlayFirebaseEnv.tenantAuth().signOut() }
        }
    }

    private suspend fun fetchGoogleCredential(activity: Activity): AuthCredential {
        val webClientId = PlayFirebaseEnv.resolveWebClientId(context)
        require(webClientId.isNotBlank()) { "Google Sign-In client ID is not configured." }
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val response = CredentialManager.create(activity).getCredential(activity, request)
        val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
        return GoogleAuthProvider.getCredential(googleCred.idToken, null)
    }

    private fun com.google.firebase.auth.FirebaseUser.toProfile(fallbackName: String = ""): PlayUserProfile =
        PlayUserProfile(
            uid = uid,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: fallbackName.ifBlank { "AxleLog Driver" },
            email = email.orEmpty(),
            isGoogleProvider = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID },
            lastSignInTimestampMs = metadata?.lastSignInTimestamp,
        )
}
