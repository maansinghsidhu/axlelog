package io.appfactory.axlelog.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.R
import io.appfactory.axlelog.domain.guide.GuideSeverity
import io.appfactory.axlelog.domain.guide.WarningSymbolKind
import io.appfactory.axlelog.domain.model.EconomyAnomaly
import io.appfactory.axlelog.domain.model.FuelEconomySegment
import io.appfactory.axlelog.domain.model.IntervalStatus
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.ServiceDueSummary
import io.appfactory.axlelog.ui.localizedTitle
import io.appfactory.axlelog.ui.theme.ClusterGaugeColors
import io.appfactory.axlelog.ui.theme.LocalClusterColors
import io.appfactory.axlelog.ui.theme.OdometerHeroStyle
import io.appfactory.axlelog.ui.theme.TelemetrySmallStyle
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom Canvas 240-degree RPM-style service wear dial with calibrated outer tick marks,
 * smooth spring sweep, and tabular remaining distance/days readout.
 */
@Composable
fun ServiceWearGaugeArc(
    summary: ServiceDueSummary,
    odometerUnit: OdometerUnit,
    modifier: Modifier = Modifier,
    size: Dp = 124.dp,
) {
    val context = LocalContext.current
    val clusterColors = LocalClusterColors.current
    val animatedSweep by animateFloatAsState(
        targetValue = summary.wearRatio.coerceIn(0.04f, 1.0f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "wearSweep",
    )
    val arcColor = resolveWearColor(summary.status, clusterColors)
    val centerValue = resolveCenterLabel(summary)
    val subUnit = resolveSubUnitLabel(summary, odometerUnit)
    val borderColor =
        if (summary.status == IntervalStatus.OVERDUE) {
            arcColor.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }

    val largeFont = LocalDensity.current.fontScale > 1.25f
    val ringSize = if (largeFont && size == 124.dp) 140.dp else size
    val countdownText = summary.formatCountdown(context, odometerUnit)
    val ruleTitle = summary.rule.localizedTitle()
    val a11yDesc = stringResource(R.string.gauge_cd, ruleTitle, countdownText)

    Surface(
        modifier =
        modifier.semantics(mergeDescendants = true) {
            contentDescription = a11yDesc
        },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawWearDial(animatedSweep, arcColor, clusterColors)
                }
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = centerValue,
                        style = TelemetrySmallStyle.copy(fontWeight = FontWeight.Medium),
                        color = arcColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subUnit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(summary.rule.serviceType.shortBadgeRes),
                style = MaterialTheme.typography.labelMedium,
                color = arcColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = ruleTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun resolveWearColor(status: IntervalStatus, colors: ClusterGaugeColors): Color = when (status) {
    IntervalStatus.OVERDUE -> colors.cautionRed
    IntervalStatus.DUE_SOON -> colors.tachAmber
    IntervalStatus.OK -> colors.cobaltTelemetry
}

@Composable
private fun resolveCenterLabel(summary: ServiceDueSummary): String = when {
    summary.remainingDistance != null && summary.remainingDistance <= 0.0 -> stringResource(R.string.gauge_due)
    summary.remainingDays != null && summary.remainingDays <= 0L -> stringResource(R.string.gauge_due)
    summary.remainingDistance != null -> "${summary.remainingDistance.toInt()}"
    summary.remainingDays != null -> "${summary.remainingDays}"
    else -> stringResource(R.string.gauge_ok)
}

@Composable
private fun resolveSubUnitLabel(summary: ServiceDueSummary, unit: OdometerUnit): String = when {
    summary.status == IntervalStatus.OVERDUE -> stringResource(R.string.gauge_overdue)
    summary.remainingDistance != null -> stringResource(R.string.gauge_unit_left, stringResource(unit.shortLabelRes))
    else -> stringResource(R.string.gauge_days_left)
}

private fun DrawScope.drawWearDial(sweepFraction: Float, arcColor: Color, clusterColors: ClusterGaugeColors) {
    val strokePx = 9.dp.toPx()
    val pad = strokePx + 6.dp.toPx()
    val arcSize = Size(this.size.width - pad * 2, this.size.height - pad * 2)
    val topLeft = Offset(pad, pad)
    val startAngle = 150f
    val maxSweep = 240f
    val center = Offset(this.size.width / 2f, this.size.height / 2f)
    val tickOuter = (this.size.minDimension / 2f) - 1.dp.toPx()
    val tickInner = tickOuter - 4.5.dp.toPx()

    for (i in 0..12) {
        val rad = (startAngle + (maxSweep / 12f) * i) * (PI / 180.0)
        val p1 = Offset(center.x + (cos(rad) * tickInner).toFloat(), center.y + (sin(rad) * tickInner).toFloat())
        val p2 = Offset(center.x + (cos(rad) * tickOuter).toFloat(), center.y + (sin(rad) * tickOuter).toFloat())
        drawLine(
            color = if (i >= 10) clusterColors.cautionRed.copy(alpha = 0.7f) else clusterColors.dialTick,
            start = p1,
            end = p2,
            strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    drawArc(
        color = clusterColors.gaugeTrack,
        startAngle = startAngle,
        sweepAngle = maxSweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
    )
    drawArc(
        color = arcColor,
        startAngle = startAngle,
        sweepAngle = maxSweep * sweepFraction,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
    )

    val tipRad = (startAngle + maxSweep * sweepFraction) * (PI / 180.0)
    val arcRadius = arcSize.width / 2f
    val tipPos =
        Offset(
            center.x + (cos(tipRad) * arcRadius).toFloat(),
            center.y + (sin(tipRad) * arcRadius).toFloat(),
        )
    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = tipPos)
}

/**
 * Mechanical odometer drum display with animated vertical numeric roll and tabular spacing.
 */
@Composable
fun OdometerDrumDisplay(odometer: Double, unit: OdometerUnit, modifier: Modifier = Modifier) {
    val formatted = NumberFormat.getIntegerInstance(Locale.US).format(odometer.toLong())
    val unitLabel = stringResource(unit.shortLabelRes)
    val a11yDesc = stringResource(R.string.odometer_cd, formatted, unitLabel)
    Surface(
        modifier =
        modifier.semantics(mergeDescendants = true) {
            contentDescription = a11yDesc
        },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AnimatedContent(
                targetState = formatted,
                transitionSpec = {
                    (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { it / 2 } + fadeOut())
                },
                label = "odometerRoll",
                modifier = Modifier.weight(1f, fill = false),
            ) { valueText ->
                Text(
                    text = valueText,
                    style = OdometerHeroStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = unitLabel.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }
}

/**
 * Custom Compose Canvas telemetry chart rendering fuel/EV efficiency across fill-up segments,
 * rolling baseline band, and caution-red anomaly markers.
 */
@Composable
fun FuelEconomyTelemetryChart(
    segments: List<FuelEconomySegment>,
    anomalies: List<EconomyAnomaly>,
    baselineValue: Double?,
    modifier: Modifier = Modifier,
) {
    val clusterColors = LocalClusterColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val anomalyIds = anomalies.map { it.segment.closingLog.id }.toSet()

    if (segments.size < 2) {
        Box(
            modifier =
            modifier
                .fillMaxWidth()
                .height(110.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.chart_need_more_fills),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp),
            )
        }
        return
    }

    val desc = stringResource(R.string.chart_cd, segments.size, anomalies.size)
    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(140.dp)
            .semantics { contentDescription = desc },
    ) {
        drawTelemetrySeries(segments, anomalyIds, baselineValue, gridColor, clusterColors)
    }
}

private fun DrawScope.drawTelemetrySeries(
    segments: List<FuelEconomySegment>,
    anomalyIds: Set<String>,
    baselineValue: Double?,
    gridColor: Color,
    clusterColors: ClusterGaugeColors,
) {
    val values = segments.map { it.economyValue }
    val minVal = min(values.min(), baselineValue ?: values.min()) * 0.90
    val maxVal = max(values.max(), baselineValue ?: values.max()) * 1.08
    val span = max(0.5, maxVal - minVal)

    val padH = 14.dp.toPx()
    val padV = 16.dp.toPx()
    val chartW = size.width - padH * 2
    val chartH = size.height - padV * 2

    for (i in 0..2) {
        val y = padV + (chartH / 2f) * i
        drawLine(gridColor, Offset(padH, y), Offset(size.width - padH, y), strokeWidth = 1.dp.toPx())
    }

    baselineValue?.let { base ->
        val baseY = padV + chartH - (((base - minVal) / span).toFloat() * chartH)
        drawLine(
            color = clusterColors.optimalEmerald.copy(alpha = 0.75f),
            start = Offset(padH, baseY),
            end = Offset(size.width - padH, baseY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
    }

    val points =
        segments.mapIndexed { idx, seg ->
            val x = padH + (idx.toFloat() / max(1, segments.lastIndex)) * chartW
            val y = padV + chartH - (((seg.economyValue - minVal) / span).toFloat() * chartH)
            Offset(x, y)
        }

    val path = Path()
    points.forEachIndexed { idx, pt -> if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y) }
    drawPath(
        path = path,
        color = clusterColors.cobaltTelemetry,
        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    points.forEachIndexed { idx, pt ->
        val isAnomaly = segments[idx].closingLog.id in anomalyIds
        val dotColor = if (isAnomaly) clusterColors.cautionRed else clusterColors.tachAmber
        if (isAnomaly) {
            drawCircle(clusterColors.cautionRed.copy(alpha = 0.28f), radius = 9.dp.toPx(), center = pt)
        }
        drawCircle(color = dotColor, radius = 4.2.dp.toPx(), center = pt)
    }
}

/**
 * Custom Canvas vector telltale badge matching real automotive dashboard indicator symbols.
 */
@Composable
fun WarningLightBadgeCanvas(kind: WarningSymbolKind, severity: GuideSeverity, modifier: Modifier = Modifier) {
    val clusterColors = LocalClusterColors.current
    val tint =
        when (severity) {
            GuideSeverity.CRITICAL_STOP -> clusterColors.cautionRed
            GuideSeverity.CAUTION_SERVICE -> clusterColors.tachAmber
            GuideSeverity.INFO -> clusterColors.cobaltTelemetry
        }
    Surface(
        modifier = modifier.size(44.dp),
        shape = MaterialTheme.shapes.small,
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(9.dp)) {
            drawWarningSymbol(kind, tint)
        }
    }
}

private fun DrawScope.drawWarningSymbol(kind: WarningSymbolKind, tint: Color) {
    val w = size.width
    val h = size.height
    val sw = 2.dp.toPx()
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (kind) {
        WarningSymbolKind.OIL_CAN -> {
            drawRoundRect(tint, Offset(w * 0.18f, h * 0.44f), Size(w * 0.52f, h * 0.32f), CornerRadius(3f, 3f), stroke)
            drawLine(tint, Offset(w * 0.70f, h * 0.52f), Offset(w * 0.90f, h * 0.36f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.36f, h * 0.32f), Offset(w * 0.52f, h * 0.32f), sw, StrokeCap.Round)
            drawCircle(tint, radius = 2.5.dp.toPx(), center = Offset(w * 0.90f, h * 0.66f))
        }
        WarningSymbolKind.BATTERY_ALT -> {
            drawRoundRect(tint, Offset(w * 0.12f, h * 0.28f), Size(w * 0.76f, h * 0.54f), CornerRadius(3f, 3f), stroke)
            drawLine(tint, Offset(w * 0.24f, h * 0.18f), Offset(w * 0.36f, h * 0.18f), sw)
            drawLine(tint, Offset(w * 0.64f, h * 0.18f), Offset(w * 0.76f, h * 0.18f), sw)
            drawLine(tint, Offset(w * 0.26f, h * 0.55f), Offset(w * 0.40f, h * 0.55f), sw)
            drawLine(tint, Offset(w * 0.60f, h * 0.55f), Offset(w * 0.74f, h * 0.55f), sw)
            drawLine(tint, Offset(w * 0.67f, h * 0.46f), Offset(w * 0.67f, h * 0.64f), sw)
        }
        WarningSymbolKind.BRAKE_EXCLAMATION, WarningSymbolKind.ABS_RING -> {
            drawCircle(tint, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
            drawArc(tint, -55f, 110f, false, Offset(w * 0.06f, h * 0.06f), Size(w * 0.88f, h * 0.88f), style = stroke)
            drawArc(tint, 125f, 110f, false, Offset(w * 0.06f, h * 0.06f), Size(w * 0.88f, h * 0.88f), style = stroke)
            drawLine(tint, Offset(w * 0.5f, h * 0.33f), Offset(w * 0.5f, h * 0.56f), sw, StrokeCap.Round)
            drawCircle(tint, radius = 1.6.dp.toPx(), center = Offset(w * 0.5f, h * 0.68f))
        }
        WarningSymbolKind.COOLANT_TEMP -> {
            drawLine(tint, Offset(w * 0.5f, h * 0.16f), Offset(w * 0.5f, h * 0.64f), sw * 1.1f, StrokeCap.Round)
            drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.70f))
            drawLine(tint, Offset(w * 0.15f, h * 0.86f), Offset(w * 0.85f, h * 0.86f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.5f, h * 0.30f), Offset(w * 0.68f, h * 0.30f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.5f, h * 0.45f), Offset(w * 0.68f, h * 0.45f), sw, StrokeCap.Round)
        }
        else -> {
            val p =
                Path().apply {
                    moveTo(w * 0.5f, h * 0.14f)
                    lineTo(w * 0.88f, h * 0.84f)
                    lineTo(w * 0.12f, h * 0.84f)
                    close()
                }
            drawPath(p, color = tint, style = stroke)
            drawLine(tint, Offset(w * 0.5f, h * 0.38f), Offset(w * 0.5f, h * 0.62f), sw, StrokeCap.Round)
            drawCircle(tint, radius = 1.6.dp.toPx(), center = Offset(w * 0.5f, h * 0.73f))
        }
    }
}
