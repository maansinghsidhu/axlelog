package io.appfactory.axlelog.ui.screens.cluster

import androidx.annotation.StringRes
import io.appfactory.axlelog.R
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.OcrParseResult
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VehicleTelemetrySnapshot
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.ui.UiText
import java.io.File

enum class LogbookTab(val label: String, @StringRes val labelRes: Int) {
    FUEL("Fill-Ups", R.string.logbook_tab_fuel),
    SERVICES("Services", R.string.logbook_tab_services),
    INTERVALS("Intervals", R.string.logbook_tab_intervals),
}

sealed interface ClusterSheetState {
    data object None : ClusterSheetState

    data class FuelEditor(val existing: FuelLog? = null) : ClusterSheetState

    data class ServiceEditor(val existing: ServiceLog? = null) : ClusterSheetState

    data class VehicleEditor(val existing: Vehicle? = null) : ClusterSheetState

    data class IntervalEditor(val existing: ServiceIntervalRule? = null) : ClusterSheetState

    data class ProUpgradePreview(val featureTitle: String = "", @StringRes val featureTitleRes: Int? = null) :
        ClusterSheetState
}

data class ClusterUiState(
    val isLoading: Boolean = true,
    val vehicles: List<Vehicle> = emptyList(),
    val activeVehicle: Vehicle? = null,
    val telemetry: VehicleTelemetrySnapshot? = null,
    val activeFuelLogs: List<FuelLog> = emptyList(),
    val activeServiceLogs: List<ServiceLog> = emptyList(),
    val activeIntervalRules: List<ServiceIntervalRule> = emptyList(),
    val currencyCode: String = "USD",
    val tier: AppTier = AppTier.FREE,
    val selectedLogbookTab: LogbookTab = LogbookTab.FUEL,
    val activeSheet: ClusterSheetState = ClusterSheetState.None,
    val isOcrSheetOpen: Boolean = false,
    val isOcrScanning: Boolean = false,
    val lastOcrResult: OcrParseResult? = null,
    val pendingOcrPrefill: OcrParseResult? = null,
    val exportedPdfFile: File? = null,
    val statusMessage: UiText? = null,
)
