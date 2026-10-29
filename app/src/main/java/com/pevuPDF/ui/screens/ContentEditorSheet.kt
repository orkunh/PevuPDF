package com.pevuPDF.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.pevuPDF.R
import com.pevuPDF.t
import com.pevuPDF.data.*
import com.pevuPDF.ui.DocState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentEditorSheet(doc: DocState, page: Int, load: suspend (Int) -> PdfContentPage,
    change: (Int, Int, String?, Uri?) -> Unit, dismiss: () -> Unit) {
    var content by remember(doc.version, page) { mutableStateOf<PdfContentPage?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<PdfContentObject?>(null) }
    var text by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val item = selected
        if (uri != null && item != null) { change(page, item.id, null, uri); dismiss() }
    }
    LaunchedEffect(doc.version, page) {
        try { content = load(page); bitmap = withContext(Dispatchers.IO) { doc.renderer.render(page, 1000) } }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { error = e.localizedMessage ?: t(R.string.content_error) }
    }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), modifier = Modifier.fillMaxHeight(.95f)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text(t(R.string.content_title), style = MaterialTheme.typography.titleLarge)
            Text(t(R.string.content_hint), Modifier.padding(vertical = 8.dp))
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (content == null && error == null) CircularProgressIndicator()
            selected?.let { item ->
                Spacer(Modifier.height(16.dp))
                if (item.text != null) {
                    OutlinedTextField(text, { text = it.take(10000) }, singleLine = true, label = { Text(t(R.string.content_text)) }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { change(page, item.id, text, null); dismiss() }) { Text(t(R.string.content_apply)) }
                } else Button(onClick = { picker.launch(arrayOf("image/png", "image/jpeg", "image/webp")) }) { Text(t(R.string.content_replace_image)) }
                TextButton(onClick = { deleting = true }) { Text(t(R.string.content_delete)) }
            }
            bitmap?.let { preview ->
                BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(preview.width.toFloat() / preview.height)) {
                    Image(preview.asImageBitmap(), t(R.string.content_title), Modifier.fillMaxSize())
                    content?.objects?.forEach { item ->
                        val width = (item.right - item.left).coerceAtLeast(.01f)
                        val height = (item.bottom - item.top).coerceAtLeast(.01f)
                        Box(Modifier.offset(maxWidth * item.left, maxHeight * item.top)
                            .size(maxWidth * width, maxHeight * height)
                            .border(if (selected?.id == item.id) 2.dp else 1.dp,
                                if (item.text == null) Color(0xFF127A45) else MaterialTheme.colorScheme.primary)
                            .semantics { contentDescription = item.text ?: t(R.string.content_replace_image) }
                            .clickable { selected = item; text = item.text.orEmpty() })
                    }
                }
            }
            if (content?.hasForms == true) Text(t(R.string.content_forms), Modifier.padding(top = 12.dp))
            if (content?.objects?.isEmpty() == true) Text(t(R.string.content_empty))
            Spacer(Modifier.height(28.dp))
        }
    }
    if (deleting) AlertDialog(onDismissRequest = { deleting = false }, title = { Text(t(R.string.content_delete)) },
        text = { Text(t(R.string.content_delete_confirm)) },
        confirmButton = { TextButton(onClick = { selected?.let { change(page, it.id, "", null) }; dismiss() }) { Text(t(R.string.content_delete)) } },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text(t(R.string.library_cancel)) } })
}
