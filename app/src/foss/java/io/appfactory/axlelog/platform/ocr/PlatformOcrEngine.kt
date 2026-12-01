package io.appfactory.axlelog.platform.ocr

import android.content.Context
import android.graphics.Bitmap
import io.appfactory.axlelog.domain.model.OcrParseResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 100% open-source offline contrast-enhanced digit & 7-segment LCD recognizer for FOSS builds.
 */
class PlatformOcrEngine(@Suppress("unused") private val context: Context) : OcrEngine {
    override val engineLabel: String = "Local Contrast Digit Parser (FOSS Offline)"

    override suspend fun recognizeOdometerAndPump(bitmap: Bitmap, currentVehicleOdometer: Double?): OcrParseResult =
        withContext(Dispatchers.Default) {
            LocalContrastDigitRecognizer.analyzeBitmap(bitmap, currentVehicleOdometer)
        }
}
