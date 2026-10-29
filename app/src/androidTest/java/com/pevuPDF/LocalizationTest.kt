package com.pevuPDF

import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class LocalizationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun resources(tag: String) = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply { setLocales(LocaleList(Locale.forLanguageTag(tag))) }
    ).resources

    @Test fun completeUiAndFormattedMessagesUseTheSelectedLanguage() {
        val en = resources("en")
        val tr = resources("tr")
        assertEquals("User guide", en.getString(R.string.user_guide))
        assertEquals("Kullanım rehberi", tr.getString(R.string.user_guide))
        assertEquals("3 pages selected", en.getString(R.string.selected_pages, 3))
        assertEquals("3 sayfa seçili", tr.getString(R.string.selected_pages, 3))
        assertEquals("Image quality: 75%", en.getString(R.string.image_quality, 75))
        assertEquals("Görsel kalitesi: 75%", tr.getString(R.string.image_quality, 75))
        assertTrue(en.getString(R.string.recovery_description, "Sample.pdf", 2).contains("Last open page: 2"))
        assertTrue(tr.getString(R.string.recovery_description, "Sample.pdf", 2).contains("Son açık sayfa: 2"))
    }

    @Test fun unsupportedDeviceLanguageFallsBackToEnglish() {
        assertEquals("User guide", resources("de").getString(R.string.user_guide))
        assertEquals("Updates on Google Play", resources("ja").getString(R.string.store_updates))
    }

    @Test fun supportedLanguagesAndPdfShareFiltersAreDeclared() {
        val manager = context.packageManager
        val app = manager.getApplicationInfo(context.packageName, 0)
        assertEquals("com.pevuPDF.PevuApplication", app.className)
        for (action in listOf(android.content.Intent.ACTION_SEND, android.content.Intent.ACTION_SEND_MULTIPLE)) {
            val intent = android.content.Intent(action).setType("application/pdf").setPackage(context.packageName)
            assertTrue("No PDF handler for $action", manager.queryIntentActivities(intent, 0).isNotEmpty())
        }
    }

    @Test fun previousLanguageOverrideIsClearedAndDeviceLanguageIsUsed() {
        val preferences = context.getSharedPreferences("pevu_pdf", android.content.Context.MODE_PRIVATE)
        preferences.edit().putString("language", "en").commit()
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(android.app.LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("en")
        }
        AppLanguage.initialize(context)
        assertFalse(preferences.contains("language"))
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            assertTrue(context.getSystemService(android.app.LocaleManager::class.java).applicationLocales.isEmpty)
        }
        val deviceLocale = android.content.res.Resources.getSystem().configuration.locales[0]
        val deadline = android.os.SystemClock.elapsedRealtime() + 5000
        while (AppLanguage.context().resources.configuration.locales[0] != deviceLocale && android.os.SystemClock.elapsedRealtime() < deadline) {
            android.os.SystemClock.sleep(50)
        }
        assertEquals(deviceLocale, AppLanguage.context().resources.configuration.locales[0])
    }
}
