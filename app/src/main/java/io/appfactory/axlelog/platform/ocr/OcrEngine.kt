package io.appfactory.axlelog.platform.ocr

import android.graphics.Bitmap
import io.appfactory.axlelog.domain.model.OcrParseResult

/**
 * Abstraction for on-device odometer & gas pump display OCR.
 * FOSS uses pure-Kotlin contrast-enhanced local digit recognition (zero GMS/Firebase).
 * Play uses bundled ML Kit Text Recognition with local digit-parser fallback.
 */
interface OcrEngine {
    val engineLabel: String

    suspend fun recognizeOdometerAndPump(bitmap: Bitmap, currentVehicleOdometer: Double? = null): OcrParseResult
}
