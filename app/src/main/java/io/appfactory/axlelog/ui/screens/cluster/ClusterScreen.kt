package io.appfactory.axlelog.ui.screens.cluster

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.domain.backup.ImportExportCodec
import io.appfactory.axlelog.domain.model.EconomyAnomaly
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VehicleTelemetrySnapshot
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.ui.components.FuelEconomyTelemetryChart
import io.appfactory.axlelog.ui.components.OdometerDrumDisplay
import io.appfactory.axlelog.ui.components.SectionHeaderTag
import io.appfactory.axlelog.ui.components.ServiceWearGaugeArc
import io.appfactory.axlelog.ui.theme.LocalClusterColors
import io.appfactory.axlelog.ui.theme.TelemetryMetricStyle
import io.appfactory.axlelog.ui.theme.TelemetrySmallStyle
import java.util.Locale

@Composable
fun ClusterScreen(
    uiState: ClusterUiState,
    onSelectVehicle: (String) -> Unit,
    onAddVehicle: () -> Unit,
    onLoadSampleGarage: () -> Unit,
    onLogFuel: () -> Unit,
    onOpenOcrScanner: () -> Unit,
    onLogService: () -> Unit,
    onEditFuel: (FuelLog) -> Unit,
    onEditService: (ServiceLog) -> Unit,
    onOpenProPreview: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = uiState.activeVehicle
    val telemetry = uiState.telemetry

    if (active == null || telemetry == null) {
        EmptyGarageLanding(onAddVehicle = onAddVehicle, onLoadSampleGarage = onLoadSampleGarage, modifier = modifier)
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            VehicleSwitcherBar(uiState.vehicles, active.id, onSelectVehicle, onAddVehicle)
        }
        item {
            HeroClusterCard(telemetry, uiState.currencyCode, onLogFuel, onOpenOcrScanner, onLogService)
        }
        item {
            SectionHeaderTag(title = "Service-Wear Gauges", badge = "${telemetry.dueSummaries.size} TRACKED")
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(telemetry.dueSummaries, key = { it.rule.id }) { summary ->
                    ServiceWearGaugeArc(
                        summary = summary,
                        odometerUnit = active.odometerUnit,
                        modifier = Modifier.widthIn(min = 148.dp, max = 168.dp).clickable { onLogService() },
                    )
                }
            }
        }
        item {
            PredictiveClusterCard(
                snapshot = telemetry,
                isPro = uiState.tier == AppTier.PRO,
                onOpenProPreview = { onOpenProPreview("Predictive Service & Economy Anomaly Engine") },
            )
        }
        item {
            RecentActivitySection(
                vehicle = active,
                currencyCode = uiState.currencyCode,
                fuelLogs = uiState.activeFuelLogs.take(4),
                serviceLogs = uiState.activeServiceLogs.take(4),
                onEditFuel = onEditFuel,
                onEditService = onEditService,
            )
        }
    }
}

@Composable
private fun EmptyGarageLanding(
    onAddVehicle: () -> Unit,
    onLoadSampleGarage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
                Text(text = "AxleLog Garage Cluster", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text =
                    "Track fuel economy, service countdowns, VIN decoding, and OBD-II fault guides " +
                        "100% offline with zero ads or accounts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onAddVehicle, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                    Icon(Icons.Outlined.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Your First Vehicle")
                }
                OutlinedButton(onClick = onLoadSampleGarage, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Load Demo Garage (Outback + EV)")
                }
            }
        }
    }
}

