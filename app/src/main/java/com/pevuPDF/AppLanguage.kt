package com.pevuPDF

import android.app.Application
import android.annotation.SuppressLint
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import java.util.Locale

class PevuApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLanguage.initialize(this)
    }
}

/** Shared Android resources for Compose UI, background work and document errors. */
@SuppressLint("StaticFieldLeak") // Only Application and Application-derived contexts are retained.
object AppLanguage {
    private lateinit var app: Application
    private var localizedContext: Context? = null
    private var localizedConfiguration: Configuration? = null
    internal fun isInitialized() = ::app.isInitialized
    fun initialize(context: Context) { app = context.applicationContext as Application }
    private fun preferences(context: Context) = context.getSharedPreferences("pevu_pdf", Context.MODE_PRIVATE)

    fun selected(context: Context = app): String = if (Build.VERSION.SDK_INT >= 33) {
        context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
    } else preferences(context).getString("language", "").orEmpty()

    fun wrap(context: Context): Context {
        val tag = selected(context)
        if (tag.isEmpty()) return context
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        config.setLayoutDirection(Locale.forLanguageTag(tag))
        return context.createConfigurationContext(config)
    }

    fun select(context: Context, tag: String) {
        require(tag in listOf("", "en", "tr"))
        synchronized(this) { localizedContext = null; localizedConfiguration = null }
        if (Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
        } else {
            preferences(context).edit().putString("language", tag).apply()
        }
    }

    @Synchronized
    fun context(): Context {
        val configuration = app.resources.configuration
        if (localizedContext == null || localizedConfiguration != configuration) {
            localizedContext = wrap(app)
            localizedConfiguration = Configuration(configuration)
        }
        return localizedContext!!
    }
}

fun t(@StringRes id: Int, vararg args: Any): String =
    if (AppLanguage.isInitialized()) AppLanguage.context().getString(id, *args)
    else "Invalid operation ($id)" // Pure JVM validators can run without an Android Application.
