package io.appfactory.axlelog.platform.ocr

import android.graphics.Bitmap
import android.graphics.Color
import io.appfactory.axlelog.domain.model.OcrParseResult
import io.appfactory.axlelog.domain.ocr.OdometerPumpTextParser
import kotlin.math.max

private data class RectBox(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left + 1
    val height: Int get() = bottom - top + 1
}

private data class BinaryMask(val fg: BooleanArray, val width: Int, val height: Int)

/**
 * 100% open-source, zero-dependency contrast-enhanced local digit & 7-segment parser
 * used in FOSS builds (and as Robolectric/offline fallback in Play builds).
 */
object LocalContrastDigitRecognizer {
    fun analyzeBitmap(bitmap: Bitmap, currentVehicleOdometer: Double? = null): OcrParseResult {
        if (bitmap.isRecycled || bitmap.width <= 4 || bitmap.height <= 4) {
            return OcrParseResult(engineName = "Local Contrast Digit Parser")
        }
        val scaled = scaleToMaxDimension(bitmap, 960)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = buildContrastEnhancedLuma(pixels, w, h)
        val threshold = computeOtsuThreshold(luma)
        val mask = BinaryMask(binarizePolarityAware(luma, threshold, w, h), w, h)
        val rawText =
            findTextLines(mask)
                .mapNotNull { box -> decodeLine(mask, box).takeIf { it.isNotBlank() } }
                .joinToString("\n")

        return OdometerPumpTextParser.parse(
            rawText = rawText,
            engineName = "Local Contrast Digit Parser (FOSS)",
            currentVehicleOdometer = currentVehicleOdometer,
        )
    }
}

private val sevenSegPatterns: Map<Char, Int> =
    mapOf(
        '0' to 0b0111111, '1' to 0b0000110, '2' to 0b1011011, '3' to 0b1001111, '4' to 0b1100110,
        '5' to 0b1101101, '6' to 0b1111101, '7' to 0b0000111, '8' to 0b1111111, '9' to 0b1101111,
    )

private fun scaleToMaxDimension(src: Bitmap, maxDim: Int): Bitmap {
    val largest = max(src.width, src.height)
    return if (largest <= maxDim) {
        src
    } else {
        val scale = maxDim.toFloat() / largest
        val nw = (src.width * scale).toInt().coerceAtLeast(8)
        val nh = (src.height * scale).toInt().coerceAtLeast(8)
        Bitmap.createScaledBitmap(src, nw, nh, true)
    }
}

private fun buildContrastEnhancedLuma(pixels: IntArray, w: Int, h: Int): IntArray {
    val raw = IntArray(w * h)
    var minL = 255
    var maxL = 0
    for (i in pixels.indices) {
        val c = pixels[i]
        val lum = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
        raw[i] = lum
        if (lum < minL) minL = lum
        if (lum > maxL) maxL = lum
    }
    val span = max(1, maxL - minL)
    return IntArray(w * h) { i -> ((raw[i] - minL) * 255) / span }
}

private fun computeOtsuThreshold(luma: IntArray): Int {
    val hist = IntArray(256)
    for (v in luma) hist[v.coerceIn(0, 255)]++
    val total = luma.size
    var sumAll = 0.0
    for (t in 0..255) sumAll += t * hist[t]

    var sumB = 0.0
    var wB = 0
    var maxVar = -1.0
    var bestStart = 128
    var bestEnd = 128
    for (t in 0..255) {
        wB += hist[t]
        val wF = total - wB
        if (wB > 0 && wF > 0) {
            sumB += t * hist[t]
            val mB = sumB / wB
            val mF = (sumAll - sumB) / wF
            val between = wB.toDouble() * wF * (mB - mF) * (mB - mF)
            if (between > maxVar) {
                maxVar = between
                bestStart = t
                bestEnd = t
            } else if (between == maxVar) {
                bestEnd = t
            }
        }
    }
    return (bestStart + bestEnd) / 2
}

private fun binarizePolarityAware(luma: IntArray, threshold: Int, w: Int, h: Int): BooleanArray {
    var borderSum = 0L
    var borderCount = 0
    for (x in 0 until w) {
        borderSum += luma[x] + luma[(h - 1) * w + x]
        borderCount += 2
    }
    for (y in 0 until h) {
        borderSum += luma[y * w] + luma[y * w + (w - 1)]
        borderCount += 2
    }
    val borderMean = (borderSum / max(1, borderCount)).toInt()
    val lightOnDark = borderMean < threshold
    return BooleanArray(luma.size) { i ->
        if (lightOnDark) luma[i] > threshold else luma[i] <= threshold
    }
}

private fun findTextLines(mask: BinaryMask): List<RectBox> {
    val minInkPerRow = max(2, mask.width / 80)
    val activeRows =
        BooleanArray(mask.height) { y ->
            val off = y * mask.width
            (0 until mask.width).count { x -> mask.fg[off + x] } >= minInkPerRow
        }
    return collectRuns(activeRows, minLength = 8).mapNotNull { yr -> horizontalBoundsForBand(mask, yr) }
}

