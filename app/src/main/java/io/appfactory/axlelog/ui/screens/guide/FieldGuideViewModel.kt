package io.appfactory.axlelog.ui.screens.guide

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.axlelog.R
import io.appfactory.axlelog.data.repository.AxleLogRepository
import io.appfactory.axlelog.domain.engine.VinDecodeResult
import io.appfactory.axlelog.domain.engine.VinDecoderEngine
import io.appfactory.axlelog.domain.guide.DiagnosticGuideCatalog
import io.appfactory.axlelog.domain.guide.GuideSeverity
import io.appfactory.axlelog.domain.guide.ObdCodeEntry
import io.appfactory.axlelog.domain.guide.WarningLightEntry
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.ui.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FieldGuideTab(val label: String, @StringRes val labelRes: Int) {
    VIN("VIN Decoder", R.string.guide_tab_vin),
    LIGHTS("Dash Lights", R.string.guide_tab_lights),
    OBD("OBD-II Codes", R.string.guide_tab_obd),
}

data class FieldGuideUiState(
    val activeTab: FieldGuideTab = FieldGuideTab.VIN,
    val vinInput: String = "",
    val vinResult: VinDecodeResult = VinDecoderEngine.decode(""),
    val lightsQuery: String = "",
    val lightsSeverity: GuideSeverity? = null,
    val filteredLights: List<WarningLightEntry> = DiagnosticGuideCatalog.warningLights,
    val selectedLight: WarningLightEntry? = null,
    val obdQuery: String = "",
    val obdSeverity: GuideSeverity? = null,
    val filteredObdCodes: List<ObdCodeEntry> = DiagnosticGuideCatalog.obdCodes,
    val feedbackMessage: UiText? = null,
)

class FieldGuideViewModel(
    private val repository: AxleLogRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(restoreInitialState())
    val uiState: StateFlow<FieldGuideUiState> = _uiState.asStateFlow()

    private fun restoreInitialState(): FieldGuideUiState {
        val tab =
            savedStateHandle.get<String>(KEY_TAB)?.let { raw ->
                runCatching { FieldGuideTab.valueOf(raw) }.getOrNull()
            } ?: FieldGuideTab.VIN
        val vin = savedStateHandle.get<String>(KEY_VIN).orEmpty()
        val lightsQ = savedStateHandle.get<String>(KEY_LIGHTS_QUERY).orEmpty()
        val lightsSev =
            savedStateHandle.get<String>(KEY_LIGHTS_SEV)?.let { raw ->
                runCatching { GuideSeverity.valueOf(raw) }.getOrNull()
            }
        val obdQ = savedStateHandle.get<String>(KEY_OBD_QUERY).orEmpty()
        val obdSev =
            savedStateHandle.get<String>(KEY_OBD_SEV)?.let { raw ->
                runCatching { GuideSeverity.valueOf(raw) }.getOrNull()
            }
        val lightId = savedStateHandle.get<String>(KEY_LIGHT_ID)
        return FieldGuideUiState(
            activeTab = tab,
            vinInput = vin,
            vinResult = VinDecoderEngine.decode(vin),
            lightsQuery = lightsQ,
            lightsSeverity = lightsSev,
            filteredLights = DiagnosticGuideCatalog.filterLights(lightsQ, lightsSev),
            selectedLight = lightId?.let { id -> DiagnosticGuideCatalog.warningLights.firstOrNull { it.id == id } },
            obdQuery = obdQ,
            obdSeverity = obdSev,
            filteredObdCodes = DiagnosticGuideCatalog.filterObdCodes(obdQ, obdSev),
        )
    }

    fun selectTab(tab: FieldGuideTab) {
        savedStateHandle[KEY_TAB] = tab.name
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateVinInput(raw: String) {
        val clean = raw.uppercase().take(17)
        savedStateHandle[KEY_VIN] = clean
        _uiState.update {
            it.copy(
                vinInput = clean,
                vinResult = VinDecoderEngine.decode(clean),
            )
        }
    }

    fun applyDecodedVinToVehicle(vehicle: Vehicle) {
        val decoded = _uiState.value.vinResult
        if (!decoded.isFormatValid) return
        val updated =
            vehicle.copy(
                vin = decoded.normalizedVin,
                make = vehicle.make.ifBlank { decoded.manufacturer.substringBefore(" (") },
                modelYear = vehicle.modelYear ?: decoded.modelYear,
            )
        viewModelScope.launch {
            runCatching {
                repository.saveVehicle(updated)
            }.onSuccess {
                _uiState.update {
                    it.copy(feedbackMessage = UiText.Res(R.string.msg_vin_saved, vehicle.name))
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _uiState.update {
                    it.copy(
                        feedbackMessage =
                        UiText.Res(R.string.msg_err_save_vin, err.message ?: ""),
                    )
                }
            }
        }
    }

    fun updateLightsSearch(query: String, severity: GuideSeverity?) {
        savedStateHandle[KEY_LIGHTS_QUERY] = query
        savedStateHandle[KEY_LIGHTS_SEV] = severity?.name
        _uiState.update {
            it.copy(
                lightsQuery = query,
                lightsSeverity = severity,
                filteredLights = DiagnosticGuideCatalog.filterLights(query, severity),
            )
        }
    }

    fun selectWarningLight(entry: WarningLightEntry?) {
        savedStateHandle[KEY_LIGHT_ID] = entry?.id
        _uiState.update { it.copy(selectedLight = entry) }
    }

    fun updateObdSearch(query: String, severity: GuideSeverity?) {
        savedStateHandle[KEY_OBD_QUERY] = query
        savedStateHandle[KEY_OBD_SEV] = severity?.name
        _uiState.update {
            it.copy(
                obdQuery = query,
                obdSeverity = severity,
                filteredObdCodes = DiagnosticGuideCatalog.filterObdCodes(query, severity),
            )
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private companion object {
        const val KEY_TAB = "guide_tab"
        const val KEY_VIN = "guide_vin"
        const val KEY_LIGHTS_QUERY = "guide_lights_q"
        const val KEY_LIGHTS_SEV = "guide_lights_sev"
        const val KEY_LIGHT_ID = "guide_light_id"
        const val KEY_OBD_QUERY = "guide_obd_q"
        const val KEY_OBD_SEV = "guide_obd_sev"
    }
}
