package com.pevuPDF.ui

import com.pevuPDF.t
import com.pevuPDF.R
import com.pevuPDF.ads.HomeAdsController
import com.pevuPDF.ads.HomeNativeAdCard

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pevuPDF.data.RecentFile
import com.pevuPDF.ui.screens.*
import com.pevuPDF.ui.theme.PevuTheme
import com.pevuPDF.ui.theme.isDark
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private lateinit var homeAds: HomeAdsController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        homeAds = HomeAdsController(this)
        setContent { PevuApp(vm, this, homeAds) }
        if (savedInstanceState == null) handle(intent)
    }

    override fun onDestroy() {
        if (::homeAds.isInitialized) homeAds.close()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        vm.refreshLibrary()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        if (i?.action == Intent.ACTION_VIEW) i.data?.let { vm.open(it) }
        if (i?.type != "application/pdf") return
        @Suppress("DEPRECATION")
        when (i.action) {
            Intent.ACTION_SEND -> (i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) ?: i.clipData?.getItemAt(0)?.uri)?.let(vm::open)
            Intent.ACTION_SEND_MULTIPLE -> {
                val files = i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty().distinct().take(30)
                if (files.size == 1) vm.open(files.first()) else if (files.isNotEmpty()) vm.merge(files)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PevuApp(vm: AppViewModel, activity: ComponentActivity, homeAds: HomeAdsController) {
    val state by vm.state.collectAsStateWithLifecycle()
    val dark = isDark(state.themeMode)
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var fullscreen by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<RecentFile?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var importImages by remember { mutableStateOf(emptyList<Uri>()) }
    var showPrivacy by remember { mutableStateOf(false) }
    var storageRationale by remember { mutableStateOf(false) }
    var clearHistory by remember { mutableStateOf(false) }

    val homeEligible = state.doc == null && state.tab == 0 && state.busy == null && state.recovery == null &&
        state.passwordRequest == null && !showSettings && !showPrivacy && !storageRationale && !clearHistory && importImages.isEmpty()
    LaunchedEffect(homeEligible) { homeAds.setHomeVisible(homeEligible) }

    SideEffect {
        val transparent = AndroidColor.TRANSPARENT
        activity.enableEdgeToEdge(
            statusBarStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
            navigationBarStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
        )
    }
    LaunchedEffect(fullscreen) {
        val c = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) c.hide(WindowInsetsCompat.Type.systemBars()) else c.show(WindowInsetsCompat.Type.systemBars())
    }
    LaunchedEffect(state.doc == null) { if (state.doc == null) fullscreen = false }

    val storageLegacy = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshLibrary() }
    val library = (state.devicePdfs.map { file ->
        state.recents.firstOrNull { it.uri == file.uri }?.let { file.copy(lastOpened = it.lastOpened, favorite = it.favorite) } ?: file
    } + state.recents.filterNot { it.uri.contains(".devicepdfs/") }).distinctBy { it.uri }.sortedByDescending { it.displayDate }
    val requestStorage: () -> Unit = { storageRationale = true }
    val openPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.open(uri) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { importImages = it.distinct().take(100) }
    val mergePdfs = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.merge(it) }
    val appendPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::appendPdf) }
    val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) {
        if (it != null) vm.saveTo(it) else vm.cancelSave()
    }
    val savePng = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { if (it != null) vm.saveTo(it) else vm.cancelSave() }
    val saveZip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { if (it != null) vm.saveTo(it) else vm.cancelSave() }
    val saveText = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { if (it != null) vm.saveTo(it) else vm.cancelSave() }

    LaunchedEffect(Unit) {
        vm.events.collect { e ->
            when (e) {
                is UiEvent.Message -> scope.launch {
                    snack.currentSnackbarData?.dismiss()
                    snack.showSnackbar(e.text)
                }
                is UiEvent.RequestSave -> when (e.mime) {
                    "image/png" -> savePng.launch(e.suggestedName)
                    "application/zip" -> saveZip.launch(e.suggestedName)
                    "text/plain" -> saveText.launch(e.suggestedName)
                    else -> saveAs.launch(e.suggestedName.let { if (it.endsWith(".pdf", true)) it else "$it.pdf" })
                }
            }
        }
    }

    val pdfMime = arrayOf("application/pdf")
    val actions = FileActions(
        open = { vm.chooseTool(0); vm.open(Uri.parse(it.uri)) },
        favorite = vm::toggleFavorite,
        share = {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, Uri.parse(it.uri))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(send, t(R.string.ui_03b721bb2e)))
        },
        rename = { renaming = it },
        remove = vm::removeRecent,
        thumbnail = vm::thumbnail,
    )
    val openDocument: () -> Unit = { vm.chooseTool(0); openPdf.launch(pdfMime) }
    val openTool: (Int) -> Unit = { tool ->
        if (tool == 10) imagePicker.launch(arrayOf("image/*")) else { vm.chooseTool(tool); openPdf.launch(pdfMime) }
    }
    val mergeDocuments: () -> Unit = { vm.chooseTool(0); mergePdfs.launch(pdfMime) }

    PevuTheme(state.themeMode) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val doc = state.doc
            if (doc != null) {
                ViewerScreen(
                    doc = doc,
                    onClose = vm::closeDoc,
                    onRotate = vm::rotatePage,
                    onDelete = vm::deletePage,
                    onExtract = vm::extractPage,
                    onAppend = { appendPdf.launch(pdfMime) },
                    onSaveAs = vm::requestSaveCurrent,
                    onShare = {
                        scope.launch {
                            val uri = vm.prepareShare() ?: return@launch
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            ctx.startActivity(Intent.createChooser(send, t(R.string.ui_03b721bb2e)))
                        }
                    },
                    fullscreen = fullscreen,
                    onFullscreen = { fullscreen = it },
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    onUndo = vm::undo,
                    onRedo = vm::redo,
                    onOrganize = vm::organizePages,
                    onExtractPages = vm::exportPages,
                    onAnnotate = vm::annotate,
                    onSearch = vm::search,
                    initialTool = state.viewerTool,
                    onCompress = vm::compress,
                    onProtect = vm::exportProtected,
                    onPng = vm::exportPng,
                    onImages = vm::exportImages,
                    onText = vm::exportDocumentText,
                    onOcr = vm::recognizeText,
                    onPageChanged = vm::rememberPage,
                    onLoadContent = vm::pageContent,
                    onChangeContent = vm::changeContent,
                )
            } else {
                Scaffold(
                    snackbarHost = { SnackbarHost(snack) },
                    floatingActionButton = {
                        if (state.tab == 1 || (state.tab == 0 && state.recents.isNotEmpty())) FloatingActionButton(onClick = openDocument, containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary, shape = androidx.compose.foundation.shape.CircleShape) {
                            Icon(Icons.Outlined.Add, t(R.string.ui_c2638785b9))
                        }
                    },
                    bottomBar = {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                            listOf(
                                Triple(t(R.string.ui_dcd2f7f89b), Icons.Outlined.Home, 0),
                                Triple(t(R.string.ui_36e14d97cf), Icons.Outlined.Folder, 1),
                                Triple(t(R.string.ui_65bf2400d2), Icons.Outlined.Apps, 2),
                            ).forEach { (label, icon, i) ->
                                NavigationBarItem(selected = state.tab == i, onClick = { vm.setTab(i) },
                                    icon = { Icon(icon, label) }, label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary))
                            }
                        }
                    },
                ) { padding ->
                    Box(Modifier.padding(padding).fillMaxSize()) {
                        Crossfade(state.tab, label = "sekme") { tab ->
                            when (tab) {
                                0 -> HomeScreen(library, actions, openDocument, mergeDocuments, openTool, { showSettings = true }, requestStorage, state.indexing, state.storageAccess, vm::refreshLibrary) { HomeNativeAdCard(homeAds.nativeAd) }
                                1 -> FilesScreen(library, actions, { showSettings = true }, openDocument, requestStorage, state.indexing, state.storageAccess, vm::refreshLibrary)
                                else -> ToolsScreen(openTool, mergeDocuments, { showSettings = true })
                            }
                        }
                    }
                }
            }

            // Görüntüleyicide de bildirim göstermek için
            if (doc != null) SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))

            state.busy?.let { label ->
                BackHandler { /* İşlem tamamlanana kadar belgeyi açık tut. */ }
                Box(Modifier.fillMaxSize().background(Color(0x66000000))
                    .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null, onClick = {}), contentAlignment = Alignment.Center) {
                    Card(shape = MaterialTheme.shapes.large) {
                        Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                            Spacer(Modifier.width(16.dp))
                            Text(label)
                        }
                    }
                }
            }

            renaming?.let { f ->
                RenameDialog(f, onConfirm = { vm.rename(f, it); renaming = null }, onDismiss = { renaming = null })
            }
            if (showSettings) ModalBottomSheet(onDismissRequest = { showSettings = false }) {
                SettingsScreen(state.themeMode, vm::setTheme, { showSettings = false; showPrivacy = true }, { showSettings = false; clearHistory = true }, homeAds.privacyOptionsRequired, homeAds::showPrivacyOptions)
            }
            if (storageRationale) AlertDialog(onDismissRequest = { storageRationale = false },
                title = { Text(t(R.string.library_access)) }, text = { Text(t(R.string.library_rationale)) },
                confirmButton = { TextButton(onClick = {
                    storageRationale = false
                    if (android.os.Build.VERSION.SDK_INT >= 30) {
                        try { ctx.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + ctx.packageName))) }
                        catch (_: android.content.ActivityNotFoundException) {
                            try { ctx.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
                            catch (_: android.content.ActivityNotFoundException) { scope.launch { snack.showSnackbar(t(R.string.library_scan_failed)) } }
                        }
                    } else storageLegacy.launch(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                }) { Text(t(R.string.library_allow)) } },
                dismissButton = { TextButton(onClick = { storageRationale = false }) { Text(t(R.string.library_cancel)) } })
            if (showPrivacy) PrivacyDialog { showPrivacy = false }
            if (clearHistory) AlertDialog(onDismissRequest = { clearHistory = false }, title = { Text(t(R.string.ui_d5625fe5c9)) },
                text = { Text(t(R.string.ui_2faaffab20)) },
                confirmButton = { TextButton(onClick = { clearHistory = false; vm.clearRecentHistory() }) { Text(t(R.string.ui_e306951c12)) } },
                dismissButton = { TextButton(onClick = { clearHistory = false }) { Text(t(R.string.ui_39a8d28c1c)) } })
            if (importImages.isNotEmpty()) ImagesToPdfSheet(importImages, { importImages = emptyList() }, vm::createFromImages)
            state.passwordRequest?.let { request -> UnlockDialog(request.wrongPassword, vm::unlock, vm::cancelUnlock) }
            state.textResult?.let { result -> RecognizedTextDialog(result, vm::dismissTextResult, vm::saveRecognizedText) }
            val recovery = state.recovery
            if (recovery != null && state.doc == null && state.busy == null) AlertDialog(
                onDismissRequest = { /* Kurtarma veya bırakma seçimi gerekir. */ }, title = { Text(t(R.string.ui_dbf6f0e134)) },
                text = { Text(t(R.string.recovery_description, recovery.name, recovery.page + 1) + if (recovery.modified) t(R.string.ui_6258578959) else "") },
                confirmButton = { TextButton(onClick = vm::restoreSession) { Text(t(R.string.ui_26183306dc)) } },
                dismissButton = { TextButton(onClick = vm::discardRecovery) { Text(t(R.string.ui_9e5cb2f5f9)) } })
        }
    }
}
