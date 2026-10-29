package com.pevuPDF.ui.screens

import com.pevuPDF.t

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.automirrored.outlined.MergeType
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import com.pevuPDF.R
import com.pevuPDF.BuildConfig
import com.pevuPDF.data.RecentFile

@Composable
private fun LibraryHeader(title: String, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.foundation.Image(painterResource(R.drawable.brand_mark), null, Modifier.size(24.dp))
                Text(stringResource(R.string.app_name), color = MaterialTheme.colorScheme.primary, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = .3.sp)
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        FilledTonalIconButton(onClick = onSettings, shape = CircleShape) {
            Icon(Icons.Outlined.Settings, t(R.string.ui_80ad54ad05))
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    OutlinedTextField(query, onQuery, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        placeholder = { Text(t(R.string.ui_db255b15a0)) }, leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Outlined.Close, t(R.string.ui_5a3f99c5c0)) } },
        shape = RoundedCornerShape(14.dp), singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant))
}

@Composable
private fun ActionTile(icon: ImageVector, title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp)) {
            Icon(icon, null, Modifier.padding(16.dp).size(24.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(title, Modifier.padding(top = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun HomeScreen(recents: List<RecentFile>, actions: FileActions, onOpenPdf: () -> Unit, onMerge: () -> Unit,
    onTool: (Int) -> Unit, onSettings: () -> Unit, onStorage: () -> Unit = {}, indexing: Boolean = false, storageAccess: Boolean = false, onRefresh: () -> Unit = {}, adContent: @Composable () -> Unit = {}) {
    var query by rememberSaveable { mutableStateOf("") }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var grid by rememberSaveable { mutableStateOf(false) }
    val columns = (LocalConfiguration.current.screenWidthDp / (180 * LocalDensity.current.fontScale.coerceAtLeast(1f))).toInt().coerceIn(1, 5)
    val files = recents.filter { (!favorites || it.favorite) && it.name.contains(query, true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item { LibraryHeader(t(R.string.ui_f463b54275), onSettings); SearchField(query) { query = it } }
        if (query.isEmpty()) item {
            Card(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t(R.string.ui_ac27da26ce), style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(t(R.string.ui_fc8937d628), Modifier.padding(top = 8.dp), fontSize = 13.sp)
                        FilledTonalButton(onClick = onOpenPdf, modifier = Modifier.padding(top = 12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Text(t(R.string.ui_c2638785b9)); Spacer(Modifier.width(8.dp)); Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                        }
                    }
                    Icon(Icons.Outlined.Description, null, Modifier.size(66.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                ActionTile(Icons.Outlined.Edit, t(R.string.ui_ea33b58c1d), Modifier.weight(1f)) { onTool(1) }
                ActionTile(Icons.Outlined.Draw, t(R.string.ui_4c66a23b7b), Modifier.weight(1f)) { onTool(3) }
                ActionTile(Icons.Outlined.GridView, t(R.string.ui_e4fe8d0e28), Modifier.weight(1f)) { onTool(4) }
                ActionTile(Icons.AutoMirrored.Outlined.MergeType, t(R.string.ui_6ab6d7fabc), Modifier.weight(1f), onMerge)
            }
        }
        item(key = "home_native_ad") { if (query.isEmpty() && !favorites) adContent() }
        item { StorageAccessRow(onStorage, indexing, storageAccess, onRefresh) }
        item { LibraryControls(favorites, { favorites = it }, grid, { grid = !grid }, files.size) }
        if (files.isEmpty()) item { EmptyLibrary(query, favorites, onOpenPdf) }
        if (grid) items(files.chunked(columns), key = { it.first().uri }) { pair ->
            Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { FileCard(it, actions, Modifier.weight(1f)) }
                repeat(columns - pair.size) { Spacer(Modifier.weight(1f)) }
            }
        } else items(files, key = { it.uri }) { FileRow(it, actions); HorizontalDivider(Modifier.padding(start = 80.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) }
    }
}

@Composable
private fun LibraryControls(favorites: Boolean, onFavorites: (Boolean) -> Unit, grid: Boolean, onGrid: () -> Unit, count: Int) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!favorites, { onFavorites(false) }, label = { Text(t(R.string.library_all)) })
                FilterChip(favorites, { onFavorites(true) }, label = { Text(t(R.string.ui_13e9f8c058)) }, leadingIcon = { Icon(Icons.Outlined.StarBorder, null, Modifier.size(16.dp)) })
            }
            IconButton(onClick = onGrid) { Icon(if (grid) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                if (grid) t(R.string.ui_1171b5487b) else t(R.string.ui_9d753347f2)) }
        }
        Text(t(R.string.documents_count, count), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyLibrary(query: String, favorites: Boolean, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(if (favorites) Icons.Outlined.StarBorder else Icons.Outlined.FolderOpen, null,
            Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
        Text(if (query.isNotEmpty()) t(R.string.ui_5f012efcf7) else if (favorites) t(R.string.ui_0a1e0bbc53) else t(R.string.ui_cd7e435c5a),
            Modifier.padding(top = 16.dp), fontWeight = FontWeight.SemiBold)
        Text(if (favorites) t(R.string.ui_e3eff685cf) else t(R.string.ui_10739bb3d6),
            Modifier.padding(top = 8.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        TextButton(onClick = onOpen) { Text(t(R.string.ui_8622b67494)) }
    }
}

@Composable
fun FilesScreen(recents: List<RecentFile>, actions: FileActions, onSettings: () -> Unit, onOpenPdf: () -> Unit, onStorage: () -> Unit = {}, indexing: Boolean = false, storageAccess: Boolean = false, onRefresh: () -> Unit = {}) {
    var query by rememberSaveable { mutableStateOf("") }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var grid by rememberSaveable { mutableStateOf(false) }
    var sortName by rememberSaveable { mutableStateOf(false) }
    val sortLocale = LocalConfiguration.current.locales[0]
    val collator = remember(sortLocale) { java.text.Collator.getInstance(sortLocale) }
    val filtered = recents.filter { (!favorites || it.favorite) && it.name.contains(query, true) }
        .let { if (sortName) it.sortedWith { a, b -> collator.compare(a.name, b.name) } else it.sortedByDescending { f -> f.displayDate } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            LibraryHeader(t(R.string.ui_36e14d97cf), onSettings)
            SearchField(query) { query = it }
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PhoneAndroid, null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(t(R.string.ui_1e9c199613), fontWeight = FontWeight.SemiBold)
                    Text(t(R.string.library_all), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onOpenPdf) { Text(t(R.string.ui_7f8c65044d)) }
            }
            StorageAccessRow(onStorage, indexing, storageAccess, onRefresh)
            LibraryControls(favorites, { favorites = it }, grid, { grid = !grid }, filtered.size)
            TextButton(onClick = { sortName = !sortName }, modifier = Modifier.padding(start = 12.dp)) {
                Icon(Icons.AutoMirrored.Outlined.Sort, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(if (sortName) t(R.string.ui_e25e294bd3) else t(R.string.ui_1c5aac820f))
            }
        }
        if (filtered.isEmpty()) item { EmptyLibrary(query, favorites, onOpenPdf) }
        if (grid) items(filtered.chunked(2), key = { it.first().uri }) { pair ->
            Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { FileCard(it, actions, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        } else items(filtered, key = { it.uri }) { FileRow(it, actions); HorizontalDivider(Modifier.padding(start = 80.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) }
    }
}

@Composable
fun ToolsScreen(onTool: (Int) -> Unit, onMerge: () -> Unit, onSettings: () -> Unit) {
    data class Tool(val icon: ImageVector, val title: String, val description: String, val action: () -> Unit)
    val tools = listOf(
        Tool(Icons.Outlined.Edit, t(R.string.ui_fe323b9538), t(R.string.ui_0e3556bd08)) { onTool(1) },
        Tool(Icons.Outlined.ChatBubbleOutline, t(R.string.ui_459f817f36), t(R.string.ui_697c49c648)) { onTool(2) },
        Tool(Icons.Outlined.Draw, t(R.string.ui_7f18194107), t(R.string.ui_5952f5191d)) { onTool(3) },
        Tool(Icons.Outlined.GridView, t(R.string.ui_fdd5257b6d), t(R.string.ui_c290f81018)) { onTool(4) },
        Tool(Icons.AutoMirrored.Outlined.MergeType, t(R.string.ui_3bd6248aea), t(R.string.ui_50ae152fe4), onMerge),
        Tool(Icons.Outlined.Search, t(R.string.ui_1f5868f9cd), t(R.string.ui_02b09278d5)) { onTool(5) },
        Tool(Icons.Outlined.Collections, t(R.string.ui_fc0a31f71e), t(R.string.ui_786c166a1a)) { onTool(10) },
        Tool(Icons.Outlined.Compress, t(R.string.ui_062116b585), t(R.string.ui_3c9ad07991)) { onTool(6) },
        Tool(Icons.Outlined.Lock, t(R.string.ui_440b76a8a8), t(R.string.ui_d2a4b1ea81)) { onTool(7) },
        Tool(Icons.Outlined.Transform, t(R.string.ui_fcc242e5b1), t(R.string.ui_a3a9339e80)) { onTool(8) },
        Tool(Icons.Outlined.DocumentScanner, t(R.string.ui_b674f88e13), t(R.string.ui_f713302f4a)) { onTool(9) },
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { LibraryHeader(t(R.string.ui_60c881fab2), onSettings); Text(t(R.string.ui_35e728217d), Modifier.padding(horizontal = 20.dp, vertical = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(tools) { tool ->
            OutlinedCard(onClick = tool.action, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Icon(tool.icon, null, Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(tool.title, fontWeight = FontWeight.SemiBold)
                        Text(tool.description, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(themeMode: Int, onTheme: (Int) -> Unit, onPrivacy: () -> Unit, onClearHistory: () -> Unit, adPrivacyRequired: Boolean = false, onAdPrivacy: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(24.dp)) {
        Text(t(R.string.ui_80ad54ad05), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(t(R.string.ui_e1b0af0c14), Modifier.padding(top = 24.dp, bottom = 8.dp), fontWeight = FontWeight.SemiBold)
        listOf(t(R.string.ui_272df4f477), t(R.string.ui_bbb1132f30), t(R.string.ui_b24a360894)).forEachIndexed { index, label ->
            Row(Modifier.fillMaxWidth().selectable(themeMode == index, role = Role.RadioButton) { onTheme(index) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RadioButton(themeMode == index, null); Text(label, Modifier.padding(start = 12.dp))
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 20.dp))
        Icon(Icons.Outlined.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary)
        Text(t(R.string.ui_bb75be7a14), Modifier.padding(top = 12.dp), fontWeight = FontWeight.SemiBold)
        Text(t(R.string.ads_local_processing),
            Modifier.padding(top = 8.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onPrivacy) { Text(t(R.string.ui_90ff2f4ac4)) }
        TextButton(onClick = onClearHistory) { Text(t(R.string.ui_d78bf9b175)) }
        if (adPrivacyRequired) TextButton(onClick = onAdPrivacy) { Text(t(R.string.ad_privacy_options)) }
        SettingsExtras()
        Text(BuildConfig.DEVELOPER_NAME, Modifier.padding(top = 12.dp), fontSize = 12.sp)
        Text(BuildConfig.SUPPORT_EMAIL, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.app_version, BuildConfig.VERSION_NAME), Modifier.padding(top = 24.dp, bottom = 16.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun StorageAccessRow(onStorage: () -> Unit, indexing: Boolean, access: Boolean, onRefresh: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        if (indexing) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text(t(R.string.library_scan)) }
        else TextButton(onClick = if (access) onRefresh else onStorage) {
            Icon(if (access) Icons.Outlined.Refresh else Icons.Outlined.FolderOpen, null)
            Spacer(Modifier.width(8.dp)); Text(t(if (access) R.string.library_refresh else R.string.library_access))
        }
    }
}
