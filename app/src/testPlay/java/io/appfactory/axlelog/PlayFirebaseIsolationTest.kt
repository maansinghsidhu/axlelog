package io.appfactory.axlelog

import android.app.Activity
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import io.appfactory.axlelog.platform.AccountState
import io.appfactory.axlelog.platform.DeleteAccountResult
import io.appfactory.axlelog.platform.DistributionInfo
import io.appfactory.axlelog.platform.PlatformAccountAuthRepository
import io.appfactory.axlelog.platform.PlayAuthGateway
import io.appfactory.axlelog.platform.PlayFirebaseEnv
import io.appfactory.axlelog.platform.PlayUserProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayFirebaseIsolationTest {
    @Test
    fun playFirebaseEnv_enforcesAxleLogTenantAndNamedDatabase() {
        assertFalse(DistributionInfo.IS_FOSS)
        assertEquals("axlelog-ywrox", PlayFirebaseEnv.DEFAULT_TENANT_ID)
        assertEquals("axlelog", PlayFirebaseEnv.DEFAULT_DATABASE_ID)
        assertEquals("axlelog-ywrox", PlayFirebaseEnv.configuredTenantId())
        assertEquals("axlelog", PlayFirebaseEnv.configuredDatabaseId())
        assertEquals("axlelog-ywrox", BuildConfig.FIREBASE_TENANT_ID)
        assertEquals("axlelog-ywrox", BuildConfig.FIREBASE_AUTH_TENANT_ID)
        assertEquals("axlelog", BuildConfig.FIRESTORE_DATABASE_ID)
    }

    @Test
    fun deleteAccount_staleSessionReturnsRequiresRecentLogin_beforeDeletingFirestoreData() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val nowMs = 1_750_000_000_000L
        val staleGateway = FakePlayAuthGateway(
            profile = PlayUserProfile(
                uid = "uid-play-1",
                displayName = "Track Driver",
                email = "driver@axlelog.app",
                isGoogleProvider = false,
                lastSignInTimestampMs = nowMs - 600_000L, // 10 min old -> stale
            ),
            nowMs = nowMs,
        )
        val authRepo = PlatformAccountAuthRepository(
            context = context,
            gateway = staleGateway,
            nowMsProvider = { nowMs },
        )

        var cloudDataDeleted = false
        val firstAttempt = authRepo.deleteAccount {
            cloudDataDeleted = true
            Result.success(Unit)
        }
        assertEquals(DeleteAccountResult.RequiresRecentLogin, firstAttempt)
        assertFalse(cloudDataDeleted)
        assertFalse(staleGateway.userDeleted)
        assertTrue(authRepo.accountState.value is AccountState.SignedIn)

        // Re-authenticate with password -> refreshes lastSignInTimestamp -> delete succeeds
        val reauthRes = authRepo.reauthenticateWithPassword("my-secret")
        assertTrue(reauthRes.isSuccess)

        val secondAttempt = authRepo.deleteAccount {
            cloudDataDeleted = true
            Result.success(Unit)
        }
        assertEquals(DeleteAccountResult.Success, secondAttempt)
        assertTrue(cloudDataDeleted)
        assertTrue(staleGateway.userDeleted)
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
    }

    @Test
    fun deleteAccount_handlesFirebaseAuthRecentLoginRequiredExceptionCleanly() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val nowMs = 1_750_000_000_000L
        val gateway = FakePlayAuthGateway(
            profile = PlayUserProfile(
                uid = "uid-play-2",
                displayName = "Track Driver",
                email = "driver2@axlelog.app",
                isGoogleProvider = false,
                lastSignInTimestampMs = nowMs,
            ),
            nowMs = nowMs,
            throwRecentLoginOnDelete = true,
        )
        val authRepo = PlatformAccountAuthRepository(
            context = context,
            gateway = gateway,
            nowMsProvider = { nowMs },
        )

        val result = authRepo.deleteAccount { Result.success(Unit) }
        assertEquals(DeleteAccountResult.RequiresRecentLogin, result)
    }

    private class FakePlayAuthGateway(
        private var profile: PlayUserProfile?,
        private val nowMs: Long,
        private val throwRecentLoginOnDelete: Boolean = false,
    ) : PlayAuthGateway {
        override val isConfigured: Boolean = true
        override val isGoogleSignInConfigured: Boolean = true
        var userDeleted: Boolean = false

        override fun currentUser(): PlayUserProfile? = profile

        override suspend fun signInWithGoogle(activity: Activity): PlayUserProfile = checkNotNull(profile)

        override suspend fun signInWithEmail(email: String, password: String): PlayUserProfile =
            checkNotNull(profile)

        override suspend fun createAccountWithEmail(
            email: String,
            password: String,
            displayName: String?,
        ): PlayUserProfile = checkNotNull(profile)

        override suspend fun sendPasswordReset(email: String) = Unit

        override suspend fun refreshToken() = Unit

        override suspend fun reauthenticateWithGoogle(activity: Activity) {
            profile = profile?.copy(lastSignInTimestampMs = nowMs)
        }

        override suspend fun reauthenticateWithPassword(password: String) {
            profile = profile?.copy(lastSignInTimestampMs = nowMs)
        }

        override suspend fun deleteCurrentUser() {
            if (throwRecentLoginOnDelete) {
                throw FirebaseAuthRecentLoginRequiredException("ERROR_REQUIRES_RECENT_LOGIN", "Re-auth required")
            }
            userDeleted = true
            profile = null
        }

        override fun signOut() {
            profile = null
        }
    }
}
