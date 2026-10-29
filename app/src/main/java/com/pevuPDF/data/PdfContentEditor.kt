package com.pevuPDF.data

import android.graphics.Path
import android.graphics.PointF
import com.tom_roush.pdfbox.contentstream.PDFGraphicsStreamEngine
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.cos.*
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdfwriter.ContentStreamWriter
import com.tom_roush.pdfbox.pdmodel.*
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import com.tom_roush.pdfbox.pdmodel.font.*
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.*
import com.tom_roush.pdfbox.util.Matrix
import com.tom_roush.pdfbox.util.Vector
import java.io.File
import kotlin.math.*

/** One painted text run or image occurrence. IDs refer to page content operators, never resource names. */
data class PdfContentObject(val id: Int, val text: String?, val left: Float, val top: Float,
    val right: Float, val bottom: Float, val advance: Float = 0f, val fontSize: Float = 12f,
    val members: List<Int> = listOf(id), val baselineX: Float = 0f, val baselineY: Float = 0f,
    val endX: Float = 0f, val endY: Float = 0f, val em: Float = 0f,
    val axisX: Float = 1f, val axisY: Float = 0f, val style: String = "")
data class PdfContentPage(val objects: List<PdfContentObject>, val hasForms: Boolean)

private fun pageTokens(page: PDPage): MutableList<Any> {
    val parser = PDFStreamParser(page); parser.parse()
    val result = mutableListOf<Any>(); val args = mutableListOf<Any>()
    for (token in parser.tokens) {
        if (token !is Operator) { args += token; continue }
        when (token.name) {
            "'" -> { result += Operator.getOperator("T*"); result.addAll(args); result += Operator.getOperator("Tj") }
            "\"" -> { result += args[0]; result += Operator.getOperator("Tw"); result += args[1]; result += Operator.getOperator("Tc")
                result += Operator.getOperator("T*"); result += args[2]; result += Operator.getOperator("Tj") }
            else -> { result.addAll(args); result += token }
        }
        args.clear()
    }
    return result
}
private fun writePage(document: PDDocument, page: PDPage, tokens: List<Any>) {
    val stream = PDStream(document)
    stream.createOutputStream(COSName.FLATE_DECODE).use { ContentStreamWriter(it).writeTokens(tokens) }
    page.setContents(stream)
}

private class ContentDetector(private val target: PDPage) : PDFGraphicsStreamEngine(target) {
    val objects = mutableListOf<PdfContentObject>()
    var hasForms = false
    private var id = -1
    private var label = StringBuilder()
    private val points = mutableListOf<PointF>()
    private var inTextRun = false
    private var firstGlyph: Matrix? = null
    private var end = PointF()
    private var runStyle = ""
    override fun processOperator(operator: Operator, operands: MutableList<COSBase>) {
        id++
        val text = operator.name == "Tj" || operator.name == "TJ"
        val start = textMatrix?.clone()
        val size = graphicsState.textState.fontSize
        val horizontal = graphicsState.textState.horizontalScaling / 100f
        if (text) {
            label = StringBuilder(); points.clear(); inTextRun = true; firstGlyph = null
            runStyle = "${graphicsState.textState.font?.name}:${graphicsState.textState.renderingMode}:${graphicsState.nonStrokingColor}:${graphicsState.strokingColor}"
        }
        super.processOperator(operator, operands)
        if (text) {
            inTextRun = false
            val matrix = firstGlyph
            if (matrix != null && start != null && points.isNotEmpty() && label.isNotBlank() && size > 0 && horizontal > 0) {
                val dx = textMatrix.translateX - start.translateX
                val dy = textMatrix.translateY - start.translateY
                val axisLength = hypot(start.scaleX, start.shearY).coerceAtLeast(.0001f)
                val distance = (dx * start.scaleX + dy * start.shearY) / (axisLength * axisLength)
                add(label.toString(), points.toList(), distance / (size * horizontal) * 1000f, size)
            }
        }
    }
    override fun showForm(form: PDFormXObject) { hasForms = true /* Shared form streams require isolated editing. */ }
    @Suppress("OVERRIDE_DEPRECATION")
    override fun showGlyph(matrix: Matrix, font: PDFont, code: Int, unicode: String?, displacement: Vector) {
        if (!inTextRun || font.isVertical) return
        if (firstGlyph == null) firstGlyph = matrix.clone()
        label.append(unicode ?: "")
        end = matrix.transformPoint(displacement.x, 0f)
        points += matrix.transformPoint(0f, -0.22f)
        points += matrix.transformPoint(displacement.x, 0.85f)
        points += matrix.transformPoint(0f, 0.85f)
        points += matrix.transformPoint(displacement.x, -0.22f)
    }
    private fun add(text: String?, corners: List<PointF>, advance: Float = 0f, fontSize: Float = 12f) {
        val b = target.cropBox
        val normalized = corners.map { p ->
            val x = (p.x - b.lowerLeftX) / b.width; val y = (p.y - b.lowerLeftY) / b.height
            when (((target.rotation % 360) + 360) % 360) {
                90 -> PointF(y, x)
                180 -> PointF(1 - x, y)
                270 -> PointF(1 - y, 1 - x)
                else -> PointF(x, 1 - y)
            }
        }
        objects += PdfContentObject(id, text, normalized.minOf { it.x }.coerceIn(0f, 1f),
            normalized.minOf { it.y }.coerceIn(0f, 1f), normalized.maxOf { it.x }.coerceIn(0f, 1f),
            normalized.maxOf { it.y }.coerceIn(0f, 1f), advance, fontSize).let { item ->
                if (text == null) item else {
                    val matrix = requireNotNull(firstGlyph)
                    val length = matrix.scalingFactorX.coerceAtLeast(.0001f)
                    item.copy(baselineX = matrix.translateX, baselineY = matrix.translateY,
                        endX = end.x, endY = end.y, em = length,
                        axisX = matrix.scaleX / length, axisY = matrix.shearY / length, style = runStyle)
                }
            }
    }
    override fun drawImage(image: PDImage) {
        if (image !is PDImageXObject) return
        val m = graphicsState.currentTransformationMatrix
        add(null, listOf(m.transformPoint(0f,0f), m.transformPoint(1f,0f), m.transformPoint(0f,1f), m.transformPoint(1f,1f)))
    }
    override fun appendRectangle(a: PointF,b: PointF,c: PointF,d: PointF) {}
    override fun clip(rule: Path.FillType) {}
    override fun moveTo(x: Float,y: Float) {}
    override fun lineTo(x: Float,y: Float) {}
    override fun curveTo(a: Float,b: Float,c: Float,d: Float,e: Float,f: Float) {}
    override fun getCurrentPoint() = PointF()
    override fun closePath() {}
    override fun endPath() {}
    override fun strokePath() {}
    override fun fillPath(rule: Path.FillType) {}
    override fun fillAndStrokePath(rule: Path.FillType) {}
    override fun shadingFill(name: COSName) {}
}

