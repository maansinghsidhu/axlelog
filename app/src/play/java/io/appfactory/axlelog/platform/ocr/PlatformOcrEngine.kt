package io.appfactory.axlelog.platform.ocr

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.appfactory.axlelog.domain.model.OcrParseResult
import io.appfactory.axlelog.domain.ocr.OdometerPumpTextParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Play-flavor on-device ML Kit Text Recognition with local contrast-enhanced 7-segment fallback.
 */
class PlatformOcrEngine(@Suppress("unused") private val context: Context) : OcrEngine {
    override val engineLabel: String = "ML Kit Text Recognition + Local 7-Seg Fallback (Play)"

    private val isRobolectric: Boolean =
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun recognizeOdometerAndPump(bitmap: Bitmap, currentVehicleOdometer: Double?): OcrParseResult =
        withContext(Dispatchers.Default) {
            if (!isRobolectric) {
                val mlText = recognizeWithMlKit(bitmap)
                if (!mlText.isNullOrBlank()) {
                    val parsed =
                        OdometerPumpTextParser.parse(
                            rawText = mlText,
                            engineName = "ML Kit Text Recognition (On-Device)",
                            currentVehicleOdometer = currentVehicleOdometer,
                        )
                    if (parsed.odometerReading != null || parsed.fuelVolume != null || parsed.totalCostCents != null) {
                        return@withContext parsed
                    }
                }
            }
            LocalContrastDigitRecognizer.analyzeBitmap(bitmap, currentVehicleOdometer)
        }

    private suspend fun recognizeWithMlKit(bitmap: Bitmap): String? = runCatching {
        suspendCancellableCoroutine<String?> { cont ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
    }.getOrNull()
}
