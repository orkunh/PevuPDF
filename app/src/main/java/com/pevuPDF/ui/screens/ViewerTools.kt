package com.pevuPDF.ui.screens

import com.pevuPDF.t
import com.pevuPDF.R

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pevuPDF.data.*
import com.pevuPDF.ui.DocState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageManager(doc: DocState, onClose: () -> Unit, onApply: (List<Int>, Map<Int, Int>) -> Unit,
    onExtract: (List<Int>, Map<Int, Int>) -> Unit, onAppend: () -> Unit) {
    val order = remember(doc.renderer) { (0 until doc.pageCount).toList().toMutableStateList() }
    var selected by remember { mutableStateOf(setOf<Int>()) }
    val rotations = remember { mutableStateMapOf<Int, Int>() }
    val grid = rememberLazyGridState()
    var dragPoint by remember { mutableStateOf(Offset.Zero) }
    var dragging by remember { mutableStateOf<Int?>(null) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    var showMove by remember { mutableStateOf(false) }
    val dirty = order.toList() != (0 until doc.pageCount).toList() || rotations.values.any { it % 4 != 0 }
    fun close() { if (dirty) discard = true else onClose() }
    Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BackHandler { close() }
        Scaffold(Modifier.fillMaxSize().safeDrawingPadding(), topBar = {
            TopAppBar(title = { Text(t(R.string.ui_fdd5257b6d), style = MaterialTheme.typography.titleMedium) },
                navigationIcon = { IconButton(onClick = { close() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, t(R.string.ui_b68a3150ea)) } },
                actions = { TextButton(enabled = dirty, onClick = { onApply(order.toList(), rotations.toMap()); onClose() }) { Text(t(R.string.ui_08a24723d5)) } })
        }, bottomBar = {
            Surface(shadowElevation = 6.dp) {
                Column(Modifier.navigationBarsPadding().padding(12.dp).padding(bottom = 32.dp)) {
                    Text(if (selected.isEmpty()) t(R.string.ui_065923c07c) else t(R.string.selected_pages, selected.size),
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ToolButton(Icons.AutoMirrored.Outlined.RotateRight, t(R.string.ui_b7b08d2989), selected.isNotEmpty()) {
                            selected.forEach { rotations[it] = ((rotations[it] ?: 0) + 1) % 4 }
                        }
                        ToolButton(Icons.Outlined.DeleteOutline, t(R.string.ui_f698e9b40f), selected.isNotEmpty() && selected.size < order.size) { deleteConfirm = true }
                        ToolButton(Icons.Outlined.ContentCut, t(R.string.ui_69ac3e797f), selected.isNotEmpty()) { onExtract(order.filter { it in selected }, rotations.toMap()); onClose() }
                        ToolButton(Icons.Outlined.SwapVert, t(R.string.ui_1d16de29e8), selected.size == 1) { showMove = true }
                        ToolButton(Icons.AutoMirrored.Outlined.NoteAdd, t(R.string.ui_7cc754e67f), !dirty) { onClose(); onAppend() }
                    }
                }
            }
        }) { padding ->
            Column(Modifier.padding(padding)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t(R.string.pages_count, order.size), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { selected = if (selected.size == order.size) emptySet() else order.toSet() }) {
                        Text(if (selected.size == order.size) t(R.string.ui_17b755a88a) else t(R.string.ui_ef0b6d89aa))
                    }
                }
                LazyVerticalGrid(GridCells.Adaptive(100.dp), state = grid, contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.pointerInput(doc.renderer) {
                        detectDragGesturesAfterLongPress(onDragStart = { position ->
                            dragPoint = position
                            dragging = grid.layoutInfo.visibleItemsInfo.firstOrNull {
                                position.x >= it.offset.x && position.x <= it.offset.x + it.size.width &&
                                    position.y >= it.offset.y && position.y <= it.offset.y + it.size.height
                            }?.key as? Int
                        }, onDragEnd = { dragging = null }, onDragCancel = { dragging = null }) { change, delta ->
                            val id = dragging
                            if (id != null) {
                                change.consume()
                                dragPoint += delta
                                val target = grid.layoutInfo.visibleItemsInfo.firstOrNull {
                                    dragPoint.x >= it.offset.x && dragPoint.x <= it.offset.x + it.size.width &&
                                        dragPoint.y >= it.offset.y && dragPoint.y <= it.offset.y + it.size.height
                                }?.key as? Int
                                val from = order.indexOf(id)
                                val to = order.indexOf(target)
                                if (from >= 0 && to >= 0 && from != to) order.add(to, order.removeAt(from))
                            }
                        }
                    }) {
                    items(order, key = { it }) { id ->
                        Column(Modifier.clickable { selected = if (id in selected) selected - id else selected + id }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().aspectRatio(0.72f).clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(if (id in selected || dragging == id) 2.dp else 1.dp,
                                    if (id in selected || dragging == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))) {
                                PagePreview(doc.renderer, id, 280, Modifier.fillMaxSize().padding(5.dp))
                                Checkbox(id in selected, onCheckedChange = { selected = if (id in selected) selected - id else selected + id },
                                    modifier = Modifier.align(Alignment.TopEnd).size(36.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(8.dp)))
                                if ((rotations[id] ?: 0) != 0) Surface(Modifier.align(Alignment.BottomCenter), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text("+${rotations[id]!! * 90}°", Modifier.padding(4.dp), fontSize = 11.sp)
                                }
                            }
                            Text("${order.indexOf(id) + 1}", Modifier.padding(top = 6.dp), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        if (deleteConfirm) AlertDialog(onDismissRequest = { deleteConfirm = false }, title = { Text(t(R.string.delete_pages_question, selected.size)) },
            text = { Text(t(R.string.ui_8dedeb184b)) },
            confirmButton = { TextButton(onClick = { order.removeAll(selected); rotations.keys.removeAll(selected); selected = emptySet(); deleteConfirm = false }) { Text(t(R.string.ui_f698e9b40f)) } },
            dismissButton = { TextButton(onClick = { deleteConfirm = false }) { Text(t(R.string.ui_39a8d28c1c)) } })
        if (showMove) {
            var position by remember { mutableStateOf("") }
            val target = position.toIntOrNull()
            AlertDialog(onDismissRequest = { showMove = false }, title = { Text(t(R.string.ui_68aa29a22c)) },
                text = { OutlinedTextField(position, { position = it.filter(Char::isDigit).take(6) }, label = { Text(t(R.string.new_position, order.size)) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)) },
                confirmButton = { TextButton(enabled = target != null && target in 1..order.size, onClick = {
                    val id = selected.single(); order.remove(id); order.add(target!! - 1, id); showMove = false
                }) { Text(t(R.string.ui_1d16de29e8)) } }, dismissButton = { TextButton(onClick = { showMove = false }) { Text(t(R.string.ui_39a8d28c1c)) } })
        }
        if (discard) DiscardDialog({ discard = false }, onClose)
    }
}

@Composable
fun ToolButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, enabled = enabled) { Icon(icon, label) }
        Text(label, fontSize = 10.sp, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentSearch(doc: DocState, search: suspend (String) -> List<SearchHit>, onSelect: (Int) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf(emptyList<SearchHit>()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(query, doc.file) {
        hits = emptyList(); error = null
        if (query.isBlank()) { busy = false; return@LaunchedEffect }
        busy = true
        delay(350)
        try { hits = search(query.trim()) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = t(R.string.ui_6d081a55b2) }
        finally { busy = false }
    }
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.85f).imePadding().padding(horizontal = 20.dp)) {
            Text(t(R.string.ui_1f5868f9cd), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(query, { query = it.take(150) }, Modifier.fillMaxWidth().padding(vertical = 16.dp), singleLine = true,
                placeholder = { Text(t(R.string.ui_8526c83642)) }, leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, t(R.string.ui_e306951c12)) } })
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(error ?: if (query.isBlank()) t(R.string.ui_2b52a6e924)
                else if (!busy && hits.isEmpty()) t(R.string.ui_a654f46073)
                else t(R.string.search_matches, hits.sumOf { it.count }, hits.size), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(Modifier.padding(top = 12.dp)) {
                items(hits, key = { it.page }) { hit ->
                    ListItem(headlineContent = { Text(t(R.string.page_number, hit.page + 1), fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(hit.excerpt, maxLines = 3) },
                        trailingContent = { Icon(Icons.Outlined.ChevronRight, null) },
                        modifier = Modifier.clickable { onSelect(hit.page); onClose() })
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun PagePreview(renderer: PageRenderer, page: Int, width: Int, modifier: Modifier = Modifier) {
    var bitmap by remember(renderer, page) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var error by remember(renderer, page) { mutableStateOf(false) }
    LaunchedEffect(renderer, page, width) {
        try { bitmap = renderer.render(page, width) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = true }
        catch (e: OutOfMemoryError) { error = true }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        bitmap?.let { Image(it.asImageBitmap(), t(R.string.page_number, page + 1), Modifier.fillMaxSize()) }
            ?: if (error) Text(t(R.string.ui_c17ef0911a), fontSize = 11.sp) else CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun DiscardDialog(onCancel: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(onDismissRequest = onCancel, title = { Text(t(R.string.ui_610347adbd)) },
        text = { Text(t(R.string.ui_7341731248)) },
        confirmButton = { TextButton(onClick = onDiscard) { Text(t(R.string.ui_8653256684)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(t(R.string.ui_26183306dc)) } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkEditor(doc: DocState, page: Int, initialTool: MarkTool, onClose: () -> Unit, onApply: (List<PageMark>) -> Unit) {
    var tool by remember { mutableStateOf(initialTool) }
    val marks = remember { mutableStateListOf<PageMark>() }
    var active by remember { mutableStateOf(emptyList<PagePoint>()) }
    var text by remember { mutableStateOf("") }
    var textPosition by remember { mutableStateOf<PagePoint?>(null) }
    var showSignature by remember { mutableStateOf(initialTool == MarkTool.SIGNATURE) }
    var signature by remember { mutableStateOf(emptyList<List<PagePoint>>()) }
    var signatureAnchor by remember { mutableStateOf(PagePoint(0.15f, 0.65f)) }
    var signatureWidth by remember { mutableFloatStateOf(0.45f) }
    var discard by remember { mutableStateOf(false) }
    val aspect = doc.renderer.aspect[page]
    val signatureHeight = signatureWidth / (2f * aspect)
    fun signatureMarks(): List<PageMark> = signature.map { stroke -> PageMark(MarkTool.SIGNATURE, stroke.map {
        PagePoint((signatureAnchor.x + it.x * signatureWidth).coerceIn(0f, 1f), (signatureAnchor.y + it.y * signatureHeight).coerceIn(0f, 1f))
    }) }
    val dirty = marks.isNotEmpty() || signature.isNotEmpty()
    fun close() { if (dirty) discard = true else onClose() }
    Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BackHandler { close() }
        Scaffold(Modifier.fillMaxSize().safeDrawingPadding(), containerColor = MaterialTheme.colorScheme.surfaceVariant,
            topBar = { TopAppBar(title = { Text(if (tool == MarkTool.SIGNATURE) t(R.string.ui_7f18194107) else t(R.string.ui_61fafbbbea), style = MaterialTheme.typography.titleMedium) },
                navigationIcon = { IconButton(onClick = { close() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, t(R.string.ui_b68a3150ea)) } },
                actions = {
                    IconButton(enabled = dirty, onClick = { if (signature.isNotEmpty()) signature = emptyList() else if (marks.isNotEmpty()) marks.removeAt(marks.lastIndex) }) { Icon(Icons.AutoMirrored.Outlined.Undo, t(R.string.ui_eaa82d886d)) }
                    TextButton(enabled = dirty, onClick = { onApply(marks.toList() + signatureMarks()); onClose() }) { Text(t(R.string.ui_08a24723d5)) }
                }) }, bottomBar = {
                Surface {
                    Column(Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp).padding(bottom = 32.dp)) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(MarkTool.PEN to t(R.string.ui_d43216fe76), MarkTool.HIGHLIGHT to t(R.string.ui_2225e39769), MarkTool.UNDERLINE to t(R.string.ui_c9fdab9717),
                                MarkTool.TEXT to t(R.string.ui_9e03333a51), MarkTool.SIGNATURE to t(R.string.ui_6ed9b4a954)).forEach { (value, label) ->
                                FilterChip(tool == value, { tool = value; if (value == MarkTool.SIGNATURE && signature.isEmpty()) showSignature = true }, label = { Text(label) })
                            }
                        }
                        if (tool == MarkTool.SIGNATURE && signature.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(t(R.string.ui_983d544e86), fontSize = 12.sp)
                                Slider(signatureWidth, { signatureWidth = it; signatureAnchor = PagePoint(signatureAnchor.x.coerceAtMost(1 - it), signatureAnchor.y.coerceAtMost((1 - it / (2f * aspect)).coerceAtLeast(0f))) },
                                    valueRange = 0.15f..minOf(0.8f, 1.8f * aspect), modifier = Modifier.weight(1f))
                                TextButton(onClick = { showSignature = true }) { Text(t(R.string.ui_77f795a8fb)) }
                            }
                        }
                        Text(when (tool) {
                            MarkTool.TEXT -> t(R.string.ui_c10a5f2927)
                            MarkTool.SIGNATURE -> t(R.string.ui_3307435dc7)
                            MarkTool.HIGHLIGHT -> t(R.string.ui_b3b9f33a3f)
                            MarkTool.UNDERLINE -> t(R.string.ui_3f9704bc48)
                            else -> t(R.string.ui_a6cdf6725d)
                        }, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }) { padding ->
            BoxWithConstraints(Modifier.padding(padding).padding(12.dp).fillMaxSize(), contentAlignment = Alignment.Center) {
                val width = minOf(maxWidth, maxHeight / aspect)
                Box(Modifier.width(width).aspectRatio(1f / aspect).background(Color.White)) {
                    PagePreview(doc.renderer, page, 1600, Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize().pointerInput(tool, signatureWidth, signature.isNotEmpty()) {
                        fun normalized(p: Offset) = PagePoint((p.x / size.width).coerceIn(0f, 1f), (p.y / size.height).coerceIn(0f, 1f))
                        if (tool == MarkTool.TEXT || tool == MarkTool.SIGNATURE) {
                            detectTapGestures { tap ->
                                val point = normalized(tap)
                                if (tool == MarkTool.TEXT) { textPosition = PagePoint(point.x.coerceAtMost(.8f), point.y.coerceIn(.05f, .95f)); text = "" }
                                else if (signature.isNotEmpty()) signatureAnchor = PagePoint(point.x.coerceAtMost(1 - signatureWidth), point.y.coerceAtMost((1 - signatureHeight).coerceAtLeast(0f)))
                                else showSignature = true
                            }
                        } else detectDragGestures(onDragStart = { active = listOf(normalized(it)) },
                            onDragEnd = { if (active.isNotEmpty()) marks.add(PageMark(tool, active)); active = emptyList() },
                            onDragCancel = { active = emptyList() }) { change, _ ->
                            change.consume()
                            val point = normalized(change.position)
                            active = if (tool == MarkTool.UNDERLINE && active.isNotEmpty()) listOf(active.first(), PagePoint(point.x, active.first().y))
                                else (active + point).take(12000)
                        }
                    }) {
                        val drawMarks = marks.toList() + signatureMarks() + if (active.isEmpty()) emptyList() else listOf(PageMark(tool, active))
                        drawMarks.forEach { mark ->
                            val color = when (mark.tool) { MarkTool.HIGHLIGHT -> Color(0x4DFFCA28); MarkTool.SIGNATURE -> Color(0xFF192337); else -> Color(0xFF1960D2) }
                            if (mark.tool == MarkTool.TEXT) {
                                val p = mark.points.first()
                                drawContext.canvas.nativeCanvas.drawText(mark.text.lineSequence().firstOrNull().orEmpty(), p.x * size.width, p.y * size.height,
                                    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                        this.color = android.graphics.Color.rgb(25, 96, 210); textSize = size.width * 0.025f
                                        val available = size.width * (.98f - p.x).coerceAtLeast(.02f)
                                        textSize *= minOf(1f, available / measureText(mark.text).coerceAtLeast(1f))
                                    })
                            } else mark.points.zipWithNext().forEach { (a, b) ->
                                drawLine(color, Offset(a.x * size.width, a.y * size.height), Offset(b.x * size.width, b.y * size.height),
                                    strokeWidth = size.width * if (mark.tool == MarkTool.HIGHLIGHT) 0.028f else 0.0035f, cap = StrokeCap.Round)
                            }
                        }
                    }
                }
            }
        }
        if (textPosition != null) AlertDialog(onDismissRequest = { textPosition = null }, title = { Text(t(R.string.ui_9e03333a51)) },
            text = { OutlinedTextField(text, { text = it.replace("\n", " ").take(80) }, label = { Text(t(R.string.ui_a231cacee0)) }, supportingText = { Text(t(R.string.ui_c26bfd656e)) }) },
            confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { marks.add(PageMark(MarkTool.TEXT, listOf(textPosition!!), text.trim())); textPosition = null }) { Text(t(R.string.ui_f560a85f28)) } },
            dismissButton = { TextButton(onClick = { textPosition = null }) { Text(t(R.string.ui_39a8d28c1c)) } })
        if (showSignature) SignaturePad(onClose = { showSignature = false }, onUse = { signature = it; showSignature = false; tool = MarkTool.SIGNATURE })
        if (discard) DiscardDialog({ discard = false }, onClose)
    }
}

@Composable
private fun SignaturePad(onClose: () -> Unit, onUse: (List<List<PagePoint>>) -> Unit) {
    val strokes = remember { mutableStateListOf<List<PagePoint>>() }
    var active by remember { mutableStateOf(emptyList<PagePoint>()) }
    AlertDialog(onDismissRequest = onClose, title = { Text(t(R.string.ui_d91d7cbd3e)) }, text = {
        Column {
            Text(t(R.string.ui_bce101b946), fontSize = 12.sp)
            Canvas(Modifier.padding(top = 16.dp).fillMaxWidth().aspectRatio(2f).background(Color.White, RoundedCornerShape(8.dp))
                .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp)).pointerInput(Unit) {
                    fun point(offset: Offset) = PagePoint((offset.x / size.width).coerceIn(0f, 1f), (offset.y / size.height).coerceIn(0f, 1f))
                    detectDragGestures(onDragStart = { active = listOf(point(it)) }, onDragEnd = { if (active.isNotEmpty()) strokes.add(active); active = emptyList() },
                        onDragCancel = { active = emptyList() }) { change, _ -> change.consume(); active = (active + point(change.position)).take(12000) }
                }) {
                (strokes.toList() + listOf(active)).forEach { stroke -> stroke.zipWithNext().forEach { (a, b) ->
                    drawLine(Color(0xFF192337), Offset(a.x * size.width, a.y * size.height), Offset(b.x * size.width, b.y * size.height), 3.dp.toPx(), StrokeCap.Round)
                } }
            }
            TextButton(onClick = { strokes.clear() }) { Text(t(R.string.ui_e306951c12)) }
        }
    }, confirmButton = { TextButton(enabled = strokes.any { it.size > 1 }, onClick = { onUse(strokes.toList()) }) { Text(t(R.string.ui_b63dab3cf4)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(t(R.string.ui_39a8d28c1c)) } })
}
