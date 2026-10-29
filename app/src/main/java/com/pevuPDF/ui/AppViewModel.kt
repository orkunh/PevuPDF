package com.pevuPDF.ui


import com.pevuPDF.t
import com.pevuPDF.R

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pevuPDF.data.PageRenderer
import com.pevuPDF.data.PdfException
import com.pevuPDF.data.PdfRepository
import com.pevuPDF.data.RecentFile
import com.pevuPDF.data.RecentStore
import com.pevuPDF.data.PageMark
import com.pevuPDF.data.SearchHit
import com.pevuPDF.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class DocState(
    val file: File,
    val name: String,
    val renderer: PageRenderer,
    val version: Int = 0,
    val modified: Boolean = false,
    val startPage: Int = 0,
) {
    val pageCount: Int get() = renderer.pageCount
}

data class UiState(
    val tab: Int = 0,
    val doc: DocState? = null,
    val busy: String? = null,
    val recents: List<RecentFile> = emptyList(),
    val devicePdfs: List<RecentFile> = emptyList(),
    val indexing: Boolean = false,
    val storageAccess: Boolean = false,
    val themeMode: Int = 0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val viewerTool: Int = 0,
    val recovery: RecoverableSession? = null,
    val passwordRequest: PasswordRequest? = null,
    val textResult: TextResult? = null,
)

