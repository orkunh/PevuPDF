package com.pevuPDF.data

import com.pevuPDF.t
import com.pevuPDF.R

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.graphics.PDXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlin.math.max

enum class CompressionLevel(val quality: Float, val maxEdge: Int) { LIGHT(.85f, 2400), BALANCED(.65f, 1800), STRONG(.45f, 1200) }
data class ImagePdfOptions(val landscape: Boolean = false, val margin: Float = 24f, val quality: Float = .85f)
data class CompressionResult(val file: File, val before: Long, val after: Long)

class PdfUtilities(private val context: Context) {
    private val directory = File(context.cacheDir, "utilities").apply { mkdirs() }
    private val memory get() = MemoryUsageSetting.setupTempFileOnly()
    init {
        val cutoff = System.currentTimeMillis() - 86_400_000L
        directory.listFiles()?.filter { it.isFile && it.lastModified() < cutoff }?.forEach { it.delete() }
    }
    private fun output(extension: String) = File(directory, "${UUID.randomUUID()}.$extension")

    private fun decodeImage(uri: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw PdfException(t(R.string.ui_a8a333d316))
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (bounds.outWidth / inSampleSize > 2400 || bounds.outHeight / inSampleSize > 2400) inSampleSize *= 2
        }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw PdfException(t(R.string.ui_ac3f4b2d98))
        val orientation = try { resolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) } } catch (_: Exception) { null }
        val matrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { setRotate(90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> { setRotate(-90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
            }
        }
        val oriented = if (matrix.isIdentity) bitmap else Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also { bitmap.recycle() }
        // JPEG has no alpha: flatten transparent pixels onto white.
        if (!oriented.hasAlpha()) return oriented
        return Bitmap.createBitmap(oriented.width, oriented.height, Bitmap.Config.RGB_565).also {
            Canvas(it).apply { drawColor(Color.WHITE); drawBitmap(oriented, 0f, 0f, null) }
            oriented.recycle()
        }
    }

    suspend fun imagesToPdf(uris: List<Uri>, options: ImagePdfOptions): File = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty() && uris.size <= 100) { t(R.string.ui_f1fc079c1b) }
        val out = output("pdf")
        try {
            PDDocument(memory).use { document ->
                for (uri in uris) {
                    coroutineContext.ensureActive()
                    val bitmap = decodeImage(uri)
                    try {
                        val box = if (options.landscape) PDRectangle(842f, 595f) else PDRectangle.A4
                        val page = PDPage(box); document.addPage(page)
                        val image = JPEGFactory.createFromImage(document, bitmap, options.quality)
                        val margin = options.margin.coerceIn(0f, 72f)
                        val scale = minOf((box.width - 2 * margin) / bitmap.width, (box.height - 2 * margin) / bitmap.height)
                        val width = bitmap.width * scale; val height = bitmap.height * scale
                        PDPageContentStream(document, page).use { it.drawImage(image, (box.width - width) / 2, (box.height - height) / 2, width, height) }
                    } finally { bitmap.recycle() }
                }
                document.save(out)
            }
            out
        } catch (error: Throwable) { out.delete(); throw error }
    }

    suspend fun compress(source: File, level: CompressionLevel): CompressionResult = withContext(Dispatchers.IO) {
        val out = output("pdf")
        try {
            PDDocument.load(source, memory).use { document ->
                val visited = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Any, Boolean>())
                fun optimize(resources: com.tom_roush.pdfbox.pdmodel.PDResources?) {
                    if (resources == null || !visited.add(resources.cosObject)) return
                    resources.xObjectNames.toList().forEach { name ->
                        val item: PDXObject = resources.getXObject(name) ?: return@forEach
                        if (item is com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject) optimize(item.resources)
                        if (item !is PDImageXObject || !visited.add(item.cosObject)) return@forEach
                        // Do not flatten transparency, stencils or masks; preserve document appearance.
                        if (item.isStencil || item.cosObject.containsKey(COSName.SMASK) || item.cosObject.containsKey(COSName.MASK) ||
                            item.width.toLong() * item.height > 12_000_000L) return@forEach
                        val bitmap = item.image ?: return@forEach
                        try {
                            val factor = minOf(1f, level.maxEdge.toFloat() / max(bitmap.width, bitmap.height))
                            val scaled = if (factor < 1) Bitmap.createScaledBitmap(bitmap, (bitmap.width * factor).toInt().coerceAtLeast(1), (bitmap.height * factor).toInt().coerceAtLeast(1), true) else bitmap
                            try {
                                val replacement = JPEGFactory.createFromImage(document, scaled, level.quality)
                                if (replacement.cosObject.length < item.cosObject.length) resources.put(name, replacement)
                            } finally { if (scaled !== bitmap) scaled.recycle() }
                        } finally { bitmap.recycle() }
                    }
                }
                for (page in document.pages) { coroutineContext.ensureActive(); optimize(page.resources) }
                document.save(out)
            }
            if (out.length() >= source.length()) source.copyTo(out, overwrite = true)
            CompressionResult(out, source.length(), out.length())
        } catch (error: Throwable) { out.delete(); throw error }
    }

    suspend fun encrypt(source: File, password: String): File = withContext(Dispatchers.IO) {
        require(password.length >= 4) { t(R.string.ui_f883cb5b88) }
        val out = output("pdf")
        try {
            PDDocument.load(source, memory).use { document ->
                document.protect(StandardProtectionPolicy(password, password, AccessPermission()).apply { encryptionKeyLength = 256 })
                document.save(out)
            }
            PDDocument.load(out, password, memory).use { check(it.numberOfPages > 0) }
            out
        } catch (error: Throwable) { out.delete(); throw error }
    }

    suspend fun exportPng(source: File, page: Int): File = withContext(Dispatchers.IO) {
        val out = output("png")
        try {
            PageRenderer(source).use { renderer ->
                val bitmap = renderer.render(page, 1800)
                out.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            }
            out
        } catch (error: Throwable) { out.delete(); throw error }
    }

    suspend fun exportImages(source: File): File = withContext(Dispatchers.IO) {
        val out = output("zip")
        try {
            PageRenderer(source).use { renderer ->
                ZipOutputStream(out.outputStream().buffered()).use { zip ->
                    for (page in 0 until renderer.pageCount) {
                        coroutineContext.ensureActive()
                    zip.putNextEntry(ZipEntry("Page-${(page + 1).toString().padStart(4, '0')}.png"))
                        check(renderer.render(page, 1600).compress(Bitmap.CompressFormat.PNG, 100, zip))
                        zip.closeEntry()
                        renderer.clearCache()
                    }
                }
            }
            out
        } catch (error: Throwable) { out.delete(); throw error }
    }

    suspend fun exportText(source: File): File = withContext(Dispatchers.IO) {
        val out = output("txt")
        try {
            PDDocument.load(source, memory).use { document -> out.bufferedWriter(Charsets.UTF_8).use { PDFTextStripper().writeText(document, it) } }
            out
        } catch (error: Throwable) { out.delete(); throw error }
    }

    suspend fun textFile(text: String): File = withContext(Dispatchers.IO) { output("txt").apply { writeText(text, Charsets.UTF_8) } }

    suspend fun ocr(source: File, page: Int): String = withContext(Dispatchers.IO) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            PageRenderer(source).use { renderer ->
                val bitmap = renderer.render(page, 1800)
                suspendCoroutine { continuation ->
                    recognizer.process(InputImage.fromBitmap(bitmap, 0))
                        .addOnSuccessListener { continuation.resume(it.text) }
                        .addOnFailureListener { continuation.resumeWithException(it) }
                }
            }
        } finally { recognizer.close() }
    }
}
