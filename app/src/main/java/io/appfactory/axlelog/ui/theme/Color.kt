package io.appfactory.axlelog.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Tactile Instrument Cluster Palette — Carbon Dark & Technical-Manual Paper Light
val TachometerAmber = Color(0xFFF59E0B)
val AmberInkLight = Color(0xFFA84B00)
val CautionRedDark = Color(0xFFEF4444)
val CautionRedLight = Color(0xFFB91C1C)
val CobaltTelemetryDark = Color(0xFF3B82F6)
val CobaltTelemetryLight = Color(0xFF2563EB)
val OptimalEmeraldDark = Color(0xFF10B981)
val OptimalEmeraldLight = Color(0xFF047857)

val DarkColorScheme =
    darkColorScheme(
        primary = TachometerAmber,
        onPrimary = Color(0xFF1D1200),
        primaryContainer = Color(0xFF3F2900),
        onPrimaryContainer = Color(0xFFFFDC9E),
        secondary = CobaltTelemetryDark,
        onSecondary = Color(0xFF041B44),
        secondaryContainer = Color(0xFF152E59),
        onSecondaryContainer = Color(0xFFD6E5FF),
        tertiary = OptimalEmeraldDark,
        onTertiary = Color(0xFF002116),
        tertiaryContainer = Color(0xFF064E3B),
        onTertiaryContainer = Color(0xFFA7F3D0),
        error = CautionRedDark,
        onError = Color(0xFF2B0404),
        errorContainer = Color(0xFF5F1111),
        onErrorContainer = Color(0xFFFECACA),
        background = Color(0xFF111317),
        onBackground = Color(0xFFF1F3F5),
        surface = Color(0xFF161920),
        onSurface = Color(0xFFF1F3F5),
        surfaceVariant = Color(0xFF212630),
        onSurfaceVariant = Color(0xFF9CA5B4),
        surfaceContainerLowest = Color(0xFF0C0E12),
        surfaceContainerLow = Color(0xFF1B1F27),
        surfaceContainer = Color(0xFF212630),
        surfaceContainerHigh = Color(0xFF282E3A),
        surfaceContainerHighest = Color(0xFF323948),
        outline = Color(0xFF3A4354),
        outlineVariant = Color(0xFF2A313E),
    )

val LightColorScheme =
    lightColorScheme(
        primary = AmberInkLight,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFDE7C3),
        onPrimaryContainer = Color(0xFF381700),
        secondary = CobaltTelemetryLight,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDBEAFE),
        onSecondaryContainer = Color(0xFF0F275C),
        tertiary = OptimalEmeraldLight,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF064E3B),
        error = CautionRedLight,
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF7F1D1D),
        background = Color(0xFFF6F4EE),
        onBackground = Color(0xFF14171D),
        surface = Color(0xFFF6F4EE),
        onSurface = Color(0xFF14171D),
        surfaceVariant = Color(0xFFE7E3D7),
        onSurfaceVariant = Color(0xFF4B5563),
        surfaceContainerLowest = Color(0xFFFCFBF7),
        surfaceContainerLow = Color(0xFFEFECE3),
        surfaceContainer = Color(0xFFE7E3D7),
        surfaceContainerHigh = Color(0xFFDDD8C9),
        surfaceContainerHighest = Color(0xFFD2CCB9),
        outline = Color(0xFF9E9889),
        outlineVariant = Color(0xFFD5D0C2),
    )

@Immutable
data class ClusterGaugeColors(
    val tachAmber: Color,
    val cobaltTelemetry: Color,
    val cautionRed: Color,
    val optimalEmerald: Color,
    val gaugeTrack: Color,
    val dialTick: Color,
)

val DarkClusterColors =
    ClusterGaugeColors(
        tachAmber = TachometerAmber,
        cobaltTelemetry = CobaltTelemetryDark,
        cautionRed = Color(0xFFF87171),
        optimalEmerald = OptimalEmeraldDark,
        gaugeTrack = Color(0xFF2B3240),
        dialTick = Color(0xFF4B5568),
    )

val LightClusterColors =
    ClusterGaugeColors(
        tachAmber = AmberInkLight,
        cobaltTelemetry = CobaltTelemetryLight,
        cautionRed = CautionRedLight,
        optimalEmerald = OptimalEmeraldLight,
        gaugeTrack = Color(0xFFD5D0C2),
        dialTick = Color(0xFF9E9889),
    )

val LocalClusterColors = staticCompositionLocalOf { DarkClusterColors }