private fun detectRawContent(document: PDDocument, index: Int): PdfContentPage {
    val page = document.getPage(index)
    // Normalize quote operators once, in memory, so detection and rewriting use identical IDs.
    writePage(document, page, pageTokens(page))
    val detector = ContentDetector(page); detector.processPage(page)
    return PdfContentPage(detector.objects, detector.hasForms)
}

/** Combine adjacent paint operations on the same baseline into one editable line. */
private fun groupTextRuns(objects: List<PdfContentObject>): List<PdfContentObject> {
    val groups = mutableListOf<PdfContentObject>()
    for (item in objects) {
        val previous = groups.lastOrNull()
        if (previous?.text == null || item.text == null || previous.style != item.style || previous.em <= 0 ||
            abs(previous.em - item.em) > previous.em * .12f ||
            previous.axisX * item.axisX + previous.axisY * item.axisY < .995f) {
            groups += item; continue
        }
        val dx = item.baselineX - previous.endX
        val dy = item.baselineY - previous.endY
        val gap = dx * previous.axisX + dy * previous.axisY
        val perpendicular = abs(dx * previous.axisY - dy * previous.axisX)
        if (perpendicular > previous.em * .15f || gap < -previous.em * .12f || gap > previous.em * .8f) {
            groups += item; continue
        }
        val separator = if (gap > previous.em * .18f && !previous.text.last().isWhitespace() && !item.text.first().isWhitespace()) " " else ""
        val width = (item.endX - previous.baselineX) * previous.axisX + (item.endY - previous.baselineY) * previous.axisY
        groups[groups.lastIndex] = previous.copy(text = previous.text + separator + item.text,
            left = minOf(previous.left, item.left), top = minOf(previous.top, item.top),
            right = maxOf(previous.right, item.right), bottom = maxOf(previous.bottom, item.bottom),
            members = previous.members + item.members, endX = item.endX, endY = item.endY,
            advance = width / previous.em * 1000f)
    }
    return groups
}

internal fun detectContent(document: PDDocument, index: Int): PdfContentPage {
    val raw = detectRawContent(document, index)
    return raw.copy(objects = groupTextRuns(raw.objects))
}

