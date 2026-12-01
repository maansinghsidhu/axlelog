package io.appfactory.axlelog.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.appfactory.axlelog.BuildConfig
import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.ThemePreference
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.platform.AccountState
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.platform.TenantConfig
import io.appfactory.axlelog.ui.components.SectionHeaderTag
import io.appfactory.axlelog.ui.components.SegmentedClusterSelector
import io.appfactory.axlelog.ui.theme.TelemetrySmallStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private enum class PendingExportKind {
    FUEL_CSV,
    SERVICE_CSV,
    JSON_BACKUP,
}

private const val MAX_IMPORT_BYTES = 10 * 1024 * 1024

@Suppress("LongParameterList")
@Composable
fun GarageSettingsScreen(
    uiState: GarageSettingsUiState,
    activeVehicle: Vehicle?,
    onEditVehicle: (Vehicle) -> Unit,
    onDeleteVehicle: (String) -> Unit,
    onAddVehicle: () -> Unit,
    onSetPreviewTier: (AppTier) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetEconomyUnit: (EconomyDisplayUnit?) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onCheckRemindersNow: () -> Unit,
    onBuildBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onBuildFuelCsv: suspend (Vehicle) -> String,
    onBuildServiceCsv: suspend (Vehicle) -> String,
    onImportCsv: (String, Vehicle) -> Unit,
    onExportResalePdf: () -> Unit,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    onSyncCloud: (String) -> Unit,
    onReportStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pendingExportKindName by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExportVehicleId by rememberSaveable { mutableStateOf<String?>(null) }

    val launchExport =
        rememberExportLauncher(
            context = context,
            vehicles = uiState.vehicles,
            activeVehicle = activeVehicle,
            getPendingKind = { pendingExportKindName },
            getPendingVehicleId = { pendingExportVehicleId },
            clearPending = {
                pendingExportKindName = null
                pendingExportVehicleId = null
            },
            onBuildFuelCsv = onBuildFuelCsv,
            onBuildServiceCsv = onBuildServiceCsv,
            onBuildBackupJson = onBuildBackupJson,
            onReportStatus = onReportStatus,
        )
    val importJsonLauncher = rememberTextImportLauncher(context, onRestoreBackupJson, onReportStatus, "JSON")
    val importCsvLauncher =
        rememberCsvImportLauncher(
            context = context,
            targetVehicle = activeVehicle ?: uiState.vehicles.firstOrNull(),
            onImportCsv = onImportCsv,
            onReportStatus = onReportStatus,
        )
    val notifPermLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            onToggleReminders(granted)
        }

    SettingsListBody(
        uiState = uiState,
        activeVehicle = activeVehicle,
        onEditVehicle = onEditVehicle,
        onDeleteVehicle = onDeleteVehicle,
        onAddVehicle = onAddVehicle,
        onSetPreviewTier = onSetPreviewTier,
        onSetTheme = onSetTheme,
        onSetDynamicColor = onSetDynamicColor,
        onSetCurrency = onSetCurrency,
        onSetEconomyUnit = onSetEconomyUnit,
        onToggleReminders = { enable ->
            handleReminderToggle(context, enable, notifPermLauncher::launch, onToggleReminders)
        },
        onCheckRemindersNow = onCheckRemindersNow,
        onImportCsv = { importCsvLauncher.launch("*/*") },
        onExportFuelCsv = { veh ->
            pendingExportKindName = PendingExportKind.FUEL_CSV.name
            pendingExportVehicleId = veh.id
            launchExport("axlelog-${veh.name.lowercase().replace(' ', '-')}-fuel.csv")
        },
        onExportServiceCsv = { veh ->
            pendingExportKindName = PendingExportKind.SERVICE_CSV.name
            pendingExportVehicleId = veh.id
            launchExport("axlelog-${veh.name.lowercase().replace(' ', '-')}-service.csv")
        },
        onBackupJson = {
            pendingExportKindName = PendingExportKind.JSON_BACKUP.name
            pendingExportVehicleId = null
            launchExport("axlelog-backup-${System.currentTimeMillis()}.json")
        },
        onRestoreJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
        onExportResalePdf = onExportResalePdf,
        onSignIn = { onSignIn(context as? Activity) },
        onSignOut = onSignOut,
        onSyncCloud = { onSyncCloud(BuildConfig.VERSION_NAME) },
        modifier = modifier,
    )
}

