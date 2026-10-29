package com.pevuPDF.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
            Icon(Icons.Outlined.Settings, "Ayarlar")
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    OutlinedTextField(query, onQuery, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        placeholder = { Text("Dosyalarınızda arayın") }, leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Outlined.Close, "Aramayı temizle") } },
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
    onTool: (Int) -> Unit, onSettings: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var grid by rememberSaveable { mutableStateOf(false) }
    val files = recents.filter { (!favorites || it.favorite) && it.name.contains(query, true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item { LibraryHeader("Ana sayfa", onSettings); SearchField(query) { query = it } }
        if (query.isEmpty()) item {
            Card(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Belgelerinize\nyeni bir dokunuş.", style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Okuyun, düzenleyin, imzalayın.", Modifier.padding(top = 8.dp), fontSize = 13.sp)
                        FilledTonalButton(onClick = onOpenPdf, modifier = Modifier.padding(top = 12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Text("PDF aç"); Spacer(Modifier.width(8.dp)); Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                        }
                    }
                    Icon(Icons.Outlined.Description, null, Modifier.size(66.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                ActionTile(Icons.Outlined.Edit, "Düzenle", Modifier.weight(1f)) { onTool(1) }
                ActionTile(Icons.Outlined.Draw, "İmzala", Modifier.weight(1f)) { onTool(3) }
                ActionTile(Icons.Outlined.GridView, "Sayfalar", Modifier.weight(1f)) { onTool(4) }
                ActionTile(Icons.AutoMirrored.Outlined.MergeType, "Birleştir", Modifier.weight(1f), onMerge)
            }
        }
        item { LibraryControls(favorites, { favorites = it }, grid, { grid = !grid }, files.size) }
        if (files.isEmpty()) item { EmptyLibrary(query, favorites, onOpenPdf) }
        if (grid) items(files.chunked(2), key = { it.first().uri }) { pair ->
            Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { FileCard(it, actions, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        } else items(files, key = { it.uri }) { FileRow(it, actions); HorizontalDivider(Modifier.padding(start = 80.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) }
    }
}

@Composable
private fun LibraryControls(favorites: Boolean, onFavorites: (Boolean) -> Unit, grid: Boolean, onGrid: () -> Unit, count: Int) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!favorites, { onFavorites(false) }, label = { Text("Son kullanılanlar") })
                FilterChip(favorites, { onFavorites(true) }, label = { Text("Favoriler") }, leadingIcon = { Icon(Icons.Outlined.StarBorder, null, Modifier.size(16.dp)) })
            }
            IconButton(onClick = onGrid) { Icon(if (grid) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                if (grid) "Liste görünümü" else "Izgara görünümü") }
        }
        Text("$count belge", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyLibrary(query: String, favorites: Boolean, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(if (favorites) Icons.Outlined.StarBorder else Icons.Outlined.FolderOpen, null,
            Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
        Text(if (query.isNotEmpty()) "Eşleşen belge yok" else if (favorites) "Favorilerinizi burada tutun" else "İlk belgenizle başlayın",
            Modifier.padding(top = 16.dp), fontWeight = FontWeight.SemiBold)
        Text(if (favorites) "Dosya menüsündeki yıldızla favorilere ekleyin." else "Cihazınızdan bir PDF seçin. Belgeleriniz cihazınızda kalır.",
            Modifier.padding(top = 8.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        TextButton(onClick = onOpen) { Text("Dosya seç") }
    }
}

@Composable
fun FilesScreen(recents: List<RecentFile>, actions: FileActions, onSettings: () -> Unit, onOpenPdf: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var grid by rememberSaveable { mutableStateOf(false) }
    var sortName by rememberSaveable { mutableStateOf(false) }
    val filtered = recents.filter { (!favorites || it.favorite) && it.name.contains(query, true) }
        .let { if (sortName) it.sortedBy { f -> f.name.lowercase(java.util.Locale.forLanguageTag("tr")) } else it.sortedByDescending { f -> f.lastOpened } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            LibraryHeader("Dosyalar", onSettings)
            SearchField(query) { query = it }
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PhoneAndroid, null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Bu cihazda", fontWeight = FontWeight.SemiBold)
                    Text("Açtığınız ve kaydettiğiniz PDF'ler", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onOpenPdf) { Text("Göz at") }
            }
            LibraryControls(favorites, { favorites = it }, grid, { grid = !grid }, filtered.size)
            TextButton(onClick = { sortName = !sortName }, modifier = Modifier.padding(start = 12.dp)) {
                Icon(Icons.Outlined.Sort, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(if (sortName) "Ada göre" else "Son açılana göre")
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
        Tool(Icons.Outlined.Edit, "PDF düzenle", "Döndürün, silin ve değişiklikleri geri alın") { onTool(1) },
        Tool(Icons.Outlined.ChatBubbleOutline, "Yorum ekle", "Vurgulayın, altını çizin, not alın ve çizin") { onTool(2) },
        Tool(Icons.Outlined.Draw, "Doldur ve imzala", "İmzanızı çizin ve sayfaya yerleştirin") { onTool(3) },
        Tool(Icons.Outlined.GridView, "Sayfaları düzenle", "Sıralayın, çoklu seçin ve sayfaları ayırın") { onTool(4) },
        Tool(Icons.AutoMirrored.Outlined.MergeType, "Dosyaları birleştir", "Birden fazla PDF'yi tek belgede toplayın", onMerge),
        Tool(Icons.Outlined.Search, "Belgede ara", "Metni bulun ve ilgili sayfaya gidin") { onTool(5) },
        Tool(Icons.Outlined.Collections, "Görsellerden PDF", "Görselleri sıralayın ve A4 PDF oluşturun") { onTool(10) },
        Tool(Icons.Outlined.Compress, "PDF sıkıştır", "Görsel boyutunu azaltın, metni koruyun") { onTool(6) },
        Tool(Icons.Outlined.Lock, "PDF parolası", "Parolalı kopya oluşturun; parola ile açın") { onTool(7) },
        Tool(Icons.Outlined.Transform, "PDF dışa aktar", "Sayfaları PNG / ZIP, belge metnini TXT kaydedin") { onTool(8) },
        Tool(Icons.Outlined.DocumentScanner, "Metin tanı · OCR", "Taranmış sayfadaki yazıları cihazda tanıyın") { onTool(9) },
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { LibraryHeader("Tüm araçlar", onSettings); Text("PDF'nizle daha fazlasını yapın", Modifier.padding(horizontal = 20.dp, vertical = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
fun SettingsScreen(themeMode: Int, onTheme: (Int) -> Unit, onPrivacy: () -> Unit, onClearHistory: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp)) {
        Text("Ayarlar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Görünüm", Modifier.padding(top = 24.dp, bottom = 8.dp), fontWeight = FontWeight.SemiBold)
        listOf("Sistemi izle", "Açık", "Koyu").forEachIndexed { index, label ->
            Row(Modifier.fillMaxWidth().selectable(themeMode == index, role = Role.RadioButton) { onTheme(index) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RadioButton(themeMode == index, null); Text(label, Modifier.padding(start = 12.dp))
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 20.dp))
        Icon(Icons.Outlined.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary)
        Text("Belgeleriniz cihazınızda", Modifier.padding(top = 12.dp), fontWeight = FontWeight.SemiBold)
        Text("İnternet izni gerekmez. Düzenlemeler çalışma kopyasına uygulanır; sonucu Farklı kaydet ile dışa aktarın.",
            Modifier.padding(top = 8.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onPrivacy) { Text("Gizlilik politikası ve iletişim") }
        TextButton(onClick = onClearHistory) { Text("Dosya geçmişini temizle") }
        Text(BuildConfig.DEVELOPER_NAME, Modifier.padding(top = 12.dp), fontSize = 12.sp)
        Text(BuildConfig.SUPPORT_EMAIL, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.app_version, BuildConfig.VERSION_NAME), Modifier.padding(top = 24.dp, bottom = 16.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
    }
}
