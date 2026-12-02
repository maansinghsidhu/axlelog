package io.appfactory.axlelog.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.appfactory.axlelog.BuildConfig
import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.ThemePreference
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.platform.AppTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

private enum class PendingExportKind {
    FUEL_CSV,
    SERVICE_CSV,
    JSON_BACKUP,
}

private const val MAX_IMPORT_BYTES = 10 * 1024 * 1024

data class GarageSettingsActions(
    val onEditVehicle: (Vehicle) -> Unit,
    val onDeleteVehicle: (String) -> Unit,
    val onAddVehicle: () -> Unit,
    val onOpenAuthScreen: () -> Unit,
    val onOpenSubscriptionScreen: () -> Unit,
    val onSetPreviewTier: (AppTier) -> Unit,
    val onSetTheme: (ThemePreference) -> Unit,
    val onSetDynamicColor: (Boolean) -> Unit,
    val onSetHapticsEnabled: (Boolean) -> Unit,
    val onSetCurrency: (String) -> Unit,
    val onSetEconomyUnit: (EconomyDisplayUnit?) -> Unit,
    val onToggleReminders: (Boolean) -> Unit,
    val onCheckRemindersNow: () -> Unit,
    val onBuildBackupJson: suspend () -> String,
    val onRestoreBackupJson: (String) -> Unit,
    val onBuildFuelCsv: suspend (Vehicle) -> String,
    val onBuildServiceCsv: suspend (Vehicle) -> String,
    val onImportCsv: (String, Vehicle) -> Unit,
    val onExportResalePdf: () -> Unit,
    val onSyncCloud: (String) -> Unit,
    val onSignOut: () -> Unit,
    val onBeginDeleteAccount: () -> Unit,
    val onAdvanceDeleteStepTwo: () -> Unit,
    val onConfirmDeleteAccount: () -> Unit,
    val onReauthGoogle: (Activity?) -> Unit,
    val onReauthPassword: (String) -> Unit,
    val onDismissDeleteAccount: () -> Unit,
    val onClearCache: () -> Unit,
    val onOpenLegalSheet: (LegalSheetKind) -> Unit,
    val onReportStatus: (String) -> Unit,
)

@Composable
fun GarageSettingsScreen(
    uiState: GarageSettingsUiState,
    activeVehicle: Vehicle?,
    actions: GarageSettingsActions,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteVehicleId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCacheClearSummary by rememberSaveable { mutableStateOf<String?>(null) }

    GarageSettingsContentHost(
        context = context,
        uiState = uiState,
        activeVehicle = activeVehicle,
        actions = actions,
        onRequestDeleteVehicle = { veh -> pendingDeleteVehicleId = veh.id },
        onRequestLogout = { showLogoutConfirm = true },
        onRequestClearCache = { pendingCacheClearSummary = computeCacheSummary(context) },
        modifier = modifier,
    )

    GarageSettingsDialogs(
        uiState = uiState,
        actions = actions,
        showLogoutConfirm = showLogoutConfirm,
        pendingDeleteVehicleId = pendingDeleteVehicleId,
        pendingCacheClearSummary = pendingCacheClearSummary,
        onDismissLogout = { showLogoutConfirm = false },
        onDismissDeleteVehicle = { pendingDeleteVehicleId = null },
        onDismissClearCache = { pendingCacheClearSummary = null },
    )
}

