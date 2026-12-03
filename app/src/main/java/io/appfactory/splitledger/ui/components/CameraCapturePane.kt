package io.appfactory.splitledger.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.splitledger.R
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@Composable
fun ReceiptCameraCaptureCard(
    onCapturedBitmap: (Bitmap) -> Unit,
    onPickFromGallery: () -> Unit,
    onOpenSampleBench: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraUnavailable by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    hasCameraPermission =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
        }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            if (hasCameraPermission && !cameraUnavailable) {
                CameraLiveCaptureBody(
                    onCapturedBitmap = onCapturedBitmap,
                    onPickFromGallery = onPickFromGallery,
                    onCameraError = { cameraUnavailable = true },
                )
            } else {
                CameraFallbackContent(
                    hasPermission = hasCameraPermission,
                    cameraUnavailable = cameraUnavailable,
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onPickFromGallery = onPickFromGallery,
                    onOpenSampleBench = onOpenSampleBench,
                )
            }
        }
    }
}

@Composable
private fun CameraLiveCaptureBody(
    onCapturedBitmap: (Bitmap) -> Unit,
    onPickFromGallery: () -> Unit,
    onCameraError: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    val ioExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { ioExecutor.shutdown() }
    }

    Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
        CameraPreviewView(
            lifecycleOwner = lifecycleOwner,
            onImageCaptureReady = { imageCapture = it },
            onCameraError = onCameraError,
        )
        Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            shape = MaterialTheme.shapes.extraSmall,
        ) {
            Text(
                text = stringResource(R.string.camera_align_hint),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = {
                isCapturing = true
                capturePhotoToBitmap(
                    context = context,
                    ioExecutor = ioExecutor,
                    capture = imageCapture,
                    onCapturedBitmap = { bmp ->
                        isCapturing = false
                        onCapturedBitmap(bmp)
                    },
                    onError = {
                        isCapturing = false
                        onCameraError()
                    },
                )
            },
            enabled = imageCapture != null && !isCapturing,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(if (isCapturing) R.string.camera_capturing else R.string.camera_snap_receipt))
        }
        OutlinedButton(
            onClick = onPickFromGallery,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = stringResource(R.string.camera_pick_receipt_cd))
        }
    }
}

private fun capturePhotoToBitmap(
    context: Context,
    ioExecutor: ExecutorService,
    capture: ImageCapture?,
    onCapturedBitmap: (Bitmap) -> Unit,
    onError: () -> Unit,
) {
    val targetCapture = capture ?: return
    val tempFile = File(context.cacheDir, "cam-${System.currentTimeMillis()}.jpg")
    val outputOpts = ImageCapture.OutputFileOptions.Builder(tempFile).build()
    val mainHandler = Handler(Looper.getMainLooper())
    targetCapture.takePicture(
        outputOpts,
        ioExecutor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                val decoded =
                    try {
                        decodeCapturedFileSubsampled(tempFile, maxDimension = 1600)
                    } finally {
                        tempFile.delete()
                    }
                if (decoded != null) {
                    mainHandler.post { onCapturedBitmap(decoded) }
                } else {
                    mainHandler.post(onError)
                }
            }

            override fun onError(exception: ImageCaptureException) {
                tempFile.delete()
                mainHandler.post(onError)
            }
        },
    )
}

@Composable
private fun CameraPreviewView(
    lifecycleOwner: LifecycleOwner,
    onImageCaptureReady: (ImageCapture) -> Unit,
    onCameraError: () -> Unit,
) {
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        var disposed = false
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener =
            Runnable {
                if (disposed) return@Runnable
                runCatching {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val capture =
                        ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                    onImageCaptureReady(capture)
                }.onFailure { onCameraError() }
            }
        providerFuture.addListener(listener, executor)
        onDispose {
            disposed = true
            runCatching { if (providerFuture.isDone) providerFuture.get().unbindAll() }
        }
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

@Composable
private fun CameraFallbackContent(
    hasPermission: Boolean,
    cameraUnavailable: Boolean,
    onRequestPermission: () -> Unit,
    onPickFromGallery: () -> Unit,
    onOpenSampleBench: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text =
            stringResource(
                if (cameraUnavailable) {
                    R.string.camera_unavailable_msg
                } else {
                    R.string.camera_permission_msg
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!hasPermission && !cameraUnavailable) {
                Button(onClick = onRequestPermission, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.camera_enable))
                }
            } else {
                Button(onClick = onOpenSampleBench, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.camera_demo_bench))
                }
            }
            OutlinedButton(onClick = onPickFromGallery, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.camera_gallery_pdf))
            }
        }
    }
}

private fun decodeCapturedFileSubsampled(
    file: File,
    maxDimension: Int,
): Bitmap? = runCatching {
    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
    if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

    var sampleSize = 1
    while (boundsOpts.outWidth / sampleSize > maxDimension || boundsOpts.outHeight / sampleSize > maxDimension) {
        sampleSize *= 2
    }
    val decodeOpts =
        BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
    val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return@runCatching null
    rotateBitmapIfNeeded(raw, readFileExifRotation(file.absolutePath))
}.getOrNull()

private fun readFileExifRotation(path: String): Float {
    val exif = ExifInterface(path)
    return when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
}

private fun rotateBitmapIfNeeded(
    raw: Bitmap,
    rotationDegrees: Float,
): Bitmap = if (rotationDegrees == 0f) {
    raw
} else {
    val matrix = Matrix().apply { postRotate(rotationDegrees) }
    Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
        if (it != raw) raw.recycle()
    }
}
