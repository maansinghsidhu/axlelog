package io.appfactory.axlelog.platform.ocr

import android.graphics.Bitmap
import android.graphics.Color
import androidx.annotation.StringRes
import io.appfactory.axlelog.R
import kotlin.math.roundToInt

data class DemoOcrSample(
    val id: String,
    val title: String,
    val subtitle: String,
    val primaryText: String,
    val secondaryText: String?,
    val isDarkLcd: Boolean,
) {
    @get:StringRes
    val titleRes: Int
        get() = when (id) {
            "subaru_odo" -> R.string.demo_ocr_subaru_title
            "pump_gal" -> R.string.demo_ocr_pump_title
            else -> R.string.demo_ocr_ev_title
        }

    @get:StringRes
    val subtitleRes: Int
        get() = when (id) {
            "subaru_odo" -> R.string.demo_ocr_subaru_sub
            "pump_gal" -> R.string.demo_ocr_pump_sub
            else -> R.string.demo_ocr_ev_sub
        }
}

private data class SevenSegSpec(
    val text: String,
    val startX: Float,
    val topY: Float,
    val digitH: Float,
    val fgColor: Int,
)

private data class PixelPlane(val pixels: IntArray, val width: Int, val height: Int) {
    fun fillRect(x0: Float, y0: Float, x1: Float, y1: Float, color: Int) {
        val left = x0.roundToInt().coerceIn(0, width - 1)
        val right = x1.roundToInt().coerceIn(0, width - 1)
        val top = y0.roundToInt().coerceIn(0, height - 1)
        val bottom = y1.roundToInt().coerceIn(0, height - 1)
        for (y in top..bottom) {
            val rowOff = y * width
            for (x in left..right) {
                pixels[rowOff + x] = color
            }
        }
    }
}

/**
 * Generates realistic high-contrast 7-segment instrument cluster and gas pump LCD bitmaps
 * directly into pixel arrays so both hardware Canvas and Robolectric JVM tests render identical pixels.
 */
object DemoOcrBitmapFactory {
    val samples: List<DemoOcrSample> =
        listOf(
            DemoOcrSample(
                id = "subaru_odo",
                title = "Amber Instrument Odometer",
                subtitle = "66,745 mi · Backlit cluster LCD",
                primaryText = "66745",
                secondaryText = null,
                isDarkLcd = true,
            ),
            DemoOcrSample(
                id = "pump_gal",
                title = "Gas Pump LCD (US Gal)",
                subtitle = "14.82 GAL · $53.94",
                primaryText = "14.82",
                secondaryText = "53.94",
                isDarkLcd = false,
            ),
            DemoOcrSample(
                id = "ev_charger",
                title = "EV Fast Charger Screen",
                subtitle = "48.60 kWh · $19.44",
                primaryText = "48.60",
                secondaryText = "19.44",
                isDarkLcd = true,
            ),
        )

    fun renderSampleBitmap(sample: DemoOcrSample): Bitmap {
        val w = 720
        val h = 300
        val bgColor = if (sample.isDarkLcd) Color.rgb(17, 19, 23) else Color.rgb(225, 229, 220)
        val fgColor = if (sample.isDarkLcd) Color.rgb(245, 168, 24) else Color.rgb(20, 24, 28)
        val plane = PixelPlane(IntArray(w * h) { bgColor }, w, h)

        drawSevenSegString(plane, SevenSegSpec(sample.primaryText, 64f, 48f, 88f, fgColor))
        sample.secondaryText?.let { sec ->
            drawSevenSegString(plane, SevenSegSpec(sec, 64f, 172f, 88f, fgColor))
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(plane.pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun drawSevenSegString(plane: PixelPlane, spec: SevenSegSpec) {
        val digitW = spec.digitH * 0.56f
        val stroke = spec.digitH * 0.13f
        var x = spec.startX
        for (ch in spec.text) {
            if (ch == '.') {
                plane.fillRect(
                    x + 2f,
                    spec.topY + spec.digitH - stroke * 1.2f,
                    x + stroke * 1.3f,
                    spec.topY + spec.digitH,
                    spec.fgColor,
                )
                x += stroke * 2.2f
            } else {
                drawDigitSegments(plane, x, spec.topY, digitW, spec.digitH, stroke, segMask(ch), spec.fgColor)
                x += digitW + spec.digitH * 0.24f
            }
        }
    }

    @Suppress("LongParameterList")
    private fun drawDigitSegments(
        plane: PixelPlane,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        s: Float,
        mask: Int,
        color: Int,
    ) {
        val midY = y + h * 0.5f - s * 0.5f
        val pad = s * 0.35f
        if ((mask and 1) != 0) plane.fillRect(x + pad, y, x + w - pad, y + s, color)
        if ((mask and 2) != 0) plane.fillRect(x + w - s, y + pad, x + w, midY, color)
        if ((mask and 4) != 0) plane.fillRect(x + w - s, midY + s, x + w, y + h - pad, color)
        if ((mask and 8) != 0) plane.fillRect(x + pad, y + h - s, x + w - pad, y + h, color)
        if ((mask and 16) != 0) plane.fillRect(x, midY + s, x + s, y + h - pad, color)
        if ((mask and 32) != 0) plane.fillRect(x, y + pad, x + s, midY, color)
        if ((mask and 64) != 0) plane.fillRect(x + pad, midY, x + w - pad, midY + s, color)
    }

    private fun segMask(ch: Char): Int = when (ch) {
        '0' -> 0b0111111
        '1' -> 0b0000110
        '2' -> 0b1011011
        '3' -> 0b1001111
        '4' -> 0b1100110
        '5' -> 0b1101101
        '6' -> 0b1111101
        '7' -> 0b0000111
        '8' -> 0b1111111
        '9' -> 0b1101111
        else -> 0
    }
}