@Composable
private fun VehicleSwitcherBar(
    vehicles: List<Vehicle>,
    activeId: String,
    onSelect: (String) -> Unit,
    onAddVehicle: () -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(vehicles, key = { it.id }) { vehicle ->
            FilterChip(
                selected = vehicle.id == activeId,
                onClick = { onSelect(vehicle.id) },
                label = { Text(vehicle.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = {
                    Icon(Icons.Outlined.DirectionsCar, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
        item {
            OutlinedButton(
                onClick = onAddVehicle,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Vehicle")
            }
        }
    }
}

@Composable
private fun HeroClusterCard(
    snapshot: VehicleTelemetrySnapshot,
    currencyCode: String,
    onLogFuel: () -> Unit,
    onOpenOcrScanner: () -> Unit,
    onLogService: () -> Unit,
) {
    val v = snapshot.vehicle
    val fuel = snapshot.fuelSummary
    val avgEco = fuel.averageEconomy?.let { String.format(Locale.US, "%.1f", it) } ?: "—"
    val costPerDist =
        fuel.costPerDistanceCents?.let { cents ->
            "$currencyCode ${String.format(Locale.US, "%.2f", cents / 100.0)}/${v.odometerUnit.shortLabel}"
        } ?: "—"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HeroClusterHeader(snapshot)
            OdometerDrumDisplay(odometer = v.currentOdometer, unit = v.odometerUnit, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryKpiBox(label = fuel.economyUnit.label, value = avgEco, modifier = Modifier.weight(1f))
                TelemetryKpiBox(
                    label = "Fuel Cost / ${v.odometerUnit.shortLabel}",
                    value = costPerDist,
                    modifier = Modifier.weight(1f),
                )
            }
            HeroClusterActions(onLogFuel, onOpenOcrScanner, onLogService)
        }
    }
}

@Composable
private fun HeroClusterHeader(snapshot: VehicleTelemetrySnapshot) {
    val v = snapshot.vehicle
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(v.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${v.fuelType.label} · ${v.vehicleType.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        snapshot.highestUrgencyDue?.let { due ->
            Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    text = due.formatCountdown(v.odometerUnit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroClusterActions(onLogFuel: () -> Unit, onOpenOcrScanner: () -> Unit, onLogService: () -> Unit) {
    val compactPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
    val stackPrimaryButtons = LocalDensity.current.fontScale > 1.25f
    if (stackPrimaryButtons) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FuelActionButton(onLogFuel, compactPadding, Modifier.weight(1f).heightIn(min = 48.dp))
                OcrActionButton(onOpenOcrScanner)
            }
            ServiceActionButton(onLogService, compactPadding, Modifier.fillMaxWidth().heightIn(min = 48.dp))
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FuelActionButton(onLogFuel, compactPadding, Modifier.weight(1f).heightIn(min = 48.dp))
            OcrActionButton(onOpenOcrScanner)
            ServiceActionButton(onLogService, compactPadding, Modifier.weight(1f).heightIn(min = 48.dp))
        }
    }
}

@Composable
private fun FuelActionButton(onClick: () -> Unit, contentPadding: PaddingValues, modifier: Modifier) {
    Button(onClick = onClick, modifier = modifier, contentPadding = contentPadding) {
        Icon(Icons.Outlined.LocalGasStation, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("+ Fill-Up", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun OcrActionButton(onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Icon(
            Icons.Outlined.CameraAlt,
            contentDescription = "Scan odometer or pump",
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ServiceActionButton(onClick: () -> Unit, contentPadding: PaddingValues, modifier: Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = contentPadding,
        colors =
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ),
    ) {
        Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("+ Service", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TelemetryKpiBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = TelemetryMetricStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PredictiveClusterCard(snapshot: VehicleTelemetrySnapshot, isPro: Boolean, onOpenProPreview: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeaderTag(title = "Predictive Telemetry & Anomaly Radar", badge = if (isPro) "PRO ACTIVE" else "PRO")
            if (!isPro) {
                Text(
                    text =
                    "Unlock Pro Preview in Settings to chart rolling economy baselines, detect >=15% fuel drops, " +
                        "and forecast upcoming service calendar dates from your daily driving velocity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onOpenProPreview, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Preview Predictive Analytics")
                }
            } else {
                PredictiveProContent(snapshot)
            }
        }
    }
}

@Composable
private fun PredictiveProContent(snapshot: VehicleTelemetrySnapshot) {
    val vel = snapshot.velocityEstimate
    Text(
        text =
        "Driving pace: ${String.format(Locale.US, "%.1f", vel.distancePerDay)} " +
            "${snapshot.vehicle.odometerUnit.shortLabel}/day (${vel.confidence.name} confidence)",
        style = TelemetrySmallStyle,
        color = MaterialTheme.colorScheme.secondary,
    )
    FuelEconomyTelemetryChart(
        segments = snapshot.fuelSummary.segments,
        anomalies = snapshot.anomalies,
        baselineValue = snapshot.fuelSummary.averageEconomy,
    )
    snapshot.anomalies.firstOrNull()?.let { EconomyAnomalyAlertBox(it) }
    val topForecast = snapshot.predictiveForecasts.firstOrNull { it.projectedDueDateMs != null }
    topForecast?.let { fc ->
        val dateStr = ImportExportCodec.formatIsoDate(fc.projectedDueDateMs!!)
        Text(
            text = "Next forecast: ${fc.dueSummary.rule.title} projected around $dateStr",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EconomyAnomalyAlertBox(anomaly: EconomyAnomaly) {
    val red = LocalClusterColors.current.cautionRed
    Surface(
        shape = MaterialTheme.shapes.small,
        color = red.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, red.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = "Fuel economy anomaly", tint = red)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text =
                    "Economy Drop: -${anomaly.percentDrop.toInt()}% vs baseline " +
                        "(${String.format(Locale.US, "%.1f", anomaly.segment.economyValue)} " +
                        "${anomaly.segment.economyUnit.label})",
                    style = MaterialTheme.typography.labelLarge,
                    color = red,
                )
                Text(
                    text = "Check: ${anomaly.suspectedCauses.take(2).joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun RecentActivitySection(
    vehicle: Vehicle,
    currencyCode: String,
    fuelLogs: List<FuelLog>,
    serviceLogs: List<ServiceLog>,
    onEditFuel: (FuelLog) -> Unit,
    onEditService: (ServiceLog) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeaderTag(title = "Recent Logbook Entries")
        if (fuelLogs.isEmpty() && serviceLogs.isEmpty()) {
            Text(
                text = "Tap + Fill-Up or + Service above to start your verified odometer trail.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        val combined =
            (
                fuelLogs.map { it.loggedAtMs to EitherLog.Fuel(it) } +
                    serviceLogs.map { it.servicedAtMs to EitherLog.Service(it) }
                )
                .sortedByDescending { it.first }
                .take(6)

        combined.forEach { (_, entry) ->
            when (entry) {
                is EitherLog.Fuel -> {
                    val f = entry.log
                    val volTxt = "${String.format(Locale.US, "%.2f", f.volume)} ${f.volumeUnit.shortLabel}"
                    val costTxt =
                        f.totalCostCents?.let {
                            " · ${ImportExportCodec.formatCurrencyCents(it.toLong(), currencyCode)}"
                        }.orEmpty()
                    ActivityTile(
                        badge = "FUEL",
                        title = "$volTxt @ ${f.odometer.toLong()} ${vehicle.odometerUnit.shortLabel}",
                        subtitle = "${ImportExportCodec.formatIsoDate(f.loggedAtMs)}$costTxt",
                        onClick = { onEditFuel(f) },
                    )
                }
                is EitherLog.Service -> {
                    val s = entry.log
                    val costTxt =
                        s.costCents?.let {
                            " · ${ImportExportCodec.formatCurrencyCents(it.toLong(), currencyCode)}"
                        }.orEmpty()
                    ActivityTile(
                        badge = s.serviceType.shortBadge,
                        title = s.title,
                        subtitle =
                        "${ImportExportCodec.formatIsoDate(s.servicedAtMs)} · " +
                            "${s.odometer.toLong()} ${vehicle.odometerUnit.shortLabel}$costTxt",
                        onClick = { onEditService(s) },
                    )
                }
            }
        }
    }
}

private sealed interface EitherLog {
    data class Fuel(val log: FuelLog) : EitherLog

    data class Service(val log: ServiceLog) : EitherLog
}

@Composable
private fun ActivityTile(badge: String, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = TelemetrySmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
