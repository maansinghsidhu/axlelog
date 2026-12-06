package io.appfactory.axlelog.ui.screens.logbook

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.R
import io.appfactory.axlelog.domain.backup.ImportExportCodec
import io.appfactory.axlelog.domain.model.FuelEconomySegment
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.IntervalStatus
import io.appfactory.axlelog.domain.model.ServiceDueSummary
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.ui.components.SegmentedClusterSelector
import io.appfactory.axlelog.ui.localizedTitle
import io.appfactory.axlelog.ui.screens.cluster.ClusterUiState
import io.appfactory.axlelog.ui.screens.cluster.LogbookTab
import io.appfactory.axlelog.ui.theme.LocalClusterColors
import io.appfactory.axlelog.ui.theme.TelemetrySmallStyle
import java.util.Locale

@Composable
fun LogbookScreen(
    uiState: ClusterUiState,
    onSelectTab: (LogbookTab) -> Unit,
    onAddFuel: () -> Unit,
    onEditFuel: (FuelLog) -> Unit,
    onDeleteFuel: (String) -> Unit,
    onAddService: () -> Unit,
    onEditService: (ServiceLog) -> Unit,
    onDeleteService: (String) -> Unit,
    onAddInterval: () -> Unit,
    onEditInterval: (ServiceIntervalRule) -> Unit,
    onExportResalePdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val vehicle = uiState.activeVehicle
    if (vehicle == null) {
        EmptyVehicleLogbookState(modifier = modifier)
        return
    }

    val segmentsByLogId =
        uiState.telemetry?.fuelSummary?.segments?.associateBy { it.closingLog.id }.orEmpty()
    var pendingDeleteFuelId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteServiceId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LogbookHeaderRow(
            vehicleName = vehicle.name,
            fuelCount = uiState.activeFuelLogs.size,
            serviceCount = uiState.activeServiceLogs.size,
            isPro = uiState.tier == AppTier.PRO,
            onExportResalePdf = onExportResalePdf,
        )

        SegmentedClusterSelector(
            items = LogbookTab.entries,
            selected = uiState.selectedLogbookTab,
            labelProvider = { context.getString(it.labelRes) },
            onSelect = onSelectTab,
        )

        when (uiState.selectedLogbookTab) {
            LogbookTab.FUEL ->
                FuelLogList(
                    vehicle = vehicle,
                    currencyCode = uiState.currencyCode,
                    logs = uiState.activeFuelLogs,
                    segmentsByLogId = segmentsByLogId,
                    onAdd = onAddFuel,
                    onEdit = onEditFuel,
                    onDelete = { pendingDeleteFuelId = it },
                )
            LogbookTab.SERVICES ->
                ServiceLogList(
                    vehicle = vehicle,
                    currencyCode = uiState.currencyCode,
                    logs = uiState.activeServiceLogs,
                    onAdd = onAddService,
                    onEdit = onEditService,
                    onDelete = { pendingDeleteServiceId = it },
                )
            LogbookTab.INTERVALS ->
                IntervalRuleList(
                    vehicle = vehicle,
                    dueSummaries = uiState.telemetry?.dueSummaries.orEmpty(),
                    onAddRule = onAddInterval,
                    onEditRule = onEditInterval,
                )
        }
    }

    LogbookDeleteDialogs(
        pendingDeleteFuelId = pendingDeleteFuelId,
        pendingDeleteServiceId = pendingDeleteServiceId,
        onConfirmFuel = { id ->
            onDeleteFuel(id)
            pendingDeleteFuelId = null
        },
        onDismissFuel = { pendingDeleteFuelId = null },
        onConfirmService = { id ->
            onDeleteService(id)
            pendingDeleteServiceId = null
        },
        onDismissService = { pendingDeleteServiceId = null },
    )
}

