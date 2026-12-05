package io.appfactory.splitledger.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import io.appfactory.splitledger.domain.model.OcrRecognitionResult
import io.appfactory.splitledger.domain.ocr.DemoReceiptBench
import io.appfactory.splitledger.domain.ocr.DemoReceiptId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger

/**
 * Dual-flavor receipt OCR abstraction:
 * - `foss`: 100% open-source local row/column segmentation + structured parser (zero Google blobs).
 * - `play`: Bundled Google ML Kit Text Recognition v2 + structured parser.
 */
interface ReceiptOcrEngine {
    val engineDisplayName: String

    suspend fun recognizeBitmap(
        bitmap: Bitmap,
        demoHint: DemoReceiptId? = null,
    ): OcrRecognitionResult
}

object ReceiptBitmapUtils {
    private const val MAX_URI_BYTES = 25 * 1024 * 1024
    private const val STALE_CACHE_MS = 24 * 60 * 60 * 1000L

    suspend fun decodeReceiptOrPdfBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1600,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
            val isPdf = mime.contains("pdf") || uri.toString().lowercase().endsWith(".pdf")
            if (isPdf) {
                renderPdfFirstPage(context, uri, maxDimension)
            } else {
                decodeReceiptBitmap(context, uri, maxDimension)
            }
        }.getOrNull()
    }

    private val receiptFileSeq = AtomicInteger(0)

    suspend fun saveReceiptBitmap(
        context: Context,
        bitmap: Bitmap,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "receipts").apply { mkdirs() }
            val file = File(dir, "receipt-${System.currentTimeMillis()}-${receiptFileSeq.incrementAndGet()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    suspend fun loadSavedReceiptBitmap(
        path: String?,
        maxDimension: Int = 1600,
        context: Context? = null,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val safePath =
            if (context != null) sanitizeReceiptPath(context, path) else path
        if (safePath.isNullOrBlank()) return@withContext null
        runCatching {
            val f = File(safePath)
            if (!f.exists()) return@runCatching null
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null
            val decodeOpts =
                BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            BitmapFactory.decodeFile(f.absolutePath, decodeOpts)
        }.getOrNull()
    }

    fun sanitizeReceiptPath(
        context: Context,
        rawPath: String?,
    ): String? {
        if (rawPath.isNullOrBlank()) return null
        return runCatching {
            val receiptsRoot = File(context.filesDir, "receipts").canonicalPath + File.separator
            val candidate = File(rawPath)
            val canonical = candidate.canonicalPath
            if (canonical.startsWith(receiptsRoot) && candidate.isFile) canonical else null
        }.getOrNull()
    }

    fun deleteReceiptFileIfSafe(
        context: Context,
        rawPath: String?,
    ) {
        val safe = sanitizeReceiptPath(context, rawPath) ?: return
        runCatching { File(safe).delete() }
    }

    fun pruneOldFiles(
        directory: File,
        maxAgeMs: Long = STALE_CACHE_MS,
    ) {
        if (!directory.exists()) return
        val cutoff = System.currentTimeMillis() - maxAgeMs
        directory.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    private fun renderPdfFirstPage(
        context: Context,
        uri: Uri,
        maxDimension: Int,
    ): Bitmap? = runCatching {
        val fd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@runCatching null
        fd.use { pfd ->
            if (pfd.statSize > MAX_URI_BYTES) return@runCatching null
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0) return@runCatching null
                renderer.openPage(0).use { page ->
                    val scale =
                        minOf(
                            maxDimension.toFloat() / page.width.coerceAtLeast(1),
                            maxDimension.toFloat() / page.height.coerceAtLeast(1),
                            2.5f,
                        )
                    val targetW = (page.width * scale).toInt().coerceIn(320, maxDimension)
                    val targetH = (page.height * scale).toInt().coerceIn(320, maxDimension)
                    val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }
        }
    }.getOrNull()

    suspend fun decodeReceiptBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1600,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = readBoundedBytes(context, uri) ?: return@runCatching null
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                null
            } else {
                val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension)
                val decodeOpts =
                    BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                rawBitmap?.let {
                    ReceiptBitmapDecoder.rotateIfNeeded(it, ReceiptBitmapDecoder.readExifRotation(context, uri))
                }
            }
        }.getOrNull()
    }

    private fun readBoundedBytes(
        context: Context,
        uri: Uri,
    ): ByteArray? = ReceiptBitmapDecoder.readBoundedBytes(context, uri, MAX_URI_BYTES)

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        maxDimension: Int,
    ): Int = ReceiptBitmapDecoder.calculateInSampleSize(width, height, maxDimension)
}

