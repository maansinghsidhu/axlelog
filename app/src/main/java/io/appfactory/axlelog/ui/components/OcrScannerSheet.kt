package io.appfactory.axlelog.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.axlelog.domain.backup.ImportExportCodec
import io.appfactory.axlelog.domain.model.OcrParseResult
import io.appfactory.axlelog.platform.ocr.DemoOcrBitmapFactory
import io.appfactory.axlelog.ui.theme.TelemetrySmallStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * PRO On-Device Odometer & Gas Pump OCR Capture Modal.
 * Supports live CameraX shutter, Gallery photo import, and built-in Demo LCD Bench.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrScannerSheet(
    isScanning: Boolean,
    lastResult: OcrParseResult?,
    currencyCode: String = "USD",
    onAnalyzeBitmap: (Bitmap) -> Unit,
    onApplyResult: (OcrParseResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var captureError by rememberSaveable { mutableStateOf<String?>(null) }

    val galleryLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                scope.launch {
                    val bmp = loadSubsampledUriBitmap(context, uri)
                    if (bmp != null) {
                        captureError = null
                        previewBitmap = bmp
                        onAnalyzeBitmap(bmp)
                    } else {
                        captureError = "Could not load selected image (unsupported format or exceeds 25 MB)."
                    }
                }
            }
        }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        OcrScannerSheetBody(
            previewBitmap = previewBitmap,
            isScanning = isScanning,
            lastResult = lastResult,
            captureError = captureError,
            currencyCode = currencyCode,
            onCapturedBitmap = { bmp ->
                captureError = null
                previewBitmap = bmp
                onAnalyzeBitmap(bmp)
            },
            onCaptureFailed = { msg -> captureError = msg },
            onPickFromGallery = { galleryLauncher.launch("image/*") },
            onAnalyzeDemo = { sample ->
                scope.launch {
                    captureError = null
                    val bmp = withContext(Dispatchers.Default) { DemoOcrBitmapFactory.renderSampleBitmap(sample) }
                    previewBitmap = bmp
                    onAnalyzeBitmap(bmp)
                }
            },
            onApplyResult = onApplyResult,
            onDismiss = onDismiss,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun OcrScannerSheetBody(
    previewBitmap: Bitmap?,
    isScanning: Boolean,
    lastResult: OcrParseResult?,
    captureError: String?,
    currencyCode: String,
    onCapturedBitmap: (Bitmap) -> Unit,
    onCaptureFailed: (String) -> Unit,
    onPickFromGallery: () -> Unit,
    onAnalyzeDemo: (io.appfactory.axlelog.platform.ocr.DemoOcrSample) -> Unit,
    onApplyResult: (OcrParseResult) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OcrHeaderRow(onDismiss)
        OdometerCameraCaptureCard(
            onCapturedBitmap = onCapturedBitmap,
            onPickFromGallery = onPickFromGallery,
            onCaptureFailed = onCaptureFailed,
        )
        captureError?.let { err ->
            Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        previewBitmap?.let { OcrPreviewImageBox(it) }
        if (isScanning) OcrScanningProgressRow()
        lastResult?.let {
            OcrResultPreviewCard(result = it, currencyCode = currencyCode, onApply = { onApplyResult(it) })
        }
        DemoOcrBenchSection(onAnalyzeDemo = onAnalyzeDemo)
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun OcrHeaderRow(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Odometer & Pump OCR", style = MaterialTheme.typography.headlineSmall)
            Text(
                "100% on-device digit & fuel display extraction",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, contentDescription = "Close OCR scanner")
        }
    }
}

@Composable
private fun OcrPreviewImageBox(bmp: Bitmap) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().height(110.dp),
    ) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Captured odometer or pump image",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(6.dp),
        )
    }
}

