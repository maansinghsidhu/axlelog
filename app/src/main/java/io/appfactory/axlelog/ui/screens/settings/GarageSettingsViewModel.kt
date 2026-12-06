package io.appfactory.axlelog.ui.screens.settings

import android.app.Activity
import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.axlelog.R
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.data.preferences.UserPreferencesSnapshot
import io.appfactory.axlelog.data.repository.AxleLogRepository
import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ThemePreference
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.platform.AccountAuthRepository
import io.appfactory.axlelog.platform.AccountState
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.platform.AuthMethod
import io.appfactory.axlelog.platform.CloudSyncRepository
import io.appfactory.axlelog.platform.CloudSyncRequest
import io.appfactory.axlelog.platform.DeleteAccountResult
import io.appfactory.axlelog.platform.DistributionInfo
import io.appfactory.axlelog.platform.EntitlementRepository
import io.appfactory.axlelog.platform.EntitlementSource
import io.appfactory.axlelog.platform.ServiceReminderScheduler
import io.appfactory.axlelog.ui.UiText
import io.appfactory.axlelog.ui.screens.subscription.AxlePlanOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class GarageSettingsUiState(
    val vehicles: List<Vehicle> = emptyList(),
    val fuelLogs: List<FuelLog> = emptyList(),
    val serviceLogs: List<ServiceLog> = emptyList(),
    val prefs: UserPreferencesSnapshot = UserPreferencesSnapshot(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val isCloudSyncSupported: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val isGoogleSignInSupported: Boolean = false,
    val isEmailAuthSupported: Boolean = false,
    val distributionChannel: String = DistributionInfo.CHANNEL,
    val isFossBuild: Boolean = DistributionInfo.IS_FOSS,
    val isSyncing: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val deleteAccountStep: DeleteAccountStep = DeleteAccountStep.None,
    val statusMessage: UiText? = null,
)

private data class LocalSettingsFlags(
    val isSyncing: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val deleteAccountStep: DeleteAccountStep = DeleteAccountStep.None,
    val statusMessage: UiText? = null,
)

@Suppress("TooManyFunctions")
class GarageSettingsViewModel(
    private val repository: AxleLogRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val authRepository: AccountAuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
) : ViewModel() {
    private val localFlags = MutableStateFlow(LocalSettingsFlags())

    private val coreDataFlow =
        combine(
            repository.vehicles,
            repository.fuelLogs,
            repository.serviceLogs,
            prefsRepository.preferences,
        ) { v, f, s, p -> QuadData(v.filterNot { it.archived }, f, s, p) }

    val uiState: StateFlow<GarageSettingsUiState> =
        combine(
            coreDataFlow,
            entitlementRepository.tier,
            entitlementRepository.source,
            authRepository.accountState,
            localFlags,
        ) { core, tier, source, account, flags ->
            GarageSettingsUiState(
                vehicles = core.vehicles,
                fuelLogs = core.fuelLogs,
                serviceLogs = core.serviceLogs,
                prefs = core.prefs,
                tier = tier,
                entitlementSource = source,
                isBillingLive = entitlementRepository.isBillingLive,
                accountState = account,
                isCloudSyncSupported = cloudSyncRepository.isCloudSyncSupported,
                isFirebaseConfigured = authRepository.isFirebaseConfigured,
                isGoogleSignInSupported = authRepository.capabilities.isGoogleSignInSupported,
                isEmailAuthSupported = authRepository.capabilities.isEmailAuthSupported,
                isSyncing = flags.isSyncing,
                isAuthBusy = flags.isAuthBusy,
                authError = flags.authError,
                deleteAccountStep = flags.deleteAccountStep,
                statusMessage = flags.statusMessage,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GarageSettingsUiState(),
        )

    fun setPreviewTier(tier: AppTier) {
        launchSafe(R.string.msg_err_update_tier) {
            entitlementRepository.setPreviewTier(tier)
            postMessage(
                UiText.Res(
                    if (tier == AppTier.PRO) {
                        R.string.msg_pro_preview_enabled
                    } else {
                        R.string.msg_free_core_restored
                    },
                ),
            )
        }
    }

    fun activatePlanPreview(plan: AxlePlanOption) {
        launchSafe(R.string.msg_err_update_plan) {
            entitlementRepository.setPreviewTier(AppTier.PRO)
            postMessage(UiText.Res(R.string.msg_pro_preview_plan_enabled, UiText.Res(plan.titleRes)))
        }
    }

    fun restorePurchases() {
        launchSafe(R.string.msg_err_restore) {
            entitlementRepository.refreshEntitlements()
            val tier = entitlementRepository.tier.value
            val msg =
                UiText.Res(
                    if (tier == AppTier.PRO) {
                        R.string.msg_pro_active
                    } else {
                        R.string.msg_no_active_sub
                    },
                )
            postMessage(msg)
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        launchSafe(R.string.msg_err_unexpected) { prefsRepository.setThemePreference(preference) }
    }

    fun setDynamicColor(enabled: Boolean) {
        launchSafe(R.string.msg_err_unexpected) { prefsRepository.setDynamicColor(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        launchSafe(R.string.msg_err_unexpected) { prefsRepository.setHapticsEnabled(enabled) }
    }

    fun setCurrencyCode(code: String) {
        launchSafe(R.string.msg_err_unexpected) { prefsRepository.setCurrencyCode(code) }
    }

    fun setEconomyUnit(unit: EconomyDisplayUnit?) {
        launchSafe(R.string.msg_err_unexpected) { prefsRepository.setPreferredEconomyUnit(unit) }
    }

    fun toggleServiceReminders(context: Context, enabled: Boolean) {
        launchSafe(R.string.msg_err_reminders) {
            prefsRepository.setServiceRemindersEnabled(enabled)
            ServiceReminderScheduler.updateSchedule(context, enabled)
            if (enabled) {
                val summary = ServiceReminderScheduler.evaluateAndNotifyNow(context)
                postMessage(UiText.Res(R.string.msg_reminders_enabled, summary))
            } else {
                postMessage(UiText.Res(R.string.msg_reminders_paused))
            }
        }
    }

    fun checkRemindersNow(context: Context) {
        launchSafe(R.string.msg_err_reminder_check) {
            val summary = ServiceReminderScheduler.evaluateAndNotifyNow(context)
            postMessage(summary)
        }
    }

    fun deleteVehicle(vehicleId: String) {
        launchSafe(R.string.msg_err_delete_vehicle) {
            repository.deleteVehicle(vehicleId)
            postMessage(UiText.Res(R.string.msg_vehicle_deleted))
        }
    }

    fun clearAppCache(context: Context) {
        launchSafe(R.string.msg_err_clear_cache) {
            withContext(Dispatchers.IO) {
                listOf("exports", "camera_captures").forEach { folder ->
                    File(context.cacheDir, folder).deleteRecursively()
                }
            }
            postMessage(UiText.Res(R.string.msg_cache_cleared))
        }
    }

    suspend fun buildJsonBackup(): String = withContext(Dispatchers.Default) { repository.exportFullBackupJson() }

    fun restoreJsonBackup(rawJson: String) {
        launchSafe(R.string.msg_err_restore) {
            repository.restoreFullBackupJson(rawJson)
                .onSuccess { backup ->
                    postMessage(
                        UiText.Res(
                            R.string.msg_restored_backup,
                            backup.vehicles.size,
                            backup.fuelLogs.size,
                        ),
                    )
                }
                .onFailure { err ->
                    postMessage(
                        UiText.Res(
                            R.string.msg_err_restore,
                            err.message ?: "JSON",
                        ),
                    )
                }
        }
    }

    suspend fun buildFuelCsv(vehicleId: String?): String = withContext(Dispatchers.Default) {
        repository.exportFuelLogsCsv(vehicleId)
    }

    suspend fun buildServiceCsv(vehicleId: String?): String = withContext(Dispatchers.Default) {
        repository.exportServiceLogsCsv(vehicleId)
    }

    fun reportStatus(message: String) {
        postMessage(message)
    }

    fun importCsv(rawCsv: String, vehicleId: String?) {
        launchSafe(R.string.msg_err_csv_import) {
            repository.importCsvIntoVehicleId(rawCsv, vehicleId)
                .onSuccess { res ->
                    postMessage(
                        UiText.Res(
                            R.string.msg_imported_csv,
                            res.fuelLogs.size,
                            res.serviceLogs.size,
                            res.sourceFormat,
                        ),
                    )
                }
                .onFailure { err ->
                    postMessage(UiText.Res(R.string.msg_err_csv_import, err.message ?: "CSV"))
                }
        }
    }

    fun signIn(activity: Activity?) {
        signInWithGoogle(activity)
    }

    fun signInWithGoogle(activity: Activity?, onSuccess: () -> Unit = {}) {
        runAuthAction(onSuccess) { authRepository.signInWithGoogle(activity) }
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        runAuthAction(onSuccess) { authRepository.signInWithEmail(email, password) }
    }

    fun createAccountWithEmail(email: String, password: String, displayName: String, onSuccess: () -> Unit = {}) {
        runAuthAction(onSuccess) { authRepository.createAccountWithEmail(email, password, displayName) }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            localFlags.update { it.copy(isAuthBusy = true, authError = null) }
            runCatching { authRepository.sendPasswordReset(email) }
                .onSuccess { res ->
                    res.onSuccess {
                        localFlags.update {
                            it.copy(
                                isAuthBusy = false,
                                statusMessage = UiText.Res(R.string.msg_password_reset_sent, email),
                            )
                        }
                    }.onFailure { err ->
                        localFlags.update {
                            it.copy(
                                isAuthBusy = false,
                                authError = err.message ?: "Could not send password reset.",
                            )
                        }
                    }
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    localFlags.update {
                        it.copy(isAuthBusy = false, authError = err.message ?: "Could not send reset link.")
                    }
                }
        }
    }

    fun clearAuthError() {
        localFlags.update { it.copy(authError = null) }
    }

    fun signOut() {
        launchSafe(R.string.msg_err_sign_out) {
            authRepository.signOut()
            postMessage(UiText.Res(R.string.msg_signed_out))
        }
    }

    fun beginDeleteAccount() {
        localFlags.update { it.copy(deleteAccountStep = DeleteAccountStep.StepOneWarning) }
    }

    fun advanceDeleteAccountToStepTwo() {
        localFlags.update { it.copy(deleteAccountStep = DeleteAccountStep.StepTwoFinalConfirm) }
    }

    fun dismissDeleteAccount() {
        if (!localFlags.value.isAuthBusy) {
            localFlags.update { it.copy(deleteAccountStep = DeleteAccountStep.None) }
        }
    }

    fun confirmDeleteAccount() {
        val currentAccount = uiState.value.accountState as? AccountState.SignedIn ?: return
        viewModelScope.launch {
            localFlags.update { it.copy(isAuthBusy = true) }
            val result =
                runCatching {
                    authRepository.deleteAccount { uid ->
                        cloudSyncRepository.deleteUserCloudData(uid)
                    }
                }.getOrElse { err ->
                    if (err is CancellationException) throw err
                    DeleteAccountResult.Failure(err.message ?: "Could not delete account.")
                }

            when (result) {
                DeleteAccountResult.Success -> {
                    localFlags.update {
                        it.copy(
                            isAuthBusy = false,
                            deleteAccountStep = DeleteAccountStep.None,
                            statusMessage = UiText.Res(R.string.msg_account_deleted),
                        )
                    }
                    prefsRepository.recordCloudSync(0L, "")
                }
                DeleteAccountResult.RequiresRecentLogin -> {
                    localFlags.update {
                        it.copy(
                            isAuthBusy = false,
                            deleteAccountStep = DeleteAccountStep.ReauthRequired(
                                authMethod = currentAccount.authMethod,
                            ),
                        )
                    }
                }
                is DeleteAccountResult.Failure -> {
                    localFlags.update {
                        it.copy(
                            isAuthBusy = false,
                            deleteAccountStep = DeleteAccountStep.None,
                            statusMessage = UiText.Plain(result.message),
                        )
                    }
                }
            }
        }
    }

    fun reauthenticateWithGoogleAndDelete(activity: Activity?) {
        runReauthAndDelete(AuthMethod.GOOGLE) {
            authRepository.reauthenticateWithGoogle(activity)
        }
    }

    fun reauthenticateWithPasswordAndDelete(password: String) {
        runReauthAndDelete(AuthMethod.EMAIL_PASSWORD) {
            authRepository.reauthenticateWithPassword(password)
        }
    }

    fun syncCloud(appVersion: String) {
        viewModelScope.launch {
            localFlags.update { it.copy(isSyncing = true, statusMessage = null) }
            runCatching {
                val payload = repository.getGarageSnapshotForSync()
                cloudSyncRepository.syncGarage(
                    CloudSyncRequest(
                        accountState = uiState.value.accountState,
                        vehicles = payload.vehicles,
                        fuelLogs = payload.fuelLogs,
                        serviceLogs = payload.serviceLogs,
                        stats = payload.stats,
                        appVersion = appVersion,
                    ),
                )
            }.onSuccess { syncResult ->
                syncResult.onSuccess { outcome ->
                    prefsRepository.recordCloudSync(outcome.syncedAtMs, outcome.summary)
                    localFlags.update { it.copy(isSyncing = false, statusMessage = UiText.Plain(outcome.summary)) }
                }.onFailure { err ->
                    localFlags.update {
                        it.copy(
                            isSyncing = false,
                            statusMessage =
                            err.message?.let(UiText::Plain) ?: UiText.Res(R.string.msg_err_cloud_sync),
                        )
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                localFlags.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage =
                        err.message?.let(UiText::Plain) ?: UiText.Res(R.string.msg_err_cloud_sync),
                    )
                }
            }
        }
    }

    fun clearStatusMessage() {
        localFlags.update { it.copy(statusMessage = null) }
    }

    private fun runAuthAction(onSuccess: () -> Unit, action: suspend () -> Result<AccountState.SignedIn>) {
        viewModelScope.launch {
            localFlags.update { it.copy(isAuthBusy = true, authError = null) }
            runCatching { action() }
                .onSuccess { result ->
                    result.onSuccess { signedIn ->
                        localFlags.update {
                            it.copy(
                                isAuthBusy = false,
                                authError = null,
                                statusMessage = UiText.Res(R.string.msg_signed_in_as, signedIn.displayName),
                            )
                        }
                        onSuccess()
                    }.onFailure { err ->
                        localFlags.update {
                            it.copy(
                                isAuthBusy = false,
                                authError = err.message ?: "Unable to sign in right now.",
                            )
                        }
                    }
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    localFlags.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = err.message ?: "Unable to sign in right now.",
                        )
                    }
                }
        }
    }

    private fun runReauthAndDelete(authMethod: AuthMethod, reauthBlock: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            localFlags.update { it.copy(isAuthBusy = true) }
            val reauthResult =
                runCatching { reauthBlock() }.getOrElse { err ->
                    if (err is CancellationException) throw err
                    Result.failure(err)
                }
            if (reauthResult.isSuccess) {
                localFlags.update { it.copy(isAuthBusy = false) }
                confirmDeleteAccount()
            } else {
                val msg = reauthResult.exceptionOrNull()?.message ?: "Verification failed. Please try again."
                localFlags.update {
                    it.copy(
                        isAuthBusy = false,
                        deleteAccountStep = DeleteAccountStep.ReauthRequired(
                            authMethod = authMethod,
                            errorMessage = msg,
                        ),
                    )
                }
            }
        }
    }

    private fun launchSafe(@StringRes errorPrefixRes: Int, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { err ->
                if (err is CancellationException) throw err
                postMessage(UiText.ErrorDetail(errorPrefixRes, err.message))
            }
        }
    }

    private fun postMessage(msg: String) {
        localFlags.update { it.copy(statusMessage = UiText.Plain(msg)) }
    }

    private fun postMessage(msg: UiText) {
        localFlags.update { it.copy(statusMessage = msg) }
    }

    private data class QuadData(
        val vehicles: List<Vehicle>,
        val fuelLogs: List<FuelLog>,
        val serviceLogs: List<ServiceLog>,
        val prefs: UserPreferencesSnapshot,
    )
}
