package io.appfactory.axlelog.ui.screens.cluster

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.axlelog.R
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.data.repository.AxleLogRepository
import io.appfactory.axlelog.domain.engine.FuelEconomyEngine
import io.appfactory.axlelog.domain.engine.PredictiveAnalyticsEngine
import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.OcrParseResult
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VehicleTelemetrySnapshot
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.platform.EntitlementRepository
import io.appfactory.axlelog.platform.ResaleDossierPdfExporter
import io.appfactory.axlelog.platform.ocr.OcrEngine
import io.appfactory.axlelog.ui.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private enum class PersistedSheetKind {
    NONE,
    FUEL,
    SERVICE,
    VEHICLE,
    INTERVAL,
    PRO_PREVIEW,
}

private data class SheetSpec(
    val kind: PersistedSheetKind = PersistedSheetKind.NONE,
    val entityId: String? = null,
    val proTitle: String = "",
    val proTitleRes: Int? = null,
)

private data class LocalModalState(
    val logbookTab: LogbookTab = LogbookTab.FUEL,
    val sheetSpec: SheetSpec = SheetSpec(),
    val ocrOpen: Boolean = false,
    val ocrScanning: Boolean = false,
    val lastOcr: OcrParseResult? = null,
    val pendingOcrPrefill: OcrParseResult? = null,
    val exportedPdf: java.io.File? = null,
    val statusMsg: UiText? = null,
)

