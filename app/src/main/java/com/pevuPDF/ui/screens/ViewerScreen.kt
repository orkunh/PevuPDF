package com.pevuPDF.ui.screens

import com.pevuPDF.t
import com.pevuPDF.R

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pevuPDF.data.PageRenderer
import com.pevuPDF.data.MarkTool
import com.pevuPDF.data.PageMark
import com.pevuPDF.data.SearchHit
import com.pevuPDF.data.CompressionLevel
import com.pevuPDF.data.printPageIndices
import com.pevuPDF.data.organizeDocument
import com.pevuPDF.ui.DocState
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.ceil

private class FilePrintAdapter(private val file: File, private val name: String, private val count: Int) : PrintDocumentAdapter() {
    override fun onLayout(
        old: PrintAttributes?, new: PrintAttributes?, signal: CancellationSignal?,
        callback: LayoutResultCallback, extras: Bundle?,
    ) {
        if (signal?.isCanceled == true) { callback.onLayoutCancelled(); return }
        callback.onLayoutFinished(
            PrintDocumentInfo.Builder(name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(count).build(), true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?, dest: ParcelFileDescriptor, signal: CancellationSignal?, callback: WriteResultCallback,
    ) {
        kotlin.concurrent.thread(name = "pdf-print", isDaemon = true) {
            val main = android.os.Handler(android.os.Looper.getMainLooper())
            try {
                if (signal?.isCanceled == true) { main.post { callback.onWriteCancelled() }; return@thread }
                val requested = pages ?: arrayOf(PageRange.ALL_PAGES)
                val selected = printPageIndices(requested.map { it.start to it.end }, count)
                if (selected.isEmpty()) throw java.io.IOException(t(R.string.ui_e3c2554a65))
                ParcelFileDescriptor.AutoCloseOutputStream(dest).use { target ->
                    val output = object : java.io.FilterOutputStream(target) {
                        override fun write(bytes: ByteArray, offset: Int, length: Int) {
                            if (signal?.isCanceled == true) throw java.io.IOException(t(R.string.ui_dbd417da03))
                            out.write(bytes, offset, length)
                        }
                        override fun write(value: Int) {
                            if (signal?.isCanceled == true) throw java.io.IOException(t(R.string.ui_dbd417da03))
                            out.write(value)
                        }
                    }
                    if (selected.size == count) file.inputStream().use { it.copyTo(output) }
                    else com.tom_roush.pdfbox.pdmodel.PDDocument.load(file, com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly()).use { document ->
                        organizeDocument(document, selected, emptyMap())
                        document.save(output)
                    }
                }
                main.post { if (signal?.isCanceled == true) callback.onWriteCancelled() else callback.onWriteFinished(requested) }
            } catch (e: Exception) {
                main.post { if (signal?.isCanceled == true) callback.onWriteCancelled() else callback.onWriteFailed(e.message) }
            }
        }
    }

    override fun onFinish() { file.delete() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    doc: DocState,
    onClose: () -> Unit,
    onRotate: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onExtract: (Int) -> Unit,
    onAppend: () -> Unit,
    onSaveAs: () -> Unit,
    onShare: () -> Unit,
    fullscreen: Boolean,
    onFullscreen: (Boolean) -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: (Int) -> Unit,
    onRedo: (Int) -> Unit,
    onOrganize: (List<Int>, Map<Int, Int>) -> Unit,
    onExtractPages: (List<Int>, Map<Int, Int>) -> Unit,
    onAnnotate: (Int, List<PageMark>) -> Unit,
    onSearch: suspend (String) -> List<SearchHit>,
    initialTool: Int = 0,
    onCompress: (CompressionLevel) -> Unit,
    onProtect: (String) -> Unit,
    onPng: (Int) -> Unit,
    onImages: () -> Unit,
    onText: () -> Unit,
    onOcr: (Int) -> Unit,
    onPageChanged: (Int) -> Unit,
    onLoadContent: suspend (Int) -> com.pevuPDF.data.PdfContentPage,
    onChangeContent: (Int, Int, String?, android.net.Uri?) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val renderer = doc.renderer
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = doc.startPage)
    val current by remember(listState, doc.renderer) { derivedStateOf { listState.firstVisibleItemIndex.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0)) } }
    LaunchedEffect(doc.renderer) {
        listState.scrollToItem(doc.startPage.coerceIn(0, doc.pageCount - 1))
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var showThumbs by remember { mutableStateOf(false) }
    var showGoto by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmClose by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var contentPage by remember { mutableStateOf<Int?>(null) }
    contentPage?.let { page -> ContentEditorSheet(doc, page, onLoadContent, onChangeContent) { contentPage = null } }
    var editing by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf(false) }
    var markTool by remember { mutableStateOf<MarkTool?>(null) }
    var annotationPage by remember { mutableIntStateOf(0) }
    var utility by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(current, doc.renderer) { onPageChanged(current) }
    fun annotate(tool: MarkTool) { annotationPage = current; markTool = tool }
    LaunchedEffect(Unit) {
        when (initialTool) {
            1 -> editing = true
            2 -> annotate(MarkTool.PEN)
            3 -> annotate(MarkTool.SIGNATURE)
            4 -> showThumbs = true
            5 -> search = true
            in 6..9 -> utility = initialTool
        }
    }

