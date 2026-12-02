package io.appfactory.axlelog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.ui.theme.LocalClusterColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Compose Canvas tactile tachometer emblem matching AxleLog's
 * Analog Instrument Cluster visual identity.
 */
@Composable
fun AxleLogBrandEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    needleFraction: Float = 0.72f,
) {
    val clusterColors = LocalClusterColors.current
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLow
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.outline

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)
            val outerRadius = (this.size.minDimension / 2f) - 2.dp.toPx()

            // Anodized bezel backing
            drawCircle(color = surfaceBg, radius = outerRadius, center = center)
            drawCircle(
                color = outline,
                radius = outerRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Calibrated outer tick ring (240 degrees)
            val startDeg = 150f
            val sweepDeg = 240f
            val tickOuter = outerRadius - 5.dp.toPx()
            val tickInner = tickOuter - 4.5.dp.toPx()
            for (i in 0..12) {
                val rad = (startDeg + (sweepDeg / 12f) * i) * (PI / 180.0)
                val p1 = Offset(
                    center.x + (cos(rad) * tickInner).toFloat(),
                    center.y + (sin(rad) * tickInner).toFloat(),
                )
                val p2 = Offset(
                    center.x + (cos(rad) * tickOuter).toFloat(),
                    center.y + (sin(rad) * tickOuter).toFloat(),
                )
                drawLine(
                    color = if (i >= 10) clusterColors.cautionRed else clusterColors.dialTick,
                    start = p1,
                    end = p2,
                    strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Track + glowing telemetry arc
            val arcPad = 12.dp.toPx()
            val arcSize = Size(w - arcPad * 2, h - arcPad * 2)
            val topLeft = Offset(arcPad, arcPad)
            val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = clusterColors.gaugeTrack,
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )
            drawArc(
                color = clusterColors.tachAmber,
                startAngle = startDeg,
                sweepAngle = sweepDeg * needleFraction.coerceIn(0.05f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )

            // Precision indicator needle
            val needleRad = (startDeg + sweepDeg * needleFraction.coerceIn(0.05f, 1f)) * (PI / 180.0)
            val needleTip = Offset(
                center.x + (cos(needleRad) * (tickInner - 4.dp.toPx())).toFloat(),
                center.y + (sin(needleRad) * (tickInner - 4.dp.toPx())).toFloat(),
            )
            drawLine(
                color = clusterColors.tachAmber,
                start = center,
                end = needleTip,
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = onSurface, radius = 4.5.dp.toPx(), center = center)
            drawCircle(color = clusterColors.tachAmber, radius = 2.dp.toPx(), center = center)
        }
    }
}
