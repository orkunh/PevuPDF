package com.pevuPDF

import com.pevuPDF.data.PagePoint
import com.pevuPDF.data.pdfPoint
import com.pevuPDF.data.validatePageOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class PageGeometryTest {
    @Test fun visibleCornersMapToRotatedPdfCoordinates() {
        val expected = mapOf(0 to PagePoint(0f, 800f), 90 to PagePoint(0f, 0f),
            180 to PagePoint(600f, 0f), 270 to PagePoint(600f, 800f))
        expected.forEach { (rotation, corner) -> assertEquals(corner, pdfPoint(PagePoint(0f, 0f), 600f, 800f, rotation)) }
    }

    @Test fun coordinatesClampAndNormalizeRotation() {
        assertEquals(PagePoint(0f, 0f), pdfPoint(PagePoint(-1f, 2f), 600f, 800f, 0))
        assertEquals(pdfPoint(PagePoint(.2f, .7f), 600f, 800f, 270), pdfPoint(PagePoint(.2f, .7f), 600f, 800f, -90))
    }

    @Test fun validReorderingContainsEveryPageOnce() { validatePageOrder(listOf(2, 0, 1), 3) }
    @Test(expected = IllegalArgumentException::class) fun duplicatePageIsRejected() { validatePageOrder(listOf(0, 0, 2), 3) }
    @Test(expected = IllegalArgumentException::class) fun outOfRangePageIsRejected() { validatePageOrder(listOf(0, 1, 3), 3) }
}
