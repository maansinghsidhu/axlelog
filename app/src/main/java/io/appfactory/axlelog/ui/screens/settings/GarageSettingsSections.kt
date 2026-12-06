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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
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
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.BuildConfig
import io.appfactory.axlelog.R
import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.ThemePreference
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.platform.AccountState
import io.appfactory.axlelog.platform.AppLocaleManager
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.platform.DistributionInfo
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
        SettingsCard(
            title = stringResource(R.string.settings_foss_title),
            badge = stringResource(R.string.settings_foss_badge),
        ) {
            Text(
                text = stringResource(R.string.settings_foss_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onQuickBackupJson,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_btn_export_local_json))
            }
        }
        return
    }

    SettingsCard(
        title = stringResource(R.string.settings_account_title),
        badge = stringResource(
            if (uiState.accountState is AccountState.SignedIn) {
                R.string.settings_badge_connected
            } else {
                R.string.settings_badge_optional
            },
        ),
    ) {
        when (val acc = uiState.accountState) {
            AccountState.SignedOut -> {
                Text(
                    text = stringResource(R.string.settings_account_signed_out_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onOpenAuthScreen,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.settings_btn_sign_in_create))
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
        if (!DistributionInfo.IS_FOSS) {
            val context = LocalContext.current
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(
                    onClick = { openExternalUrl(context, context.getString(R.string.url_privacy_policy)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.legal_privacy_portal))
                }
                TextButton(
                    onClick = { openExternalUrl(context, context.getString(R.string.url_account_deletion)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.legal_delete_account_portal))
                }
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
            Text(
                stringResource(if (uiState.isSyncing) R.string.settings_syncing else R.string.settings_btn_sync_now),
                maxLines = 1,
            )
        }
        OutlinedButton(
            onClick = onRequestLogout,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.settings_btn_log_out), maxLines = 1)
        }
    }

    TextButton(
        onClick = onRequestDeleteAccount,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.settings_btn_delete_account))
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
                    stringResource(
                        R.string.settings_last_synced,
                        DateUtils.getRelativeTimeSpanString(lastCloudSyncAtMs),
                    )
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
        title = stringResource(R.string.settings_sub_title),
        badge = stringResource(if (isPro) R.string.badge_pro else R.string.badge_free),
    ) {
        Text(
            text = stringResource(if (isPro) R.string.settings_sub_pro_desc else R.string.settings_sub_free_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onOpenSubscription,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                stringResource(if (isPro) R.string.settings_btn_manage_plan else R.string.settings_btn_view_plans),
            )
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
    SettingsCard(
        title = stringResource(R.string.settings_fleet_title),
        badge =
        if (vehicles.size == 1) {
            stringResource(R.string.settings_fleet_badge_one)
        } else {
            stringResource(R.string.settings_fleet_badge, vehicles.size)
        },
    ) {
        if (vehicles.isEmpty()) {
            Text(stringResource(R.string.settings_fleet_empty), style = MaterialTheme.typography.bodySmall)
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
                        val odoUnit = stringResource(v.odometerUnit.shortLabelRes)
                        val fuelLabel = stringResource(v.fuelType.labelRes)
                        Text(
                            text = "${v.currentOdometer.toLong()} $odoUnit · $fuelLabel",
                            style = TelemetrySmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onEditVehicle(v) }) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.settings_cd_edit_vehicle, v.name),
                        )
                    }
                    IconButton(onClick = { onRequestDeleteVehicle(v) }) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.settings_cd_delete_vehicle, v.name),
                        )
                    }
                }
            }
        }
        OutlinedButton(onClick = onAddVehicle, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.settings_btn_add_vehicle))
        }
    }
}

