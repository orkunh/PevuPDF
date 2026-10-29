package com.pevuPDF.ui.screens

import com.pevuPDF.t

import android.graphics.Bitmap
import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import com.pevuPDF.R
import com.pevuPDF.data.RecentFile
import com.pevuPDF.ui.theme.Red
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FileActions(
    val open: (RecentFile) -> Unit,
    val favorite: (RecentFile) -> Unit,
    val share: (RecentFile) -> Unit,
    val rename: (RecentFile) -> Unit,
    val remove: (RecentFile) -> Unit,
    val thumbnail: suspend (String) -> Bitmap?,
)

fun formatDate(ms: Long): String = java.text.DateFormat.getDateTimeInstance(
    java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT,
    com.pevuPDF.AppLanguage.context().resources.configuration.locales[0],
).format(Date(ms))

@Composable
fun Logo(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.brand_mark), null, Modifier.size(32.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PdfThumb(uri: String, load: suspend (String) -> Bitmap?, modifier: Modifier = Modifier) {
    var bmp by remember(uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) { bmp = load(uri) }
    Box(modifier.background(Color.White), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) {
            Image(b.asImageBitmap(), t(R.string.ui_0fa5590881), Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        } else {
            Icon(Icons.Outlined.PictureAsPdf, null, tint = Red.copy(alpha = 0.55f), modifier = Modifier.size(34.dp))
        }
    }
}

@Composable
fun FileMenu(file: RecentFile, actions: FileActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.MoreVert, t(R.string.ui_f67dab5076))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(t(R.string.ui_dcc084f9a2)) }, onClick = { open = false; actions.open(file) })
            DropdownMenuItem(
                text = { Text(if (file.favorite) t(R.string.ui_3e7cd14ed0) else t(R.string.ui_b6954cdcb7)) },
                onClick = { open = false; actions.favorite(file) })
            DropdownMenuItem(text = { Text(t(R.string.ui_03b721bb2e)) }, onClick = { open = false; actions.share(file) })
            if (!file.uri.contains(".devicepdfs/")) DropdownMenuItem(text = { Text(t(R.string.ui_2de7525d28)) }, onClick = { open = false; actions.rename(file) })
            if (!file.uri.contains(".devicepdfs/")) DropdownMenuItem(text = { Text(t(R.string.ui_fe4b27a3fb)) }, onClick = { open = false; actions.remove(file) })
        }
    }
}

@Composable
fun FileCard(file: RecentFile, actions: FileActions, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    Card(
        modifier = modifier.clickable { actions.open(file) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Box {
            PdfThumb(file.uri, actions.thumbnail,
                Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)))
            if (file.favorite) {
                Icon(Icons.Default.Star, t(R.string.ui_1672975650), tint = Red,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(20.dp))
            }
        }
        Row(Modifier.padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                val size = if (file.size >= 0) Formatter.formatShortFileSize(ctx, file.size) else "—"
                Text("$size • ${formatDate(file.displayDate)}", maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FileMenu(file, actions)
        }
    }
}

@Composable
fun FileRow(file: RecentFile, actions: FileActions) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clickable { actions.open(file) }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PdfThumb(file.uri, actions.thumbnail, Modifier.size(width = 48.dp, height = 64.dp).clip(RoundedCornerShape(8.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            val size = if (file.size >= 0) Formatter.formatShortFileSize(ctx, file.size) else "—"
            Text("$size • ${formatDate(file.displayDate)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (file.favorite) Icon(Icons.Default.Star, t(R.string.ui_1672975650), tint = Red, modifier = Modifier.size(18.dp))
        FileMenu(file, actions)
    }
}

@Composable
fun RenameDialog(file: RecentFile, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(file.name.removeSuffix(".pdf")) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t(R.string.ui_2de7525d28)) },
        text = { OutlinedTextField(text, { text = it }, singleLine = true) },
        confirmButton = { TextButton(onClick = { if (text.isNotBlank()) onConfirm(text) }) { Text(t(R.string.ui_c1fe2ecdff)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t(R.string.ui_39a8d28c1c)) } },
    )
}
