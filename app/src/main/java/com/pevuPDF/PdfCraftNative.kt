package com.pevuPDF

/**
 * Rust (lopdf) JNI köprüsü. NOT: Upstream PdfCraft API'leri henüz bağlanmadı.
 * Kütüphane yoksa ya da native çağrı hata verirse null döner; çağıran taraf PDFBox'a düşer.
 */
object PdfCraftNative {
    const val OP_DELETE = 1
    const val OP_ROTATE = 2

    val available: Boolean by lazy {
        try {
            System.loadLibrary("pdfcraft_android")
            true
        } catch (e: Throwable) {
            false
        }
    }

    private external fun nativeEdit(input: ByteArray, operation: Int, page: Int): ByteArray?
    private external fun nativeInspect(input: ByteArray): String?

    /** [page] 1 tabanlıdır. Hata durumunda null döner. */
    fun edit(input: ByteArray, operation: Int, page: Int): ByteArray? {
        if (!available) return null
        return try {
            nativeEdit(input, operation, page)
        } catch (e: Throwable) {
            null
        }
    }

    fun inspect(input: ByteArray): String? {
        if (!available) return null
        return try {
            nativeInspect(input)
        } catch (e: Throwable) {
            null
        }
    }
}
