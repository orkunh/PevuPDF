package com.pevuPDF.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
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
    AlertDialog(onDismissRequest = onCancel, title = { Text("PDF parolası") }, text = {
        Column {
            Text("Parola kaydedilmez. Düzenlediğiniz kopyayı korumak için Parolalı kaydet aracını kullanın.", fontSize = 12.sp)
            OutlinedTextField(password, { password = it }, Modifier.padding(top = 12.dp), singleLine = true,
                label = { Text("Parola") }, isError = wrong,
                supportingText = { if (wrong) Text("Parola yanlış. Yeniden deneyin.") },
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { IconButton(onClick = { visible = !visible }) { Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Parolayı göster/gizle") } })
        }
    }, confirmButton = { TextButton(enabled = password.isNotEmpty(), onClick = { onUnlock(password); password = "" }) { Text("Aç") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Vazgeç") } })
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
            Text(when (kind) { 6 -> "PDF sıkıştır"; 7 -> "Parolalı kopya kaydet"; 8 -> "Dışa aktar"; else -> "Görselden metin tanı" },
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            when (kind) {
                6 -> {
                    Text("PDF'deki görseller küçültülür. Metinler ve sayfa yapısı korunur. Kazanç belge içeriğine bağlıdır.", fontSize = 13.sp)
                    listOf(CompressionLevel.LIGHT to "Hafif · daha yüksek görsel kalite", CompressionLevel.BALANCED to "Dengeli · önerilen", CompressionLevel.STRONG to "Güçlü · daha küçük görseller").forEach { (value, label) ->
                        Row(Modifier.fillMaxWidth().selectable(level == value) { level = value }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(level == value, null); Text(label, fontSize = 13.sp)
                        }
                    }
                    Button(onClick = { onCompress(level); onClose() }, Modifier.fillMaxWidth()) { Text("Sıkıştır") }
                }
                7 -> {
                    Text("PDF'yi açmak için parola isteyen ayrı bir kopya oluşturun. Parolanızı güvenli bir yerde saklayın.", fontSize = 13.sp)
                    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Yeni parola · en az 4 karakter") }, singleLine = true,
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = { IconButton(onClick = { visible = !visible }) { Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Parolayı göster/gizle") } })
                    OutlinedTextField(repeat, { repeat = it }, Modifier.fillMaxWidth(), label = { Text("Parolayı tekrar girin") }, singleLine = true,
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(), isError = repeat.isNotEmpty() && repeat != password)
                    Button(enabled = password.length >= 4 && password == repeat, onClick = { onProtect(password); password = ""; repeat = ""; onClose() }, modifier = Modifier.fillMaxWidth()) { Text("Parolalı PDF kaydet") }
                    Text("Parola ile açılmış bir PDF'yi normal Farklı kaydet ile kaydetmek parolasız kopya üretir.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                8 -> {
                    OutlinedButton(onClick = { onPng(page); onClose() }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Image, null); Spacer(Modifier.width(12.dp)); Text("${page + 1}. sayfa → PNG") }
                    OutlinedButton(onClick = { onImages(); onClose() }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.FolderZip, null); Spacer(Modifier.width(12.dp)); Text("Tüm sayfalar → PNG / ZIP") }
                    OutlinedButton(onClick = { onText(); onClose() }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.TextSnippet, null); Spacer(Modifier.width(12.dp)); Text("Belge metni → TXT") }
                    Text("Taranmış sayfalardaki yazılar için Metin tanı aracını kullanın.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {
                    Text("${page + 1}. sayfadaki yazıları cihazınızda tanıyıp kopyalayın veya metin dosyasına kaydedin. Sonucu kullanmadan önce kontrol edin.", fontSize = 13.sp)
                    Button(onClick = { onOcr(page); onClose() }, Modifier.fillMaxWidth()) { Text("Bu sayfadan metin çıkar") }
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
            if (result.text.isEmpty()) Text("Metin bulunamadı. Daha net veya daha büyük yazılı bir sayfa deneyin.")
            else {
                TextButton(onClick = { clipboard.setText(AnnotatedString(result.text)) }) { Text("Tümünü kopyala") }
                LazyColumn(Modifier.heightIn(max = 400.dp)) { item { SelectionContainer { Text(result.text, fontSize = 14.sp) } } }
            }
        }
    }, confirmButton = { TextButton(onClick = onSave, enabled = result.text.isNotEmpty()) { Text("TXT kaydet") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Kapat") } })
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
            Text("Görsellerden PDF", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("${images.size} görsel · aşağıdaki sıra PDF sayfa sırasıdır", Modifier.padding(vertical = 8.dp), fontSize = 12.sp)
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(images, key = { _, uri -> uri.toString() }) { index, uri ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        ImportImageThumb(uri)
                        Text("${index + 1}. görsel", Modifier.weight(1f).padding(start = 12.dp), fontSize = 13.sp)
                        IconButton(enabled = index > 0, onClick = { images.add(index - 1, images.removeAt(index)) }) { Icon(Icons.Outlined.ArrowUpward, "Yukarı taşı") }
                        IconButton(enabled = index < images.lastIndex, onClick = { images.add(index + 1, images.removeAt(index)) }) { Icon(Icons.Outlined.ArrowDownward, "Aşağı taşı") }
                        IconButton(onClick = { images.remove(uri) }) { Icon(Icons.Outlined.Close, "Görseli kaldır") }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Yatay A4", Modifier.weight(1f)); Switch(landscape, { landscape = it }) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Kenar boşluğu", Modifier.weight(1f)); Switch(margins, { margins = it }) }
            Text("Görsel kalitesi: %${(quality * 100).toInt()}", fontSize = 12.sp)
            Slider(quality, { quality = it }, valueRange = .5f..1f)
            Button(enabled = images.isNotEmpty(), onClick = { onCreate(images.toList(), ImagePdfOptions(landscape, if (margins) 24f else 0f, quality)); onClose() }, modifier = Modifier.fillMaxWidth()) { Text("PDF oluştur") }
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
        bitmap?.let { Image(it.asImageBitmap(), "Seçilen görsel", Modifier.fillMaxSize()) } ?: Icon(Icons.Outlined.Image, null)
    }
}
