package io.appfactory.axlelog.ui.components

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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.domain.engine.FuelEconomyEngine
import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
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
        SheetHeaderRow(
            title = if (existingLog == null) "Log Fill-Up" else "Edit Fill-Up",
            subtitle = vehicle.name,
            onDismiss = onDismiss,
        )
        OutlinedButton(onClick = onOpenOcrScanner, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isPro) "Scan Odometer / Pump Display" else "Scan Odometer / Pump (Pro)")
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
                state.buildValidated(vehicle, existingLog, currencyCode).fold(
                    onSuccess = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(it)
                    },
                    onFailure = { state.errorMsg = it.message },
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            Text(if (existingLog == null) "Save Fill-Up" else "Update Fill-Up")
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

    fun buildValidated(vehicle: Vehicle, existingLog: FuelLog?, currencyCode: String): Result<FuelLog> =
        LogFormValidator.buildFuelLog(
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
        title = "Full Tank / Full Charge",
        subtitle = "Required for accurate full-to-full segment calculation",
        checked = state.fullTank,
        onCheckedChange = { state.fullTank = it },
    )
    FuelToggleRow(
        title = "Missed Previous Fill-Up",
        subtitle = "Resets segment baseline so skipped receipts don't skew MPG",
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
        label = { Text("Fuel Grade / Charger (optional)") },
        placeholder = { Text("e.g. 91 Premium, Diesel, L2 Home") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = notesText,
        onValueChange = onNotesChange,
        label = { Text("Notes (optional)") },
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
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = volumeText,
            onValueChange = onVolumeChange,
            label = { Text("Volume (${volumeUnit.shortLabel})") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = totalCostText,
            onValueChange = onCostChange,
            label = { Text("Total ($currencyCode)") },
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
                label = { Text(u.shortLabel) },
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
    val odo = odometerText.toFiniteDoubleOrNull()
    val vol = volumeText.toFiniteDoubleOrNull()
    val delta = if (odo != null) odo - lastOdometer else null
    val canComputeEco = delta != null && delta > 0.5 && vol != null && vol > 0.0 && fullTank
    val estEco =
        if (canComputeEco) {
            FuelEconomyEngine.calculateEconomyValue(
                distance = delta!!,
                odometerUnit = vehicle.odometerUnit,
                liters = FuelEconomyEngine.toLiters(vol!!, volumeUnit),
                kwh = FuelEconomyEngine.toKwh(vol, volumeUnit),
                targetUnit = economyUnit,
            )
        } else {
            null
        }
    if (delta != null && delta > 0.0) {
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
                    text = "+${delta.toInt()} ${vehicle.odometerUnit.shortLabel} trip",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                if (estEco != null) {
                    Text(
                        text = "Est. ${String.format(Locale.US, "%.1f", estEco)} ${economyUnit.label}",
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
        SheetHeaderRow(
            title = if (existingLog == null) "Log Service" else "Edit Service",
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
            label = { Text("Service Title") },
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
            unitLabel = vehicle.odometerUnit.shortLabel,
        )
        OutlinedTextField(
            value = state.notesText,
            onValueChange = { state.notesText = it },
            label = { Text("Shop, Parts, Torque Specs, Notes") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        state.errorMsg?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                state.buildValidated(vehicle, existingLog, currencyCode, intervalRules).fold(
                    onSuccess = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(it)
                    },
                    onFailure = { state.errorMsg = it.message },
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            Text(if (existingLog == null) "Save Service Record" else "Update Service Record")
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
        vehicle: Vehicle,
        existingLog: ServiceLog?,
        currencyCode: String,
        intervalRules: List<ServiceIntervalRule>,
    ): Result<ServiceLog> = LogFormValidator.buildServiceLog(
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
private fun rememberServiceFormState(vehicle: Vehicle, existingLog: ServiceLog?): ServiceFormState =
    rememberSaveable(existingLog?.id, vehicle.id, saver = ServiceFormSaver) {
        ServiceFormState(
            initialType = existingLog?.serviceType ?: ServiceType.OIL_CHANGE,
            initialTitle = existingLog?.title ?: ServiceType.OIL_CHANGE.label,
            initialOdo = formatNum(existingLog?.odometer ?: vehicle.currentOdometer),
            initialCost = existingLog?.costCents?.let { String.format(Locale.US, "%.2f", it / 100.0) } ?: "",
            initialNextDue = existingLog?.nextDueOdometer?.let { formatNum(it) } ?: "",
            initialNotes = existingLog?.notes ?: "",
        )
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
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ServiceType.entries.forEach { st ->
            FilterChip(
                selected = state.serviceType == st,
                onClick = {
                    if (state.titleText == state.serviceType.label || state.titleText.isBlank()) {
                        state.titleText = st.label
                    }
                    state.serviceType = st
                    val rule = intervalRules.firstOrNull { it.serviceType == st }
                    val curOdo = state.odometerText.toFiniteDoubleOrNull()
                    if (state.nextDueOdoText.isBlank() && curOdo != null && rule?.intervalDistance != null) {
                        state.nextDueOdoText = formatNum(curOdo + rule.intervalDistance)
                    }
                },
                label = { Text(st.shortBadge) },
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
            label = { Text("Cost ($currencyCode)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = nextDueOdoText,
            onValueChange = onNextDueChange,
            label = { Text("Next Due ($unitLabel)") },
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
    fun buildFuelLog(input: FuelFormInput): Result<FuelLog> {
        val odo = input.odometerText.toFiniteDoubleOrNull()
        val vol = input.volumeText.toFiniteDoubleOrNull()
        val parsedCost = parseOptionalCostCents(input.totalCostText)
        return when {
            odo == null || odo < 0.0 -> Result.failure(IllegalArgumentException("Enter a valid odometer reading."))
            vol == null || vol <= 0.0 -> Result.failure(IllegalArgumentException("Enter a volume greater than 0."))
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

    fun buildServiceLog(input: ServiceFormInput): Result<ServiceLog> {
        val cleanTitle = input.titleText.trim()
        val odo = input.odometerText.toFiniteDoubleOrNull()
        val parsedCost = parseOptionalCostCents(input.costText)
        val parsedNextOdo = parseOptionalNonNegativeOdo(input.nextDueOdoText)
        val rawNextOdo = parsedNextOdo.getOrNull()
        return when {
            cleanTitle.isEmpty() -> Result.failure(IllegalArgumentException("Enter a service title."))
            odo == null || odo < 0.0 -> Result.failure(IllegalArgumentException("Enter a valid odometer reading."))
            parsedCost.isFailure -> Result.failure(parsedCost.exceptionOrNull()!!)
            parsedNextOdo.isFailure -> Result.failure(parsedNextOdo.exceptionOrNull()!!)
            rawNextOdo != null && rawNextOdo <= odo ->
                Result.failure(IllegalArgumentException("Next-due odometer must be greater than current odometer."))
            else -> {
                val nextOdo = rawNextOdo
                val matchingRule = input.intervalRules.firstOrNull { it.serviceType == input.serviceType }
                val now = System.currentTimeMillis()
                val nextDateYmd =
                    input.existingLog?.nextDueDateYmd ?: matchingRule?.intervalMonths?.let { months ->
                        ServiceIntervalEngine.formatEpochToYmd(ServiceIntervalEngine.addMonthsEpochMs(now, months))
                    }
                Result.success(
                    ServiceLog(
                        id = input.existingLog?.id ?: "svc-${UUID.randomUUID()}",
                        vehicleId = input.vehicle.id,
                        serviceType = input.serviceType,
                        title = cleanTitle.take(120),
                        servicedAtMs = input.existingLog?.servicedAtMs ?: now,
                        odometer = odo,
                        costCents = parsedCost.getOrNull(),
                        currencyCode = input.currencyCode,
                        nextDueOdometer = nextOdo,
                        nextDueDateYmd = nextDateYmd,
                        notes = input.notesText.trim().take(2000),
                        createdAtMs = input.existingLog?.createdAtMs ?: now,
                        updatedAtMs = now,
                    ),
                )
            }
        }
    }

    private fun parseOptionalCostCents(raw: String): Result<Int?> {
        val trimmed = raw.trim()
        val value = trimmed.toFiniteDoubleOrNull()
        return when {
            trimmed.isEmpty() -> Result.success(null)
            value == null || value < 0.0 || value * 100.0 > Int.MAX_VALUE ->
                Result.failure(IllegalArgumentException("Enter a valid non-negative cost."))
            else -> Result.success((value * 100.0).roundToInt().coerceAtLeast(0))
        }
    }

    private fun parseOptionalNonNegativeOdo(raw: String): Result<Double?> {
        val trimmed = raw.trim()
        val value = trimmed.toFiniteDoubleOrNull()
        return when {
            trimmed.isEmpty() -> Result.success(null)
            value == null || value < 0.0 ->
                Result.failure(IllegalArgumentException("Enter a valid next-due odometer."))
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
            Icon(Icons.Outlined.Close, contentDescription = "Dismiss dialog")
        }
    }
}

internal fun formatNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.1f", value)
