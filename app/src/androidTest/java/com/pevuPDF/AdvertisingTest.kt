package com.pevuPDF

import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAdView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdvertisingTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    @Test fun developmentNeverRequestsPublisherLiveAdUnit() {
        assertTrue(BuildConfig.DEBUG)
        assertEquals("ca-app-pub-3940256099942544/2247696110", BuildConfig.HOME_NATIVE_AD_UNIT_ID)
        @Suppress("DEPRECATION")
        val info = context.packageManager.getApplicationInfo(context.packageName,PackageManager.GET_META_DATA)
        assertTrue(info.metaData.getString("com.google.android.gms.ads.APPLICATION_ID")!!.matches(Regex("ca-app-pub-[0-9]{16}~[0-9]{10}")))
        assertTrue(info.metaData.getBoolean("com.google.android.gms.ads.DELAY_APP_MEASUREMENT_INIT"))
    }

    @Test fun nativeCardHasVisibleAdAttributionAndSeparatedMedia() {
        instrumentation.runOnMainSync {
            val view = LayoutInflater.from(context).inflate(R.layout.home_native_ad,null) as NativeAdView
            assertEquals(context.getString(R.string.ad_attribution),view.findViewById<TextView>(R.id.ad_badge).text.toString())
            val media = view.findViewById<MediaView>(R.id.ad_media)
            assertTrue(media.layoutParams.height >= 120 * context.resources.displayMetrics.density)
            assertNotNull(view.findViewById<TextView>(R.id.ad_action))
            view.destroy()
        }
    }
}
