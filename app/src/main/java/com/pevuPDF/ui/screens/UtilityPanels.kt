package com.pevuPDF.ui.screens


import com.pevuPDF.t
import com.pevuPDF.R

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pevuPDF.data.CompressionLevel
import com.pevuPDF.data.ImagePdfOptions
import com.pevuPDF.ui.TextResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun UnlockDialog(wrong: Boolean, onUnlock: (String) -> Unit, onCancel: () -> Unit) {
    var password by remember(wrong) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onCancel, title = { Text(t(R.string.ui_440b76a8a8)) }, text = {
        Column {
            Text(t(R.string.ui_a9c7b3337b), fontSize = 12.sp)
            OutlinedTextField(password, { password = it }, Modifier.padding(top = 12.dp), singleLine = true,
                label = { Text(t(R.string.ui_e3962ceb93)) }, isError = wrong,
                supportingText = { if (wrong) Text(t(R.string.ui_035101d995)) },
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { IconButton(onClick = { visible = !visible }) { Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, t(R.string.ui_0218bcef48)) } })
        }
    }, confirmButton = { TextButton(enabled = password.isNotEmpty(), onClick = { onUnlock(password); password = "" }) { Text(t(R.string.ui_dcc084f9a2)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(t(R.string.ui_39a8d28c1c)) } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfUtilitySheet(kind: Int, page: Int, onClose: () -> Unit, onCompress: (CompressionLevel) -> Unit,
    onProtect: (String) -> Unit, onPng: (Int) -> Unit, onImages: () -> Unit, onText: () -> Unit, onOcr: (Int) -> Unit) {
    var level by remember { mutableStateOf(CompressionLevel.BALANCED) }
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(when (kind) { 6 -> t(R.string.ui_062116b585); 7 -> t(R.string.ui_bf1109e034); 8 -> t(R.string.ui_d4f745cb3b); else -> t(R.string.ui_cf0cfab5a4) },
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            when (kind) {
                6 -> {
                    Text(t(R.string.ui_e76e89e64f), fontSize = 13.sp)
                    listOf(CompressionLevel.LIGHT to t(R.string.ui_c3a2223879), CompressionLevel.BALANCED to t(R.string.ui_8e94e57d8b), CompressionLevel.STRONG to t(R.string.ui_1b5049774f)).forEach { (value, label) ->
                        Row(Modifier.fillMaxWidth().selectable(level == value) { level = value }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(level == value, null); Text(label, fontSize = 13.sp)
                        }
                    }
                    Button(onClick = { onCompress(level); onClose() }, Modifier.fillMaxWidth()) { Text(t(R.string.ui_266d5a39fa)) }
                }
                7 -> {
                    Text(t(R.string.ui_b472ecf0e1), fontSize = 13.sp)
                    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text(t(R.string.ui_2fceb4cd97)) }, singleLine = true,
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = { IconButton(onClick = { visible = !visible }) { Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, t(R.string.ui_0218bcef48)) } })
                    OutlinedTextField(repeat, { repeat = it }, Modifier.fillMaxWidth(), label = { Text(t(R.string.ui_960a1660fd)) }, singleLine = true,
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(), isError = repeat.isNotEmpty() && repeat != password)
                    Button(enabled = password.length >= 4 && password == repeat, onClick = { onProtect(password); password = ""; repeat = ""; onClose() }, modifier = Modifier.fillMaxWidth()) { Text(t(R.string.ui_766200affc)) }
                    Text(t(R.string.ui_61880857a8), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                8 -> {
                    OutlinedButton(onClick = { onPng(page); onClose() }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Image, null); Spacer(Modifier.width(12.dp)); Text(t(R.string.page_png, page + 1)) }
                    OutlinedButton(onClick = { onImages(); onClose() }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.FolderZip, null); Spacer(Modifier.width(12.dp)); Text(t(R.string.ui_b19f8dc5fc)) }
                    OutlinedButton(onClick = { onText(); onClose() }, Modifier.fillMaxWidth()) { Icon(Icons.AutoMirrored.Outlined.TextSnippet, null); Spacer(Modifier.width(12.dp)); Text(t(R.string.ui_d6fa17bf9a)) }
                    Text(t(R.string.ui_8ece830765), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {
                    Text(t(R.string.ocr_page_help, page + 1), fontSize = 13.sp)
                    Button(onClick = { onOcr(page); onClose() }, Modifier.fillMaxWidth()) { Text(t(R.string.ui_e12403759b)) }
                }
            }
        }
    }
}

