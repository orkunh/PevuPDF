package com.pevuPDF

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BrandAssetTest {
    @Test fun renderStoreIconAndVerifyBrand() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("Pevu PDF", context.getString(R.string.app_name))
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        context.getDrawable(R.drawable.ic_launcher_background)!!.apply { setBounds(0, 0, 512, 512); draw(canvas) }
        context.getDrawable(R.drawable.ic_launcher_foreground)!!.apply { setBounds(-64, -64, 576, 576); draw(canvas) }
        File(context.filesDir, "pevu-play-icon.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertEquals(android.graphics.Color.rgb(229, 37, 42), bitmap.getPixel(0, 0))
        bitmap.recycle()
    }
}
