package io.appfactory.axlelog.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.R
import io.appfactory.axlelog.domain.engine.FuelEconomyEngine
import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
import io.appfactory.axlelog.domain.model.AxleLogBounds
import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.OcrParseResult
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VolumeUnit
import io.appfactory.axlelog.ui.theme.LocalHapticsEnabled
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Tactile Fill-Up / EV Charge logger modal with odometer stepper, live economy preview,
 * and Pro Odometer/Pump OCR hook.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelEntrySheet(
    vehicle: Vehicle,
    existingLog: FuelLog? = null,
    lastOdometer: Double,
    currencyCode: String,
    economyUnit: EconomyDisplayUnit,
    ocrPrefill: OcrParseResult?,
    isPro: Boolean,
    onOpenOcrScanner: () -> Unit,
    onConsumeOcrPrefill: () -> Unit = {},
    onSave: (FuelLog) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        FuelEntryFormBody(
            vehicle = vehicle,
            existingLog = existingLog,
            lastOdometer = lastOdometer,
            currencyCode = currencyCode,
            economyUnit = economyUnit,
            ocrPrefill = ocrPrefill,
            isPro = isPro,
            onOpenOcrScanner = onOpenOcrScanner,
            onConsumeOcrPrefill = onConsumeOcrPrefill,
            onSave = onSave,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun FuelEntryFormBody(
    vehicle: Vehicle,
    existingLog: FuelLog?,
    lastOdometer: Double,
    currencyCode: String,
    economyUnit: EconomyDisplayUnit,
    ocrPrefill: OcrParseResult?,
    isPro: Boolean,
    onOpenOcrScanner: () -> Unit,
    onConsumeOcrPrefill: () -> Unit,
    onSave: (FuelLog) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val state = rememberFuelFormState(vehicle, existingLog, lastOdometer, ocrPrefill, onConsumeOcrPrefill)
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val titleRes = if (existingLog == null) R.string.sheet_fuel_title_new else R.string.sheet_fuel_title_edit
        SheetHeaderRow(title = stringResource(titleRes), subtitle = vehicle.name, onDismiss = onDismiss)
        OutlinedButton(onClick = onOpenOcrScanner, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(if (isPro) R.string.sheet_fuel_btn_scan_pro else R.string.sheet_fuel_btn_scan_free))
        }
        OdometerStepperField(
            valueText = state.odometerText,
            onValueChange = {
                state.odometerText = it
                state.errorMsg = null
            },
            unit = vehicle.odometerUnit,
        )
        FuelVolumeAndUnitInputs(
            volumeText = state.volumeText,
            onVolumeChange = {
                state.volumeText = it
                state.errorMsg = null
            },
            totalCostText = state.totalCostText,
            onCostChange = { state.totalCostText = it },
            volumeUnit = state.volumeUnit,
            onSelectUnit = { state.volumeUnit = it },
            currencyCode = currencyCode,
        )
        FuelLiveDeltaCard(
            vehicle,
            state.odometerText,
            state.volumeText,
            state.volumeUnit,
            lastOdometer,
            state.fullTank,
            economyUnit,
        )
        FuelTogglesAndNotes(state)
        state.errorMsg?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                state.buildValidated(context, vehicle, existingLog, currencyCode).fold(
                    onSuccess = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(it)
                    },
                    onFailure = { state.errorMsg = it.message },
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            val saveLabel =
                if (existingLog == null) R.string.sheet_fuel_btn_save else R.string.sheet_fuel_btn_update
            Text(stringResource(saveLabel))
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

private class FuelFormState() {
    constructor(vehicle: Vehicle, existing: FuelLog?, lastOdometer: Double) : this() {
        odometerText = formatNum(existing?.odometer ?: lastOdometer)
        volumeText = existing?.volume?.let { String.format(Locale.US, "%.2f", it) } ?: ""
        totalCostText = existing?.totalCostCents?.let { String.format(Locale.US, "%.2f", it / 100.0) } ?: ""
        volumeUnit = existing?.volumeUnit ?: vehicle.fuelType.defaultVolumeUnit
        fullTank = existing?.fullTank ?: true
        missedPrevious = existing?.missedPrevious ?: false
        gradeText = existing?.fuelGrade ?: ""
        notesText = existing?.notes ?: ""
    }

    var odometerText by mutableStateOf("")
    var volumeText by mutableStateOf("")
    var totalCostText by mutableStateOf("")
    var volumeUnit by mutableStateOf(VolumeUnit.GAL_US)
    var fullTank by mutableStateOf(true)
    var missedPrevious by mutableStateOf(false)
    var gradeText by mutableStateOf("")
    var notesText by mutableStateOf("")
    var errorMsg by mutableStateOf<String?>(null)

    fun buildValidated(
        context: Context,
        vehicle: Vehicle,
        existingLog: FuelLog?,
        currencyCode: String,
    ): Result<FuelLog> = LogFormValidator.buildFuelLog(
        context,
        FuelFormInput(
            vehicle,
            existingLog,
            odometerText,
            volumeText,
            totalCostText,
            volumeUnit,
            currencyCode,
            fullTank,
            missedPrevious,
            gradeText,
            notesText,
        ),
    )
}

@Composable
private fun rememberFuelFormState(
    vehicle: Vehicle,
    existingLog: FuelLog?,
    lastOdometer: Double,
    ocrPrefill: OcrParseResult?,
    onConsumeOcrPrefill: () -> Unit,
): FuelFormState {
    val state =
        rememberSaveable(existingLog?.id, vehicle.id, saver = FuelFormSaver) {
            FuelFormState(vehicle, existingLog, lastOdometer)
        }
    LaunchedEffect(ocrPrefill) {
        if (ocrPrefill != null) {
            ocrPrefill.odometerReading?.takeIf { it.isFinite() }?.let { state.odometerText = formatNum(it) }
            ocrPrefill.fuelVolume?.takeIf { it.isFinite() }?.let {
                state.volumeText = String.format(Locale.US, "%.2f", it)
            }
            ocrPrefill.volumeUnit?.let { state.volumeUnit = it }
            ocrPrefill.totalCostCents?.let { state.totalCostText = String.format(Locale.US, "%.2f", it / 100.0) }
            onConsumeOcrPrefill()
        }
    }
    return state
}

private val FuelFormSaver =
    listSaver<FuelFormState, Any?>(
        save = { s ->
            listOf(
                s.odometerText,
                s.volumeText,
                s.totalCostText,
                s.volumeUnit.name,
                s.fullTank,
                s.missedPrevious,
                s.gradeText,
                s.notesText,
            )
        },
        restore = { items ->
            FuelFormState().apply {
                odometerText = items[0] as String
                volumeText = items[1] as String
                totalCostText = items[2] as String
                volumeUnit = VolumeUnit.valueOf(items[3] as String)
                fullTank = items[4] as Boolean
                missedPrevious = items[5] as Boolean
                gradeText = items[6] as String
                notesText = items[7] as String
            }
        },
    )

@Composable
private fun FuelTogglesAndNotes(state: FuelFormState) {
    FuelToggleRow(
        title = stringResource(R.string.sheet_fuel_full_tank_title),
        subtitle = stringResource(R.string.sheet_fuel_full_tank_sub),
        checked = state.fullTank,
        onCheckedChange = { state.fullTank = it },
    )
    FuelToggleRow(
        title = stringResource(R.string.sheet_fuel_missed_title),
        subtitle = stringResource(R.string.sheet_fuel_missed_sub),
        checked = state.missedPrevious,
        onCheckedChange = { state.missedPrevious = it },
    )
    FuelNotesAndGradeInputs(
        gradeText = state.gradeText,
        onGradeChange = { state.gradeText = it },
        notesText = state.notesText,
        onNotesChange = { state.notesText = it },
    )
}

@Composable
private fun FuelNotesAndGradeInputs(
    gradeText: String,
    onGradeChange: (String) -> Unit,
    notesText: String,
    onNotesChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = gradeText,
        onValueChange = onGradeChange,
        label = { Text(stringResource(R.string.sheet_fuel_grade_label)) },
        placeholder = { Text(stringResource(R.string.sheet_fuel_grade_placeholder)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = notesText,
        onValueChange = onNotesChange,
        label = { Text(stringResource(R.string.sheet_notes_optional)) },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FuelVolumeAndUnitInputs(
    volumeText: String,
    onVolumeChange: (String) -> Unit,
    totalCostText: String,
    onCostChange: (String) -> Unit,
    volumeUnit: VolumeUnit,
    onSelectUnit: (VolumeUnit) -> Unit,
    currencyCode: String,
) {
    val volShort = stringResource(volumeUnit.shortLabelRes)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = volumeText,
            onValueChange = onVolumeChange,
            label = { Text(stringResource(R.string.sheet_fuel_volume_label, volShort)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = totalCostText,
            onValueChange = onCostChange,
            label = { Text(stringResource(R.string.sheet_fuel_total_label, currencyCode)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VolumeUnit.entries.forEach { u ->
            FilterChip(
                selected = volumeUnit == u,
                onClick = { onSelectUnit(u) },
                label = { Text(stringResource(u.shortLabelRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun FuelToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

private data class FuelFormInput(
    val vehicle: Vehicle,
    val existingLog: FuelLog?,
    val odometerText: String,
    val volumeText: String,
    val totalCostText: String,
    val volumeUnit: VolumeUnit,
    val currencyCode: String,
    val fullTank: Boolean,
    val missedPrevious: Boolean,
    val gradeText: String,
    val notesText: String,
)

@Composable
private fun FuelLiveDeltaCard(
    vehicle: Vehicle,
    odometerText: String,
    volumeText: String,
    volumeUnit: VolumeUnit,
    lastOdometer: Double,
    fullTank: Boolean,
    economyUnit: EconomyDisplayUnit,
) {
    val odo = odometerText.toFiniteDoubleOrNull()?.takeIf { it in 0.0..AxleLogBounds.MAX_ODOMETER }
    val vol =
        volumeText.toFiniteDoubleOrNull()?.takeIf {
            it in AxleLogBounds.MIN_FUEL_VOLUME..AxleLogBounds.MAX_FUEL_VOLUME
        }
    val delta = if (odo != null && lastOdometer.isFinite()) odo - lastOdometer else null
    val validDelta = delta?.takeIf { it.isFinite() && it > 0.0 && it <= AxleLogBounds.MAX_ODOMETER }
    val ecoDeltaReady = validDelta != null && validDelta > 0.5
    val canComputeEco = ecoDeltaReady && vol != null && fullTank
    val estEco =
        if (canComputeEco) {
            FuelEconomyEngine.calculateEconomyValue(
                distance = validDelta!!,
                odometerUnit = vehicle.odometerUnit,
                liters = FuelEconomyEngine.toLiters(vol!!, volumeUnit),
                kwh = FuelEconomyEngine.toKwh(vol, volumeUnit),
                targetUnit = economyUnit,
            )?.takeIf { it.isFinite() }
        } else {
            null
        }
    if (validDelta != null) {
        val odoUnit = stringResource(vehicle.odometerUnit.shortLabelRes)
        val ecoLabel = stringResource(economyUnit.labelRes)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.sheet_fuel_trip_delta, validDelta.toInt(), odoUnit),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                if (estEco != null) {
                    Text(
                        text = stringResource(
                            R.string.sheet_fuel_est_eco,
                            String.format(Locale.US, "%.1f", estEco),
                            ecoLabel,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

/**
 * Maintenance & Repair service entry modal with interval auto-next-due calculator.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceEntrySheet(
    vehicle: Vehicle,
    existingLog: ServiceLog? = null,
    currencyCode: String,
    intervalRules: List<ServiceIntervalRule>,
    onSave: (ServiceLog) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        ServiceEntryFormBody(vehicle, existingLog, currencyCode, intervalRules, onSave, onDismiss)
    }
}

@Composable
private fun ServiceEntryFormBody(
    vehicle: Vehicle,
    existingLog: ServiceLog?,
    currencyCode: String,
    intervalRules: List<ServiceIntervalRule>,
    onSave: (ServiceLog) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val state = rememberServiceFormState(vehicle, existingLog)
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val svcTitleRes =
            if (existingLog == null) R.string.sheet_service_title_new else R.string.sheet_service_title_edit
        SheetHeaderRow(
            title = stringResource(svcTitleRes),
            subtitle = vehicle.name,
            onDismiss = onDismiss,
        )
        ServiceTypeChipStrip(state = state, intervalRules = intervalRules)
        OutlinedTextField(
            value = state.titleText,
            onValueChange = {
                state.titleText = it
                state.errorMsg = null
            },
            label = { Text(stringResource(R.string.sheet_service_label_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OdometerStepperField(
            valueText = state.odometerText,
            onValueChange = {
                state.odometerText = it
                state.errorMsg = null
            },
            unit = vehicle.odometerUnit,
        )
        ServiceCostAndDueRow(
            costText = state.costText,
            onCostChange = { state.costText = it },
            nextDueOdoText = state.nextDueOdoText,
            onNextDueChange = { state.nextDueOdoText = it },
            currencyCode = currencyCode,
            unitLabel = stringResource(vehicle.odometerUnit.shortLabelRes),
        )
        OutlinedTextField(
            value = state.notesText,
            onValueChange = { state.notesText = it },
            label = { Text(stringResource(R.string.sheet_service_label_notes)) },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        state.errorMsg?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                state.buildValidated(context, vehicle, existingLog, currencyCode, intervalRules).fold(
                    onSuccess = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(it)
                    },
                    onFailure = { state.errorMsg = it.message },
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            val saveRes =
                if (existingLog == null) R.string.sheet_service_btn_save else R.string.sheet_service_btn_update
            Text(stringResource(saveRes))
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

private class ServiceFormState(
    initialType: ServiceType,
    initialTitle: String,
    initialOdo: String,
    initialCost: String,
    initialNextDue: String,
    initialNotes: String,
) {
    var serviceType by mutableStateOf(initialType)
    var titleText by mutableStateOf(initialTitle)
    var odometerText by mutableStateOf(initialOdo)
    var costText by mutableStateOf(initialCost)
    var nextDueOdoText by mutableStateOf(initialNextDue)
    var notesText by mutableStateOf(initialNotes)
    var errorMsg by mutableStateOf<String?>(null)

    fun buildValidated(
        context: Context,
        vehicle: Vehicle,
        existingLog: ServiceLog?,
        currencyCode: String,
        intervalRules: List<ServiceIntervalRule>,
    ): Result<ServiceLog> = LogFormValidator.buildServiceLog(
        context,
        ServiceFormInput(
            vehicle,
            existingLog,
            serviceType,
            titleText,
            odometerText,
            costText,
            nextDueOdoText,
            notesText,
            currencyCode,
            intervalRules,
        ),
    )
}

@Composable
private fun rememberServiceFormState(vehicle: Vehicle, existingLog: ServiceLog?): ServiceFormState {
    val defaultOilTitle = stringResource(ServiceType.OIL_CHANGE.labelRes)
    return rememberSaveable(existingLog?.id, vehicle.id, saver = ServiceFormSaver) {
        ServiceFormState(
            initialType = existingLog?.serviceType ?: ServiceType.OIL_CHANGE,
            initialTitle = existingLog?.title ?: defaultOilTitle,
            initialOdo = formatNum(existingLog?.odometer ?: vehicle.currentOdometer),
            initialCost = existingLog?.costCents?.let { String.format(Locale.US, "%.2f", it / 100.0) } ?: "",
            initialNextDue = existingLog?.nextDueOdometer?.let { formatNum(it) } ?: "",
            initialNotes = existingLog?.notes ?: "",
        )
    }
}

private val ServiceFormSaver =
    listSaver<ServiceFormState, Any?>(
        save = { s ->
            listOf(
                s.serviceType.name,
                s.titleText,
                s.odometerText,
                s.costText,
                s.nextDueOdoText,
                s.notesText,
            )
        },
        restore = { items ->
            ServiceFormState(
                initialType = ServiceType.valueOf(items[0] as String),
                initialTitle = items[1] as String,
                initialOdo = items[2] as String,
                initialCost = items[3] as String,
                initialNextDue = items[4] as String,
                initialNotes = items[5] as String,
            )
        },
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceTypeChipStrip(state: ServiceFormState, intervalRules: List<ServiceIntervalRule>) {
    val context = LocalContext.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ServiceType.entries.forEach { st ->
            FilterChip(
                selected = state.serviceType == st,
                onClick = {
                    val prevLabel = context.getString(state.serviceType.labelRes)
                    if (state.titleText == prevLabel ||
                        state.titleText == state.serviceType.label ||
                        state.titleText.isBlank()
                    ) {
                        state.titleText = context.getString(st.labelRes)
                    }
                    state.serviceType = st
                    val rule = intervalRules.firstOrNull { it.serviceType == st }
                    val curOdo = state.odometerText.toFiniteDoubleOrNull()
                    if (state.nextDueOdoText.isBlank() && curOdo != null && rule?.intervalDistance != null) {
                        state.nextDueOdoText = formatNum(curOdo + rule.intervalDistance)
                    }
                },
                label = { Text(stringResource(st.shortBadgeRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun ServiceCostAndDueRow(
    costText: String,
    onCostChange: (String) -> Unit,
    nextDueOdoText: String,
    onNextDueChange: (String) -> Unit,
    currencyCode: String,
    unitLabel: String,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = costText,
            onValueChange = onCostChange,
            label = { Text(stringResource(R.string.sheet_service_label_cost, currencyCode)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = nextDueOdoText,
            onValueChange = onNextDueChange,
            label = { Text(stringResource(R.string.sheet_service_label_next_due, unitLabel)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
    }
}

private data class ServiceFormInput(
    val vehicle: Vehicle,
    val existingLog: ServiceLog?,
    val serviceType: ServiceType,
    val titleText: String,
    val odometerText: String,
    val costText: String,
    val nextDueOdoText: String,
    val notesText: String,
    val currencyCode: String,
    val intervalRules: List<ServiceIntervalRule>,
)

private object LogFormValidator {
    fun buildFuelLog(context: Context, input: FuelFormInput): Result<FuelLog> {
        val odo = input.odometerText.toFiniteDoubleOrNull()
        val vol = input.volumeText.toFiniteDoubleOrNull()
        val parsedCost = parseOptionalCostCents(context, input.totalCostText)
        return when {
            odo == null || odo !in 0.0..AxleLogBounds.MAX_ODOMETER ->
                Result.failure(IllegalArgumentException(context.getString(R.string.err_invalid_odometer)))
            vol == null || vol !in AxleLogBounds.MIN_FUEL_VOLUME..AxleLogBounds.MAX_FUEL_VOLUME ->
                Result.failure(IllegalArgumentException(context.getString(R.string.err_invalid_volume)))
            parsedCost.isFailure -> Result.failure(parsedCost.exceptionOrNull()!!)
            else -> {
                val now = System.currentTimeMillis()
                Result.success(
                    FuelLog(
                        id = input.existingLog?.id ?: "fuel-${UUID.randomUUID()}",
                        vehicleId = input.vehicle.id,
                        loggedAtMs = input.existingLog?.loggedAtMs ?: now,
                        odometer = odo,
                        volume = vol,
                        volumeUnit = input.volumeUnit,
                        totalCostCents = parsedCost.getOrNull(),
                        currencyCode = input.currencyCode,
                        fullTank = input.fullTank,
                        missedPrevious = input.missedPrevious,
                        fuelGrade = input.gradeText.trim().take(32),
                        notes = input.notesText.trim().take(500),
                        createdAtMs = input.existingLog?.createdAtMs ?: now,
                        updatedAtMs = now,
                    ),
                )
            }
        }
    }

    fun buildServiceLog(context: Context, input: ServiceFormInput): Result<ServiceLog> {
        val cleanTitle = input.titleText.trim()
        val odo = input.odometerText.toFiniteDoubleOrNull()
        val parsedCost = parseOptionalCostCents(context, input.costText)
        val parsedNextOdo = parseOptionalNonNegativeOdo(context, input.nextDueOdoText)
        val rawNextOdo = parsedNextOdo.getOrNull()
        return when {
            cleanTitle.isEmpty() ->
                Result.failure(IllegalArgumentException(context.getString(R.string.err_invalid_service_title)))
            odo == null || odo !in 0.0..AxleLogBounds.MAX_ODOMETER ->
                Result.failure(IllegalArgumentException(context.getString(R.string.err_invalid_odometer)))
            parsedCost.isFailure -> Result.failure(parsedCost.exceptionOrNull()!!)
            parsedNextOdo.isFailure -> Result.failure(parsedNextOdo.exceptionOrNull()!!)
            rawNextOdo != null && rawNextOdo <= odo ->
                Result.failure(IllegalArgumentException(context.getString(R.string.err_next_due_must_be_greater)))
            else -> {
                val nextOdo = rawNextOdo
                val matchingRule = input.intervalRules.firstOrNull { it.serviceType == input.serviceType }
                val now = System.currentTimeMillis()
                val nextDateYmd =
                    input.existingLog?.nextDueDateYmd
                        ?: matchingRule?.intervalMonths?.takeIf { it > 0 }?.let { months ->
                            ServiceIntervalEngine.formatEpochToYmd(ServiceIntervalEngine.addMonthsEpochMs(now, months))
                        }
                Result.success(
                    ServiceLog(
                        id = input.existingLog?.id ?: "svc-${UUID.randomUUID()}",
                        vehicleId = input.vehicle.id,
                        serviceType = input.serviceType,
                        title = cleanTitle.take(AxleLogBounds.MAX_TITLE_CHARS),
                        servicedAtMs = input.existingLog?.servicedAtMs ?: now,
                        odometer = odo,
                        costCents = parsedCost.getOrNull(),
                        currencyCode = input.currencyCode,
                        nextDueOdometer = nextOdo,
                        nextDueDateYmd = nextDateYmd,
                        notes = input.notesText.trim().take(AxleLogBounds.MAX_NOTES_CHARS),
                        createdAtMs = input.existingLog?.createdAtMs ?: now,
                        updatedAtMs = now,
                    ),
                )
            }
        }
    }

    private fun parseOptionalCostCents(context: Context, raw: String): Result<Int?> {
        val trimmed = raw.trim()
        val value = trimmed.toFiniteDoubleOrNull()
        return when {
            trimmed.isEmpty() -> Result.success(null)
            value == null || value < 0.0 || value * 100.0 > Int.MAX_VALUE ->
                Result.failure(IllegalArgumentException(context.getString(R.string.err_invalid_cost)))
            else -> Result.success((value * 100.0).roundToInt().coerceAtLeast(0))
        }
    }

    private fun parseOptionalNonNegativeOdo(context: Context, raw: String): Result<Double?> {
        val trimmed = raw.trim()
        val value = trimmed.toFiniteDoubleOrNull()
        return when {
            trimmed.isEmpty() -> Result.success(null)
            value == null || value !in 0.0..AxleLogBounds.MAX_ODOMETER ->
                Result.failure(IllegalArgumentException(context.getString(R.string.err_invalid_next_due_odo)))
            else -> Result.success(value)
        }
    }
}

internal fun String.toFiniteDoubleOrNull(): Double? = trim().toDoubleOrNull()?.takeIf { it.isFinite() }

@Composable
internal fun SheetHeaderRow(title: String, subtitle: String, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_dismiss_dialog))
        }
    }
}

internal fun formatNum(value: Double): String = when {
    !value.isFinite() -> "0"
    value in -9e15..9e15 && value % 1.0 == 0.0 -> value.toLong().toString()
    else -> String.format(Locale.US, "%.1f", value)
}
