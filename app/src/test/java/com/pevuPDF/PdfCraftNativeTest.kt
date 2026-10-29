package com.pevuPDF

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** JVM üzerinde native kütüphane yoktur; köprü çökmeden "kullanılamıyor" demelidir (test #10'un birim kısmı). */
class PdfCraftNativeTest {
    @Test fun libraryMissingDoesNotCrash() {
        assertFalse(PdfCraftNative.available)
    }

    @Test fun editReturnsNullWhenUnavailable() {
        assertNull(PdfCraftNative.edit(ByteArray(0), PdfCraftNative.OP_ROTATE, 1))
        assertNull(PdfCraftNative.inspect(ByteArray(0)))
    }
}
