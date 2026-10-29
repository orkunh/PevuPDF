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
                    s.showText("Original secret"); s.showText(" Keep following"); s.endText()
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