private object ReceiptBitmapDecoder {
    fun readBoundedBytes(
        context: Context,
        uri: Uri,
        maxBytes: Int,
    ): ByteArray? = context.contentResolver.openInputStream(uri)?.use { stream ->
        val buffer = ByteArray(8 * 1024)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return@use null
            out.write(buffer, 0, read)
        }
        out.toByteArray()
    }

    fun calculateInSampleSize(
        width: Int,
        height: Int,
        maxDimension: Int,
    ): Int {
        var sampleSize = 1
        while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        return sampleSize
    }

    fun readExifRotation(
        context: Context,
        uri: Uri,
    ): Float = context.contentResolver.openInputStream(uri)?.use { exifStream ->
        val exif = ExifInterface(exifStream)
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } ?: 0f

    fun rotateIfNeeded(
        bitmap: Bitmap,
        rotationDegrees: Float,
    ): Bitmap = if (rotationDegrees == 0f) {
        bitmap
    } else {
        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it != bitmap) bitmap.recycle()
        }
    }
}

/**
 * Renders crisp high-DPI thermal receipt images for the Demo/Sample Receipt Bench so
 * Tap-to-Claim visual receipt overlays and OCR engines run on genuine bitmap receipts.
 */
object SampleReceiptRenderer {
    fun renderBitmap(demoId: DemoReceiptId): Bitmap {
        val template = DemoReceiptBench.findTemplate(demoId)
        val width = 920
        val rowCount = template.headerLines.size + template.itemRows.size + template.footerRows.size + 4
        val height = (rowCount * 62).coerceAtLeast(920)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.rgb(250, 249, 245))

        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(220, 216, 205)
                strokeWidth = 3f
                style = Paint.Style.STROKE
            }
        canvas.drawRect(24f, 24f, width - 24f, height - 24f, borderPaint)

        val headerPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(18, 20, 23)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = 32f
            }
        val bodyPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(24, 28, 34)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textSize = 27f
            }
        val pricePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(18, 20, 23)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = 27f
                textAlign = Paint.Align.RIGHT
            }
        val dividerPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(180, 176, 165)
                strokeWidth = 2f
            }

        val stepY = height * 0.82f / (rowCount - 2).coerceAtLeast(1)
        var y = height * 0.08f + 30f

        template.headerLines.forEachIndexed { index, line ->
            val paint = if (index == 0) headerPaint else bodyPaint
            canvas.drawText(line, 64f, y, paint)
            y += stepY
        }

        canvas.drawLine(56f, y - stepY * 0.35f, width - 56f, y - stepY * 0.35f, dividerPaint)
        y += stepY * 0.45f

        for ((label, price) in template.itemRows) {
            canvas.drawText(label, 64f, y, bodyPaint)
            canvas.drawText(price, width - 64f, y, pricePaint)
            y += stepY
        }

        canvas.drawLine(56f, y - stepY * 0.35f, width - 56f, y - stepY * 0.35f, dividerPaint)
        y += stepY * 0.45f

        template.footerRows.forEachIndexed { index, (label, price) ->
            val isGrand = index == template.footerRows.lastIndex
            val labelPaint = if (isGrand) headerPaint else bodyPaint
            canvas.drawText(label, 64f, y, labelPaint)
            canvas.drawText(price, width - 64f, y, pricePaint)
            y += stepY
        }

        return bitmap
    }
}
