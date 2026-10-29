package com.pevuPDF

import com.pevuPDF.data.boundedRenderSize
import com.pevuPDF.data.printPageIndices
import org.junit.Assert.*
import org.junit.Test

class RenderAndPrintTest {
    @Test fun extremePagesStayWithinMemoryAndTextureLimits() {
        listOf(.001f, .1f, 1f, 1.414f, 10f, 10000f).forEach { aspect ->
            val (width, height) = boundedRenderSize(3000, aspect)
            assertTrue(width in 1..8192 && height in 1..8192)
            assertTrue(width.toLong() * height <= 6_000_000)
        }
    }
    @Test fun normalPageKeepsRequestedSize() { assertEquals(1000 to 1500, boundedRenderSize(1000, 1.5f)) }
    @Test fun printRangesMergeAndClampToDocument() {
        assertEquals(listOf(0, 1, 2, 3, 5), printPageIndices(listOf(0 to 2, 1 to 3, 5 to 100), 6))
        assertEquals((0..5).toList(), printPageIndices(listOf(0 to Int.MAX_VALUE), 6))
        assertTrue(printPageIndices(listOf(7 to 10), 6).isEmpty())
    }
    @Test(expected = IllegalArgumentException::class) fun invalidAspectIsRejected() { boundedRenderSize(1000, Float.NaN) }
}
