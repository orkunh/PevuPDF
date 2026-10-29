package com.pevuPDF

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pevuPDF.data.*
import com.pevuPDF.ui.AppViewModel
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PdfWorkflowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private lateinit var repo: PdfRepository
    private lateinit var source: File

    @Before fun setUp() {
        repo = PdfRepository(context)
        source = File(context.filesDir, "workflow-sample.pdf")
        PDDocument().use { document ->
            repeat(3) { index ->
                val page = PDPage(PDRectangle(400f + index * 10, 600f))
                document.addPage(page)
                PDPageContentStream(document, page).use { stream ->
                    stream.beginText(); stream.setFont(PDType1Font.HELVETICA, 20f)
                    stream.newLineAtOffset(30f, 540f); stream.showText("Workshop page ${index + 1} - search sample"); stream.endText()
                }
            }
            document.save(source)
        }
    }

    @Test fun organizeExtractAndSearchPreserveContent() = runBlocking {
        val organized = repo.organize(source, listOf(2, 0, 1), mapOf(2 to 1))
        PDDocument.load(organized).use { document ->
            assertEquals(3, document.numberOfPages)
            assertEquals(90, document.getPage(0).rotation)
            assertEquals(420f, document.getPage(0).mediaBox.width)
        }
        val hits = repo.search(organized, "page 3")
        assertEquals(1, hits.size); assertEquals(0, hits.single().page)
        val extracted = repo.organize(organized, listOf(2, 0), emptyMap())
        assertEquals(2, repo.openRenderer(extracted).use { it.pageCount })
        assertEquals(1, repo.search(extracted, "page 3").single().page)
        assertTrue(repo.search(extracted, "page 2").single().excerpt.contains("page 2"))
    }

    @Test fun marksAndTurkishTextSurviveSaveAndRenderAtEveryRotation() = runBlocking {
        for (rotation in listOf(0, 90, 180, 270)) {
            val rotated = repo.organize(source, listOf(0), mapOf(0 to rotation / 90))
            val marked = repo.annotate(rotated, 0, listOf(
                PageMark(MarkTool.PEN, listOf(PagePoint(.2f, .3f), PagePoint(.5f, .3f))),
                PageMark(MarkTool.HIGHLIGHT, listOf(PagePoint(.2f, .4f), PagePoint(.6f, .4f))),
                PageMark(MarkTool.UNDERLINE, listOf(PagePoint(.2f, .5f), PagePoint(.6f, .5f))),
                PageMark(MarkTool.SIGNATURE, listOf(PagePoint(.4f, .7f), PagePoint(.6f, .65f))),
                PageMark(MarkTool.TEXT, listOf(PagePoint(.1f, .6f)), "Türkçe: İğüşöç ı"),
            ))
            assertEquals(1, repo.search(marked, "Türkçe").size)
            repo.openRenderer(marked).use { renderer ->
                val bitmap = renderer.render(0, 600)
                val pixel = bitmap.getPixel((bitmap.width * .35f).toInt(), (bitmap.height * .3f).toInt())
                assertTrue("Blue mark misplaced at rotation $rotation", android.graphics.Color.blue(pixel) > android.graphics.Color.red(pixel) + 30)
            }
        }
    }

    @Test fun viewModelUndoRedoRestorePageCountAndSavedState() = runBlocking {
        val vm = withContext(Dispatchers.Main) { AppViewModel(context.applicationContext as android.app.Application) }
        withContext(Dispatchers.Main) { vm.open(android.net.Uri.fromFile(source)) }
        awaitIdle(vm)
        assertEquals(3, vm.state.value.doc!!.pageCount)
        withContext(Dispatchers.Main) { vm.deletePage(2) }
        awaitIdle(vm)
        assertEquals(2, vm.state.value.doc!!.pageCount); assertTrue(vm.state.value.canUndo)
        withContext(Dispatchers.Main) { vm.undo(1) }
        awaitIdle(vm)
        assertEquals(3, vm.state.value.doc!!.pageCount); assertFalse(vm.state.value.doc!!.modified)
        withContext(Dispatchers.Main) { vm.redo(2) }
        awaitIdle(vm)
        assertEquals(2, vm.state.value.doc!!.pageCount); assertTrue(vm.state.value.doc!!.modified)
        withContext(Dispatchers.Main) { vm.closeDoc() }
        awaitIdle(vm)
    }

    private suspend fun awaitIdle(vm: AppViewModel) {
        withTimeout(20_000) { while (vm.state.value.busy != null) delay(30) }
    }

    @Test fun encryptedExportRequiresPasswordAndReopensForEditing() = runBlocking {
        val utilities = PdfUtilities(context)
        val protected = utilities.encrypt(source, "Pevu-1234")
        try {
            repo.importToWork(android.net.Uri.fromFile(protected))
            fail("Password should be required")
        } catch (_: PasswordRequiredException) { }
        try {
            repo.importToWork(android.net.Uri.fromFile(protected), "wrong")
            fail("Incorrect password must be rejected")
        } catch (_: PasswordRequiredException) { }
        val opened = repo.importToWork(android.net.Uri.fromFile(protected), "Pevu-1234")
        assertEquals(3, repo.openRenderer(opened).use { it.pageCount })
        assertEquals(3, repo.search(opened, "Workshop").size)
        PDDocument.load(opened).use { assertFalse(it.isEncrypted) }
    }

    @Test fun imagePdfExportsAndCompressionKeepContent() = runBlocking {
        val bitmap = android.graphics.Bitmap.createBitmap(800, 1200, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bitmap).apply {
            drawColor(android.graphics.Color.WHITE)
            drawText("PEVU PDF IMAGE", 50f, 150f, android.graphics.Paint().apply { color = android.graphics.Color.BLUE; textSize = 50f })
        }
        val image = File(context.filesDir, "sample-image.png")
        image.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
        val utilities = PdfUtilities(context)
        val pdf = utilities.imagesToPdf(listOf(android.net.Uri.fromFile(image), android.net.Uri.fromFile(image)), ImagePdfOptions())
        assertEquals(2, repo.openRenderer(pdf).use { it.pageCount })
        val png = utilities.exportPng(pdf, 0)
        assertTrue(png.length() > 100)
        val pngBounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(png.absolutePath, pngBounds)
        assertEquals(1800, pngBounds.outWidth)
        val zip = utilities.exportImages(pdf)
        java.util.zip.ZipFile(zip).use { archive ->
            assertEquals(2, archive.size())
            assertNotNull(archive.getEntry("Sayfa-0001.png"))
        }
        val compressed = utilities.compress(pdf, CompressionLevel.STRONG)
        assertTrue(compressed.after <= compressed.before)
        assertEquals(2, repo.openRenderer(compressed.file).use { it.pageCount })
        val textCompressed = utilities.compress(source, CompressionLevel.BALANCED)
        assertEquals(3, repo.search(textCompressed.file, "Workshop").size)
        assertTrue(utilities.exportText(source).readText().contains("Workshop page 3"))
    }

    @Test fun recoverySurvivesWorkingCopyRemovalAndCanBeDiscarded() = runBlocking {
        val session = SessionStore(context)
        session.clear()
        val edited = repo.delete(source, 2)
        session.save(edited, "Kurtarma.pdf", 1, true)
        edited.delete()
        val recovered = SessionStore(context).load()!!
        assertEquals("Kurtarma.pdf", recovered.name)
        assertEquals(1, recovered.page)
        assertTrue(recovered.modified)
        assertEquals(2, repo.openRenderer(recovered.file).use { it.pageCount })
        val work = repo.restoreCopy(recovered.file)
        session.save(work, recovered.name, 0, true)
        assertEquals(0, session.load()!!.page)
        session.clear()
        assertNull(SessionStore(context).load())
    }

    @Test fun bundledOcrRecognizesRenderedPageWithoutInternetPermission() = runBlocking {
        val permissions = context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse(permissions.contains("android.permission.INTERNET"))
        val text = withTimeout(60_000) { PdfUtilities(context).ocr(source, 0) }
        assertTrue("Unexpected OCR output: $text", text.contains("Workshop", ignoreCase = true))
    }
}
