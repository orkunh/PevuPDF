package com.pevuPDF

import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pevuPDF.data.PdfRepository
import com.pevuPDF.ui.AppViewModel
import com.pevuPDF.ui.MainActivity
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class IncomingPdfTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun sharedFile(name: String, pages: Int): android.net.Uri {
        PdfRepository(context) // Initializes PDFBox resources.
        val directory = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(directory, name)
        PDDocument().use { document ->
            repeat(pages) { document.addPage(PDPage()) }
            document.save(file)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun verify(intent: Intent, pageCount: Int) = runBlocking {
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            lateinit var model: AppViewModel
            scenario.onActivity { model = ViewModelProvider(it)[AppViewModel::class.java] }
            withTimeout(20000) { while (model.state.value.doc == null || model.state.value.busy != null) delay(50) }
            assertEquals(pageCount, model.state.value.doc!!.pageCount)
            scenario.onActivity { model.closeDoc() }
            withTimeout(10000) { while (model.state.value.busy != null) delay(50) }
        }
    }

    @Test fun sharedPdfOpensInTheViewer() {
        val uri = sharedFile("incoming-one.pdf", 2)
        verify(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_SEND)
            .setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), 2)
    }

    @Test fun multipleSharedPdfsAreMerged() {
        val first = sharedFile("incoming-first.pdf", 1)
        val second = sharedFile("incoming-second.pdf", 2)
        verify(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_SEND_MULTIPLE)
            .setType("application/pdf").putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(first, second))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), 3)
    }
}