data class PasswordRequest(val uri: Uri, val wrongPassword: Boolean = false)
data class TextResult(val title: String, val text: String)

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class RequestSave(val suggestedName: String, val mime: String = "application/pdf") : UiEvent
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = PdfRepository(app)
    private val store = RecentStore(app)
    private val session = SessionStore(app)
    private val utilities = PdfUtilities(app)

    private val _state = MutableStateFlow(UiState(recents = store.load(), themeMode = store.themeMode))
    val state = _state.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** t(R.string.ui_b14d4acbe4) sonucu: kullanıcı kaydetme konumu seçene kadar bekler. */
    private var pendingExport: File? = null
    private data class Snapshot(val file: File, val name: String, val page: Int)
    private val undo = mutableListOf<Snapshot>()
    private val redo = mutableListOf<Snapshot>()
    private var savedFile: File? = null
    private var pageJob: Job? = null

    init {
        viewModelScope.launch {
            val recovery = session.load()
            if (_state.value.doc == null && _state.value.busy == null) _state.update { it.copy(recovery = recovery) }
        }
    }

    private var scanJob: Job? = null
    fun refreshLibrary() {
        if (scanJob?.isActive == true) return
        val app = getApplication<Application>()
        val granted = DevicePdfLibrary.hasAccess(app)
        _state.update { it.copy(storageAccess = granted, indexing = granted, devicePdfs = if (granted) it.devicePdfs else emptyList()) }
        if (!granted) return
        scanJob = viewModelScope.launch {
            try {
                val files = withContext(Dispatchers.IO) { DevicePdfLibrary.scan(app) }
                _state.update { it.copy(devicePdfs = files) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { say(t(R.string.library_scan_failed)) }
            finally { _state.update { it.copy(indexing = false) } }
        }
    }

    fun restoreSession() = launchBusy(t(R.string.ui_2f18555320)) {
        val saved = _state.value.recovery ?: return@launchBusy
        val file = repo.restoreCopy(saved.file)
        val renderer = try { repo.openRenderer(file) } catch (error: Throwable) { file.delete(); throw error }
        replaceDoc(DocState(file, saved.name, renderer, modified = saved.modified, startPage = saved.page.coerceIn(0, renderer.pageCount - 1)))
        _state.update { it.copy(recovery = null, viewerTool = 0) }
    }

    fun discardRecovery() = launchBusy(t(R.string.ui_29d1e90d42)) {
        session.clear()
        _state.update { it.copy(recovery = null) }
    }

    fun rememberPage(page: Int) {
        val d = _state.value.doc ?: return
        if (page !in 0 until d.pageCount) return
        _state.update { it.copy(doc = it.doc?.copy(startPage = page)) }
        pageJob?.cancel()
        pageJob = viewModelScope.launch {
            delay(700)
            if (_state.value.doc?.file == d.file && _state.value.busy == null) {
                try { session.updatePage(d.file, page) } catch (e: CancellationException) { throw e } catch (_: Exception) { }
            }
        }
    }

    fun chooseTool(tool: Int) = _state.update { it.copy(viewerTool = tool) }

    private fun publishHistory() = _state.update { it.copy(canUndo = undo.isNotEmpty(), canRedo = redo.isNotEmpty()) }

    private fun clearHistory() {
        (undo + redo).map { it.file }.distinct().filter { it != _state.value.doc?.file }.forEach { it.delete() }
        undo.clear(); redo.clear()
        publishHistory()
    }

    fun setTab(tab: Int) = _state.update { it.copy(tab = tab) }

    fun setTheme(mode: Int) {
        store.themeMode = mode
        _state.update { it.copy(themeMode = mode) }
    }

    private fun say(text: String) { _events.trySend(UiEvent.Message(text)) }

    private fun launchBusy(label: String, block: suspend () -> Unit) {
        if (_state.value.busy != null) return
        _state.update { it.copy(busy = label) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: PdfException) {
                say(e.message ?: t(R.string.ui_5479a09a0d))
            } catch (e: OutOfMemoryError) {
                say(t(R.string.ui_5e0d22141e))
            } catch (e: Exception) {
                say(e.localizedMessage ?: t(R.string.ui_5479a09a0d))
            } finally {
                try {
                    _state.value.doc?.let { session.save(it.file, it.name, it.startPage, it.modified) }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { say(t(R.string.ui_ccb33c7cd8)) }
                finally { _state.update { it.copy(busy = null) } }
            }
        }
    }

    private fun replaceDoc(new: DocState?, recordHistory: Boolean = false) {
        val old = _state.value.doc
        if (recordHistory && old != null) {
            redo.forEach { it.file.delete() }; redo.clear()
            undo += Snapshot(old.file, old.name, old.startPage)
            if (undo.size > 20) undo.removeAt(0).file.delete()
        } else {
            clearHistory()
            savedFile = if (new?.modified == false) new.file else null
        }
        _state.update { it.copy(doc = new) }
        if (old != null && old.file != new?.file) {
            old.renderer.close()
            if (!recordHistory) old.file.delete()
        }
        publishHistory()
    }

    private fun navigateHistory(back: Boolean, page: Int) = launchBusy(if (back) t(R.string.ui_7d7febf0ba) else t(R.string.ui_430bbb824b)) {
        val from = if (back) undo else redo
        val to = if (back) redo else undo
        val current = _state.value.doc ?: return@launchBusy
        val target = from.lastOrNull() ?: return@launchBusy
        val renderer = repo.openRenderer(target.file)
        from.removeAt(from.lastIndex)
        to += Snapshot(current.file, current.name, page)
        current.renderer.close()
        _state.update { it.copy(doc = DocState(target.file, target.name, renderer,
            version = current.version + 1, modified = target.file != savedFile,
            startPage = target.page.coerceIn(0, renderer.pageCount - 1))) }
        publishHistory()
    }

    fun undo(page: Int) = navigateHistory(true, page)
    fun redo(page: Int) = navigateHistory(false, page)

    // ---- Açma ----

    fun open(uri: Uri, password: String = "") = launchBusy(t(R.string.ui_5a2767a6b4)) {
        repo.persistRead(uri)
        val meta = withContext(Dispatchers.IO) { repo.queryMeta(uri) }
        val file = try { repo.importToWork(uri, password) } catch (_: PasswordRequiredException) {
            _state.update { it.copy(passwordRequest = PasswordRequest(uri, password.isNotEmpty())) }
            return@launchBusy
        }
        val renderer = try { repo.openRenderer(file) } catch (e: Throwable) { file.delete(); throw e }
        replaceDoc(DocState(file, meta.name, renderer))
        _state.update { it.copy(passwordRequest = null, recovery = null) }
        touchRecent(RecentFile(uri.toString(), meta.name, meta.size, System.currentTimeMillis()))
    }

    fun unlock(password: String) { _state.value.passwordRequest?.let { open(it.uri, password) } }
    fun cancelUnlock() { _state.update { it.copy(passwordRequest = null) } }

    private fun touchRecent(item: RecentFile) {
        val list = _state.value.recents
        val fav = list.firstOrNull { it.uri == item.uri }?.favorite ?: false
        val updated = (listOf(item.copy(favorite = fav)) + list.filter { it.uri != item.uri })
        store.save(updated)
        _state.update { it.copy(recents = updated) }
    }

    fun closeDoc() = launchBusy(t(R.string.ui_0b32b475e2)) {
        pendingExport?.delete(); pendingExport = null
        replaceDoc(null)
        session.clear()
    }

    // ---- Düzenleme ----

    private fun edit(label: String, page: Int, block: suspend (File) -> File) = launchBusy(label) {
        val d = _state.value.doc ?: return@launchBusy
        val out = block(d.file)
        val r = try { repo.openRenderer(out) } catch (e: Throwable) { out.delete(); throw e }
        _state.update { it.copy(doc = d.copy(startPage = page)) }
        replaceDoc(d.copy(file = out, renderer = r, version = d.version + 1, modified = true,
            startPage = page.coerceIn(0, (r.pageCount - 1).coerceAtLeast(0))), recordHistory = true)
    }

    fun rotatePage(page: Int) = edit(t(R.string.ui_8f23519069), page) { repo.rotate(it, page) }

    fun reorderPages(order: List<Int>) = edit(t(R.string.ui_e174786f50), 0) { repo.reorder(it, order) }
    fun organizePages(order: List<Int>, rotations: Map<Int, Int>) = edit(t(R.string.ui_8f2855327b), 0) { repo.organize(it, order, rotations) }
    fun exportPages(order: List<Int>, rotations: Map<Int, Int>) = launchBusy(t(R.string.ui_ec462b5c74)) {
        val d = _state.value.doc ?: return@launchBusy
        pendingExport?.delete()
        pendingExport = repo.organize(d.file, order, rotations)
        _events.trySend(UiEvent.RequestSave(t(R.string.extracted_filename, d.name)))
    }
    fun rotatePages(pages: Set<Int>) = edit(t(R.string.ui_2caa4fa115), pages.minOrNull() ?: 0) { repo.rotatePages(it, pages) }
    fun deletePages(pages: Set<Int>) = edit(t(R.string.ui_f25287067e), pages.minOrNull() ?: 0) { repo.deletePages(it, pages) }
    fun annotate(page: Int, marks: List<PageMark>) = edit(t(R.string.ui_ff65944483), page) { repo.annotate(it, page, marks) }
    suspend fun pageContent(page: Int): PdfContentPage {
        val doc = _state.value.doc ?: return PdfContentPage(emptyList(), false)
        return repo.content(doc.file, page)
    }
    fun changeContent(page: Int, id: Int, text: String?, image: Uri?) = edit(t(R.string.content_saving), page) {
        repo.changeContent(it, page, id, text, image)
    }
    suspend fun search(query: String): List<SearchHit> {
        val doc = _state.value.doc ?: return emptyList()
        return repo.search(doc.file, query)
    }

    fun extractPages(pages: Set<Int>) = launchBusy(t(R.string.ui_ec462b5c74)) {
        val d = _state.value.doc ?: return@launchBusy
        pendingExport?.delete()
        pendingExport = repo.extractPages(d.file, pages)
        _events.trySend(UiEvent.RequestSave(t(R.string.extracted_filename, d.name)))
    }

    fun deletePage(page: Int) {
        val d = _state.value.doc ?: return
        if (d.pageCount <= 1) return say(t(R.string.ui_6cad6580ff))
        edit(t(R.string.ui_9442192d2a), page) { repo.delete(it, page) }
    }

    fun appendPdf(uri: Uri) = launchBusy(t(R.string.ui_a6b6620e6a)) {
        val d = _state.value.doc ?: return@launchBusy
        val extra = repo.importToWork(uri)
        val merged = try { repo.merge(listOf(d.file, extra)) } finally { extra.delete() }
        val r = try { repo.openRenderer(merged) } catch (e: Throwable) { merged.delete(); throw e }
        replaceDoc(d.copy(file = merged, renderer = r, version = d.version + 1, modified = true, startPage = d.pageCount), recordHistory = true)
        say(t(R.string.ui_89f22e3923))
    }

    fun merge(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (uris.size < 2) return say(t(R.string.ui_97e6c14d7d))
        launchBusy(t(R.string.ui_cc9552da69)) {
            val temps = mutableListOf<File>()
            try {
                uris.forEach { temps += repo.importToWork(it) }
                val merged = repo.merge(temps)
                val r = try { repo.openRenderer(merged) } catch (e: Throwable) { merged.delete(); throw e }
                replaceDoc(DocState(merged, t(R.string.ui_abace590cf), r, modified = true))
            } finally {
                temps.forEach { it.delete() }
            }
        }
    }

    fun extractPage(page: Int) = launchBusy(t(R.string.ui_d8b020ebf6)) {
        val d = _state.value.doc ?: return@launchBusy
        pendingExport?.delete()
        pendingExport = repo.extract(d.file, page)
        _events.trySend(UiEvent.RequestSave(t(R.string.page_filename, page + 1, d.name)))
    }

    // ---- Kaydetme / paylaşma ----

    fun requestSaveCurrent() {
        if (_state.value.busy != null) return
        val d = _state.value.doc ?: return
        pendingExport?.delete(); pendingExport = null
        val n = d.name
        _events.trySend(UiEvent.RequestSave(if (d.modified) t(R.string.edited_filename, n) else n))
    }

    fun saveTo(uri: Uri) = launchBusy(t(R.string.ui_dd292f855c)) {
        val export = pendingExport
        val d = _state.value.doc
        val src = export ?: d?.file ?: return@launchBusy
        repo.copyTo(src, uri)
        if (export != null) { export.delete(); pendingExport = null }
        else {
            savedFile = d?.file
            _state.update { s -> s.copy(doc = s.doc?.copy(modified = false)) }
            repo.persistRead(uri)
            val meta = withContext(Dispatchers.IO) { repo.queryMeta(uri) }
            touchRecent(RecentFile(uri.toString(), meta.name, meta.size, System.currentTimeMillis()))
        }
        say(t(R.string.ui_94cea5288e))
    }

    fun cancelSave() { pendingExport?.delete(); pendingExport = null }

    private suspend fun export(file: File, name: String, mime: String) {
        pendingExport?.delete()
        pendingExport = file
        _events.send(UiEvent.RequestSave(name, mime))
    }

    fun createFromImages(uris: List<Uri>, options: ImagePdfOptions) = launchBusy(t(R.string.ui_0f35c4fb73)) {
        val file = utilities.imagesToPdf(uris, options)
        val work = try { repo.restoreCopy(file) } finally { file.delete() }
        val renderer = try { repo.openRenderer(work) } catch (error: Throwable) { work.delete(); throw error }
        replaceDoc(DocState(work, t(R.string.ui_888bcbabeb), renderer, modified = true))
        _state.update { it.copy(viewerTool = 0, recovery = null) }
    }

    fun compress(level: CompressionLevel) = edit(t(R.string.ui_6411276c34), _state.value.doc?.startPage ?: 0) { source ->
        val result = utilities.compress(source, level)
        val work = try { repo.restoreCopy(result.file) } finally { result.file.delete() }
        val difference = result.before - result.after
        say(if (difference > 0) t(R.string.size_reduced, difference * 100 / result.before) else t(R.string.ui_c94832dfb7))
        work
    }

    fun exportProtected(password: String) = launchBusy(t(R.string.ui_a5b5d0b1d4)) {
        val doc = _state.value.doc ?: return@launchBusy
        export(utilities.encrypt(doc.file, password), t(R.string.protected_filename, doc.name), "application/pdf")
    }

    fun exportPng(page: Int) = launchBusy(t(R.string.ui_851db3c577)) {
        val doc = _state.value.doc ?: return@launchBusy
        export(utilities.exportPng(doc.file, page), "${doc.name.removeSuffix(".pdf")}-sayfa-${page + 1}.png", "image/png")
    }

    fun exportImages() = launchBusy(t(R.string.ui_73a2351741)) {
        val doc = _state.value.doc ?: return@launchBusy
        export(utilities.exportImages(doc.file), "${doc.name.removeSuffix(".pdf")}-images.zip", "application/zip")
    }

    fun exportDocumentText() = launchBusy(t(R.string.ui_25adafa1b9)) {
        val doc = _state.value.doc ?: return@launchBusy
        export(utilities.exportText(doc.file), "${doc.name.removeSuffix(".pdf")}.txt", "text/plain")
    }

    fun recognizeText(page: Int) = launchBusy(t(R.string.ui_b2a359b922)) {
        val doc = _state.value.doc ?: return@launchBusy
        val text = utilities.ocr(doc.file, page)
        _state.update { it.copy(textResult = TextResult(t(R.string.ocr_page_title, page + 1), text)) }
    }

    fun dismissTextResult() { _state.update { it.copy(textResult = null) } }
    fun saveRecognizedText() = launchBusy(t(R.string.ui_db6140ef55)) {
        val result = _state.value.textResult ?: return@launchBusy
        export(utilities.textFile(result.text), t(R.string.ui_3931a9e8b3), "text/plain")
        _state.update { it.copy(textResult = null) }
    }

    suspend fun prepareShare(): Uri? {
        val d = _state.value.doc ?: return null
        return try { repo.prepareShare(d.file, d.name) } catch (e: Exception) { say(t(R.string.ui_946d3ea46b)); null }
    }

    // ---- Son kullanılanlar ----

    suspend fun thumbnail(uri: String): Bitmap? = repo.thumbnail(uri)

    fun toggleFavorite(f: RecentFile) = updateRecents { list ->
        if (list.none { it.uri == f.uri }) list + f.copy(favorite = true)
        else list.map { if (it.uri == f.uri) it.copy(favorite = !it.favorite) else it }
    }

    fun removeRecent(f: RecentFile) = updateRecents { list -> list.filter { it.uri != f.uri } }

    fun clearRecentHistory() = launchBusy(t(R.string.ui_6e14ff06fa)) {
        withContext(Dispatchers.IO) {
            val resolver = getApplication<Application>().contentResolver
            resolver.persistedUriPermissions.forEach { permission ->
                val flags = (if (permission.isReadPermission) android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION else 0) or
                    (if (permission.isWritePermission) android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0)
                try { resolver.releasePersistableUriPermission(permission.uri, flags) } catch (_: Exception) { }
            }
        }
        updateRecents { emptyList() }
        say(t(R.string.ui_efda2fa5fc))
    }

    fun rename(f: RecentFile, newName: String) {
        val name = newName.trim().let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
        viewModelScope.launch {
            val newUri = repo.rename(Uri.parse(f.uri), name)
            if (newUri == null) say(t(R.string.ui_691256f9dd))
            else updateRecents { list -> list.map { if (it.uri == f.uri) it.copy(uri = newUri.toString(), name = name) else it } }
        }
    }

    private fun updateRecents(change: (List<RecentFile>) -> List<RecentFile>) {
        val updated = change(_state.value.recents)
        store.save(updated)
        _state.update { it.copy(recents = updated) }
    }

    override fun onCleared() {
        _state.value.doc?.let { it.renderer.close() }
        clearHistory()
        _state.value.doc?.file?.delete()
        pendingExport?.delete()
        super.onCleared()
    }
}
