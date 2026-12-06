package io.appfactory.axlelog.ui.screens.guide

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.R
import io.appfactory.axlelog.domain.engine.VinDecodeResult
import io.appfactory.axlelog.domain.engine.VinDecoderEngine
import io.appfactory.axlelog.domain.guide.GuideSeverity
import io.appfactory.axlelog.domain.guide.ObdCodeEntry
import io.appfactory.axlelog.domain.guide.WarningLightEntry
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.ui.components.SectionHeaderTag
import io.appfactory.axlelog.ui.components.SegmentedClusterSelector
import io.appfactory.axlelog.ui.components.WarningLightBadgeCanvas
import io.appfactory.axlelog.ui.filterLightsLocalized
import io.appfactory.axlelog.ui.filterObdCodesLocalized
import io.appfactory.axlelog.ui.localizedCountry
import io.appfactory.axlelog.ui.localizedErrors
import io.appfactory.axlelog.ui.localizedManufacturer
import io.appfactory.axlelog.ui.theme.LocalClusterColors
import io.appfactory.axlelog.ui.theme.TelemetryMetricStyle
import io.appfactory.axlelog.ui.theme.TelemetrySmallStyle

@Composable
fun FieldGuideScreen(
    uiState: FieldGuideUiState,
    activeVehicle: Vehicle?,
    onSelectTab: (FieldGuideTab) -> Unit,
    onVinChange: (String) -> Unit,
    onApplyVinToVehicle: (Vehicle) -> Unit,
    onLightsSearch: (String, GuideSeverity?) -> Unit,
    onSelectLight: (WarningLightEntry?) -> Unit,
    onObdSearch: (String, GuideSeverity?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(stringResource(R.string.guide_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.guide_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SegmentedClusterSelector(
            items = FieldGuideTab.entries,
            selected = uiState.activeTab,
            labelProvider = { context.getString(it.labelRes) },
            onSelect = onSelectTab,
        )

        when (uiState.activeTab) {
            FieldGuideTab.VIN -> VinDecoderPane(uiState, activeVehicle, onVinChange, onApplyVinToVehicle)
            FieldGuideTab.LIGHTS -> WarningLightsPane(uiState, onLightsSearch, onSelectLight)
            FieldGuideTab.OBD -> ObdCodesPane(uiState, onObdSearch)
        }
    }

    uiState.selectedLight?.let { light ->
        WarningLightDetailSheet(entry = light, onDismiss = { onSelectLight(null) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VinDecoderPane(
    uiState: FieldGuideUiState,
    activeVehicle: Vehicle?,
    onVinChange: (String) -> Unit,
    onApplyVinToVehicle: (Vehicle) -> Unit,
) {
    val result = uiState.vinResult

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = uiState.vinInput,
                onValueChange = onVinChange,
                label = { Text(stringResource(R.string.guide_vin_label)) },
                placeholder = { Text(stringResource(R.string.guide_vin_placeholder)) },
                supportingText = {
                    Text(stringResource(R.string.guide_vin_supporting, result.normalizedVin.length))
                },
                singleLine = true,
                textStyle = TelemetryMetricStyle,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VinDecoderEngine.sampleVins.forEach { (vin, label) ->
                    OutlinedButton(onClick = { onVinChange(vin) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(sampleVinLabel(vin, label), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            VinResultCard(result = result, activeVehicle = activeVehicle, onApplyVin = onApplyVinToVehicle)
        }
    }
}

@Composable
private fun sampleVinLabel(vin: String, fallback: String): String = when (vin) {
    "4S4BSANC1K3214567" -> stringResource(R.string.guide_sample_vin_outback)
    "KM8KRDAF2PU148920" -> stringResource(R.string.guide_sample_vin_ioniq)
    "1FTFW1E5XNFA00112" -> stringResource(R.string.guide_sample_vin_f150)
    else -> fallback
}

@Composable
private fun VinResultCard(result: VinDecodeResult, activeVehicle: Vehicle?, onApplyVin: (Vehicle) -> Unit) {
    val (statusText, statusTint) = resolveVinBanner(result)
    val cautionColor = LocalClusterColors.current.cautionRed
    val serialDesc = "${result.assemblyPlantCode ?: '—'} / ${result.serialNumber.ifEmpty { "—" }}"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(statusText, style = MaterialTheme.typography.labelMedium, color = statusTint)
            VinRow(
                stringResource(R.string.guide_vin_row_manufacturer),
                "${result.localizedManufacturer()} [${result.wmi.ifEmpty { "—" }}]",
            )
            VinRow(stringResource(R.string.guide_vin_row_origin), result.localizedCountry())
            VinRow(stringResource(R.string.guide_vin_row_year), result.modelYear?.toString() ?: "—")
            VinRow(stringResource(R.string.guide_vin_row_vds), result.vds.ifEmpty { "—" })
            VinRow(stringResource(R.string.guide_vin_row_plant_serial), serialDesc)

            result.localizedErrors().forEach { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = cautionColor)
            }

            if (activeVehicle != null && result.isFormatValid) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { onApplyVin(activeVehicle) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.guide_vin_save_to_vehicle, activeVehicle.name))
                }
            }
        }
    }
}

@Composable
private fun resolveVinBanner(result: VinDecodeResult): Pair<String, androidx.compose.ui.graphics.Color> {
    val clusterColors = LocalClusterColors.current
    return when {
        result.normalizedVin.isEmpty() ->
            stringResource(R.string.guide_vin_banner_empty) to clusterColors.cautionRed
        result.isFormatValid && result.isCheckDigitValid ->
            stringResource(R.string.guide_vin_banner_valid) to clusterColors.optimalEmerald
        result.isFormatValid && !result.isNorthAmericanCheckDigitRequired ->
            stringResource(R.string.guide_vin_banner_non_na) to clusterColors.tachAmber
        else -> stringResource(R.string.guide_vin_banner_notice) to clusterColors.cautionRed
    }
}

@Composable
private fun VinRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = TelemetrySmallStyle.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WarningLightsPane(
    uiState: FieldGuideUiState,
    onSearchChange: (String, GuideSeverity?) -> Unit,
    onSelectLight: (WarningLightEntry) -> Unit,
) {
    val context = LocalContext.current
    val lights =
        if (uiState.lightsQuery.isBlank()) {
            uiState.filteredLights
        } else {
            filterLightsLocalized(context, uiState.lightsQuery, uiState.lightsSeverity)
        }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = uiState.lightsQuery,
            onValueChange = { onSearchChange(it, uiState.lightsSeverity) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.guide_lights_search_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        SeverityFilterRow(
            selected = uiState.lightsSeverity,
            onSelect = { onSearchChange(uiState.lightsQuery, it) },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (lights.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.guide_lights_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
            items(lights, key = { it.id }) { light ->
                Surface(
                    onClick = { onSelectLight(light) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WarningLightBadgeCanvas(kind = light.symbolKind, severity = light.severity)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(light.nameRes), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = stringResource(light.severity.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = severityColor(light.severity),
                            )
                            Text(
                                text = stringResource(light.meaningRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ObdCodesPane(uiState: FieldGuideUiState, onSearchChange: (String, GuideSeverity?) -> Unit) {
    val context = LocalContext.current
    val obdCodes =
        if (uiState.obdQuery.isBlank()) {
            uiState.filteredObdCodes
        } else {
            filterObdCodesLocalized(context, uiState.obdQuery, uiState.obdSeverity)
        }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = uiState.obdQuery,
            onValueChange = { onSearchChange(it, uiState.obdSeverity) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.guide_obd_search_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        SeverityFilterRow(
            selected = uiState.obdSeverity,
            onSelect = { onSearchChange(uiState.obdQuery, it) },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (obdCodes.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.guide_obd_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
            items(obdCodes, key = { it.code }) { entry -> ObdCodeCard(entry = entry) }
        }
    }
}

@Composable
private fun ObdCodeCard(entry: ObdCodeEntry) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${entry.code} · ${stringResource(entry.systemRes)}",
                    style = TelemetrySmallStyle.copy(fontWeight = FontWeight.Medium),
                    color = severityColor(entry.severity),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(entry.severity.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = severityColor(entry.severity),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(stringResource(entry.titleRes), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(R.string.guide_obd_symptoms, stringResource(entry.symptomsRes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.guide_obd_quick_check, stringResource(entry.quickCheckRes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeverityFilterRow(selected: GuideSeverity?, onSelect: (GuideSeverity?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.action_all)) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
        GuideSeverity.entries.forEach { sev ->
            FilterChip(
                selected = selected == sev,
                onClick = { onSelect(if (selected == sev) null else sev) },
                label = { Text(stringResource(sev.labelRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WarningLightDetailSheet(entry: WarningLightEntry, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                WarningLightBadgeCanvas(kind = entry.symbolKind, severity = entry.severity)
                Column {
                    Text(stringResource(entry.nameRes), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        stringResource(entry.severity.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = severityColor(entry.severity),
                    )
                }
            }
            Text(stringResource(entry.meaningRes), style = MaterialTheme.typography.bodyLarge)
            SectionHeaderTag(title = stringResource(R.string.guide_sheet_roadside_action))
            Text(stringResource(entry.roadsideActionRes), style = MaterialTheme.typography.bodyMedium)
            SectionHeaderTag(title = stringResource(R.string.guide_sheet_common_causes))
            entry.commonCausesRes.forEach { causeRes ->
                Text("• ${stringResource(causeRes)}", style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_got_it))
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun severityColor(severity: GuideSeverity) = when (severity) {
    GuideSeverity.CRITICAL_STOP -> LocalClusterColors.current.cautionRed
    GuideSeverity.CAUTION_SERVICE -> LocalClusterColors.current.tachAmber
    GuideSeverity.INFO -> LocalClusterColors.current.cobaltTelemetry
}
