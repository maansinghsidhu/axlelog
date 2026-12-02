package io.appfactory.axlelog.ui.screens.settings

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.data.preferences.UserPreferencesSnapshot
import io.appfactory.axlelog.data.repository.AxleLogRepository
import io.appfactory.axlelog.domain.backup.ImportExportCodec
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
    val statusMessage: String? = null,
)

private data class LocalSettingsFlags(
    val isSyncing: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val deleteAccountStep: DeleteAccountStep = DeleteAccountStep.None,
    val statusMessage: String? = null,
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
        launchSafe("Could not update tier") {
            entitlementRepository.setPreviewTier(tier)
            postMessage(
                if (tier == AppTier.PRO) {
                    "Pro Preview activated"
                } else {
                    "Switched back to Free Core"
                },
            )
        }
    }

    fun activatePlanPreview(plan: AxlePlanOption) {
        launchSafe("Could not update plan") {
            entitlementRepository.setPreviewTier(AppTier.PRO)
            postMessage("Pro Preview enabled (${plan.title})")
        }
    }

    fun restorePurchases() {
        launchSafe("Restore failed") {
            entitlementRepository.refreshEntitlements()
            val tier = entitlementRepository.tier.value
            val msg =
                if (tier == AppTier.PRO) {
                    "Pro entitlement active"
                } else {
                    "No active Play Store subscription found. Currently on Free Core."
                }
            postMessage(msg)
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        launchSafe("Could not update theme") { prefsRepository.setThemePreference(preference) }
    }

    fun setDynamicColor(enabled: Boolean) {
        launchSafe("Could not update dynamic color") { prefsRepository.setDynamicColor(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        launchSafe("Could not update haptics") { prefsRepository.setHapticsEnabled(enabled) }
    }

    fun setCurrencyCode(code: String) {
        launchSafe("Could not update currency") { prefsRepository.setCurrencyCode(code) }
    }

    fun setEconomyUnit(unit: EconomyDisplayUnit?) {
        launchSafe("Could not update economy unit") { prefsRepository.setPreferredEconomyUnit(unit) }
    }

    fun toggleServiceReminders(context: Context, enabled: Boolean) {
        launchSafe("Could not update reminders") {
            prefsRepository.setServiceRemindersEnabled(enabled)
            ServiceReminderScheduler.updateSchedule(context, enabled)
            if (enabled) {
                val summary = ServiceReminderScheduler.evaluateAndNotifyNow(context)
                postMessage("Reminders enabled · $summary")
            } else {
                postMessage("Service reminders paused")
            }
        }
    }

    fun checkRemindersNow(context: Context) {
        launchSafe("Reminder check failed") {
            val summary = ServiceReminderScheduler.evaluateAndNotifyNow(context)
            postMessage(summary)
        }
    }

    fun deleteVehicle(vehicleId: String) {
        launchSafe("Could not delete vehicle") {
            repository.deleteVehicle(vehicleId)
            postMessage("Vehicle deleted")
        }
    }

    fun clearAppCache(context: Context) {
        launchSafe("Could not clear cache") {
            withContext(Dispatchers.IO) {
                listOf("exports", "camera_captures").forEach { folder ->
                    File(context.cacheDir, folder).deleteRecursively()
                }
            }
            postMessage("Temporary cache cleared")
        }
    }

    suspend fun buildJsonBackup(): String = withContext(Dispatchers.Default) { repository.exportFullBackupJson() }

    fun restoreJsonBackup(rawJson: String) {
        launchSafe("Restore failed") {
            repository.restoreFullBackupJson(rawJson)
                .onSuccess { backup ->
                    postMessage("Restored ${backup.vehicles.size} vehicle(s) & ${backup.fuelLogs.size} fill-up(s)")
                }
                .onFailure { err ->
                    postMessage("Restore failed: ${err.message ?: "Invalid JSON"}")
                }
        }
    }

    suspend fun buildFuelCsv(vehicle: Vehicle): String = withContext(Dispatchers.Default) {
        ImportExportCodec.exportFuelLogsCsv(vehicle, uiState.value.fuelLogs)
    }

    suspend fun buildServiceCsv(vehicle: Vehicle): String = withContext(Dispatchers.Default) {
        ImportExportCodec.exportServiceLogsCsv(vehicle, uiState.value.serviceLogs)
    }

    fun reportStatus(message: String) {
        postMessage(message)
    }

    fun importCsv(rawCsv: String, vehicle: Vehicle) {
        launchSafe("CSV import error") {
            repository.importCsvIntoVehicle(rawCsv, vehicle, uiState.value.prefs.currencyCode)
                .onSuccess { res ->
                    postMessage(
                        "Imported ${res.fuelLogs.size} fill-ups & ${res.serviceLogs.size} " +
                            "services (${res.sourceFormat})",
                    )
                }
                .onFailure { err ->
                    postMessage("CSV import error: ${err.message ?: "Unrecognized format"}")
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
                                statusMessage = "Password reset email sent to $email",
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
        launchSafe("Sign-out failed") {
            authRepository.signOut()
            postMessage("Signed out. Local garage data remains on this device.")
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
                    prefsRepository.recordCloudSync(0L, "")
                    localFlags.update {
                        it.copy(
                            isAuthBusy = false,
                            deleteAccountStep = DeleteAccountStep.None,
                            statusMessage = "Your cloud account and synced backups were deleted.",
                        )
                    }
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
                            statusMessage = result.message,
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
                    localFlags.update { it.copy(isSyncing = false, statusMessage = outcome.summary) }
                }.onFailure { err ->
                    localFlags.update {
                        it.copy(isSyncing = false, statusMessage = err.message ?: "Cloud sync unavailable.")
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                localFlags.update {
                    it.copy(isSyncing = false, statusMessage = err.message ?: "Cloud sync unavailable.")
                }
            }
        }
    }

    fun clearStatusMessage() {
        localFlags.update { it.copy(statusMessage = null) }
    }

    private fun runAuthAction(
        onSuccess: () -> Unit,
        action: suspend () -> Result<AccountState.SignedIn>,
    ) {
        viewModelScope.launch {
            localFlags.update { it.copy(isAuthBusy = true, authError = null) }
            runCatching { action() }
                .onSuccess { result ->
                    result.onSuccess { signedIn ->
                        localFlags.update {
                            it.copy(
                                isAuthBusy = false,
                                authError = null,
                                statusMessage = "Signed in as ${signedIn.displayName}",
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

    private fun launchSafe(errorPrefix: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { err ->
                if (err is CancellationException) throw err
                postMessage("$errorPrefix: ${err.message ?: "Unexpected error"}")
            }
        }
    }

    private fun postMessage(msg: String) {
        localFlags.update { it.copy(statusMessage = msg) }
    }

    private data class QuadData(
        val vehicles: List<Vehicle>,
        val fuelLogs: List<FuelLog>,
        val serviceLogs: List<ServiceLog>,
        val prefs: UserPreferencesSnapshot,
    )
}
