package com.pevuPDF.ui.screens

import com.pevuPDF.t
import com.pevuPDF.R

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pevuPDF.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    var html by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        html = withContext(Dispatchers.IO) { context.assets.open("index.html").bufferedReader(Charsets.UTF_8).use { it.readText() } }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Scaffold(Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 32.dp), topBar = {
            TopAppBar(title = { Text(t(R.string.ui_94871b34ad)) }, navigationIcon = {
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, t(R.string.ui_7b31a9fc48)) }
            }, actions = {
                TextButton(onClick = {
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL))) }
                    catch (_: Exception) { android.widget.Toast.makeText(context, BuildConfig.PRIVACY_POLICY_URL, android.widget.Toast.LENGTH_LONG).show() }
                }) { Text(t(R.string.ui_63aafe16e6)) }
            })
        }) { padding ->
            val policy = html
            if (policy == null) LinearProgressIndicator(Modifier.padding(padding).fillMaxWidth())
            else AndroidView(factory = { ctx -> WebView(ctx).apply {
                settings.javaScriptEnabled = false
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val uri = request.url
                        if (uri.host == Uri.parse(BuildConfig.PRIVACY_POLICY_URL).host && uri.fragment != null) return false
                        if (uri.scheme == "https" || uri.scheme == "mailto") {
                            try { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            catch (_: Exception) { android.widget.Toast.makeText(ctx, BuildConfig.SUPPORT_EMAIL, android.widget.Toast.LENGTH_LONG).show() }
                        }
                        return true
                    }
                }
                loadDataWithBaseURL(BuildConfig.PRIVACY_POLICY_URL + "/", policy, "text/html", "UTF-8", null)
            } }, modifier = Modifier.padding(padding).fillMaxSize(), onRelease = { it.stopLoading(); it.destroy() })
        }
    }
}
