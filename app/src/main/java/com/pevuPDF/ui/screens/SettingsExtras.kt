package com.pevuPDF.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pevuPDF.AppLanguage
import com.pevuPDF.BuildConfig
import com.pevuPDF.R
import com.pevuPDF.t

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.activity()
    else -> null
}

private fun openExternal(context: Context, intent: Intent, fallback: Intent? = null) {
    try { context.startActivity(intent) }
    catch (_: ActivityNotFoundException) {
        if (fallback != null) openExternal(context, fallback)
        else Toast.makeText(context, t(R.string.no_external_app), Toast.LENGTH_LONG).show()
    }
}

private fun openStore(context: Context) = openExternal(context,
    Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")),
    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")),
)

@Composable
fun SettingsExtras() {
    val context = LocalContext.current
    var languagePicker by rememberSaveable { mutableStateOf(false) }
    var guide by rememberSaveable { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    HorizontalDivider(Modifier.padding(vertical = 16.dp))
    TextButton(onClick = { languagePicker = true }) {
        Icon(Icons.Outlined.Language, null)
        Spacer(Modifier.width(12.dp))
        Text(t(R.string.language_label, when (AppLanguage.selected(context)) {
            "tr" -> "Türkçe"
            "en" -> "English"
            else -> t(R.string.system_language)
        }))
    }
    TextButton(onClick = { guide = true }) {
        Icon(Icons.AutoMirrored.Outlined.HelpOutline, null)
        Spacer(Modifier.width(12.dp)); Text(t(R.string.user_guide))
    }
    TextButton(onClick = {
        val subject = "Pevu PDF ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        openExternal(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${BuildConfig.SUPPORT_EMAIL}"))
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, t(R.string.support_draft, BuildConfig.VERSION_NAME, Build.VERSION.SDK_INT)))
    }) {
        Icon(Icons.Outlined.Email, null); Spacer(Modifier.width(12.dp)); Text(t(R.string.contact_support))
    }
    TextButton(onClick = { openStore(context) }) {
        Icon(Icons.Outlined.StarOutline, null); Spacer(Modifier.width(12.dp)); Text(t(R.string.rate_app))
    }
    TextButton(onClick = { openStore(context) }) {
        Icon(Icons.Outlined.SystemUpdate, null); Spacer(Modifier.width(12.dp)); Text(t(R.string.store_updates))
    }
    TextButton(onClick = { about = true }) {
        Icon(Icons.Outlined.Info, null); Spacer(Modifier.width(12.dp)); Text(t(R.string.about_app))
    }
    if (languagePicker) AlertDialog(onDismissRequest = { languagePicker = false },
        title = { Text(t(R.string.app_language)) },
        text = {
            Column {
                listOf("" to t(R.string.system_language), "tr" to "Türkçe", "en" to "English").forEach { (tag, label) ->
                    TextButton(onClick = {
                        languagePicker = false
                        if (AppLanguage.selected(context) != tag) {
                            AppLanguage.select(context, tag)
                            if (Build.VERSION.SDK_INT < 33) context.activity()?.recreate()
                        }
                    }, modifier = Modifier.fillMaxWidth()) {
                        RadioButton(AppLanguage.selected(context) == tag, onClick = null)
                        Spacer(Modifier.width(8.dp)); Text(label, Modifier.weight(1f))
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { languagePicker = false }) { Text(t(R.string.close_action)) } })
    if (guide) AlertDialog(onDismissRequest = { guide = false }, title = { Text(t(R.string.user_guide)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                listOf(R.string.guide_open_title to R.string.guide_open_body,
                    R.string.guide_edit_title to R.string.guide_edit_body,
                    R.string.guide_save_title to R.string.guide_save_body,
                    R.string.guide_password_title to R.string.guide_password_body,
                    R.string.guide_ocr_title to R.string.guide_ocr_body).forEach { (title, body) ->
                    Text(t(title), fontWeight = FontWeight.SemiBold)
                    Text(t(body))
                }
            }
        }, confirmButton = { TextButton(onClick = { guide = false }) { Text(t(R.string.close_action)) } })
    if (about) AlertDialog(onDismissRequest = { about = false }, title = { Text(t(R.string.about_app)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pevu PDF ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", fontWeight = FontWeight.Bold)
                Text(BuildConfig.DEVELOPER_NAME)
                Text(t(R.string.about_description))
                Text(t(R.string.about_libraries))
                Text(context.packageName, style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(onClick = { about = false }) { Text(t(R.string.close_action)) } })
}