@Composable
private fun LogbookHeaderRow(
    vehicleName: String,
    fuelCount: Int,
    serviceCount: Int,
    isPro: Boolean,
    onExportResalePdf: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                vehicleName,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(R.string.logbook_counts_summary, fuelCount, serviceCount),
                style = TelemetrySmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(onClick = onExportResalePdf, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(if (isPro) R.string.logbook_btn_resale_pdf else R.string.logbook_btn_pdf_pro),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun LogbookDeleteDialogs(
    pendingDeleteFuelId: String?,
    pendingDeleteServiceId: String?,
    onConfirmFuel: (String) -> Unit,
    onDismissFuel: () -> Unit,
    onConfirmService: (String) -> Unit,
    onDismissService: () -> Unit,
) {
    pendingDeleteFuelId?.let { id ->
        DeleteLogConfirmDialog(
            title = stringResource(R.string.logbook_delete_fuel_title),
            body = stringResource(R.string.logbook_delete_fuel_body),
            onConfirm = { onConfirmFuel(id) },
            onDismiss = onDismissFuel,
        )
    }

    pendingDeleteServiceId?.let { id ->
        DeleteLogConfirmDialog(
            title = stringResource(R.string.logbook_delete_service_title),
            body = stringResource(R.string.logbook_delete_service_body),
            onConfirm = { onConfirmService(id) },
            onDismiss = onDismissService,
        )
    }
}

@Composable
private fun DeleteLogConfirmDialog(title: String, body: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun EmptyVehicleLogbookState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.logbook_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.logbook_empty_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun FuelLogList(
    vehicle: Vehicle,
    currencyCode: String,
    logs: List<FuelLog>,
    segmentsByLogId: Map<String, FuelEconomySegment>,
    onAdd: () -> Unit,
    onEdit: (FuelLog) -> Unit,
    onDelete: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.logbook_btn_log_fuel))
            }
        }
        if (logs.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.logbook_fuel_empty, vehicle.name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
        items(logs, key = { it.id }) { log ->
            val seg = segmentsByLogId[log.id]
            FuelLedgerCard(
                vehicle = vehicle,
                currencyCode = currencyCode,
                log = log,
                segment = seg,
                onClick = { onEdit(log) },
                onDelete = { onDelete(log.id) },
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun FuelLedgerCard(
    vehicle: Vehicle,
    currencyCode: String,
    log: FuelLog,
    segment: FuelEconomySegment?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val odoUnit = stringResource(vehicle.odometerUnit.shortLabelRes)
    val volUnit = stringResource(log.volumeUnit.shortLabelRes)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${log.odometer.toLong()} $odoUnit",
                        style = TelemetrySmallStyle.copy(fontWeight = FontWeight.Medium),
                    )
                    if (segment != null) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text =
                                "${String.format(Locale.US, "%.1f", segment.economyValue)} " +
                                    stringResource(segment.economyUnit.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else if (!log.fullTank) {
                        Text(
                            text = stringResource(R.string.logbook_badge_partial),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                val costSuffix =
                    log.totalCostCents?.let {
                        " · ${ImportExportCodec.formatCurrencyCents(it.toLong(), currencyCode)}"
                    }.orEmpty()
                Text(
                    text =
                    "${ImportExportCodec.formatIsoDate(log.loggedAtMs)} · " +
                        "${String.format(Locale.US, "%.2f", log.volume)} $volUnit" +
                        costSuffix,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (log.notes.isNotBlank()) {
                    Text(
                        text = log.notes,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.logbook_cd_delete_fuel),
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun ServiceLogList(
    vehicle: Vehicle,
    currencyCode: String,
    logs: List<ServiceLog>,
    onAdd: () -> Unit,
    onEdit: (ServiceLog) -> Unit,
    onDelete: (String) -> Unit,
) {
    val odoUnit = stringResource(vehicle.odometerUnit.shortLabelRes)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.logbook_btn_log_service))
            }
        }
        if (logs.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.logbook_service_empty, vehicle.name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
        items(logs, key = { it.id }) { log ->
            Surface(
                onClick = { onEdit(log) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${stringResource(log.serviceType.shortBadgeRes)} · ${log.title}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        val costSuffix =
                            log.costCents?.let {
                                " · ${ImportExportCodec.formatCurrencyCents(it.toLong(), currencyCode)}"
                            }.orEmpty()
                        Text(
                            text =
                            "${ImportExportCodec.formatIsoDate(log.servicedAtMs)} · " +
                                "${log.odometer.toLong()} $odoUnit$costSuffix",
                            style = TelemetrySmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        log.nextDueOdometer?.let { due ->
                            Text(
                                text = stringResource(R.string.logbook_next_due_at, due.toLong(), odoUnit),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    IconButton(onClick = { onDelete(log.id) }) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.logbook_cd_delete_service),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntervalRuleList(
    vehicle: Vehicle,
    dueSummaries: List<ServiceDueSummary>,
    onAddRule: () -> Unit,
    onEditRule: (ServiceIntervalRule) -> Unit,
) {
    val context = LocalContext.current
    val clusterColors = LocalClusterColors.current
    val odoUnit = stringResource(vehicle.odometerUnit.shortLabelRes)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            OutlinedButton(onClick = onAddRule, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.logbook_btn_add_interval))
            }
        }
        items(dueSummaries, key = { it.rule.id }) { summary ->
            val barColor =
                when (summary.status) {
                    IntervalStatus.OVERDUE -> clusterColors.cautionRed
                    IntervalStatus.DUE_SOON -> clusterColors.tachAmber
                    IntervalStatus.OK -> clusterColors.cobaltTelemetry
                }
            Surface(
                onClick = { onEditRule(summary.rule) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = summary.rule.localizedTitle(),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = summary.formatCountdown(context, vehicle.odometerUnit),
                            style = TelemetrySmallStyle,
                            color = barColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { summary.wearRatio.coerceIn(0.02f, 1.0f) },
                        color = barColor,
                        trackColor = clusterColors.gaugeTrack,
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                    )
                    val spanDesc =
                        listOfNotNull(
                            summary.rule.intervalDistance?.let {
                                stringResource(R.string.logbook_interval_every_dist, it.toInt(), odoUnit)
                            },
                            summary.rule.intervalMonths?.let {
                                stringResource(R.string.logbook_interval_every_months, it)
                            },
                        ).joinToString(" · ")
                    Text(
                        text = spanDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
