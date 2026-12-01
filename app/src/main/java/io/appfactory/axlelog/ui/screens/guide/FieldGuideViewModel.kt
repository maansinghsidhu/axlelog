package io.appfactory.axlelog.ui.screens.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.axlelog.data.repository.AxleLogRepository
import io.appfactory.axlelog.domain.engine.VinDecodeResult
import io.appfactory.axlelog.domain.engine.VinDecoderEngine
import io.appfactory.axlelog.domain.guide.DiagnosticGuideCatalog
import io.appfactory.axlelog.domain.guide.GuideSeverity
import io.appfactory.axlelog.domain.guide.ObdCodeEntry
import io.appfactory.axlelog.domain.guide.WarningLightEntry
import io.appfactory.axlelog.domain.model.Vehicle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FieldGuideTab(val label: String) {
    VIN("VIN Decoder"),
    LIGHTS("Dash Lights"),
    OBD("OBD-II Codes"),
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
    val feedbackMessage: String? = null,
)

class FieldGuideViewModel(private val repository: AxleLogRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(FieldGuideUiState())
    val uiState: StateFlow<FieldGuideUiState> = _uiState.asStateFlow()

    fun selectTab(tab: FieldGuideTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateVinInput(raw: String) {
        val clean = raw.uppercase().take(17)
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
                _uiState.update { it.copy(feedbackMessage = "Saved VIN to ${vehicle.name} (local device only)") }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _uiState.update {
                    it.copy(feedbackMessage = "Could not save VIN: ${err.message ?: "Storage error"}")
                }
            }
        }
    }

    fun updateLightsSearch(query: String, severity: GuideSeverity?) {
        _uiState.update {
            it.copy(
                lightsQuery = query,
                lightsSeverity = severity,
                filteredLights = DiagnosticGuideCatalog.filterLights(query, severity),
            )
        }
    }

    fun selectWarningLight(entry: WarningLightEntry?) {
        _uiState.update { it.copy(selectedLight = entry) }
    }

    fun updateObdSearch(query: String, severity: GuideSeverity?) {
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
}