private fun handleReminderToggle(
    context: Context,
    enable: Boolean,
    requestPermission: (String) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
) {
    val needsPerm =
        enable &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
    if (needsPerm) {
        requestPermission(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        onToggleReminders(enable)
    }
}

@Suppress("LongParameterList")
@Composable
private fun SettingsListBody(
    uiState: GarageSettingsUiState,
    activeVehicle: Vehicle?,
    onEditVehicle: (Vehicle) -> Unit,
    onDeleteVehicle: (String) -> Unit,
    onAddVehicle: () -> Unit,
    onSetPreviewTier: (AppTier) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetEconomyUnit: (EconomyDisplayUnit?) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onCheckRemindersNow: () -> Unit,
    onImportCsv: () -> Unit,
    onExportFuelCsv: (Vehicle) -> Unit,
    onExportServiceCsv: (Vehicle) -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportResalePdf: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncCloud: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Text("Garage & Preferences", style = MaterialTheme.typography.headlineSmall) }
        item { TierSwitcherCard(uiState = uiState, onSetPreviewTier = onSetPreviewTier) }
        item { FleetManagementCard(uiState.vehicles, onAddVehicle, onEditVehicle, onDeleteVehicle) }
        item {
            UnitsAndAppearanceCard(uiState, onSetTheme, onSetDynamicColor, onSetCurrency, onSetEconomyUnit)
        }
        item {
            RemindersCard(uiState.prefs.serviceRemindersEnabled, onToggleReminders, onCheckRemindersNow)
        }
        item {
            DataOwnershipCard(
                activeVehicle = activeVehicle ?: uiState.vehicles.firstOrNull(),
                isPro = uiState.tier == AppTier.PRO,
                onImportCsv = onImportCsv,
                onExportFuelCsv = onExportFuelCsv,
                onExportServiceCsv = onExportServiceCsv,
                onBackupJson = onBackupJson,
                onRestoreJson = onRestoreJson,
                onExportResalePdf = onExportResalePdf,
            )
        }
        item { CloudAndPrivacyCard(uiState, onSignIn, onSignOut, onSyncCloud) }
    }
}

