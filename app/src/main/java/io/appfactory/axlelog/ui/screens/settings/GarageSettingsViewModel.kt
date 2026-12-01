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
import io.appfactory.axlelog.platform.CloudSyncRepository
import io.appfactory.axlelog.platform.CloudSyncRequest
import io.appfactory.axlelog.platform.DistributionInfo
import io.appfactory.axlelog.platform.EntitlementRepository
import io.appfactory.axlelog.platform.EntitlementSource
import io.appfactory.axlelog.platform.ServiceReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val distributionChannel: String = DistributionInfo.CHANNEL,
    val isFossBuild: Boolean = DistributionInfo.IS_FOSS,
    val isSyncing: Boolean = false,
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
    private val localStatus = MutableStateFlow<Pair<Boolean, String?>>(false to null)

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
            localStatus,
        ) { core, tier, source, account, statusPair ->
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
                isSyncing = statusPair.first,
                statusMessage = statusPair.second,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GarageSettingsUiState(),
        )

    fun setPreviewTier(tier: AppTier) {
        launchSafe("Could not update tier") {
            entitlementRepository.setPreviewTier(tier)
            postMessage("Switched runtime tier to ${tier.name} Preview")
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        launchSafe("Could not update theme") { prefsRepository.setThemePreference(preference) }
    }

    fun setDynamicColor(enabled: Boolean) {
        launchSafe("Could not update dynamic color") { prefsRepository.setDynamicColor(enabled) }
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
        launchSafe("Sign-in failed") {
            authRepository.signIn(activity)
                .onSuccess { signedIn -> postMessage("Signed in: ${signedIn.provider}") }
                .onFailure { err -> postMessage("Sign-in failed: ${err.message ?: "Cancelled"}") }
        }
    }

    fun signOut() {
        launchSafe("Sign-out failed") {
            authRepository.signOut()
            postMessage("Signed out")
        }
    }

    fun syncCloud(appVersion: String) {
        viewModelScope.launch {
            localStatus.value = true to null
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
                    localStatus.value = false to outcome.summary
                }.onFailure { err ->
                    localStatus.value = false to "Sync error: ${err.message ?: "Unavailable"}"
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                localStatus.value = false to "Sync error: ${err.message ?: "Unavailable"}"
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

    fun clearStatusMessage() {
        localStatus.value = localStatus.value.first to null
    }

    private fun postMessage(msg: String) {
        localStatus.value = localStatus.value.first to msg
    }

    private data class QuadData(
        val vehicles: List<Vehicle>,
        val fuelLogs: List<FuelLog>,
        val serviceLogs: List<ServiceLog>,
        val prefs: UserPreferencesSnapshot,
    )
}