@Composable
fun RecognizedTextDialog(result: TextResult, onClose: () -> Unit, onSave: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    AlertDialog(onDismissRequest = onClose, title = { Text(result.title) }, text = {
        Column {
            if (result.text.isEmpty()) Text(t(R.string.ui_10f4223aca))
            else {
                TextButton(onClick = { clipboard.setText(AnnotatedString(result.text)) }) { Text(t(R.string.ui_ffa97da5e4)) }
                LazyColumn(Modifier.heightIn(max = 400.dp)) { item { SelectionContainer { Text(result.text, fontSize = 14.sp) } } }
            }
        }
    }, confirmButton = { TextButton(onClick = onSave, enabled = result.text.isNotEmpty()) { Text(t(R.string.ui_5d16db39e1)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(t(R.string.ui_7b31a9fc48)) } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagesToPdfSheet(uris: List<Uri>, onClose: () -> Unit, onCreate: (List<Uri>, ImagePdfOptions) -> Unit) {
    val images = remember(uris) { uris.take(100).toMutableStateList() }
    var landscape by remember { mutableStateOf(false) }
    var margins by remember { mutableStateOf(true) }
    var quality by remember { mutableFloatStateOf(.85f) }
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.9f).padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text(t(R.string.ui_fc0a31f71e), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(t(R.string.image_order, images.size), Modifier.padding(vertical = 8.dp), fontSize = 12.sp)
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(images, key = { _, uri -> uri.toString() }) { index, uri ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        ImportImageThumb(uri)
                        Text(t(R.string.image_number, index + 1), Modifier.weight(1f).padding(start = 12.dp), fontSize = 13.sp)
                        IconButton(enabled = index > 0, onClick = { images.add(index - 1, images.removeAt(index)) }) { Icon(Icons.Outlined.ArrowUpward, t(R.string.ui_6820b3bd24)) }
                        IconButton(enabled = index < images.lastIndex, onClick = { images.add(index + 1, images.removeAt(index)) }) { Icon(Icons.Outlined.ArrowDownward, t(R.string.ui_9b1be60f99)) }
                        IconButton(onClick = { images.remove(uri) }) { Icon(Icons.Outlined.Close, t(R.string.ui_29e06a9820)) }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) { Text(t(R.string.ui_fce9851f0f), Modifier.weight(1f)); Switch(landscape, { landscape = it }) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text(t(R.string.ui_c89bdf443c), Modifier.weight(1f)); Switch(margins, { margins = it }) }
            Text(t(R.string.image_quality, (quality * 100).toInt()), fontSize = 12.sp)
            Slider(quality, { quality = it }, valueRange = .5f..1f)
            Button(enabled = images.isNotEmpty(), onClick = { onCreate(images.toList(), ImagePdfOptions(landscape, if (margins) 24f else 0f, quality)); onClose() }, modifier = Modifier.fillMaxWidth()) { Text(t(R.string.ui_637e515aa3)) }
        }
    }
}

@Composable
private fun ImportImageThumb(uri: Uri) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
                val options = android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = 1
                    while (bounds.outWidth / inSampleSize > 200 || bounds.outHeight / inSampleSize > 200) inSampleSize *= 2
                }
                context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, options) }
            } catch (_: Exception) { null }
        }
    }
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        bitmap?.let { Image(it.asImageBitmap(), t(R.string.ui_3d4b6b3668), Modifier.fillMaxSize()) } ?: Icon(Icons.Outlined.Image, null)
    }
}