@Composable
private fun TierSwitcherCard(uiState: GarageSettingsUiState, onSetPreviewTier: (AppTier) -> Unit) {
    SettingsCard(title = "Plan & Feature Tier", badge = uiState.tier.name) {
        Text(
            text =
            "Billing disabled (BILLING_ENABLED=${uiState.isBillingLive}). Switch between Free and Pro Preview " +
                "anytime to test On-Device OCR, Predictive Anomalies, and PDF Resale Dossiers.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SegmentedClusterSelector(
            items = AppTier.entries,
            selected = uiState.tier,
            labelProvider = { if (it == AppTier.FREE) "Free Core" else "Pro Preview" },
            onSelect = onSetPreviewTier,
        )
        Text(
            text = "Entitlement source: ${uiState.entitlementSource.name}",
            style = TelemetrySmallStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FleetManagementCard(
    vehicles: List<Vehicle>,
    onAddVehicle: () -> Unit,
    onEditVehicle: (Vehicle) -> Unit,
    onDeleteVehicle: (String) -> Unit,
) {
    SettingsCard(title = "Garage Fleet", badge = "${vehicles.size} VEHICLES") {
        if (vehicles.isEmpty()) {
            Text("No vehicles yet.", style = MaterialTheme.typography.bodySmall)
        } else {
            vehicles.forEach { v ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${v.currentOdometer.toLong()} ${v.odometerUnit.shortLabel} · ${v.fuelType.label}",
                            style = TelemetrySmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onEditVehicle(v) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit ${v.name}")
                    }
                    IconButton(onClick = { onDeleteVehicle(v.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${v.name}")
                    }
                }
            }
        }
        OutlinedButton(onClick = onAddVehicle, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("+ Add Vehicle")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitsAndAppearanceCard(
    uiState: GarageSettingsUiState,
    onSetTheme: (ThemePreference) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetEconomyUnit: (EconomyDisplayUnit?) -> Unit,
) {
    SettingsCard(title = "Units & Cluster Appearance") {
        Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
        SegmentedClusterSelector(
            items = ThemePreference.entries,
            selected = uiState.prefs.themePreference,
            labelProvider = { it.label },
            onSelect = onSetTheme,
        )

        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = uiState.prefs.dynamicColor,
                    role = Role.Switch,
                    onValueChange = onSetDynamicColor,
                )
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Material You Dynamic Color", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Default off to keep AxleLog Amber & Carbon Cluster palette",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = uiState.prefs.dynamicColor, onCheckedChange = null)
        }

        Text("Currency", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("USD", "EUR", "GBP", "CAD", "AUD").forEach { code ->
                FilterChip(
                    selected = uiState.prefs.currencyCode == code,
                    onClick = { onSetCurrency(code) },
                    label = { Text(code) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        Text("Efficiency Unit Override", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = uiState.prefs.preferredEconomyUnit == null,
                onClick = { onSetEconomyUnit(null) },
                label = { Text("Auto") },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            EconomyDisplayUnit.entries.forEach { u ->
                FilterChip(
                    selected = uiState.prefs.preferredEconomyUnit == u,
                    onClick = { onSetEconomyUnit(u) },
                    label = { Text(u.label) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@Composable
private fun RemindersCard(remindersEnabled: Boolean, onToggle: (Boolean) -> Unit, onCheckNow: () -> Unit) {
    SettingsCard(title = "Service Interval Reminders") {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = remindersEnabled,
                    role = Role.Switch,
                    onValueChange = onToggle,
                )
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Offline Maintenance Alerts", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Daily local AlarmManager check for due or overdue intervals",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = remindersEnabled, onCheckedChange = null)
        }
        OutlinedButton(onClick = onCheckNow, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Check Due Intervals Now")
        }
    }
}

@Composable
private fun DataOwnershipCard(
    activeVehicle: Vehicle?,
    isPro: Boolean,
    onImportCsv: () -> Unit,
    onExportFuelCsv: (Vehicle) -> Unit,
    onExportServiceCsv: (Vehicle) -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportResalePdf: () -> Unit,
) {
    SettingsCard(title = "Data Ownership (CSV / JSON / PDF)") {
        OutlinedButton(
            onClick = onImportCsv,
            enabled = activeVehicle != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Import Fuelio / Car Report / LubeLogger CSV")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { activeVehicle?.let(onExportFuelCsv) },
                enabled = activeVehicle != null,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text("Fuel CSV") }
            OutlinedButton(
                onClick = { activeVehicle?.let(onExportServiceCsv) },
                enabled = activeVehicle != null,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text("Service CSV") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBackupJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("JSON Backup")
            }
            OutlinedButton(onClick = onRestoreJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("Restore JSON")
            }
        }
        Button(
            onClick = onExportResalePdf,
            enabled = activeVehicle != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isPro) "Export Vehicle Resale Dossier (PDF)" else "Resale Dossier PDF (Pro)")
        }
    }
}

@Composable
private fun CloudAndPrivacyCard(
    uiState: GarageSettingsUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncCloud: () -> Unit,
) {
    SettingsCard(title = "Privacy & Optional Tenant Sync", badge = uiState.distributionChannel) {
        if (uiState.isFossBuild) {
            Text(
                text =
                "100% Offline FOSS Build: Zero Google Play Services, zero Firebase, and zero INTERNET " +
                    "permission in the manifest. All logs and VIN data remain exclusively on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@SettingsCard
        }

        Text(
            text =
            "Optional tenant-isolated sync under /tenants/${TenantConfig.APP_TENANT_ID}/users/{uid}/... " +
                "(VIN is strictly omitted from cloud sync).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when (val acc = uiState.accountState) {
            AccountState.SignedOut -> {
                Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(if (uiState.isFirebaseConfigured) "Sign In with Google" else "Sign In (Local Preview)")
                }
            }
            is AccountState.SignedIn -> {
                Text(
                    text = "Signed in: ${acc.displayName} (${acc.provider})",
                    style = TelemetrySmallStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSyncCloud,
                        enabled = !uiState.isSyncing,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (uiState.isSyncing) "Syncing…" else "Sync Garage")
                    }
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Sign Out")
                    }
                }
            }
        }
        if (uiState.prefs.lastCloudSyncSummary.isNotBlank()) {
            Text(
                text = uiState.prefs.lastCloudSyncSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsCard(title: String, badge: String? = null, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeaderTag(title = title, badge = badge)
            content()
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun rememberExportLauncher(
    context: Context,
    vehicles: List<Vehicle>,
    activeVehicle: Vehicle?,
    getPendingKind: () -> String?,
    getPendingVehicleId: () -> String?,
    clearPending: () -> Unit,
    onBuildFuelCsv: suspend (Vehicle) -> String,
    onBuildServiceCsv: suspend (Vehicle) -> String,
    onBuildBackupJson: suspend () -> String,
    onReportStatus: (String) -> Unit,
): (String) -> Unit {
    val scope = rememberCoroutineScope()
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
            val kindName = getPendingKind()
            val vehicleId = getPendingVehicleId()
            clearPending()
            if (uri != null && kindName != null) {
                scope.launch {
                    val target = vehicles.firstOrNull { it.id == vehicleId } ?: activeVehicle ?: vehicles.firstOrNull()
                    writeExportToUri(
                        context = context,
                        uri = uri,
                        kind = runCatching { PendingExportKind.valueOf(kindName) }.getOrNull(),
                        targetVehicle = target,
                        onBuildFuelCsv = onBuildFuelCsv,
                        onBuildServiceCsv = onBuildServiceCsv,
                        onBuildBackupJson = onBuildBackupJson,
                    ).onSuccess {
                        onReportStatus("Saved export file")
                    }.onFailure { err ->
                        onReportStatus("Export failed: ${err.message ?: "Unable to write file"}")
                    }
                }
            }
        }
    return { suggestedName -> launcher.launch(suggestedName) }
}

@Composable
private fun rememberTextImportLauncher(
    context: Context,
    onTextReady: (String) -> Unit,
    onReportStatus: (String) -> Unit,
    label: String,
): ManagedActivityResultLauncher<Array<String>, Uri?> {
    val scope = rememberCoroutineScope()
    return rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                readUriText(context, uri)
                    .onSuccess(onTextReady)
                    .onFailure { err -> onReportStatus("Could not read $label: ${err.message ?: "I/O error"}") }
            }
        }
    }
}

@Composable
private fun rememberCsvImportLauncher(
    context: Context,
    targetVehicle: Vehicle?,
    onImportCsv: (String, Vehicle) -> Unit,
    onReportStatus: (String) -> Unit,
): ManagedActivityResultLauncher<String, Uri?> {
    val scope = rememberCoroutineScope()
    return rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && targetVehicle != null) {
            scope.launch {
                readUriText(context, uri)
                    .onSuccess { text -> onImportCsv(text, targetVehicle) }
                    .onFailure { err -> onReportStatus("Could not read CSV: ${err.message ?: "I/O error"}") }
            }
        }
    }
}

@Suppress("LongParameterList")
private suspend fun writeExportToUri(
    context: Context,
    uri: Uri,
    kind: PendingExportKind?,
    targetVehicle: Vehicle?,
    onBuildFuelCsv: suspend (Vehicle) -> String,
    onBuildServiceCsv: suspend (Vehicle) -> String,
    onBuildBackupJson: suspend () -> String,
): Result<Unit> = runCatching {
    val content =
        when (kind) {
            PendingExportKind.FUEL_CSV ->
                onBuildFuelCsv(requireNotNull(targetVehicle) { "No vehicle available for CSV export." })
            PendingExportKind.SERVICE_CSV ->
                onBuildServiceCsv(requireNotNull(targetVehicle) { "No vehicle available for CSV export." })
            PendingExportKind.JSON_BACKUP -> onBuildBackupJson()
            null -> error("Export state lost.")
        }
    withContext(Dispatchers.IO) {
        val stream = requireNotNull(context.contentResolver.openOutputStream(uri)) { "Cannot open destination file." }
        stream.use { out -> out.write(content.toByteArray(Charsets.UTF_8)) }
    }
}.onFailure { err ->
    if (err is CancellationException) throw err
}

private suspend fun readUriText(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val stream = requireNotNull(context.contentResolver.openInputStream(uri)) { "Unable to open selected file." }
        stream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buf)
                if (count <= 0) break
                total += count
                require(total <= MAX_IMPORT_BYTES) { "File exceeds 10 MB import safety limit." }
                out.write(buf, 0, count)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }.onFailure { err ->
        if (err is CancellationException) throw err
    }
}
