package com.pevuPDF.data

import com.pevuPDF.t
import com.pevuPDF.R

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import java.io.File

data class PagePoint(val x: Float, val y: Float)
enum class MarkTool { PEN, HIGHLIGHT, UNDERLINE, TEXT, SIGNATURE }
data class PageMark(val tool: MarkTool, val points: List<PagePoint>, val text: String = "")
data class SearchHit(val page: Int, val excerpt: String, val count: Int)

/** Coordinates are normalized against the visible, rotated crop box. */
fun pdfPoint(point: PagePoint, width: Float, height: Float, rotation: Int): PagePoint {
    val u = point.x.coerceIn(0f, 1f)
    val v = point.y.coerceIn(0f, 1f)
    return when (((rotation % 360) + 360) % 360) {
        90 -> PagePoint(v * width, u * height)
        180 -> PagePoint((1 - u) * width, v * height)
        270 -> PagePoint((1 - v) * width, (1 - u) * height)
        else -> PagePoint(u * width, (1 - v) * height)
    }
}

fun validatePageOrder(order: List<Int>, count: Int) {
    require(order.size == count && order.toSet() == (0 until count).toSet()) { t(R.string.ui_5fd54c3d7e) }
}

internal fun reorderDocument(document: PDDocument, order: List<Int>) {
    validatePageOrder(order, document.numberOfPages)
    organizeDocument(document, order, emptyMap())
}

internal fun organizeDocument(document: PDDocument, order: List<Int>, rotations: Map<Int, Int>) {
    require(order.isNotEmpty() && order.distinct().size == order.size && order.all { it in 0 until document.numberOfPages }) { t(R.string.ui_bc6c50ea39) }
    val pages = order.map { index -> document.getPage(index).apply {
        // Resolve inherited values before removing the original /Parent chain.
        mediaBox = mediaBox
        cropBox = cropBox
        resources = resources
        rotation = (rotation + (rotations[index] ?: 0) * 90) % 360
    } }
    // Keep the same page objects, annotations and resources; only rebuild the page tree order.
    repeat(document.numberOfPages) { document.removePage(0) }
    pages.forEach { document.addPage(it) }
}

internal fun searchDocument(document: PDDocument, query: String): List<SearchHit> {
    if (query.isBlank()) return emptyList()
    val stripper = PDFTextStripper().apply { sortByPosition = true }
    return (0 until document.numberOfPages).mapNotNull { page ->
        stripper.startPage = page + 1
        stripper.endPage = page + 1
        val text = stripper.getText(document).replace(Regex("\\s+"), " ")
        val first = text.indexOf(query, ignoreCase = true)
        if (first < 0) null else {
            var count = 0
            var cursor = first
            while (cursor >= 0) {
                count++
                cursor = text.indexOf(query, cursor + query.length, ignoreCase = true)
            }
            SearchHit(page, text.substring((first - 40).coerceAtLeast(0), (first + query.length + 100).coerceAtMost(text.length)), count)
        }
    }
}

internal fun markDocument(document: PDDocument, index: Int, marks: List<PageMark>) {
    val page = document.getPage(index)
    val box = page.cropBox
    val rotation = ((page.rotation % 360) + 360) % 360
    val displayWidth = if (rotation == 90 || rotation == 270) box.height else box.width
    fun point(p: PagePoint) = pdfPoint(p, box.width, box.height, rotation).let {
        PagePoint(it.x + box.lowerLeftX, it.y + box.lowerLeftY)
    }
    fun rgb(red: Int, green: Int, blue: Int) = PDColor(
        floatArrayOf(red / 255f, green / 255f, blue / 255f), PDDeviceRGB.INSTANCE,
    )
    val font = if (marks.any { it.tool == MarkTool.TEXT }) {
        val fontFile = listOf("/system/fonts/Roboto-Regular.ttf", "/system/fonts/NotoSans-Regular.ttf")
            .map(::File).firstOrNull { it.isFile } ?: throw PdfException(t(R.string.ui_d84be8f569))
        PDType0Font.load(document, fontFile)
    } else null
    PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
        marks.filter { it.points.isNotEmpty() }.forEach { mark ->
            stream.saveGraphicsState()
            val highlight = mark.tool == MarkTool.HIGHLIGHT
            stream.setGraphicsStateParameters(PDExtendedGraphicsState().apply {
                strokingAlphaConstant = if (highlight) 0.3f else 1f
                nonStrokingAlphaConstant = 1f
            })
            if (highlight) stream.setStrokingColor(rgb(255, 202, 40))
            else if (mark.tool == MarkTool.SIGNATURE) stream.setStrokingColor(rgb(25, 35, 55))
            else stream.setStrokingColor(rgb(25, 96, 210))
            stream.setLineWidth(displayWidth * if (highlight) 0.028f else 0.0035f)
            stream.setLineCapStyle(1)
            stream.setLineJoinStyle(1)
            val first = point(mark.points.first())
            if (mark.tool == MarkTool.TEXT && font != null) {
                stream.setNonStrokingColor(rgb(25, 96, 210))
                stream.beginText()
                val nominalSize = displayWidth * 0.025f
                val textWidth = font.getStringWidth(mark.text) / 1000f * nominalSize
                val availableWidth = displayWidth * (0.98f - mark.points.first().x).coerceAtLeast(0.02f)
                stream.setFont(font, nominalSize * minOf(1f, availableWidth / textWidth.coerceAtLeast(1f)))
                val matrix = when (rotation) {
                    90 -> Matrix(0f, 1f, -1f, 0f, first.x, first.y)
                    180 -> Matrix(-1f, 0f, 0f, -1f, first.x, first.y)
                    270 -> Matrix(0f, -1f, 1f, 0f, first.x, first.y)
                    else -> Matrix(1f, 0f, 0f, 1f, first.x, first.y)
                }
                stream.setTextMatrix(matrix)
                stream.setLeading(displayWidth * 0.032f)
                mark.text.lines().forEach { line ->
                    stream.showText(line)
                    stream.newLine()
                }
                stream.endText()
            } else {
                stream.moveTo(first.x, first.y)
                mark.points.drop(1).forEach { p -> point(p).let { stream.lineTo(it.x, it.y) } }
                if (mark.points.size == 1) stream.lineTo(first.x + 0.1f, first.y)
                stream.stroke()
            }
            stream.restoreGraphicsState()
        }
    }
}