@Composable
internal fun LanguageSectionCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Surface(
        onClick = onOpenLanguagePicker,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
    val context = LocalContext.current
    SettingsCard(title = stringResource(R.string.settings_prefs_title)) {
        Text(stringResource(R.string.settings_theme_mode), style = MaterialTheme.typography.labelLarge)
        SegmentedClusterSelector(
            items = ThemePreference.entries,
            selected = uiState.prefs.themePreference,
            labelProvider = { context.getString(it.labelRes) },
            onSelect = onSetTheme,
        )

        SettingsSwitchRow(
            title = stringResource(R.string.settings_dynamic_color_title),
            subtitle = stringResource(R.string.settings_dynamic_color_sub),
            checked = uiState.prefs.dynamicColor,
            onCheckedChange = onSetDynamicColor,
        )

        SettingsSwitchRow(
            title = stringResource(R.string.settings_haptics_title),
            subtitle = stringResource(R.string.settings_haptics_sub),
            checked = uiState.prefs.hapticsEnabled,
            onCheckedChange = onSetHapticsEnabled,
        )

        Text(stringResource(R.string.settings_currency), style = MaterialTheme.typography.labelLarge)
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

        Text(stringResource(R.string.settings_eco_unit_override), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = uiState.prefs.preferredEconomyUnit == null,
                onClick = { onSetEconomyUnit(null) },
                label = { Text(stringResource(R.string.action_auto)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            EconomyDisplayUnit.entries.forEach { u ->
                FilterChip(
                    selected = uiState.prefs.preferredEconomyUnit == u,
                    onClick = { onSetEconomyUnit(u) },
                    label = { Text(stringResource(u.labelRes)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@Composable
internal fun RemindersCard(remindersEnabled: Boolean, onToggle: (Boolean) -> Unit, onCheckNow: () -> Unit) {
    SettingsCard(title = stringResource(R.string.settings_reminders_title)) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_reminders_switch_title),
            subtitle = stringResource(R.string.settings_reminders_switch_sub),
            checked = remindersEnabled,
            onCheckedChange = onToggle,
        )
        OutlinedButton(onClick = onCheckNow, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_btn_check_reminders))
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
    SettingsCard(title = stringResource(R.string.settings_data_privacy_title)) {
        OutlinedButton(
            onClick = onImportCsv,
            enabled = activeVehicle != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                stringResource(R.string.settings_btn_import_csv),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactActionButton(
                label = stringResource(R.string.settings_btn_fuel_csv),
                enabled = activeVehicle != null,
                onClick = { activeVehicle?.let(onExportFuelCsv) },
                modifier = Modifier.weight(1f),
            )
            CompactActionButton(
                label = stringResource(R.string.settings_btn_service_csv),
                enabled = activeVehicle != null,
                onClick = { activeVehicle?.let(onExportServiceCsv) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactActionButton(
                label = stringResource(R.string.settings_btn_json_backup),
                icon = Icons.Outlined.Download,
                onClick = onBackupJson,
                modifier = Modifier.weight(1f),
            )
            CompactActionButton(
                label = stringResource(R.string.settings_btn_restore_json),
                onClick = onRestoreJson,
                modifier = Modifier.weight(1f),
            )
        }
        Button(
            onClick = onExportResalePdf,
            enabled = activeVehicle != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (isPro) R.string.settings_btn_export_pdf_pro else R.string.settings_btn_export_pdf_free,
                ),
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
            Text(stringResource(R.string.settings_btn_clear_cache))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = onOpenPrivacyPolicy) { Text(stringResource(R.string.legal_privacy)) }
            TextButton(onClick = onOpenTermsOfService) { Text(stringResource(R.string.legal_terms)) }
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
    SettingsCard(title = stringResource(R.string.settings_about_title), badge = distributionChannel) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactActionButton(
                label = stringResource(R.string.settings_btn_rate_app),
                icon = Icons.Outlined.StarOutline,
                onClick = onRateApp,
                modifier = Modifier.weight(1f),
            )
            CompactActionButton(
                label = stringResource(R.string.action_share),
                icon = Icons.Outlined.Share,
                onClick = onShareApp,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedButton(
            onClick = onSendFeedback,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.settings_btn_send_feedback))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.settings_version_format,
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE,
                ),
                style = TelemetrySmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onOpenLicenses) { Text(stringResource(R.string.legal_licenses)) }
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
    val context = LocalContext.current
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
                    Text(stringResource(R.string.settings_dev_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(R.string.settings_dev_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.settings_dev_cd_collapse else R.string.settings_dev_cd_expand,
                    ),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_dev_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SegmentedClusterSelector(
                        items = AppTier.entries,
                        selected = currentTier,
                        labelProvider = {
                            context.getString(
                                if (it == AppTier.FREE) {
                                    R.string.settings_tier_free_core
                                } else {
                                    R.string.settings_tier_pro_preview
                                },
                            )
                        },
                        onSelect = onSetPreviewTier,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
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
private fun CompactActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
        )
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
