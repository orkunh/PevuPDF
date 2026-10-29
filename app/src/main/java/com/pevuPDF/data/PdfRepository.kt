package com.pevuPDF.data

import com.pevuPDF.t
import com.pevuPDF.R

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.core.content.FileProvider
import com.pevuPDF.PdfCraftNative
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class PdfException(message: String) : Exception(message)
class PasswordRequiredException : Exception(t(R.string.ui_a76f4bb883))

data class FileMeta(val name: String, val size: Long)

/**
 * Tüm PDF işlemleri çalışma kopyaları üzerinde yapılır (cacheDir/work). Kullanıcının orijinal dosyası
 * hiçbir zaman değiştirilmez; yalnızca kullanıcının seçtiği konuma t(R.string.ui_458d4375e7) ile yazılır.
 */
class PdfRepository(private val context: Context) {
    private val resolver = context.contentResolver
    private val workDir = File(context.cacheDir, "work").apply { mkdirs() }
    private val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
    private val thumbs = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 16).toInt().coerceIn(2048, 24 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap) = (value.byteCount / 1024).coerceAtLeast(1)
    }

    init {
        PDFBoxResourceLoader.init(context.applicationContext)
        cleanTemp()
    }

    /** Uygulama açılışında önceki oturumdan kalan geçici dosyaları temizler. */
    fun cleanTemp() {
        workDir.listFiles()?.forEach { it.delete() }
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        shareDir.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.deleteRecursively() }
    }

    private fun newWork() = File(workDir, "doc_${System.nanoTime()}.pdf")
    private val mem get() = MemoryUsageSetting.setupTempFileOnly()

    fun persistRead(uri: Uri) {
        try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) { /* ACTION_VIEW gibi kalıcı olmayan izinler için normal */ }
    }

    fun queryMeta(uri: Uri): FileMeta {
        var name = t(R.string.ui_89d054b1f7)
        var size = -1L
        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val s = c.getColumnIndex(OpenableColumns.SIZE)
                    if (n >= 0 && !c.isNull(n)) name = c.getString(n)
                    if (s >= 0 && !c.isNull(s)) size = c.getLong(s)
                }
            }
        } catch (e: Exception) { }
        return FileMeta(name, size)
    }

    /** Akış olarak çalışma kopyasına alır (tüm dosya ByteArray olarak belleğe yüklenmez) ve doğrular. */
    suspend fun importToWork(uri: Uri, password: String = ""): File = withContext(Dispatchers.IO) {
        val f = newWork()
        try {
            val input = resolver.openInputStream(uri) ?: throw PdfException(t(R.string.ui_d6adb5bf48))
            input.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
            try {
                PDDocument.load(f, password, mem).use { document ->
                    if (document.numberOfPages == 0) throw PdfException(t(R.string.ui_fcefdb864d))
                    if (!document.isEncrypted) return@withContext f
                    if (!document.currentAccessPermission.isOwnerPermission &&
                        (!document.currentAccessPermission.canModify() || !document.currentAccessPermission.canAssembleDocument())) {
                        throw PdfException(t(R.string.ui_08a7631845))
                    }
                    val unprotected = newWork()
                    try { document.isAllSecurityToBeRemoved = true; document.save(unprotected) }
                    catch (error: Throwable) { unprotected.delete(); throw error }
                    f.delete()
                    unprotected
                }
            } catch (_: InvalidPasswordException) { throw PasswordRequiredException() }
        } catch (e: Throwable) {
            f.delete()
            throw e
        }
    }

    private fun validate(f: File) {
        try {
            PDDocument.load(f, mem).use { d ->
                if (d.numberOfPages < 1) throw PdfException(t(R.string.ui_fcefdb864d))
            }
        } catch (e: InvalidPasswordException) {
            throw PdfException(t(R.string.ui_7717a2cc8d))
        } catch (e: PdfException) {
            throw e
        } catch (e: java.io.IOException) {
            throw PdfException(t(R.string.ui_83ae0ad553))
        }
    }

    suspend fun openRenderer(f: File): PageRenderer = withContext(Dispatchers.IO) {
        try { PageRenderer(f) } catch (e: Exception) { throw PdfException(t(R.string.ui_0414a5ce06)) }
    }

    suspend fun restoreCopy(f: File): File = withContext(Dispatchers.IO) {
        val out = newWork()
        try { f.copyTo(out); validate(out); out } catch (error: Throwable) { out.delete(); throw error }
    }

    // ---- Düzenleme işlemleri (sayfa indeksi 0 tabanlı) ----

    private fun viaPdfBox(src: File, block: (PDDocument) -> Unit): File {
        val out = newWork()
        try {
            PDDocument.load(src, mem).use { d -> block(d); d.save(out) }
            validate(out)
            return out
        } catch (e: Throwable) {
            out.delete()
            throw e
        }
    }

    private fun viaNative(src: File, op: Int, page: Int): File? {
        if (!PdfCraftNative.available || src.length() > NATIVE_LIMIT) return null
        val bytes = try { src.readBytes() } catch (e: OutOfMemoryError) { return null }
        val result = PdfCraftNative.edit(bytes, op, page + 1) ?: return null
        val out = newWork()
        return try {
            out.writeBytes(result); validate(out); out
        } catch (e: Throwable) {
            out.delete(); null
        }
    }

    suspend fun rotate(src: File, page: Int): File = withContext(Dispatchers.IO) {
        viaNative(src, PdfCraftNative.OP_ROTATE, page)
            ?: viaPdfBox(src) { d -> val p = d.getPage(page); p.rotation = (p.rotation + 90) % 360 }
    }

    suspend fun delete(src: File, page: Int): File = withContext(Dispatchers.IO) {
        viaNative(src, PdfCraftNative.OP_DELETE, page)
            ?: viaPdfBox(src) { d ->
                if (d.numberOfPages <= 1) throw PdfException(t(R.string.ui_6cad6580ff))
                d.removePage(page)
            }
    }

    /** Yalnızca verilen sayfayı içeren yeni bir PDF üretir. */
    suspend fun extract(src: File, page: Int): File = withContext(Dispatchers.IO) {
        viaPdfBox(src) { d ->
            for (i in d.numberOfPages - 1 downTo 0) if (i != page) d.removePage(i)
        }
    }

    suspend fun reorder(src: File, order: List<Int>): File = withContext(Dispatchers.IO) {
        viaPdfBox(src) { reorderDocument(it, order) }
    }

    suspend fun organize(src: File, order: List<Int>, rotations: Map<Int, Int>): File = withContext(Dispatchers.IO) {
        viaPdfBox(src) { organizeDocument(it, order, rotations) }
    }

    suspend fun rotatePages(src: File, pages: Set<Int>): File = withContext(Dispatchers.IO) {
        viaPdfBox(src) { d ->
            require(pages.isNotEmpty() && pages.all { it in 0 until d.numberOfPages })
            pages.forEach { index -> d.getPage(index).let { it.rotation = (it.rotation + 90) % 360 } }
        }
    }

    suspend fun deletePages(src: File, pages: Set<Int>): File = withContext(Dispatchers.IO) {
        viaPdfBox(src) { d ->
            require(pages.isNotEmpty() && pages.all { it in 0 until d.numberOfPages })
            if (pages.size >= d.numberOfPages) throw PdfException(t(R.string.ui_2d94de2019))
            pages.sortedDescending().forEach { d.removePage(it) }
        }
    }

    suspend fun extractPages(src: File, pages: Set<Int>): File = withContext(Dispatchers.IO) {
        viaPdfBox(src) { d ->
            require(pages.isNotEmpty() && pages.all { it in 0 until d.numberOfPages })
            for (index in d.numberOfPages - 1 downTo 0) if (index !in pages) d.removePage(index)
        }
    }

    suspend fun content(src: File, page: Int): PdfContentPage = withContext(Dispatchers.IO) {
        PDDocument.load(src, mem).use { detectContent(it, page) }
    }
    suspend fun changeContent(src: File, page: Int, id: Int, text: String?, image: Uri?): File = withContext(Dispatchers.IO) {
        val bytes = image?.let { uri -> resolver.openInputStream(uri)?.use { input ->
            val limit = 24 * 1024 * 1024
            val data = input.readBytesLimited(limit)
            data
        } ?: throw java.io.IOException("Image unavailable") }
        val out = newWork()
        try { PDDocument.load(src, mem).use { editContent(it, page, id, text, bytes); it.save(out) }; out }
        catch (error: Throwable) { out.delete(); throw error }
    }
    private fun java.io.InputStream.readBytesLimited(limit: Int): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) { val count = read(buffer); if (count < 0) break
            require(output.size() + count <= limit) { "Image exceeds 24 MB" }; output.write(buffer, 0, count) }
        return output.toByteArray()
    }

    suspend fun annotate(src: File, page: Int, marks: List<PageMark>): File = withContext(Dispatchers.IO) {
        viaPdfBox(src) { markDocument(it, page, marks) }
    }

    suspend fun search(src: File, query: String): List<SearchHit> = withContext(Dispatchers.IO) {
        PDDocument.load(src, mem).use { searchDocument(it, query) }
    }

    suspend fun merge(files: List<File>): File = withContext(Dispatchers.IO) {
        require(files.size >= 2) { t(R.string.ui_e3f4db302a) }
        val out = newWork()
        try {
            PDFMergerUtility().apply {
                files.forEach { addSource(it) }
                destinationFileName = out.absolutePath
                mergeDocuments(mem)
            }
            validate(out)
            out
        } catch (e: Throwable) {
            out.delete(); throw e
        }
    }

    // ---- Kaydetme / paylaşma ----

    suspend fun copyTo(src: File, target: Uri) = withContext(Dispatchers.IO) {
        val out = resolver.openOutputStream(target, "wt") ?: throw PdfException(t(R.string.ui_1dce85353f))
        out.use { o -> src.inputStream().use { it.copyTo(o) } }
    }

    suspend fun prepareShare(src: File, displayName: String): Uri = withContext(Dispatchers.IO) {
        val safe = displayName.replace(Regex("[^\\p{L}\\p{N}._ -]"), "_").ifBlank { t(R.string.ui_89d054b1f7) }
        // Önceki paylaşımın alıcısı dosyayı henüz okumamış olabilir.
        val folder = File(shareDir, java.util.UUID.randomUUID().toString()).apply { mkdirs() }
        val f = File(folder, if (safe.endsWith(".pdf", true)) safe else "$safe.pdf")
        src.copyTo(f, overwrite = true)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
    }

    /** Başarılı olursa yeni URI'yi, SAF sağlayıcısı desteklemiyorsa null döner. */
    suspend fun rename(uri: Uri, newName: String): Uri? = withContext(Dispatchers.IO) {
        try { DocumentsContract.renameDocument(resolver, uri, newName) } catch (e: Exception) { null }
    }

    // ---- Küçük resim ----

    suspend fun thumbnail(uri: String): Bitmap? = withContext(Dispatchers.IO) {
        thumbs.get(uri)?.let { return@withContext it }
        try {
            resolver.openFileDescriptor(Uri.parse(uri), "r")?.use { pfd ->
                PdfRenderer(pfd).use { r ->
                    if (r.pageCount == 0) null else r.openPage(0).use { p ->
                        val (w, h) = boundedRenderSize(360, p.height.toFloat() / p.width.coerceAtLeast(1))
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        thumbs.put(uri, bmp)
                        bmp
                    }
                }
            }
        } catch (e: Exception) { null } catch (_: OutOfMemoryError) { null }
    }

    companion object {
        /** Native yol dosyayı ByteArray olarak okuduğu için büyük dosyalarda PDFBox akışına bırakılır. */
        const val NATIVE_LIMIT = 24L * 1024 * 1024
    }
}
