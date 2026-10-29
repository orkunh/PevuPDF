package com.pevuPDF

import android.app.Application
import android.annotation.SuppressLint
import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes

class PevuApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLanguage.initialize(this)
    }
}

/** Shared Android resources for Compose UI, background work and document errors. */
@SuppressLint("StaticFieldLeak") // Only the Application is retained; no Activity contexts.
object AppLanguage {
    private lateinit var app: Application
    internal fun isInitialized() = ::app.isInitialized
    fun initialize(context: Context) {
        app = context.applicationContext as Application
        // Migrate earlier versions that allowed an application-specific language.
        val preferences = app.getSharedPreferences("pevu_pdf", Context.MODE_PRIVATE)
        if (preferences.contains("language")) preferences.edit().remove("language").apply()
        if (Build.VERSION.SDK_INT >= 33) {
            val manager = app.getSystemService(LocaleManager::class.java)
            if (!manager.applicationLocales.isEmpty) manager.applicationLocales = LocaleList.getEmptyLocaleList()
        }
    }

    // Android updates these resources when the device language changes.
    fun context(): Context = app
}

fun t(@StringRes id: Int, vararg args: Any): String =
    if (AppLanguage.isInitialized()) AppLanguage.context().getString(id, *args)
    else "Invalid operation ($id)" // Pure JVM validators can run without an Android Application.
