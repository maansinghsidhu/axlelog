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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
import io.appfactory.axlelog.domain.model.AxleLogBounds
import io.appfactory.axlelog.domain.model.FuelType
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VehicleType
import io.appfactory.axlelog.ui.localizedTitle
import java.util.UUID

/**
 * Add or Edit vehicle profile modal (ICE, Hybrid, EV, Motorcycle, Truck).
 * VIN stays strictly local on-device for offline ISO-3779 decoding and PDF Resale Dossiers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleEditorSheet(existingVehicle: Vehicle? = null, onSave: (Vehicle) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        VehicleEditorFormBody(existingVehicle = existingVehicle, onSave = onSave, onDismiss = onDismiss)
    }
}

private class VehicleFormState() {
    constructor(existing: Vehicle?) : this() {
        name = existing?.name ?: ""
        vehicleType = existing?.vehicleType ?: VehicleType.CAR
        fuelType = existing?.fuelType ?: FuelType.GASOLINE
        odometerUnit = existing?.odometerUnit ?: OdometerUnit.MI
        make = existing?.make ?: ""
        model = existing?.model ?: ""
        yearText = existing?.modelYear?.toString() ?: ""
        odometerText = existing?.currentOdometer?.let { formatNum(it) } ?: "0"
        vinText = existing?.vin ?: ""
        notesText = existing?.notes ?: ""
    }

    var name by mutableStateOf("")
    var vehicleType by mutableStateOf(VehicleType.CAR)
    var fuelType by mutableStateOf(FuelType.GASOLINE)
    var odometerUnit by mutableStateOf(OdometerUnit.MI)
    var make by mutableStateOf("")
    var model by mutableStateOf("")
    var yearText by mutableStateOf("")
    var odometerText by mutableStateOf("0")
    var vinText by mutableStateOf("")
    var notesText by mutableStateOf("")
    var errorMsg by mutableStateOf<String?>(null)
}

private val VehicleFormSaver =
    listSaver<VehicleFormState, Any?>(
        save = { s ->
            listOf(
                s.name,
                s.vehicleType.name,
                s.fuelType.name,
                s.odometerUnit.name,
                s.make,
                s.model,
                s.yearText,
                s.odometerText,
                s.vinText,
                s.notesText,
            )
        },
        restore = { items ->
            VehicleFormState().apply {
                name = items[0] as String
                vehicleType = VehicleType.valueOf(items[1] as String)
                fuelType = FuelType.valueOf(items[2] as String)
                odometerUnit = OdometerUnit.valueOf(items[3] as String)
                make = items[4] as String
                model = items[5] as String
                yearText = items[6] as String
                odometerText = items[7] as String
                vinText = items[8] as String
                notesText = items[9] as String
            }
        },
    )

@Composable
private fun VehicleEditorFormBody(existingVehicle: Vehicle?, onSave: (Vehicle) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val state = rememberSaveable(existingVehicle?.id, saver = VehicleFormSaver) { VehicleFormState(existingVehicle) }
    val haptics = LocalHapticFeedback.current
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
            title = stringResource(
                if (existingVehicle == null) R.string.vehicle_sheet_add else R.string.vehicle_sheet_edit,
            ),
            subtitle = stringResource(R.string.vehicle_sheet_sub),
            onDismiss = onDismiss,
        )
        OutlinedTextField(
            value = state.name,
            onValueChange = {
                state.name = it
                state.errorMsg = null
            },
            label = { Text(stringResource(R.string.vehicle_label_name)) },
            placeholder = { Text(stringResource(R.string.vehicle_placeholder_name)) },
            trailingIcon = clearNameTrailingIcon(state.name.isNotEmpty()) {
                state.name = ""
                state.errorMsg = null
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        VehicleTypeAndFuelPickers(
            vehicleType = state.vehicleType,
            onSelectType = { state.vehicleType = it },
            fuelType = state.fuelType,
            onSelectFuel = { state.fuelType = it },
            odometerUnit = state.odometerUnit,
            onSelectUnit = { state.odometerUnit = it },
        )
        VehicleMetadataInputs(state)
        state.errorMsg?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                buildValidatedVehicle(context, existingVehicle, state).fold(
                    onSuccess = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(it)
                    },
                    onFailure = { state.errorMsg = it.message },
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            Text(
                stringResource(
                    if (existingVehicle == null) R.string.vehicle_btn_save else R.string.vehicle_btn_update,
                ),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

private fun clearNameTrailingIcon(visible: Boolean, onClear: () -> Unit): (@Composable () -> Unit)? {
    if (!visible) return null
    return {
        IconButton(onClick = onClear) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.vehicle_cd_clear_name),
            )
        }
    }
}

@Composable
private fun VehicleMetadataInputs(state: VehicleFormState) {
    val unitLabel = stringResource(state.odometerUnit.shortLabelRes)
    OutlinedTextField(
        value = state.odometerText,
        onValueChange = {
            state.odometerText = it
            state.errorMsg = null
        },
        label = { Text(stringResource(R.string.vehicle_label_current_odo, unitLabel)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
    VehicleSpecRow(
        yearText = state.yearText,
        onYearChange = { state.yearText = it.filter { ch -> ch.isDigit() }.take(4) },
        make = state.make,
        onMakeChange = { state.make = it },
        model = state.model,
        onModelChange = { state.model = it },
    )
    OutlinedTextField(
        value = state.vinText,
        onValueChange = { state.vinText = it.uppercase().take(17) },
        label = { Text(stringResource(R.string.vehicle_label_vin)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = state.notesText,
        onValueChange = { state.notesText = it },
        label = { Text(stringResource(R.string.vehicle_label_notes)) },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehicleTypeAndFuelPickers(
    vehicleType: VehicleType,
    onSelectType: (VehicleType) -> Unit,
    fuelType: FuelType,
    onSelectFuel: (FuelType) -> Unit,
    odometerUnit: OdometerUnit,
    onSelectUnit: (OdometerUnit) -> Unit,
) {
    val context = LocalContext.current
    Text(stringResource(R.string.vehicle_label_class), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        VehicleType.entries.forEach { vt ->
            FilterChip(
                selected = vehicleType == vt,
                onClick = { onSelectType(vt) },
                label = { Text(stringResource(vt.labelRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
    Text(stringResource(R.string.vehicle_label_powertrain), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FuelType.entries.forEach { ft ->
            FilterChip(
                selected = fuelType == ft,
                onClick = { onSelectFuel(ft) },
                label = { Text(stringResource(ft.labelRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
    SegmentedClusterSelector(
        items = OdometerUnit.entries,
        selected = odometerUnit,
        labelProvider = { unit ->
            context.getString(R.string.vehicle_odometer_in_unit, context.getString(unit.shortLabelRes))
        },
        onSelect = onSelectUnit,
    )
}

@Composable
private fun VehicleSpecRow(
    yearText: String,
    onYearChange: (String) -> Unit,
    make: String,
    onMakeChange: (String) -> Unit,
    model: String,
    onModelChange: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = yearText,
            onValueChange = onYearChange,
            label = { Text(stringResource(R.string.vehicle_label_year)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(0.7f),
        )
        OutlinedTextField(
            value = make,
            onValueChange = onMakeChange,
            label = { Text(stringResource(R.string.vehicle_label_make)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = model,
            onValueChange = onModelChange,
            label = { Text(stringResource(R.string.vehicle_label_model)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun buildValidatedVehicle(
    context: Context,
    existingVehicle: Vehicle?,
    state: VehicleFormState,
): Result<Vehicle> {
    val cleanName = state.name.trim()
    val odo = state.odometerText.toFiniteDoubleOrNull()
    return when {
        cleanName.isEmpty() ->
            Result.failure(IllegalArgumentException(context.getString(R.string.err_vehicle_name_empty)))
        odo == null || odo !in 0.0..AxleLogBounds.MAX_ODOMETER ->
            Result.failure(IllegalArgumentException(context.getString(R.string.err_vehicle_odo_invalid)))
        else -> {
            val now = System.currentTimeMillis()
            Result.success(
                Vehicle(
                    id = existingVehicle?.id ?: "veh-${UUID.randomUUID()}",
                    name = cleanName.take(AxleLogBounds.MAX_NAME_CHARS),
                    vehicleType = state.vehicleType,
                    make = state.make.trim().take(AxleLogBounds.MAX_MAKE_MODEL_CHARS),
                    model = state.model.trim().take(AxleLogBounds.MAX_MAKE_MODEL_CHARS),
                    modelYear = state.yearText.toIntOrNull()?.takeIf { it in 1900..2100 },
                    fuelType = state.fuelType,
                    odometerUnit = state.odometerUnit,
                    initialOdometer = existingVehicle?.initialOdometer ?: odo,
                    currentOdometer = odo,
                    tankCapacity = existingVehicle?.tankCapacity,
                    vin = state.vinText.trim().take(17),
                    notes = state.notesText.trim().take(1000),
                    archived = existingVehicle?.archived ?: false,
                    createdAtMs = existingVehicle?.createdAtMs ?: now,
                    updatedAtMs = now,
                ),
            )
        }
    }
}

/**
 * Custom Service Interval Rule editor modal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntervalRuleEditorSheet(
    vehicle: Vehicle,
    existingRule: ServiceIntervalRule? = null,
    onSave: (ServiceIntervalRule) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        IntervalRuleFormBody(vehicle = vehicle, existingRule = existingRule, onSave = onSave, onDismiss = onDismiss)
    }
}

private class IntervalFormState(
    initialServiceType: ServiceType,
    initialTitle: String,
    initialDistance: String,
    initialMonths: String,
    initialEnabled: Boolean,
) {
    constructor(existing: ServiceIntervalRule?, defaultTitle: String) : this(
        initialServiceType = existing?.serviceType ?: ServiceType.OIL_CHANGE,
        initialTitle = existing?.title ?: defaultTitle,
        initialDistance = existing?.intervalDistance?.let { formatNum(it) } ?: "5000",
        initialMonths = existing?.intervalMonths?.toString() ?: "6",
        initialEnabled = existing?.enabled ?: true,
    )

    var serviceType by mutableStateOf(initialServiceType)
    var title by mutableStateOf(initialTitle)
    var distanceText by mutableStateOf(initialDistance)
    var monthsText by mutableStateOf(initialMonths)
    var enabled by mutableStateOf(initialEnabled)
    var errorMsg by mutableStateOf<String?>(null)
}

private val IntervalFormSaver =
    listSaver<IntervalFormState, Any?>(
        save = { s -> listOf(s.serviceType.name, s.title, s.distanceText, s.monthsText, s.enabled) },
        restore = { items ->
            IntervalFormState(
                initialServiceType = ServiceType.valueOf(items[0] as String),
                initialTitle = items[1] as String,
                initialDistance = items[2] as String,
                initialMonths = items[3] as String,
                initialEnabled = items[4] as Boolean,
            )
        },
    )

@Composable
private fun IntervalRuleFormBody(
    vehicle: Vehicle,
    existingRule: ServiceIntervalRule?,
    onSave: (ServiceIntervalRule) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val initialRuleTitle = existingRule?.localizedTitle(context) ?: stringResource(ServiceType.OIL_CHANGE.labelRes)
    val state =
        rememberSaveable(existingRule?.id, vehicle.id, saver = IntervalFormSaver) {
            IntervalFormState(existingRule, initialRuleTitle).apply {
                title = initialRuleTitle
            }
        }
    val haptics = LocalHapticFeedback.current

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
            title = stringResource(
                if (existingRule == null) R.string.interval_sheet_add else R.string.interval_sheet_edit,
            ),
            subtitle = vehicle.name,
            onDismiss = onDismiss,
        )
        IntervalRuleFields(vehicle = vehicle, state = state)
        state.errorMsg?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                buildValidatedIntervalRule(context, vehicle, existingRule, state).fold(
                    onSuccess = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(it)
                    },
                    onFailure = { state.errorMsg = it.message },
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            Text(stringResource(R.string.interval_btn_save))
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntervalRuleFields(vehicle: Vehicle, state: IntervalFormState) {
    val context = LocalContext.current
    val odoUnit = stringResource(vehicle.odometerUnit.shortLabelRes)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ServiceType.entries.forEach { st ->
            FilterChip(
                selected = state.serviceType == st,
                onClick = {
                    val prevLabel = context.getString(state.serviceType.labelRes)
                    if (state.title == prevLabel || state.title == state.serviceType.label || state.title.isBlank()) {
                        state.title = context.getString(st.labelRes)
                    }
                    state.serviceType = st
                },
                label = { Text(stringResource(st.shortBadgeRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
    OutlinedTextField(
        value = state.title,
        onValueChange = {
            state.title = it
            state.errorMsg = null
        },
        label = { Text(stringResource(R.string.interval_label_rule)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = state.distanceText,
            onValueChange = { state.distanceText = it },
            label = { Text(stringResource(R.string.interval_label_every_dist, odoUnit)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = state.monthsText,
            onValueChange = { state.monthsText = it.filter { c -> c.isDigit() }.take(3) },
            label = { Text(stringResource(R.string.interval_label_every_months)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
    }
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = state.enabled, role = Role.Switch, onValueChange = { state.enabled = it })
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.interval_active_tracking), style = MaterialTheme.typography.titleSmall)
        Switch(checked = state.enabled, onCheckedChange = null)
    }
}

private fun buildValidatedIntervalRule(
    context: Context,
    vehicle: Vehicle,
    existingRule: ServiceIntervalRule?,
    state: IntervalFormState,
): Result<ServiceIntervalRule> {
    val cleanTitle = state.title.trim()
    val rawDist = state.distanceText.trim()
    val dist = rawDist.toFiniteDoubleOrNull()?.takeIf { it > 0.0 && it <= AxleLogBounds.MAX_INTERVAL_DISTANCE }
    val rawMonths = state.monthsText.trim()
    val months = rawMonths.toIntOrNull()?.takeIf { it in 1..AxleLogBounds.MAX_INTERVAL_MONTHS }
    return when {
        cleanTitle.isEmpty() ->
            Result.failure(IllegalArgumentException(context.getString(R.string.err_rule_title_empty)))
        rawDist.isNotEmpty() && dist == null ->
            Result.failure(IllegalArgumentException(context.getString(R.string.err_rule_dist_invalid)))
        rawMonths.isNotEmpty() && months == null ->
            Result.failure(IllegalArgumentException(context.getString(R.string.err_rule_months_invalid)))
        dist == null && months == null ->
            Result.failure(IllegalArgumentException(context.getString(R.string.err_rule_both_empty)))
        else ->
            Result.success(
                ServiceIntervalRule(
                    id = existingRule?.id ?: ServiceIntervalEngine.newRuleId(),
                    vehicleId = vehicle.id,
                    serviceType = state.serviceType,
                    title = cleanTitle.take(AxleLogBounds.MAX_NAME_CHARS),
                    intervalDistance = dist,
                    intervalMonths = months,
                    enabled = state.enabled,
                ),
            )
    }
}