@Composable
private fun GarageSettingsContentHost(
    context: Context,
    uiState: GarageSettingsUiState,
    activeVehicle: Vehicle?,
    actions: GarageSettingsActions,
    onRequestDeleteVehicle: (Vehicle) -> Unit,
    onRequestLogout: () -> Unit,
    onRequestClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingExportKindName by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExportVehicleId by rememberSaveable { mutableStateOf<String?>(null) }
    var devPreviewExpanded by rememberSaveable { mutableStateOf(false) }

    val launchers =
        rememberSettingsLaunchers(
            context = context,
            vehicles = uiState.vehicles,
            activeVehicle = activeVehicle,
            getPendingKind = { pendingExportKindName },
            getPendingVehicleId = { pendingExportVehicleId },
            clearPending = {
                pendingExportKindName = null
                pendingExportVehicleId = null
            },
            actions = actions,
        )

    SettingsListBody(
        context = context,
        uiState = uiState,
        activeVehicle = activeVehicle,
        actions = actions,
        launchers = launchers,
        devPreviewExpanded = devPreviewExpanded,
        onToggleDevPreview = { devPreviewExpanded = !devPreviewExpanded },
        onQueueExport = { kind, vehId, filename ->
            pendingExportKindName = kind.name
            pendingExportVehicleId = vehId
            launchers.export(filename)
        },
        onRequestDeleteVehicle = onRequestDeleteVehicle,
        onRequestLogout = onRequestLogout,
        onRequestClearCache = onRequestClearCache,
        modifier = modifier,
    )
}

private class SettingsLaunchers(
    val export: (String) -> Unit,
    val importJson: ManagedActivityResultLauncher<Array<String>, Uri?>,
    val importCsv: ManagedActivityResultLauncher<String, Uri?>,
    private val notifPerm: ManagedActivityResultLauncher<String, Boolean>,
) {
    fun launchNotifPermission(permission: String) {
        notifPerm.launch(permission)
    }
}

@Composable
private fun rememberSettingsLaunchers(
    context: Context,
    vehicles: List<Vehicle>,
    activeVehicle: Vehicle?,
    getPendingKind: () -> String?,
    getPendingVehicleId: () -> String?,
    clearPending: () -> Unit,
    actions: GarageSettingsActions,
): SettingsLaunchers {
    val export =
        rememberExportLauncher(
            context = context,
            vehicles = vehicles,
            activeVehicle = activeVehicle,
            getPendingKind = getPendingKind,
            getPendingVehicleId = getPendingVehicleId,
            clearPending = clearPending,
            onBuildFuelCsv = actions.onBuildFuelCsv,
            onBuildServiceCsv = actions.onBuildServiceCsv,
            onBuildBackupJson = actions.onBuildBackupJson,
            onReportStatus = actions.onReportStatus,
        )
    val importJson = rememberTextImportLauncher(
        context = context,
        onTextReady = actions.onRestoreBackupJson,
        onReportStatus = actions.onReportStatus,
        label = "JSON",
    )
    val importCsv =
        rememberCsvImportLauncher(
            context = context,
            targetVehicle = activeVehicle ?: vehicles.firstOrNull(),
            onImportCsv = actions.onImportCsv,
            onReportStatus = actions.onReportStatus,
        )
    val notifPerm =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            actions.onToggleReminders(granted)
        }
    return SettingsLaunchers(export, importJson, importCsv, notifPerm)
}

@Suppress("LongParameterList")
@Composable
private fun GarageSettingsDialogs(
    uiState: GarageSettingsUiState,
    actions: GarageSettingsActions,
    showLogoutConfirm: Boolean,
    pendingDeleteVehicleId: String?,
    pendingCacheClearSummary: String?,
    onDismissLogout: () -> Unit,
    onDismissDeleteVehicle: () -> Unit,
    onDismissClearCache: () -> Unit,
) {
    if (showLogoutConfirm) {
        LogoutConfirmDialog(
            onConfirm = {
                onDismissLogout()
                actions.onSignOut()
            },
            onDismiss = onDismissLogout,
        )
    }

    pendingDeleteVehicleId?.let { id ->
        val vehicle = uiState.vehicles.firstOrNull { it.id == id }
        if (vehicle != null) {
            DeleteVehicleConfirmDialog(
                vehicle = vehicle,
                onConfirm = {
                    onDismissDeleteVehicle()
                    actions.onDeleteVehicle(vehicle.id)
                },
                onDismiss = onDismissDeleteVehicle,
            )
        } else {
            onDismissDeleteVehicle()
        }
    }

    pendingCacheClearSummary?.let { summary ->
        ClearCacheConfirmDialog(
            cacheSummary = summary,
            onConfirm = {
                onDismissClearCache()
                actions.onClearCache()
            },
            onDismiss = onDismissClearCache,
        )
    }

    DeleteAccountDialogs(
        step = uiState.deleteAccountStep,
        isBusy = uiState.isAuthBusy,
        onAdvanceToStepTwo = actions.onAdvanceDeleteStepTwo,
        onConfirmDelete = actions.onConfirmDeleteAccount,
        onReauthGoogle = actions.onReauthGoogle,
        onReauthPassword = actions.onReauthPassword,
        onDismiss = actions.onDismissDeleteAccount,
    )
}