@Composable
private fun OcrScanningProgressRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text("Parsing cluster & pump digits…", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DemoOcrBenchSection(onAnalyzeDemo: (io.appfactory.axlelog.platform.ocr.DemoOcrSample) -> Unit) {
    SectionHeaderTag(title = "Demo Cluster & Pump Bench", badge = "INSTANT TEST")
    DemoOcrBitmapFactory.samples.forEach { sample ->
        OutlinedButton(
            onClick = { onAnalyzeDemo(sample) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(sample.title, style = MaterialTheme.typography.labelLarge)
                Text(
                    sample.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun OcrResultPreviewCard(result: OcrParseResult, currencyCode: String, onApply: () -> Unit) {
    val hasAny =
        result.odometerReading != null || result.fuelVolume != null || result.totalCostCents != null
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = result.engineName.ifEmpty { "On-Device OCR" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "${(result.confidence * 100).toInt()}% conf",
                    style = TelemetrySmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            result.odometerReading?.let { Text("Detected Odometer: ${it.toLong()}", style = TelemetrySmallStyle) }
            result.fuelVolume?.let { vol ->
                val unit = result.volumeUnit?.shortLabel ?: "units"
                Text("Detected Volume: ${String.format(Locale.US, "%.2f", vol)} $unit", style = TelemetrySmallStyle)
            }
            result.totalCostCents?.let { cents ->
                Text(
                    "Detected Total: ${ImportExportCodec.formatCurrencyCents(cents.toLong(), currencyCode)}",
                    style = TelemetrySmallStyle,
                )
            }
            if (!hasAny) {
                Text(
                    text = "No clear odometer or pump values parsed. Raw: ${result.rawText.ifBlank { "(none)" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Button(onClick = onApply, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply Extracted Fields")
                }
            }
        }
    }
}

@Composable
private fun OdometerCameraCaptureCard(
    onCapturedBitmap: (Bitmap) -> Unit,
    onPickFromGallery: () -> Unit,
    onCaptureFailed: (String) -> Unit,
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraUnavailable by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
        }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasCameraPermission && !cameraUnavailable) {
                LiveCameraPreviewBlock(
                    onCapturedBitmap = onCapturedBitmap,
                    onPickFromGallery = onPickFromGallery,
                    onCameraError = {
                        cameraUnavailable = true
                        onCaptureFailed("Camera capture failed. Try picking a photo or using the Demo Bench.")
                    },
                    onNotReady = {
                        onCaptureFailed("Camera is still warming up. Wait a moment and try again.")
                    },
                )
            } else {
                Text(
                    text =
                    if (cameraUnavailable) {
                        "Live camera unavailable on this device. Pick a dash/pump photo or use Demo Bench below."
                    } else {
                        "Grant camera access to snap an odometer or gas pump live, or import from gallery."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!hasCameraPermission && !cameraUnavailable) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enable Camera")
                        }
                    }
                    OutlinedButton(onClick = onPickFromGallery, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCameraPreviewBlock(
    onCapturedBitmap: (Bitmap) -> Unit,
    onPickFromGallery: () -> Unit,
    onCameraError: () -> Unit,
    onNotReady: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val ioExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) { onDispose { ioExecutor.shutdown() } }

    Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
        CameraXPreviewHost(
            lifecycleOwner = lifecycleOwner,
            onImageCaptureReady = { imageCapture = it },
            onCameraError = onCameraError,
        )
        Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            shape = MaterialTheme.shapes.extraSmall,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        ) {
            Text(
                text = "ALIGN ODO OR PUMP DIGITS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                captureFrame(context, ioExecutor, imageCapture, onCapturedBitmap, onCameraError, onNotReady)
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Snap & Parse")
        }
        OutlinedButton(onClick = onPickFromGallery, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Pick photo from gallery")
        }
    }
}

@Composable
private fun CameraXPreviewHost(
    lifecycleOwner: LifecycleOwner,
    onImageCaptureReady: (ImageCapture) -> Unit,
    onCameraError: () -> Unit,
) {
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        future.addListener(
            {
                runCatching {
                    val provider = future.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val capture =
                        ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                    onImageCaptureReady(capture)
                }.onFailure { onCameraError() }
            },
            executor,
        )
        onDispose { runCatching { if (future.isDone) future.get().unbindAll() } }
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

@Suppress("LongParameterList")
private fun captureFrame(
    context: Context,
    ioExecutor: ExecutorService,
    capture: ImageCapture?,
    onCapturedBitmap: (Bitmap) -> Unit,
    onError: () -> Unit,
    onNotReady: () -> Unit,
) {
    val activeCapture = capture ?: run {
        onNotReady()
        return
    }
    val tempDir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    val outFile = File(tempDir, "odo-${System.currentTimeMillis()}.jpg")
    val options = ImageCapture.OutputFileOptions.Builder(outFile).build()
    val mainHandler = Handler(Looper.getMainLooper())
    activeCapture.takePicture(
        options,
        ioExecutor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                val bmp =
                    try {
                        decodeFileWithRotation(outFile, maxDim = 1400)
                    } finally {
                        outFile.delete()
                    }
                if (bmp != null) mainHandler.post { onCapturedBitmap(bmp) } else mainHandler.post(onError)
            }

            override fun onError(exception: ImageCaptureException) {
                outFile.delete()
                mainHandler.post(onError)
            }
        },
    )
}

private fun decodeFileWithRotation(file: File, maxDim: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
    val orientation =
        runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val degrees =
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    return when {
        decoded == null -> null
        degrees == 0f -> decoded
        else -> {
            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated !== decoded) decoded.recycle()
            rotated
        }
    }
}

private suspend fun loadSubsampledUriBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val temp = File(context.cacheDir, "pick-${System.currentTimeMillis()}.jpg")
        val inputStream =
            requireNotNull(context.contentResolver.openInputStream(uri)) { "Unable to open image stream." }
        inputStream.use { input ->
            temp.outputStream().use { output ->
                val buffer = ByteArray(8 * 1024)
                var copied = 0L
                val maxBytes = 25L * 1024L * 1024L
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    copied += read
                    require(copied <= maxBytes) { "Image exceeds 25 MB limit." }
                    output.write(buffer, 0, read)
                }
            }
        }
        try {
            decodeFileWithRotation(temp, maxDim = 1400)
        } finally {
            temp.delete()
        }
    }.getOrNull()
}