private fun horizontalBoundsForBand(mask: BinaryMask, yr: IntRange): RectBox? {
    val activeCols =
        (0 until mask.width).filter { x ->
            yr.any { y -> mask.fg[y * mask.width + x] }
        }
    return if (activeCols.size > 4) {
        RectBox(activeCols.first(), yr.first, activeCols.last(), yr.last)
    } else {
        null
    }
}

private fun decodeLine(mask: BinaryMask, line: RectBox): String {
    val activeCols =
        BooleanArray(line.width) { dx ->
            val x = line.left + dx
            (line.top..line.bottom).any { y -> mask.fg[y * mask.width + x] }
        }
    val glyphs =
        collectRuns(activeCols, minLength = 1).mapNotNull { xr ->
            val bounds = RectBox(line.left + xr.first, line.top, line.left + xr.last, line.bottom)
            trimVertical(mask, bounds)?.takeIf { it.height >= 4 }
        }
    if (glyphs.isEmpty()) return ""

    val avgCharHeight = glyphs.map { it.height }.sorted()[glyphs.size / 2].toFloat()
    val sb = StringBuilder()
    var prevRight = glyphs.first().left
    for (g in glyphs) {
        if (g.left - prevRight > avgCharHeight * 0.45f && sb.isNotEmpty()) sb.append(' ')
        classifyGlyph(mask, g, line.height)?.let { sb.append(it) }
        prevRight = g.right
    }
    return sb.toString().trim()
}

private fun collectRuns(active: BooleanArray, minLength: Int): List<IntRange> {
    val runs = mutableListOf<IntRange>()
    var start = -1
    for (i in active.indices) {
        if (active[i]) {
            if (start == -1) start = i
        } else if (start != -1) {
            if (i - start >= minLength) runs += start until i
            start = -1
        }
    }
    if (start != -1 && active.size - start >= minLength) runs += start until active.size
    return runs
}

private fun trimVertical(mask: BinaryMask, bounds: RectBox): RectBox? {
    val activeRows =
        (bounds.top..bounds.bottom).filter { y ->
            val off = y * mask.width
            (bounds.left..bounds.right).any { x -> mask.fg[off + x] }
        }
    return if (activeRows.isEmpty()) {
        null
    } else {
        bounds.copy(top = activeRows.first(), bottom = activeRows.last())
    }
}

private fun classifyGlyph(mask: BinaryMask, box: RectBox, lineHeight: Int): Char? {
    val aspect = box.width.toFloat() / max(1, box.height)
    return when {
        box.height <= lineHeight * 0.28f && box.width <= lineHeight * 0.28f && box.bottom >= lineHeight * 0.55f -> '.'
        aspect < 0.34f && box.height >= lineHeight * 0.5f -> '1'
        box.height < lineHeight * 0.4f -> null
        else -> matchSevenSeg(measureSevenSegments(mask, box))
    }
}

private fun matchSevenSeg(segMask: Int): Char? {
    var bestChar = '0'
    var bestDist = Int.MAX_VALUE
    for ((ch, pattern) in sevenSegPatterns) {
        val dist = Integer.bitCount(segMask xor pattern)
        if (dist < bestDist) {
            bestDist = dist
            bestChar = ch
        }
    }
    return if (bestDist <= 2) bestChar else null
}

private fun measureSevenSegments(mask: BinaryMask, box: RectBox): Int {
    fun density(x0: Float, y0: Float, x1: Float, y1: Float): Float {
        val sx = (box.left + (box.width - 1) * x0).toInt().coerceIn(box.left, box.right)
        val ex = (box.left + (box.width - 1) * x1).toInt().coerceIn(sx, box.right)
        val sy = (box.top + (box.height - 1) * y0).toInt().coerceIn(box.top, box.bottom)
        val ey = (box.top + (box.height - 1) * y1).toInt().coerceIn(sy, box.bottom)
        var hit = 0
        var total = 0
        for (y in sy..ey) {
            for (x in sx..ex) {
                if (mask.fg[y * mask.width + x]) hit++
                total++
            }
        }
        return hit.toFloat() / max(1, total)
    }

    val threshold = 0.28f
    var bitmask = 0
    if (density(0.20f, 0.00f, 0.80f, 0.20f) > threshold) bitmask = bitmask or (1 shl 0)
    if (density(0.68f, 0.12f, 1.00f, 0.46f) > threshold) bitmask = bitmask or (1 shl 1)
    if (density(0.68f, 0.54f, 1.00f, 0.88f) > threshold) bitmask = bitmask or (1 shl 2)
    if (density(0.20f, 0.80f, 0.80f, 1.00f) > threshold) bitmask = bitmask or (1 shl 3)
    if (density(0.00f, 0.54f, 0.32f, 0.88f) > threshold) bitmask = bitmask or (1 shl 4)
    if (density(0.00f, 0.12f, 0.32f, 0.46f) > threshold) bitmask = bitmask or (1 shl 5)
    if (density(0.22f, 0.42f, 0.78f, 0.58f) > threshold) bitmask = bitmask or (1 shl 6)
    return bitmask
}
