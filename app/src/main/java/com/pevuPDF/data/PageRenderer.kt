package com.pevuPDF.data

import com.pevuPDF.t
import com.pevuPDF.R

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File

/**
 * Tek bir PDF dosyası için tembel sayfa işleyici. PdfRenderer aynı anda tek sayfa açabildiği için
 * erişim kilitlidir. Bitmap'ler boyut sınırlı LRU önbellekte tutulur; tüm sayfalar belleğe alınmaz.
 */
class PageRenderer(val file: File) : Closeable {
    private val lock = Any()
    private val fd: ParcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer: PdfRenderer
    @Volatile private var closed = false

    val pageCount: Int

    /** Her sayfa için yükseklik / genişlik oranı. */
    val aspect: FloatArray

    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 6).toInt().coerceIn(8 * 1024, 96 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }

    init {
        renderer = try {
            PdfRenderer(fd)
        } catch (e: Exception) {
            fd.close()
            throw e
        }
        pageCount = renderer.pageCount
        aspect = FloatArray(pageCount) { 1.414f }
        for (i in 0 until pageCount) {
            try {
                renderer.openPage(i).use { p -> aspect[i] = p.height.toFloat() / p.width.coerceAtLeast(1) }
            } catch (e: Exception) { /* varsayılan oran */ }
        }
    }

    suspend fun render(index: Int, widthPx: Int): Bitmap = withContext(Dispatchers.IO) {
        require(index in 0 until pageCount && widthPx > 0)
        val key = "$index@$widthPx"
        cache.get(key)?.let { return@withContext it }
        synchronized(lock) {
            cache.get(key)?.let { return@synchronized it }
            check(!closed) { t(R.string.ui_664612f12c) }
            renderer.openPage(index).use { p ->
                val (w, h) = boundedRenderSize(widthPx, p.height.toFloat() / p.width.coerceAtLeast(1))
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                cache.put(key, bmp)
                bmp
            }
        }
    }

    fun clearCache() { cache.evictAll() }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            cache.evictAll()
            try { renderer.close() } catch (e: Exception) { }
            try { fd.close() } catch (e: Exception) { }
        }
    }
}
