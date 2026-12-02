package io.appfactory.axlelog.ui.screens.settings

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.BuildConfig
import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.ThemePreference
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.platform.AccountState
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.ui.components.SectionHeaderTag
import io.appfactory.axlelog.ui.components.SegmentedClusterSelector
import io.appfactory.axlelog.ui.theme.TelemetrySmallStyle

@Composable
internal fun AccountAndSyncCard(
    uiState: GarageSettingsUiState,
    onOpenAuthScreen: () -> Unit,
    onSyncCloud: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onQuickBackupJson: () -> Unit,
) {
    if (uiState.isFossBuild) {
        SettingsCard(title = "Offline Privacy Edition", badge = "FOSS") {
            Text(
                text =
                "100% Offline Build: Zero Play Services, zero Firebase, and zero network permissions. " +
                    "All vehicles, logs, and VINs remain strictly on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onQuickBackupJson,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export Local JSON Backup")
            }
        }
        return
    }

    SettingsCard(
        title = "Account & Cloud Backup",
        badge = if (uiState.accountState is AccountState.SignedIn) "CONNECTED" else "OPTIONAL",
    ) {
        when (val acc = uiState.accountState) {
            AccountState.SignedOut -> {
                Text(
                    text =
                    "AxleLog works 100% offline. Sign in optionally to back up your vehicles, fill-ups, " +
                        "and service logs privately. VIN numbers always stay on-device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onOpenAuthScreen,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Sign In / Create Account")
                }
            }
            is AccountState.SignedIn -> {
                SignedInAccountBody(
                    account = acc,
                    uiState = uiState,
                    onSyncCloud = onSyncCloud,
                    onRequestLogout = onRequestLogout,
                    onRequestDeleteAccount = onRequestDeleteAccount,
                )
            }
        }
    }
}

@Composable
private fun SignedInAccountBody(
    account: AccountState.SignedIn,
    uiState: GarageSettingsUiState,
    onSyncCloud: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    SignedInProfileHeader(account = account, lastCloudSyncAtMs = uiState.prefs.lastCloudSyncAtMs)

    if (uiState.prefs.lastCloudSyncSummary.isNotBlank()) {
        Text(
            text = uiState.prefs.lastCloudSyncSummary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onSyncCloud,
            enabled = !uiState.isSyncing,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (uiState.isSyncing) "Syncing…" else "Sync Now", maxLines = 1)
        }
        OutlinedButton(
            onClick = onRequestLogout,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Log Out", maxLines = 1)
        }
    }

    TextButton(
        onClick = onRequestDeleteAccount,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Delete Account")
    }
}

