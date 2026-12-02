package io.appfactory.axlelog

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.appfactory.axlelog.platform.AccountState
import io.appfactory.axlelog.platform.DeleteAccountResult
import io.appfactory.axlelog.platform.DistributionInfo
import io.appfactory.axlelog.platform.PlatformAccountAuthRepository
import io.appfactory.axlelog.platform.PlatformCloudSyncRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FossPurityTest {
    @Test
    fun fossFlavor_disablesFirebaseAndCloudSyncCleanly() = runTest {
        assertTrue(DistributionInfo.IS_FOSS)
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNullContext(context)

        val authRepo = PlatformAccountAuthRepository()
        assertFalse(authRepo.isFirebaseConfigured)
        assertFalse(authRepo.capabilities.isGoogleSignInSupported)
        assertFalse(authRepo.capabilities.isEmailAuthSupported)
        assertFalse(authRepo.capabilities.isCloudSyncSupported)
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
        assertTrue(authRepo.signInWithEmail("a@b.com", "123456").isFailure)
        assertEquals(DeleteAccountResult.Success, authRepo.deleteAccount { Result.success(Unit) })

        val syncRepo = PlatformCloudSyncRepository()
        assertFalse(syncRepo.isCloudSyncSupported)
        assertTrue(syncRepo.deleteUserCloudData("any-uid").isSuccess)
    }

    private fun assertNotNullContext(context: Context?) {
        assertTrue(context != null)
    }
}
