package com.pevuPDF

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pevuPDF.data.DevicePdfLibrary
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Run separately with MANAGE_EXTERNAL_STORAGE denied. */
@RunWith(AndroidJUnit4::class)
class DevicePdfDeniedTest {
    @Test fun noAccessMeansNoIndexAndNoProviderReads() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        org.junit.Assume.assumeFalse("Run the denied-access group as documented", DevicePdfLibrary.hasAccess(context))
        assertFalse(DevicePdfLibrary.hasAccess(context))
        assertTrue(DevicePdfLibrary.scan(context).isEmpty())
        val root = android.os.Environment.getExternalStorageDirectory()
        val uri = DevicePdfLibrary.uri(context,root,java.io.File(root,"Download/denied.pdf"))
        try { context.contentResolver.openInputStream(uri)?.close(); fail("Read must be denied") }
        catch (_: SecurityException) { }
    }
}
