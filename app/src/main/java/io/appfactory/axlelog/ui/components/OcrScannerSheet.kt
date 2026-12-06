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
import androidx.activity.compose.ManagedActivityResultLauncher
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.axlelog.R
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
    var previewPath by rememberSaveable { mutableStateOf<String?>(null) }
    var captureError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(previewPath) {
        val path = previewPath
        if (previewBitmap == null && path != null) {
            previewBitmap = loadOcrPreviewBitmap(path)
        }
    }

    val handleBitmapReady: (Bitmap) -> Unit = { bmp ->
        captureError = null
        previewBitmap = bmp
        onAnalyzeBitmap(bmp)
        scope.launch {
            previewPath = saveOcrPreviewBitmap(context, bmp)
        }
    }

    val galleryLauncher =
        rememberOcrGalleryLauncher(
            context = context,
            onBitmapReady = handleBitmapReady,
            onError = { captureError = it },
        )

    val dismissWithCleanup: () -> Unit = {
        deleteOcrPreviewFile(previewPath)
        previewPath = null
        onDismiss()
    }

    val applyWithCleanup: (OcrParseResult) -> Unit = { result ->
        deleteOcrPreviewFile(previewPath)
        previewPath = null
        onApplyResult(result)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = dismissWithCleanup,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        OcrScannerSheetBody(
            previewBitmap = previewBitmap,
            isScanning = isScanning,
            lastResult = lastResult,
            captureError = captureError,
            currencyCode = currencyCode,
            onCapturedBitmap = handleBitmapReady,
            onCaptureFailed = { msg -> captureError = msg },
            onPickFromGallery = { galleryLauncher.launch("image/*") },
            onAnalyzeDemo = { sample ->
                scope.launch {
                    val bmp = withContext(Dispatchers.Default) { DemoOcrBitmapFactory.renderSampleBitmap(sample) }
                    handleBitmapReady(bmp)
                }
            },
            onApplyResult = applyWithCleanup,
            onDismiss = dismissWithCleanup,
        )
    }
}

@Composable
private fun rememberOcrGalleryLauncher(
    context: Context,
    onBitmapReady: (Bitmap) -> Unit,
    onError: (String) -> Unit,
): ManagedActivityResultLauncher<String, Uri?> {
    val scope = rememberCoroutineScope()
    return rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = loadSubsampledUriBitmap(context, uri)
                if (bmp != null) {
                    onBitmapReady(bmp)
                } else {
                    onError(context.getString(R.string.ocr_err_load_image))
                }
            }
        }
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
            Text(stringResource(R.string.ocr_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.ocr_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.ocr_cd_close))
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
            contentDescription = stringResource(R.string.ocr_cd_preview),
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
        Text(stringResource(R.string.ocr_scanning_msg), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DemoOcrBenchSection(onAnalyzeDemo: (io.appfactory.axlelog.platform.ocr.DemoOcrSample) -> Unit) {
    SectionHeaderTag(
        title = stringResource(R.string.ocr_bench_title),
        badge = stringResource(R.string.ocr_bench_badge),
    )
    DemoOcrBitmapFactory.samples.forEach { sample ->
        OutlinedButton(
            onClick = { onAnalyzeDemo(sample) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(sample.titleRes), style = MaterialTheme.typography.labelLarge)
                Text(
                    stringResource(sample.subtitleRes),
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
                val engineLabel =
                    when {
                        result.engineName.contains("Local Contrast") -> stringResource(R.string.ocr_engine_foss)
                        result.engineName.isNotEmpty() -> result.engineName
                        else -> stringResource(R.string.ocr_engine_fallback)
                    }
                Text(
                    text = engineLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.ocr_confidence_format, (result.confidence * 100).toInt()),
                    style = TelemetrySmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            result.odometerReading?.let {
                Text(stringResource(R.string.ocr_detected_odo, it.toLong()), style = TelemetrySmallStyle)
            }
            result.fuelVolume?.let { vol ->
                val unit = result.volumeUnit?.let { stringResource(it.shortLabelRes) }
                    ?: stringResource(R.string.ocr_unit_fallback)
                Text(
                    stringResource(R.string.ocr_detected_vol, String.format(Locale.US, "%.2f", vol), unit),
                    style = TelemetrySmallStyle,
                )
            }
            result.totalCostCents?.let { cents ->
                Text(
                    stringResource(
                        R.string.ocr_detected_total,
                        ImportExportCodec.formatCurrencyCents(cents.toLong(), currencyCode),
                    ),
                    style = TelemetrySmallStyle,
                )
            }
            if (!hasAny) {
                Text(
                    text = stringResource(
                        R.string.ocr_no_clear_values,
                        result.rawText.ifBlank { stringResource(R.string.ocr_raw_none) },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Button(onClick = onApply, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ocr_btn_apply))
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
                        onCaptureFailed(context.getString(R.string.ocr_err_capture_failed))
                    },
                    onNotReady = {
                        onCaptureFailed(context.getString(R.string.ocr_err_camera_warming))
                    },
                )
            } else {
                Text(
                    text = stringResource(
                        if (cameraUnavailable) R.string.ocr_camera_unavailable else R.string.ocr_grant_camera,
                    ),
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
                            Text(stringResource(R.string.ocr_btn_enable_camera))
                        }
                    }
                    OutlinedButton(onClick = onPickFromGallery, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.ocr_btn_pick_photo))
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
                text = stringResource(R.string.ocr_align_badge),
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
            Text(stringResource(R.string.ocr_btn_snap_parse))
        }
        OutlinedButton(onClick = onPickFromGallery, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(
                Icons.Outlined.PhotoLibrary,
                contentDescription = stringResource(R.string.ocr_cd_pick_gallery),
            )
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

private suspend fun saveOcrPreviewBitmap(context: Context, bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "ocr_preview.jpg")
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        file.absolutePath
    }.getOrNull()
}

private suspend fun loadOcrPreviewBitmap(path: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val file = File(path)
        if (file.exists()) decodeFileWithRotation(file, maxDim = 1400) else null
    }.getOrNull()
}

private fun deleteOcrPreviewFile(path: String?) {
    if (path != null) {
        runCatching { File(path).delete() }
    }
}
