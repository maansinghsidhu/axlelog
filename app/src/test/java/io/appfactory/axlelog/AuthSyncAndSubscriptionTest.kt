package io.appfactory.axlelog

import android.app.Activity
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.axlelog.data.local.AxleLogDatabase
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.data.repository.AxleLogRepository
import io.appfactory.axlelog.platform.AccountAuthRepository
import io.appfactory.axlelog.platform.AccountState
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.platform.AuthCapabilities
import io.appfactory.axlelog.platform.AuthMethod
import io.appfactory.axlelog.platform.CloudSyncOutcome
import io.appfactory.axlelog.platform.CloudSyncRepository
import io.appfactory.axlelog.platform.CloudSyncRequest
import io.appfactory.axlelog.platform.DeleteAccountResult
import io.appfactory.axlelog.platform.LocalPreviewEntitlementRepository
import io.appfactory.axlelog.ui.screens.auth.AuthScreen
import io.appfactory.axlelog.ui.screens.settings.DeleteAccountStep
import io.appfactory.axlelog.ui.screens.settings.GarageSettingsViewModel
import io.appfactory.axlelog.ui.screens.subscription.AxlePlanOption
import io.appfactory.axlelog.ui.theme.AxleLogTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@Config(qualifiers = "w412dp-h915dp")
@RunWith(RobolectricTestRunner::class)
class AuthSyncAndSubscriptionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: AxleLogDatabase
    private lateinit var prefs: UserPreferencesRepository
    private lateinit var repo: AxleLogRepository
    private lateinit var entitlements: LocalPreviewEntitlementRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        db = AxleLogDatabase.buildInMemory(context)
        prefs = UserPreferencesRepository(context)
        repo = AxleLogRepository(context, db, prefs)
        entitlements = LocalPreviewEntitlementRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun settingsViewModel_logoutAndDeleteAccount_requiresReauthBeforeDeletingCloudData() = runBlocking {
        val fakeAuth = FakeAccountAuthRepository(requireReauthFirst = true)
        val fakeSync = FakeCloudSyncRepository()
        val vm = GarageSettingsViewModel(repo, prefs, entitlements, fakeAuth, fakeSync)
        val collector = launch { vm.uiState.collect {} }

        vm.signInWithEmail("driver@axlelog.io", "secret123")
        withTimeout(5_000L) { vm.uiState.first { it.accountState is AccountState.SignedIn } }

        // Two-step delete flow triggers RequiresRecentLogin BEFORE deleting cloud data
        vm.beginDeleteAccount()
        withTimeout(5_000L) { vm.uiState.first { it.deleteAccountStep == DeleteAccountStep.StepOneWarning } }
        vm.advanceDeleteAccountToStepTwo()
        withTimeout(5_000L) { vm.uiState.first { it.deleteAccountStep == DeleteAccountStep.StepTwoFinalConfirm } }
        vm.confirmDeleteAccount()

        withTimeout(5_000L) { vm.uiState.first { it.deleteAccountStep is DeleteAccountStep.ReauthRequired } }
        assertFalse(fakeSync.cloudDeleted)

        // Re-authenticate with password -> completes deletion cleanly
        vm.reauthenticateWithPasswordAndDelete("secret123")
        withTimeout(5_000L) {
            vm.uiState.first {
                it.accountState == AccountState.SignedOut && it.deleteAccountStep == DeleteAccountStep.None
            }
        }
        assertTrue(fakeSync.cloudDeleted)
        collector.cancel()
    }

    @Test
    fun settingsViewModel_signOutAndPlanPreview_preserveStateCleanly() = runBlocking {
        val fakeAuth = FakeAccountAuthRepository(requireReauthFirst = false)
        val fakeSync = FakeCloudSyncRepository()
        val vm = GarageSettingsViewModel(repo, prefs, entitlements, fakeAuth, fakeSync)
        val collector = launch { vm.uiState.collect {} }

        vm.signInWithGoogle(null)
        withTimeout(5_000L) { vm.uiState.first { it.accountState is AccountState.SignedIn } }
        vm.signOut()
        withTimeout(5_000L) { vm.uiState.first { it.accountState == AccountState.SignedOut } }

        vm.activatePlanPreview(AxlePlanOption.YEARLY)
        withTimeout(5_000L) { vm.uiState.first { it.tier == AppTier.PRO } }
        vm.setPreviewTier(AppTier.FREE)
        withTimeout(5_000L) { vm.uiState.first { it.tier == AppTier.FREE } }
        collector.cancel()
    }

    @Test
    fun authScreen_allowsSignInCreateToggleAndContinueOffline() {
        var offlineClicked = false
        var submittedEmail = ""
        composeRule.setContent {
            AxleLogTheme {
                AuthScreen(
                    isBusy = false,
                    authError = null,
                    onClearError = {},
                    onGoogleSignIn = {},
                    onEmailSignIn = { email, _ -> submittedEmail = email },
                    onCreateAccount = { _, _, _ -> },
                    onSendPasswordReset = {},
                    onContinueOffline = { offlineClicked = true },
                )
            }
        }

        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()
        composeRule.onNodeWithText("Create Account").performClick()
        composeRule.onNodeWithText("Driver Name (optional)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sign In").performClick()
        composeRule.onNodeWithText("Email Address").performScrollTo().performTextInput("mechanic@axlelog.app")
        composeRule.onNodeWithText("Password").performScrollTo().performTextInput("wrench99")
        composeRule.onNodeWithText("Sign In with Email").performScrollTo().performClick()
        assertEquals("mechanic@axlelog.app", submittedEmail)

        composeRule.onNodeWithText("Continue Offline Without Account").performScrollTo().performClick()
        assertTrue(offlineClicked)
    }

    private class FakeCloudSyncRepository : CloudSyncRepository {
        override val isCloudSyncSupported: Boolean = true
        var cloudDeleted: Boolean = false

        override suspend fun syncGarage(request: CloudSyncRequest): Result<CloudSyncOutcome> = Result.success(
            CloudSyncOutcome(
                syncedAtMs = 1_000L,
                destinationPath = "tenants/axlelog/users/uid-1",
                vehiclesSynced = request.vehicles.size,
                fuelLogsSynced = request.fuelLogs.size,
                serviceLogsSynced = request.serviceLogs.size,
                summary = "Synced",
                isPreviewOnly = false,
            ),
        )

        override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
            cloudDeleted = true
            return Result.success(Unit)
        }
    }

    private class FakeAccountAuthRepository(private var requireReauthFirst: Boolean) : AccountAuthRepository {
        private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
        override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
        override val isFirebaseConfigured: Boolean = true
        override val capabilities: AuthCapabilities = AuthCapabilities(
            isGoogleSignInSupported = true,
            isEmailAuthSupported = true,
            isCloudSyncSupported = true,
        )

        override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
            val signedIn = AccountState.SignedIn(
                uid = "uid-google",
                displayName = "Google Driver",
                email = "driver@gmail.com",
                provider = "Google Account",
                authMethod = AuthMethod.GOOGLE,
            )
            _accountState.value = signedIn
            return Result.success(signedIn)
        }

        override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
            val signedIn = AccountState.SignedIn(
                uid = "uid-email",
                displayName = "Email Driver",
                email = email,
                provider = "Email Account",
                authMethod = AuthMethod.EMAIL_PASSWORD,
            )
            _accountState.value = signedIn
            return Result.success(signedIn)
        }

        override suspend fun createAccountWithEmail(
            email: String,
            password: String,
            displayName: String?,
        ): Result<AccountState.SignedIn> = signInWithEmail(email, password)

        override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

        override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
            requireReauthFirst = false
            return Result.success(Unit)
        }

        override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
            requireReauthFirst = false
            return Result.success(Unit)
        }

        override suspend fun deleteAccount(
            deleteCloudData: suspend (uid: String) -> Result<Unit>,
        ): DeleteAccountResult {
            val current = _accountState.value as? AccountState.SignedIn
            return when {
                current == null -> DeleteAccountResult.Failure("Not signed in")
                requireReauthFirst -> DeleteAccountResult.RequiresRecentLogin
                else -> {
                    deleteCloudData(current.uid)
                    _accountState.value = AccountState.SignedOut
                    DeleteAccountResult.Success
                }
            }
        }

        override suspend fun signOut() {
            _accountState.value = AccountState.SignedOut
        }
    }
}