@Suppress("LongParameterList")
@Composable
private fun SettingsListBody(
    context: Context,
    uiState: GarageSettingsUiState,
    activeVehicle: Vehicle?,
    actions: GarageSettingsActions,
    launchers: SettingsLaunchers,
    devPreviewExpanded: Boolean,
    onToggleDevPreview: () -> Unit,
    onQueueExport: (PendingExportKind, String?, String) -> Unit,
    onRequestDeleteVehicle: (Vehicle) -> Unit,
    onRequestLogout: () -> Unit,
    onRequestClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Text("Garage & Settings", style = MaterialTheme.typography.headlineSmall) }
        item {
            AccountAndSyncCard(
                uiState = uiState,
                onOpenAuthScreen = actions.onOpenAuthScreen,
                onSyncCloud = { actions.onSyncCloud(BuildConfig.VERSION_NAME) },
                onRequestLogout = onRequestLogout,
                onRequestDeleteAccount = actions.onBeginDeleteAccount,
                onQuickBackupJson = {
                    onQueueExport(
                        PendingExportKind.JSON_BACKUP,
                        null,
                        "axlelog-backup-${System.currentTimeMillis()}.json",
                    )
                },
            )
        }
        item { PlanSummaryCard(tier = uiState.tier, onOpenSubscription = actions.onOpenSubscriptionScreen) }
        item {
            FleetManagementCard(
                vehicles = uiState.vehicles,
                onAddVehicle = actions.onAddVehicle,
                onEditVehicle = actions.onEditVehicle,
                onRequestDeleteVehicle = onRequestDeleteVehicle,
            )
        }
        item {
            UnitsAndAppearanceCard(
                uiState = uiState,
                onSetTheme = actions.onSetTheme,
                onSetDynamicColor = actions.onSetDynamicColor,
                onSetHapticsEnabled = actions.onSetHapticsEnabled,
                onSetCurrency = actions.onSetCurrency,
                onSetEconomyUnit = actions.onSetEconomyUnit,
            )
        }
        item {
            RemindersCard(
                remindersEnabled = uiState.prefs.serviceRemindersEnabled,
                onToggle = { enable ->
                    handleReminderToggle(context, enable, launchers::launchNotifPermission, actions.onToggleReminders)
                },
                onCheckNow = actions.onCheckRemindersNow,
            )
        }
        item {
            DataAndPrivacyCardHost(
                activeVehicle = activeVehicle ?: uiState.vehicles.firstOrNull(),
                isPro = uiState.tier == AppTier.PRO,
                actions = actions,
                launchers = launchers,
                onQueueExport = onQueueExport,
                onRequestClearCache = onRequestClearCache,
            )
        }
        item {
            SettingsFooterSection(
                context = context,
                uiState = uiState,
                actions = actions,
                devPreviewExpanded = devPreviewExpanded,
                onToggleDevPreview = onToggleDevPreview,
            )
        }
    }
}