internal fun editContent(document: PDDocument, index: Int, id: Int, replacement: String?, imageBytes: ByteArray? = null) {
    val raw = detectRawContent(document, index)
    val content = raw.copy(objects = groupTextRuns(raw.objects))
    val selected = content.objects.firstOrNull { it.id == id } ?: error("Content changed; reopen the editor")
    val originalRuns = raw.objects.associateBy { it.id }
    val page = document.getPage(index)
    // Isolate both resource dictionary and nested categories from inherited/shared resources.
    val dictionary = COSDictionary(page.resources.cosObject)
    for (key in listOf(COSName.FONT, COSName.XOBJECT)) {
        (dictionary.getDictionaryObject(key) as? COSDictionary)?.let { dictionary.setItem(key, COSDictionary(it)) }
    }
    page.resources = PDResources(dictionary)
    val tokens = pageTokens(page); val output = mutableListOf<Any>(); val args = mutableListOf<Any>(); var current = -1
    var fontName: COSName? = null; var size = selected.fontSize; var charSpace = 0f; var wordSpace = 0f
    data class State(val font: COSName?, val size: Float, val charSpace: Float, val wordSpace: Float)
    val stack = java.util.ArrayDeque<State>()
    for (token in tokens) {
        if (token !is Operator) { args += token; continue }
        current++
        when (token.name) {
            "q" -> stack.push(State(fontName, size, charSpace, wordSpace))
            "Q" -> if (stack.isNotEmpty()) stack.pop().let { fontName = it.font; size = it.size; charSpace = it.charSpace; wordSpace = it.wordSpace }
            "Tf" -> { fontName = args[0] as COSName; size = (args[1] as COSNumber).floatValue() }
            "Tc" -> charSpace = (args[0] as COSNumber).floatValue()
            "Tw" -> wordSpace = (args[0] as COSNumber).floatValue()
        }
        if (current !in selected.members) { output.addAll(args); output += token; args.clear(); continue }
        if (current != id) {
            // Remove painted text while retaining the original text-matrix advance for later content.
            val skipped = requireNotNull(originalRuns[current])
            output.add(COSArray().apply { add(COSFloat(-skipped.advance)) })
            output += Operator.getOperator("TJ"); args.clear(); continue
        }
        if (selected.text == null) {
            if (imageBytes != null) {
                val image = PDImageXObject.createFromByteArray(document, imageBytes, "replacement")
                output += page.resources.add(image); output += Operator.getOperator("Do")
            } // Delete only this Do occurrence; shared resource remains intact for other uses.
        } else {
            val text = replacement.orEmpty().replace('\n', ' ').replace('\r', ' ')
            require(text.length <= 10000)
            if (text.isEmpty()) {
                output.add(COSArray().apply { add(COSFloat(-requireNotNull(originalRuns[id]).advance)) })
                output += Operator.getOperator("TJ"); args.clear(); continue
            }
            val originalFont = requireNotNull(fontName)
            val fontFile = listOf("/system/fonts/Roboto-Regular.ttf", "/system/fonts/NotoSans-Regular.ttf").map(::File).first { it.isFile }
            val font = PDType0Font.load(document, fontFile)
            val bytes = font.encode(text) // Reject unsupported characters before changing content.
            // Raw stream writing bypasses setFont()/showText(): neither the glyph registration
            // nor PDDocument's deferred subset queue runs. Complete embedding explicitly.
            text.codePoints().forEach { font.addToSubset(it) }
            val newWidth = font.getStringWidth(text)
            font.subset()
            val name = page.resources.add(font)
            // Painted width differs from logical advance after a TJ positioning adjustment.
            // Fit against painted bounds so re-editing cannot shrink a full line into its first letter.
            val fitAdvance = ((selected.endX - selected.baselineX) * selected.axisX +
                (selected.endY - selected.baselineY) * selected.axisY) / selected.em.coerceAtLeast(.0001f) * 1000f
            val replacementSize = size * if (fitAdvance > 0 && newWidth > 0) minOf(1f, fitAdvance / newWidth) else 1f
            output += name; output += COSFloat(replacementSize); output += Operator.getOperator("Tf")
            output += COSFloat(0f); output += Operator.getOperator("Tc")
            output += COSFloat(0f); output += Operator.getOperator("Tw")
            val array = COSArray().apply { add(COSString(bytes)); add(COSFloat(newWidth - requireNotNull(originalRuns[id]).advance * size / replacementSize)) }
            output.add(array); output += Operator.getOperator("TJ")
            output += originalFont; output += COSFloat(size); output += Operator.getOperator("Tf")
            output += COSFloat(charSpace); output += Operator.getOperator("Tc")
            output += COSFloat(wordSpace); output += Operator.getOperator("Tw")
        }
        args.clear()
    }
    writePage(document, page, output)
}