    BackHandler {
        when {
            fullscreen -> onFullscreen(false)
            doc.modified -> confirmClose = true
            else -> onClose()
        }
    }

    Scaffold(
        topBar = {
            if (!fullscreen) Column { TopAppBar(
                title = { Text(doc.name + if (doc.modified) " •" else "", maxLines = 1, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = { if (doc.modified) confirmClose = true else onClose() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, t(R.string.ui_b68a3150ea))
                    }
                },
                actions = {
                    IconButton(onClick = { search = true }) { Icon(Icons.Outlined.Search, t(R.string.ui_1f5868f9cd)) }
                    IconButton(onClick = onShare) { Icon(Icons.Outlined.Share, t(R.string.ui_03b721bb2e)) }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, t(R.string.ui_f67dab5076)) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            listOf(6 to t(R.string.ui_062116b585), 7 to t(R.string.ui_9ed716d93c), 8 to t(R.string.ui_aaa311b22e), 9 to t(R.string.ui_19b51ed9b7)).forEach { (kind, title) ->
                                DropdownMenuItem(text = { Text(title) }, onClick = { menu = false; utility = kind })
                            }
                            DropdownMenuItem(text = { Text(t(R.string.ui_69e3ac96eb)) }, leadingIcon = { Icon(Icons.Outlined.Pin, null) },
                                onClick = { menu = false; showGoto = true })
                            DropdownMenuItem(text = { Text(t(R.string.ui_8851de50ff)) }, leadingIcon = { Icon(Icons.Outlined.GridView, null) },
                                onClick = { menu = false; showThumbs = true })
                            DropdownMenuItem(text = { Text(t(R.string.ui_458d4375e7)) }, leadingIcon = { Icon(Icons.Outlined.SaveAlt, null) },
                                onClick = { menu = false; onSaveAs() })
                            DropdownMenuItem(text = { Text(t(R.string.ui_03b721bb2e)) }, leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                onClick = { menu = false; onShare() })
                            DropdownMenuItem(text = { Text(t(R.string.ui_9b13de85b6)) }, leadingIcon = { Icon(Icons.Outlined.Print, null) },
                                onClick = {
                                    menu = false
                                    scope.launch {
                                        var snapshot: File? = null
                                        try {
                                            snapshot = withContext(Dispatchers.IO) {
                                                File.createTempFile("print-", ".pdf", ctx.cacheDir).also {
                                                    try { doc.file.copyTo(it, overwrite = true) } catch (error: Throwable) { it.delete(); throw error }
                                                }
                                            }
                                            val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
                                            pm.print(doc.name, FilePrintAdapter(snapshot, doc.name, doc.pageCount), null)
                                        } catch (e: Exception) {
                                            snapshot?.delete()
                                            android.widget.Toast.makeText(ctx, t(R.string.ui_e0073e70bc), android.widget.Toast.LENGTH_LONG).show()
                                        }
                                    }
                                })
                            DropdownMenuItem(text = { Text(t(R.string.ui_dd2215475a)) }, leadingIcon = { Icon(Icons.Outlined.Fullscreen, null) },
                                onClick = { menu = false; onFullscreen(true) })
                        }
                    }
                },
            )
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (doc.modified) t(R.string.ui_688beea357) else t(R.string.ui_df4d371b79), Modifier.weight(1f), fontSize = androidx.compose.ui.unit.TextUnit.Unspecified,
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = { onUndo(current) }, enabled = canUndo, modifier = Modifier.size(40.dp)) { Icon(Icons.AutoMirrored.Outlined.Undo, t(R.string.ui_6b65f1920b), Modifier.size(20.dp),
                        tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = .5f)) }
                    IconButton(onClick = { onRedo(current) }, enabled = canRedo, modifier = Modifier.size(40.dp)) { Icon(Icons.AutoMirrored.Outlined.Redo, t(R.string.ui_87435ac2bb), Modifier.size(20.dp),
                        tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = .5f)) }
                }
            }
        },
        bottomBar = {
            if (!fullscreen) Surface(shadowElevation = 8.dp) {
                Column(Modifier.navigationBarsPadding()) {
                    if (editing) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            ToolButton(Icons.Outlined.FindReplace, t(R.string.content_title)) { contentPage = current }
                            ToolButton(Icons.AutoMirrored.Outlined.RotateRight, t(R.string.ui_b7b08d2989)) { onRotate(current) }
                            ToolButton(Icons.Outlined.DeleteOutline, t(R.string.ui_f698e9b40f), doc.pageCount > 1) { confirmDelete = true }
                            ToolButton(Icons.Outlined.ContentCut, t(R.string.ui_69ac3e797f)) { onExtract(current) }
                            ToolButton(Icons.AutoMirrored.Outlined.NoteAdd, t(R.string.ui_7cc754e67f), onClick = onAppend)
                            ToolButton(Icons.Outlined.TextFields, t(R.string.ui_06455df7d3)) { annotate(MarkTool.TEXT) }
                        }
                        HorizontalDivider(Modifier.padding(top = 8.dp))
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ToolButton(Icons.Outlined.Edit, t(R.string.ui_ea33b58c1d)) { editing = !editing }
                        ToolButton(Icons.Outlined.ChatBubbleOutline, t(R.string.ui_cb7396adae)) { annotate(MarkTool.PEN) }
                        ToolButton(Icons.Outlined.Draw, t(R.string.ui_4c66a23b7b)) { annotate(MarkTool.SIGNATURE) }
                        ToolButton(Icons.Outlined.GridView, t(R.string.ui_e4fe8d0e28)) { showThumbs = true }
                    }
                }
            }
        },
        containerColor = if (MaterialTheme.colorScheme.background == Color.White) Color(0xFFE9EBEE) else Color(0xFF0E0F10),
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            BoxWithConstraints(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.size > 1) {
                                val z = event.calculateZoom()
                                if (z != 1f) scale = (scale * z).coerceIn(0.5f, 4f)
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
            ) {
                val viewport = maxWidth
                val pageWidth = viewport * scale
                val contentWidth = maxOf(pageWidth, viewport)
                val density = LocalDensity.current
                val renderScale = ceil(scale * 2f) / 2f
                val renderW = with(density) { (viewport * renderScale).roundToPx() }.coerceIn(240, 2000)
                Box(Modifier.fillMaxHeight().horizontalScroll(rememberScrollState())) {
                    Box(Modifier.width(contentWidth).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            Modifier.width(pageWidth).fillMaxHeight(),
                            state = listState,
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(List(doc.pageCount) { it }, key = { _, i -> i }) { _, i ->
                                PageItem(renderer, i, renderW)
                            }
                        }
                    }
                }
            }
            Surface(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                shape = RoundedCornerShape(50), color = Color(0xCC202124),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scale = (scale / 1.25f).coerceIn(0.5f, 4f) }, Modifier.size(36.dp)) { Icon(Icons.Outlined.Remove, t(R.string.ui_2e4fb0e294), tint = Color.White, modifier = Modifier.size(18.dp)) }
                    Text("${current + 1} / ${doc.pageCount}", color = Color.White,
                        modifier = Modifier.clickable { showGoto = true }.padding(horizontal = 8.dp, vertical = 6.dp))
                    IconButton(onClick = { scale = (scale * 1.25f).coerceIn(0.5f, 4f) }, Modifier.size(36.dp)) { Icon(Icons.Outlined.Add, t(R.string.ui_c265542277), tint = Color.White, modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = { scale = 1f }, Modifier.size(36.dp)) { Icon(Icons.Outlined.FitScreen, t(R.string.ui_cd925c955c), tint = Color.White, modifier = Modifier.size(18.dp)) }
                }
            }
            if (fullscreen) {
                IconButton(onClick = { onFullscreen(false) }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    Icon(Icons.Outlined.FullscreenExit, t(R.string.ui_add5ccaf83), tint = Color.White,
                        modifier = Modifier.background(Color(0x99202124), RoundedCornerShape(50)).padding(6.dp))
                }
            }
        }
    }

    if (showThumbs) PageManager(doc, { showThumbs = false }, onOrganize, onExtractPages, onAppend)
    if (search) DocumentSearch(doc, onSearch, { page -> scope.launch { listState.scrollToItem(page) } }, { search = false })
    markTool?.let { tool -> MarkEditor(doc, annotationPage, tool, { markTool = null }, { marks -> onAnnotate(annotationPage, marks) }) }
    utility?.let { kind -> PdfUtilitySheet(kind, current, { utility = null }, onCompress, onProtect, onPng, onImages, onText, onOcr) }

    if (showGoto) {
        var text by remember { mutableStateOf("") }
        fun go() {
            val n = text.toIntOrNull() ?: return
            if (n in 1..doc.pageCount) {
                showGoto = false
                scope.launch { listState.scrollToItem(n - 1) }
            }
        }
        AlertDialog(
            onDismissRequest = { showGoto = false },
            title = { Text(t(R.string.ui_69e3ac96eb)) },
            text = {
                OutlinedTextField(text, { text = it.filter(Char::isDigit).take(6) }, singleLine = true,
                    label = { Text("1 – ${doc.pageCount}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            },
            confirmButton = { TextButton(onClick = { go() }) { Text(t(R.string.ui_b949c922b6)) } },
            dismissButton = { TextButton(onClick = { showGoto = false }) { Text(t(R.string.ui_39a8d28c1c)) } },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(t(R.string.delete_page_question, current + 1)) },
            text = { Text(t(R.string.ui_99cb49658c)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(current) }) { Text(t(R.string.ui_f698e9b40f)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(t(R.string.ui_39a8d28c1c)) } },
        )
    }

    if (confirmClose) {
        AlertDialog(
            onDismissRequest = { confirmClose = false },
            title = { Text(t(R.string.ui_56792bc45e)) },
            text = { Text(t(R.string.ui_4ce2587803)) },
            confirmButton = { TextButton(onClick = { confirmClose = false; onSaveAs() }) { Text(t(R.string.ui_458d4375e7)) } },
            dismissButton = { TextButton(onClick = { confirmClose = false; onClose() }) { Text(t(R.string.ui_7b31a9fc48)) } },
        )
    }
}

@Composable
private fun PageItem(renderer: PageRenderer, index: Int, renderW: Int) {
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f / renderer.aspect[index]).shadow(3.dp).background(Color.White),
        contentAlignment = Alignment.Center,
    ) { PageBitmap(renderer, index, renderW, showProgress = true) }
}

@Composable
private fun PageBitmap(renderer: PageRenderer, index: Int, widthPx: Int, showProgress: Boolean = false) {
    var bmp by remember(renderer, index) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(renderer, index, widthPx) { mutableStateOf(false) }
    LaunchedEffect(renderer, index, widthPx) {
        bmp = try { renderer.render(index, widthPx) } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { failed = true; bmp } catch (_: OutOfMemoryError) { failed = true; bmp }
    }
    val image = remember(bmp) { bmp?.asImageBitmap() }
    if (image != null) Image(image, t(R.string.page_number, index + 1), Modifier.fillMaxSize())
    else if (failed) Text(t(R.string.ui_f221ddfa55), color = Color.DarkGray, style = MaterialTheme.typography.bodySmall)
    else if (showProgress) CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
}