@Composable
private fun SignedInProfileHeader(account: AccountState.SignedIn, lastCloudSyncAtMs: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = account.initials(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.email.isNotBlank()) {
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val syncLabel =
                if (lastCloudSyncAtMs > 0L) {
                    "Last synced ${DateUtils.getRelativeTimeSpanString(lastCloudSyncAtMs)}"
                } else {
                    account.provider
                }
            Text(
                text = syncLabel,
                style = TelemetrySmallStyle,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun PlanSummaryCard(tier: AppTier, onOpenSubscription: () -> Unit) {
    val isPro = tier == AppTier.PRO
    SettingsCard(
        title = "Subscription & Plan",
        badge = if (isPro) "PRO" else "FREE",
    ) {
        Text(
            text =
            if (isPro) {
                "AxleLog Pro Toolkit is active — On-Device OCR, Predictive Anomaly Radar, and PDF Resale Dossiers."
            } else {
                "Free Core covers unlimited vehicles, fuel/EV telemetry, service gauges, VIN decoding, and OBD-II."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onOpenSubscription,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isPro) "Manage Plan & Benefits" else "View Plans & Compare Free vs Pro")
        }
    }
}

@Composable
internal fun FleetManagementCard(
    vehicles: List<Vehicle>,
    onAddVehicle: () -> Unit,
    onEditVehicle: (Vehicle) -> Unit,
    onRequestDeleteVehicle: (Vehicle) -> Unit,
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
                        Text(
                            text = v.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${v.currentOdometer.toLong()} ${v.odometerUnit.shortLabel} · ${v.fuelType.label}",
                            style = TelemetrySmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onEditVehicle(v) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit ${v.name}")
                    }
                    IconButton(onClick = { onRequestDeleteVehicle(v) }) {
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
internal fun UnitsAndAppearanceCard(
    uiState: GarageSettingsUiState,
    onSetTheme: (ThemePreference) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetEconomyUnit: (EconomyDisplayUnit?) -> Unit,
) {
    SettingsCard(title = "App Preferences") {
        Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
        SegmentedClusterSelector(
            items = ThemePreference.entries,
            selected = uiState.prefs.themePreference,
            labelProvider = { it.label },
            onSelect = onSetTheme,
        )

        SettingsSwitchRow(
            title = "Material You Dynamic Color",
            subtitle = "Default off to keep AxleLog Amber & Carbon Cluster palette",
            checked = uiState.prefs.dynamicColor,
            onCheckedChange = onSetDynamicColor,
        )

        SettingsSwitchRow(
            title = "Mechanical Tick Haptics",
            subtitle = "Tactile feedback on odometer steppers and log commits",
            checked = uiState.prefs.hapticsEnabled,
            onCheckedChange = onSetHapticsEnabled,
        )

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
internal fun RemindersCard(remindersEnabled: Boolean, onToggle: (Boolean) -> Unit, onCheckNow: () -> Unit) {
    SettingsCard(title = "Service Interval Reminders") {
        SettingsSwitchRow(
            title = "Offline Maintenance Alerts",
            subtitle = "Daily local AlarmManager check for due or overdue intervals",
            checked = remindersEnabled,
            onCheckedChange = onToggle,
        )
        OutlinedButton(onClick = onCheckNow, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Check Due Intervals Now")
        }
    }
}

@Suppress("LongParameterList")
@Composable
internal fun DataAndPrivacyCard(
    activeVehicle: Vehicle?,
    isPro: Boolean,
    onImportCsv: () -> Unit,
    onExportFuelCsv: (Vehicle) -> Unit,
    onExportServiceCsv: (Vehicle) -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportResalePdf: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit,
) {
    SettingsCard(title = "Data & Privacy") {
        OutlinedButton(
            onClick = onImportCsv,
            enabled = activeVehicle != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Import Fuelio / Car Report / LubeLogger CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { activeVehicle?.let(onExportFuelCsv) },
                enabled = activeVehicle != null,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text("Fuel CSV", maxLines = 1) }
            OutlinedButton(
                onClick = { activeVehicle?.let(onExportServiceCsv) },
                enabled = activeVehicle != null,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text("Service CSV", maxLines = 1) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBackupJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("JSON Backup", maxLines = 1)
            }
            OutlinedButton(onClick = onRestoreJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("Restore JSON", maxLines = 1)
            }
        }
        Button(
            onClick = onExportResalePdf,
            enabled = activeVehicle != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isPro) "Export Vehicle Resale Dossier (PDF)" else "Resale Dossier PDF (Pro)",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onRequestClearCache,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Clear Temporary Cache")
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = onOpenPrivacyPolicy) { Text("Privacy Policy") }
            TextButton(onClick = onOpenTermsOfService) { Text("Terms of Service") }
        }
    }
}

@Composable
internal fun AboutAndGrowthCard(
    distributionChannel: String,
    onRateApp: () -> Unit,
    onShareApp: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    SettingsCard(title = "About & Growth", badge = distributionChannel) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRateApp, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Rate App", maxLines = 1)
            }
            OutlinedButton(onClick = onShareApp, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Share", maxLines = 1)
            }
        }
        OutlinedButton(
            onClick = onSendFeedback,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Send Feedback")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "AxleLog v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = TelemetrySmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onOpenLicenses) { Text("Open-Source Licenses") }
        }
    }
}

@Composable
internal fun CollapsibleDeveloperPreviewCard(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    currentTier: AppTier,
    onSetPreviewTier: (AppTier) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleExpanded),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Developer & Tier Preview", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Evaluate Free Core or Pro Toolkit locally",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse preview options" else "Expand preview options",
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Switch runtime feature tier anytime to test Pro OCR, Predictive Radar, and PDF Export.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SegmentedClusterSelector(
                        items = AppTier.entries,
                        selected = currentTier,
                        labelProvider = { if (it == AppTier.FREE) "Free Core" else "Pro Preview" },
                        onSelect = onSetPreviewTier,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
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
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun SettingsCard(title: String, badge: String? = null, content: @Composable () -> Unit) {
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