@Composable
private fun SettingsFooterSection(
    context: Context,
    uiState: GarageSettingsUiState,
    actions: GarageSettingsActions,
    devPreviewExpanded: Boolean,
    onToggleDevPreview: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AboutAndGrowthCard(
            distributionChannel = uiState.distributionChannel,
            onRateApp = { launchRateApp(context, uiState.isFossBuild, actions.onReportStatus) },
            onShareApp = { launchShareApp(context, actions.onReportStatus) },
            onSendFeedback = { launchFeedback(context, actions.onReportStatus) },
            onOpenLicenses = { actions.onOpenLegalSheet(LegalSheetKind.LICENSES) },
        )
        CollapsibleDeveloperPreviewCard(
            expanded = devPreviewExpanded,
            onToggleExpanded = onToggleDevPreview,
            currentTier = uiState.tier,
            onSetPreviewTier = actions.onSetPreviewTier,
        )
    }
}

@Composable
private fun DataAndPrivacyCardHost(
    activeVehicle: Vehicle?,
    isPro: Boolean,
    actions: GarageSettingsActions,
    launchers: SettingsLaunchers,
    onQueueExport: (PendingExportKind, String?, String) -> Unit,
    onRequestClearCache: () -> Unit,
) {
    DataAndPrivacyCard(
        activeVehicle = activeVehicle,
        isPro = isPro,
        onImportCsv = { launchers.importCsv.launch("*/*") },
        onExportFuelCsv = { veh ->
            onQueueExport(
                PendingExportKind.FUEL_CSV,
                veh.id,
                "axlelog-${veh.name.lowercase().replace(' ', '-')}-fuel.csv",
            )
        },
        onExportServiceCsv = { veh ->
            onQueueExport(
                PendingExportKind.SERVICE_CSV,
                veh.id,
                "axlelog-${veh.name.lowercase().replace(' ', '-')}-service.csv",
            )
        },
        onBackupJson = {
            onQueueExport(
                PendingExportKind.JSON_BACKUP,
                null,
                "axlelog-backup-${System.currentTimeMillis()}.json",
            )
        },
        onRestoreJson = { launchers.importJson.launch(arrayOf("application/json", "*/*")) },
        onExportResalePdf = actions.onExportResalePdf,
        onRequestClearCache = onRequestClearCache,
        onOpenPrivacyPolicy = { actions.onOpenLegalSheet(LegalSheetKind.PRIVACY) },
        onOpenTermsOfService = { actions.onOpenLegalSheet(LegalSheetKind.TERMS) },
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

private fun computeCacheSummary(context: Context): String {
    val bytes =
        listOf("exports", "camera_captures")
            .sumOf { dirName ->
                File(context.cacheDir, dirName)
                    .walkTopDown()
                    .filter { it.isFile }
                    .sumOf { it.length() }
            }
    return when {
        bytes <= 0L -> "0 KB"
        bytes < 1024L * 1024L -> "${(bytes / 1024L).coerceAtLeast(1L)} KB"
        else -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}

private fun launchRateApp(context: Context, isFoss: Boolean, onReportStatus: (String) -> Unit) {
    val url =
        if (isFoss) {
            "https://github.com/maansinghsidhu/axlelog"
        } else {
            "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        onReportStatus("Visit $url to rate or star AxleLog.")
    }
}

private fun launchShareApp(context: Context, onReportStatus: (String) -> Unit) {
    runCatching {
        val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Track fuel mileage, service intervals, and OBD-II codes offline with AxleLog: " +
                        "https://github.com/maansinghsidhu/axlelog",
                )
            }
        context.startActivity(Intent.createChooser(shareIntent, "Share AxleLog"))
    }.onFailure {
        onReportStatus("Share AxleLog: https://github.com/maansinghsidhu/axlelog")
    }
}

private fun launchFeedback(context: Context, onReportStatus: (String) -> Unit) {
    runCatching {
        val mailIntent =
            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                putExtra(Intent.EXTRA_SUBJECT, "AxleLog v${BuildConfig.VERSION_NAME} Feedback")
            }
        context.startActivity(Intent.createChooser(mailIntent, "Send Feedback"))
    }.onFailure {
        onReportStatus("Report feedback at github.com/maansinghsidhu/axlelog/issues")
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