@Suppress("TooManyFunctions")
class ClusterViewModel(
    private val repository: AxleLogRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val ocrEngine: OcrEngine,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val modalState =
        MutableStateFlow(
            LocalModalState(
                logbookTab =
                savedStateHandle.get<String>(KEY_LOGBOOK_TAB)?.let { raw ->
                    runCatching { LogbookTab.valueOf(raw) }.getOrNull()
                } ?: LogbookTab.FUEL,
                sheetSpec = restoreSheetSpec(),
                ocrOpen = savedStateHandle.get<Boolean>(KEY_OCR_OPEN) ?: false,
                lastOcr = savedStateHandle.get<String>(KEY_LAST_OCR)?.let(::decodeOcr),
                pendingOcrPrefill = savedStateHandle.get<String>(KEY_PENDING_OCR_PREFILL)?.let(::decodeOcr),
            ),
        )

    private val dataBundleFlow =
        combine(
            repository.vehicles,
            repository.fuelLogs,
            repository.serviceLogs,
            repository.intervalRules,
            prefsRepository.preferences,
        ) { vehicles, fuels, services, rules, prefs ->
            DataBundle(vehicles, fuels, services, rules, prefs)
        }

    private val computedTelemetryFlow =
        dataBundleFlow
            .map { data -> computeTelemetryBundle(data) }
            .flowOn(Dispatchers.Default)

    val uiState: StateFlow<ClusterUiState> =
        combine(
            computedTelemetryFlow,
            entitlementRepository.tier,
            modalState,
        ) { computed, tier, modal ->
            ClusterUiState(
                isLoading = false,
                vehicles = computed.visibleVehicles,
                activeVehicle = computed.activeVehicle,
                telemetry = computed.telemetry,
                activeFuelLogs = computed.activeFuelLogs,
                activeServiceLogs = computed.activeServiceLogs,
                activeIntervalRules = computed.activeIntervalRules,
                currencyCode = computed.currencyCode,
                tier = tier,
                selectedLogbookTab = modal.logbookTab,
                activeSheet = resolveActiveSheet(modal.sheetSpec, computed),
                isOcrSheetOpen = modal.ocrOpen,
                isOcrScanning = modal.ocrScanning,
                lastOcrResult = modal.lastOcr,
                pendingOcrPrefill = modal.pendingOcrPrefill,
                exportedPdfFile = modal.exportedPdf,
                statusMessage = modal.statusMsg,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ClusterUiState(),
        )

    private fun computeTelemetryBundle(data: DataBundle): ComputedTelemetryBundle {
        val visibleVehicles = data.vehicles.filterNot { it.archived }
        val active =
            visibleVehicles.firstOrNull { it.id == data.prefs.activeVehicleId }
                ?: visibleVehicles.firstOrNull()

        val activeFuel =
            if (active == null) emptyList() else data.fuels.filter { it.vehicleId == active.id }
        val activeSvc =
            if (active == null) emptyList() else data.services.filter { it.vehicleId == active.id }
        val activeRules =
            if (active == null) emptyList() else data.rules.filter { it.vehicleId == active.id }

        val telemetry =
            active?.let { v ->
                val fuelSummary =
                    FuelEconomyEngine.computeSummary(
                        vehicle = v,
                        logs = activeFuel,
                        preferredDisplayUnit = data.prefs.preferredEconomyUnit,
                    )
                val dueSummaries = ServiceIntervalEngine.evaluateIntervals(v, activeRules, activeSvc)
                val velocity = PredictiveAnalyticsEngine.estimateDrivingVelocity(v, activeFuel, activeSvc)
                val forecasts = PredictiveAnalyticsEngine.forecastServiceDates(dueSummaries, velocity)
                val anomalies = PredictiveAnalyticsEngine.detectEconomyAnomalies(fuelSummary)
                val totalServiceCost = activeSvc.sumOf { (it.costCents ?: 0).toLong() }
                VehicleTelemetrySnapshot(
                    vehicle = v,
                    fuelSummary = fuelSummary,
                    dueSummaries = dueSummaries,
                    velocityEstimate = velocity,
                    predictiveForecasts = forecasts,
                    anomalies = anomalies,
                    totalServiceCostCents = totalServiceCost,
                )
            }
        return ComputedTelemetryBundle(
            visibleVehicles = visibleVehicles,
            activeVehicle = active,
            telemetry = telemetry,
            activeFuelLogs = activeFuel,
            activeServiceLogs = activeSvc,
            activeIntervalRules = activeRules,
            currencyCode = data.prefs.currencyCode,
        )
    }

    fun selectVehicle(vehicleId: String) {
        launchSafely(R.string.msg_err_switch_vehicle) {
            prefsRepository.setActiveVehicleId(vehicleId)
        }
    }

    fun selectLogbookTab(tab: LogbookTab) {
        savedStateHandle[KEY_LOGBOOK_TAB] = tab.name
        modalState.value = modalState.value.copy(logbookTab = tab)
    }

    fun openSheet(sheet: ClusterSheetState) {
        val spec = sheet.toSpec()
        persistSheetSpec(spec)
        modalState.update { it.copy(sheetSpec = spec) }
    }

    fun dismissSheet() {
        val none = SheetSpec()
        persistSheetSpec(none)
        persistOcr(KEY_PENDING_OCR_PREFILL, null)
        modalState.update { it.copy(sheetSpec = none, pendingOcrPrefill = null) }
    }

    fun openFuelShortcut() {
        val state = uiState.value
        if (state.activeVehicle != null) {
            openSheet(ClusterSheetState.FuelEditor(null))
        } else {
            openSheet(ClusterSheetState.VehicleEditor(null))
        }
    }

    fun openServiceShortcut() {
        val state = uiState.value
        if (state.activeVehicle != null) {
            openSheet(ClusterSheetState.ServiceEditor(null))
        } else {
            openSheet(ClusterSheetState.VehicleEditor(null))
        }
    }

    fun openOcrScanner() {
        if (uiState.value.tier != AppTier.PRO) {
            openSheet(ClusterSheetState.ProUpgradePreview(featureTitleRes = R.string.pro_bullet_ocr_title))
            return
        }
        savedStateHandle[KEY_OCR_OPEN] = true
        persistOcr(KEY_LAST_OCR, null)
        modalState.update { it.copy(ocrOpen = true, lastOcr = null) }
    }

    fun closeOcrScanner() {
        savedStateHandle[KEY_OCR_OPEN] = false
        modalState.update { it.copy(ocrOpen = false, ocrScanning = false) }
    }

    fun analyzeOcrBitmap(bitmap: Bitmap) {
        val currentOdo = uiState.value.activeVehicle?.currentOdometer
        modalState.update { it.copy(ocrScanning = true) }
        launchSafely(
            errorPrefixRes = R.string.msg_err_ocr_scan,
            onFinally = { modalState.update { it.copy(ocrScanning = false) } },
        ) {
            val result = ocrEngine.recognizeOdometerAndPump(bitmap, currentOdo)
            persistOcr(KEY_LAST_OCR, result)
            modalState.update { it.copy(lastOcr = result) }
        }
    }

    fun consumeOcrPrefill() {
        persistOcr(KEY_PENDING_OCR_PREFILL, null)
        modalState.update { it.copy(pendingOcrPrefill = null) }
    }

    fun applyOcrResult(result: OcrParseResult) {
        modalState.update { current ->
            val nextSpec =
                if (current.sheetSpec.kind == PersistedSheetKind.FUEL) {
                    current.sheetSpec
                } else {
                    SheetSpec(kind = PersistedSheetKind.FUEL)
                }
            savedStateHandle[KEY_OCR_OPEN] = false
            persistSheetSpec(nextSpec)
            persistOcr(KEY_PENDING_OCR_PREFILL, result)
            current.copy(
                ocrOpen = false,
                sheetSpec = nextSpec,
                pendingOcrPrefill = result,
            )
        }
    }

    fun saveVehicle(vehicle: Vehicle) {
        launchSafely(R.string.msg_err_save_vehicle) {
            repository.saveVehicle(vehicle)
            prefsRepository.setActiveVehicleId(vehicle.id)
            val none = SheetSpec()
            persistSheetSpec(none)
            modalState.update {
                it.copy(
                    sheetSpec = none,
                    statusMsg = UiText.Res(R.string.msg_saved_vehicle, vehicle.name),
                )
            }
        }
    }

    fun saveFuelLog(log: FuelLog) {
        launchSafely(R.string.msg_err_save_fuel) {
            repository.saveFuelLog(log)
            val none = SheetSpec()
            persistSheetSpec(none)
            persistOcr(KEY_PENDING_OCR_PREFILL, null)
            modalState.update {
                it.copy(
                    sheetSpec = none,
                    pendingOcrPrefill = null,
                    statusMsg = UiText.Res(R.string.msg_fuel_logged, log.odometer.toLong()),
                )
            }
        }
    }

    fun deleteFuelLog(id: String) {
        launchSafely(R.string.msg_err_delete_fuel) {
            repository.deleteFuelLog(id)
            modalState.update { it.copy(statusMsg = UiText.Res(R.string.msg_fuel_deleted)) }
        }
    }

    fun saveServiceLog(log: ServiceLog) {
        launchSafely(R.string.msg_err_save_service) {
            repository.saveServiceLog(log)
            val none = SheetSpec()
            persistSheetSpec(none)
            modalState.update {
                it.copy(
                    sheetSpec = none,
                    statusMsg = UiText.Res(R.string.msg_service_logged, log.title),
                )
            }
        }
    }

    fun deleteServiceLog(id: String) {
        launchSafely(R.string.msg_err_delete_service) {
            repository.deleteServiceLog(id)
            modalState.update { it.copy(statusMsg = UiText.Res(R.string.msg_service_deleted)) }
        }
    }

    fun saveIntervalRule(rule: ServiceIntervalRule) {
        launchSafely(R.string.msg_err_save_interval) {
            repository.saveIntervalRule(rule)
            val none = SheetSpec()
            persistSheetSpec(none)
            modalState.update {
                it.copy(
                    sheetSpec = none,
                    statusMsg = UiText.Res(R.string.msg_interval_updated, rule.title),
                )
            }
        }
    }

    fun loadSampleGarage() {
        launchSafely(R.string.msg_err_load_sample) {
            val first = repository.loadSampleGarage()
            modalState.update { it.copy(statusMsg = UiText.Res(R.string.msg_sample_loaded, first.name)) }
        }
    }

    fun exportResalePdf(context: Context) {
        val state = uiState.value
        if (state.tier != AppTier.PRO) {
            openSheet(ClusterSheetState.ProUpgradePreview(featureTitleRes = R.string.pro_bullet_pdf_title))
            return
        }
        val snapshot = state.telemetry ?: return
        launchSafely(R.string.msg_err_pdf_export) {
            val file =
                ResaleDossierPdfExporter.exportResaleDossier(
                    context = context,
                    snapshot = snapshot,
                    fuelLogs = state.activeFuelLogs,
                    serviceLogs = state.activeServiceLogs,
                    currencyCode = state.currencyCode,
                )
            modalState.update { it.copy(exportedPdf = file) }
        }
    }

    fun consumeExportedPdf() {
        modalState.update { it.copy(exportedPdf = null) }
    }

    fun enableProPreview() {
        launchSafely(R.string.msg_err_enable_pro) {
            entitlementRepository.setPreviewTier(AppTier.PRO)
            modalState.update { it.copy(statusMsg = UiText.Res(R.string.msg_pro_preview_enabled)) }
        }
    }

    fun clearStatusMessage() {
        modalState.update { it.copy(statusMsg = null) }
    }

    private fun launchSafely(
        @StringRes errorPrefixRes: Int,
        onFinally: (() -> Unit)? = null,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            try {
                runCatching { block() }.onFailure { err ->
                    if (err is CancellationException) throw err
                    modalState.update {
                        it.copy(statusMsg = UiText.ErrorDetail(errorPrefixRes, err.message))
                    }
                }
            } finally {
                onFinally?.invoke()
            }
        }
    }

    private data class ComputedTelemetryBundle(
        val visibleVehicles: List<Vehicle>,
        val activeVehicle: Vehicle?,
        val telemetry: VehicleTelemetrySnapshot?,
        val activeFuelLogs: List<FuelLog>,
        val activeServiceLogs: List<ServiceLog>,
        val activeIntervalRules: List<ServiceIntervalRule>,
        val currencyCode: String,
    )

    private data class DataBundle(
        val vehicles: List<Vehicle>,
        val fuels: List<FuelLog>,
        val services: List<ServiceLog>,
        val rules: List<ServiceIntervalRule>,
        val prefs: io.appfactory.axlelog.data.preferences.UserPreferencesSnapshot,
    )

    private fun restoreSheetSpec(): SheetSpec {
        val kind =
            savedStateHandle.get<String>(KEY_SHEET_KIND)?.let { raw ->
                runCatching { PersistedSheetKind.valueOf(raw) }.getOrNull()
            } ?: PersistedSheetKind.NONE
        return SheetSpec(
            kind = kind,
            entityId = savedStateHandle.get<String>(KEY_SHEET_ENTITY_ID),
            proTitle = savedStateHandle.get<String>(KEY_SHEET_PRO_TITLE).orEmpty(),
            proTitleRes = savedStateHandle.get<Int>(KEY_SHEET_PRO_TITLE_RES),
        )
    }

    private fun persistSheetSpec(spec: SheetSpec) {
        savedStateHandle[KEY_SHEET_KIND] = spec.kind.name
        savedStateHandle[KEY_SHEET_ENTITY_ID] = spec.entityId
        savedStateHandle[KEY_SHEET_PRO_TITLE] = spec.proTitle
        savedStateHandle[KEY_SHEET_PRO_TITLE_RES] = spec.proTitleRes
    }

    private fun persistOcr(key: String, value: OcrParseResult?) {
        savedStateHandle[key] =
            value?.let { ocrJson.encodeToString(it.copy(rawText = it.rawText.take(MAX_SAVED_OCR_TEXT))) }
    }

    private fun decodeOcr(raw: String): OcrParseResult? =
        runCatching { ocrJson.decodeFromString<OcrParseResult>(raw) }.getOrNull()

    private fun resolveActiveSheet(spec: SheetSpec, computed: ComputedTelemetryBundle): ClusterSheetState =
        when (spec.kind) {
            PersistedSheetKind.NONE -> ClusterSheetState.None
            PersistedSheetKind.FUEL ->
                resolveEntitySheet(spec.entityId, computed.activeFuelLogs, { it.id }) {
                    ClusterSheetState.FuelEditor(it)
                }
            PersistedSheetKind.SERVICE ->
                resolveEntitySheet(spec.entityId, computed.activeServiceLogs, { it.id }) {
                    ClusterSheetState.ServiceEditor(it)
                }
            PersistedSheetKind.VEHICLE ->
                resolveEntitySheet(spec.entityId, computed.visibleVehicles, { it.id }) {
                    ClusterSheetState.VehicleEditor(it)
                }
            PersistedSheetKind.INTERVAL ->
                resolveEntitySheet(spec.entityId, computed.activeIntervalRules, { it.id }) {
                    ClusterSheetState.IntervalEditor(it)
                }
            PersistedSheetKind.PRO_PREVIEW ->
                ClusterSheetState.ProUpgradePreview(
                    featureTitle = spec.proTitle,
                    featureTitleRes = spec.proTitleRes,
                )
        }

    private inline fun <T> resolveEntitySheet(
        entityId: String?,
        items: List<T>,
        crossinline idOf: (T) -> String,
        crossinline buildSheet: (T?) -> ClusterSheetState,
    ): ClusterSheetState = if (entityId == null) {
        buildSheet(null)
    } else {
        items.firstOrNull { idOf(it) == entityId }?.let(buildSheet) ?: ClusterSheetState.None
    }

    private fun ClusterSheetState.toSpec(): SheetSpec = when (this) {
        ClusterSheetState.None -> SheetSpec()
        is ClusterSheetState.FuelEditor -> SheetSpec(PersistedSheetKind.FUEL, existing?.id)
        is ClusterSheetState.ServiceEditor -> SheetSpec(PersistedSheetKind.SERVICE, existing?.id)
        is ClusterSheetState.VehicleEditor -> SheetSpec(PersistedSheetKind.VEHICLE, existing?.id)
        is ClusterSheetState.IntervalEditor -> SheetSpec(PersistedSheetKind.INTERVAL, existing?.id)
        is ClusterSheetState.ProUpgradePreview ->
            SheetSpec(PersistedSheetKind.PRO_PREVIEW, proTitle = featureTitle, proTitleRes = featureTitleRes)
    }

    private companion object {
        const val KEY_LOGBOOK_TAB = "cluster_logbook_tab"
        const val KEY_OCR_OPEN = "cluster_ocr_open"
        const val KEY_SHEET_KIND = "cluster_sheet_kind"
        const val KEY_SHEET_ENTITY_ID = "cluster_sheet_entity_id"
        const val KEY_SHEET_PRO_TITLE = "cluster_sheet_pro_title"
        const val KEY_SHEET_PRO_TITLE_RES = "cluster_sheet_pro_title_res"
        const val KEY_LAST_OCR = "cluster_last_ocr"
        const val KEY_PENDING_OCR_PREFILL = "cluster_pending_ocr_prefill"
        const val MAX_SAVED_OCR_TEXT = 2_000
        val ocrJson = Json { ignoreUnknownKeys = true }
    }
}
