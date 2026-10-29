package com.pevuPDF

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pevuPDF.data.*
import com.tom_roush.pdfbox.pdmodel.*
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ContentEditingTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun replacingTextRemovesOriginalAndPreservesFollowingText() = runBlocking {
        val repo = PdfRepository(context)
        for (rotation in listOf(0,90,180,270)) {
            val source = File(context.cacheDir, "content-$rotation.pdf")
            PDDocument().use { doc ->
                val page = PDPage(PDRectangle(400f,600f)); page.rotation = rotation; doc.addPage(page)
                PDPageContentStream(doc,page).use { s ->
                    s.beginText(); s.setFont(PDType1Font.HELVETICA,18f); s.newLineAtOffset(30f,500f)
                    s.showText("Original secret"); s.newLineAtOffset(0f,-40f); s.showText("Keep following"); s.endText()
                }; doc.save(source)
            }
            val detected = repo.content(source,0)
            assertEquals(2,detected.objects.size)
            val item = detected.objects.first { it.text == "Original secret" }
            assertTrue(item.right > item.left); assertTrue(item.bottom > item.top)
            val changed = repo.changeContent(source,0,item.id,"Türkçe İğüşöç",null)
            PDDocument.load(changed).use { d ->
                val text = PDFTextStripper().getText(d)
                assertFalse(text, text.contains("Original secret")); assertTrue("rotation=$rotation: $text", text.replace(Regex("\\s+"), "").contains("Türkçeİğüşöç")); assertTrue("rotation=$rotation: $text", text.replace(Regex("\\s+"), "").contains("Keepfollowing"))
            }
            val followingBefore = detected.objects.last()
            val followingAfter = repo.content(changed,0).objects.last()
            assertEquals(followingBefore.left,followingAfter.left,.001f)
            assertEquals(followingBefore.top,followingAfter.top,.001f)
            repo.openRenderer(changed).use { assertTrue(it.render(0,400).width > 0) }
        }
    }
    @Test fun fragmentedLettersBecomeEditableLineAndReplacementIsActuallyVisible() = runBlocking {
        val repo = PdfRepository(context)
        for (rotation in listOf(0,90,180,270)) {
            val source = File(context.cacheDir,"fragmented-$rotation.pdf")
            PDDocument().use { doc ->
                val page = PDPage(PDRectangle(400f,600f)); page.rotation = rotation; doc.addPage(page)
                PDPageContentStream(doc,page).use { s ->
                    s.beginText(); s.setFont(PDType1Font.HELVETICA,18f); s.newLineAtOffset(30f,500f)
                    "Broken letters".forEach { s.showText(it.toString()) }
                    s.newLineAtOffset(0f,-50f); s.showText("Keep next line"); s.endText()
                }; doc.save(source)
            }
            val detected = repo.content(source,0)
            assertEquals(2,detected.objects.size)
            val line = detected.objects.first()
            assertEquals("Broken letters",line.text)
            assertTrue(line.members.size > 1)
            val changed = repo.changeContent(source,0,line.id,"Türkçe İğüşöç",null)
            PDDocument.load(changed).use { doc ->
                val text = PDFTextStripper().getText(doc).replace(Regex("\\s+"), "")
                assertFalse(text.contains("Brokenletters")); assertTrue(text.contains("Türkçeİğüşöç"))
                assertTrue(text.contains("Keepnextline"))
            }
            val after = repo.content(changed,0)
            val newLine = after.objects.first()
            val following = after.objects.last()
            assertEquals(detected.objects.last().left,following.left,.001f)
            assertEquals(detected.objects.last().top,following.top,.001f)
            repo.openRenderer(changed).use { renderer ->
                val bitmap = renderer.render(0,600)
                var ink = 0
                for (y in (newLine.top*bitmap.height).toInt().coerceAtLeast(0) until (newLine.bottom*bitmap.height).toInt().coerceAtMost(bitmap.height))
                    for (x in (newLine.left*bitmap.width).toInt().coerceAtLeast(0) until (newLine.right*bitmap.width).toInt().coerceAtMost(bitmap.width)) {
                        val c = bitmap.getPixel(x,y)
                        if (Color.red(c) < 180 && Color.green(c) < 180 && Color.blue(c) < 180) ink++
                    }
                File(context.filesDir,"line-edit-render-$rotation.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
                changed.copyTo(File(context.filesDir,"line-edit-result-$rotation.pdf"),overwrite = true)
                assertTrue("Replacement glyphs must be painted at rotation $rotation, ink=$ink; object=$newLine; bitmap=${bitmap.width}x${bitmap.height}",ink > 100)
            }
            // Re-edit the embedded subset and delete a whole line without touching its neighbour.
            val second = repo.changeContent(changed,0,newLine.id,"Visible again",null)
            val secondLine = repo.content(second,0).objects.first()
            assertEquals("Visible again",secondLine.text)
            assertTrue("Re-edit must retain readable line width",secondLine.right - secondLine.left > (newLine.right - newLine.left) * .5f)
            val deleted = repo.changeContent(second,0,repo.content(second,0).objects.first().id,"",null)
            assertEquals(listOf("Keep next line"),repo.content(deleted,0).objects.map { it.text })
        }
    }

    @Test fun absoluteLetterMatricesAndRotatedTextStayAWholeReadableLine() = runBlocking {
        val repo = PdfRepository(context)
        for (verticalBaseline in listOf(false,true)) {
            val source = File(context.cacheDir,"absolute-$verticalBaseline.pdf")
            PDDocument().use { doc ->
                val page = PDPage(PDRectangle(400f,600f)); doc.addPage(page)
                PDPageContentStream(doc,page).use { s ->
                    s.beginText(); s.setFont(PDType1Font.HELVETICA,1f)
                    var offset = 0f
                    "Positioned text".forEach { character ->
                        s.setTextMatrix(if (verticalBaseline) com.tom_roush.pdfbox.util.Matrix(0f,18f,-18f,0f,100f,100f+offset)
                            else com.tom_roush.pdfbox.util.Matrix(18f,0f,0f,18f,30f+offset,500f))
                        s.showText(character.toString())
                        offset += PDType1Font.HELVETICA.getStringWidth(character.toString()) / 1000f * 18f
                    }
                    s.endText()
                }; doc.save(source)
            }
            val line = repo.content(source,0).objects.single()
            assertEquals("Positioned text",line.text)
            val changed = repo.changeContent(source,0,line.id,"Visible text",null)
            PDDocument.load(changed).use { doc ->
                val font = doc.getPage(0).resources.fontNames.map { doc.getPage(0).resources.getFont(it) }
                    .first { it is com.tom_roush.pdfbox.pdmodel.font.PDType0Font }
                assertNotNull("Replacement font program must be embedded",font.fontDescriptor.fontFile2)
            }
            val after = repo.content(changed,0).objects.single()
            assertEquals("Visible text",after.text)
            assertEquals(line.baselineX,after.baselineX,.01f); assertEquals(line.baselineY,after.baselineY,.01f)
            repo.openRenderer(changed).use { r ->
                val bitmap = r.render(0,600); var ink = 0
                for (y in (after.top*bitmap.height).toInt().coerceAtLeast(0) until (after.bottom*bitmap.height).toInt().coerceAtMost(bitmap.height))
                    for (x in (after.left*bitmap.width).toInt().coerceAtLeast(0) until (after.right*bitmap.width).toInt().coerceAtMost(bitmap.width))
                        if (Color.red(bitmap.getPixel(x,y)) < 180) ink++
                assertTrue("Absolute positioned replacement must be visible",ink > 100)
            }
        }
    }

    @Test fun imageReplacementAndDeletionOnlyChangeSelectedOccurrence() = runBlocking {
        val repo = PdfRepository(context)
        val source = File(context.cacheDir,"image-content.pdf")
        val replacement = File(context.cacheDir,"replacement.png")
        val blue = Bitmap.createBitmap(20,20,Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        replacement.outputStream().use { blue.compress(Bitmap.CompressFormat.PNG,100,it) }; blue.recycle()
        PDDocument().use { doc ->
            val red = Bitmap.createBitmap(20,20,Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
            val image = LosslessFactory.createFromImage(doc,red); red.recycle()
            repeat(2) { val page = PDPage(PDRectangle(200f,200f)); doc.addPage(page)
                PDPageContentStream(doc,page).use { it.drawImage(image,20f,20f,50f,50f); it.drawImage(image,100f,20f,50f,50f) } }
            doc.save(source)
        }
        val item = repo.content(source,0).objects.first()
        val result = repo.changeContent(source,0,item.id,null,android.net.Uri.fromFile(replacement))
        repo.openRenderer(result).use { r ->
            val page = r.render(0,200)
            assertEquals(Color.BLUE,page.getPixel(40,150)); assertEquals(Color.RED,page.getPixel(120,150))
            assertEquals(Color.RED,r.render(1,200).getPixel(40,150))
        }
        val deleted = repo.changeContent(result,0,repo.content(result,0).objects.first().id,"",null)
        assertEquals(1,repo.content(deleted,0).objects.size)
    }
    @Test fun deviceIndexReadsUnopenedPdf() = runBlocking {
        val root = android.os.Environment.getExternalStorageDirectory()
        val sample = File(root, "Download/pevu-discovery-test.pdf")
        try {
            org.junit.Assume.assumeTrue("Run the granted-access group as documented", DevicePdfLibrary.hasAccess(context))
            sample.parentFile!!.mkdirs()
            PDDocument().use { doc -> doc.addPage(PDPage()); doc.save(sample) }
            val item = DevicePdfLibrary.scan(context).first { it.name == sample.name }
            assertEquals(0L, item.lastOpened)
            val uri = android.net.Uri.parse(item.uri)
            context.contentResolver.openInputStream(uri)!!.use { assertEquals('%'.code, it.read()) }
        } finally {
                sample.delete()
        }
    }
    @Test fun storagePathChecksRejectTraversalAndPrivateFolders() {
        assertFalse(DevicePdfLibrary.allowed("../secret.pdf"))
        assertFalse(DevicePdfLibrary.allowed("Android/data/pkg/a.pdf"))
        assertFalse(DevicePdfLibrary.allowed("Android/obb/pkg/a.pdf"))
        assertTrue(DevicePdfLibrary.allowed("Android/media/pkg/a.pdf"))
        assertTrue(DevicePdfLibrary.allowed("Download/a.PDF"))
    }
}
