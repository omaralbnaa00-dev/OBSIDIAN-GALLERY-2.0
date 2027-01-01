package com.obsidian.gallery

import android.content.ContentUris
import android.provider.MediaStore
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage

data class GalleryMedia(
    val id: Long,
    val uri: android.net.Uri,
    val isVideo: Boolean,
    val date: Long,
    val bucketId: Long,
    val bucketName: String
)

@Composable
fun GalleryHome(
    hasAccess: Boolean,
    onRequestAccess: () -> Unit,
    themeMode: Int,
    onThemeChange: (Int) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var media by remember { mutableStateOf<List<GalleryMedia>>(emptyList()) }
    var selected by remember { mutableStateOf<GalleryMedia?>(null) }
    var activeAlbum by remember { mutableStateOf<Long?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var sortNewest by remember { mutableStateOf(true) }
    var sortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(hasAccess) {
        if (hasAccess) {
            val found = mutableListOf<GalleryMedia>()
            val collection = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.MEDIA_TYPE,
                MediaStore.Files.FileColumns.DATE_ADDED,
                MediaStore.Images.ImageColumns.BUCKET_ID,
                MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME
            )
            val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
            val args = arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(), MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString())
            runCatching {
                context.contentResolver.query(collection, projection, selection, args, "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                    val typeCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
                    val dateCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
                    val bucketCol = c.getColumnIndexOrThrow(MediaStore.Images.ImageColumns.BUCKET_ID)
                    val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME)
                    while (c.moveToNext()) {
                        val id = c.getLong(idCol)
                        val type = c.getInt(typeCol)
                        found += GalleryMedia(
                            id, ContentUris.withAppendedId(collection, id),
                            type == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO,
                            c.getLong(dateCol), c.getLong(bucketCol),
                            c.getString(nameCol)?.takeIf { it.isNotBlank() } ?: "بدون اسم"
                        )
                    }
                }
            }
            media = found
        }
    }

    selected?.let { item ->
        MediaViewer(item, onClose = { selected = null })
        return
    }

    val albums = remember(media) { media.groupBy { it.bucketId }.map { (id, items) -> AlbumData(id, items.first().bucketName, items.size, items.maxOfOrNull { it.date } ?: 0L, items.first()) }.sortedByDescending { it.latest } }
    val visibleMedia = remember(media, activeAlbum, searchText, sortNewest) {
        media.filter { (activeAlbum == null || it.bucketId == activeAlbum) &&
            (searchText.isBlank() || it.bucketName.contains(searchText, true) || it.id.toString().contains(searchText)) }
            .let { if (sortNewest) it.sortedByDescending { item -> item.date } else it.sortedBy { item -> item.date } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
                listOf(Icons.Rounded.PhotoLibrary to "المكتبة", Icons.Rounded.Album to "الألبومات", Icons.Rounded.AutoFixHigh to "الاستوديو", Icons.Rounded.Settings to "الإعدادات").forEachIndexed { index, pair ->
                    NavigationBarItem(selected = selectedTab == index, onClick = { selectedTab = index; activeAlbum = null }, icon = { Icon(pair.first, null) }, label = { Text(pair.second) })
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("OBSIDIAN", color = MaterialTheme.colorScheme.onBackground, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text(
                        when (selectedTab) { 0 -> if (activeAlbum == null) "مساحتك البصرية" else albums.firstOrNull { it.id == activeAlbum }?.name ?: "الألبوم"; 1 -> "مجموعاتك"; 2 -> "اصنع صورتك"; else -> "تحكم بالتجربة" },
                        color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp
                    )
                }
                if (selectedTab <= 1) {
                    IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) searchText = "" }) { Icon(Icons.Rounded.Search, "بحث") }
                    Box {
                        IconButton(onClick = { sortMenu = true }) { Icon(Icons.Rounded.Sort, "ترتيب") }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            DropdownMenuItem(text = { Text("الأحدث أولاً") }, onClick = { sortNewest = true; sortMenu = false })
                            DropdownMenuItem(text = { Text("الأقدم أولاً") }, onClick = { sortNewest = false; sortMenu = false })
                        }
                    }
                }
            }
            if (searchOpen && selectedTab <= 1) {
                OutlinedTextField(
                    value = searchText, onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                    placeholder = { Text("ابحث في مكتبتك") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = { if (searchText.isNotEmpty()) IconButton(onClick = { searchText = "" }) { Icon(Icons.Rounded.Close, null) } },
                    shape = RoundedCornerShape(16.dp)
                )
            }
            when (selectedTab) {
                0 -> {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (activeAlbum == null) "كل اللحظات" else "محتويات الألبوم", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("${visibleMedia.size} عنصر", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                    }
                    if (activeAlbum != null) {
                        TextButton(onClick = { activeAlbum = null; searchText = "" }) { Icon(Icons.Rounded.ArrowForward, null); Spacer(Modifier.width(6.dp)); Text("كل المكتبة") }
                    }
                    if (!hasAccess) EmptyState("اسمح بالوصول إلى صورك وفيديوهاتك", "ملفاتك تظل على جهازك ولا يتم رفعها.", "السماح بالوصول", onRequestAccess)
                    else if (visibleMedia.isEmpty()) EmptyState("مكتبتك جاهزة", "لم نعثر على عناصر تطابق العرض الحالي.")
                    else MediaGrid(visibleMedia) { selected = it }
                }
                1 -> {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ألبوماتك", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("${albums.size} ألبوم", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                    }
                    if (!hasAccess) EmptyState("اسمح بالوصول إلى مكتبتك", "سنرتب الصور والفيديوهات تلقائياً.", "السماح بالوصول", onRequestAccess)
                    else if (albums.isEmpty()) EmptyState("لا توجد ألبومات بعد", "ستظهر هنا المجلدات التي تحتوي على صور أو فيديوهات.")
                    else LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(albums.filter { searchText.isBlank() || it.name.contains(searchText, true) }, key = { it.id }) { album ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface).clickable { activeAlbum = album.id; selectedTab = 0 }.padding(8.dp)) {
                                AsyncImage(model = album.cover.uri, contentDescription = album.name, modifier = Modifier.fillMaxWidth().aspectRatio(1.18f).clip(RoundedCornerShape(13.dp)), contentScale = ContentScale.Crop)
                                Spacer(Modifier.height(9.dp))
                                Text(album.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("${album.count} عنصر", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
                2 -> EmptyState("استوديو الإبداع", "مرحلة الاستوديو قادمة: قص وتدوير وضبط الألوان وفلاتر مع تراجع وتصدير.")
                else -> SettingsScreen(themeMode = themeMode, onThemeChange = onThemeChange)
            }
        }
    }
}

private data class AlbumData(val id: Long, val name: String, val count: Int, val latest: Long, val cover: GalleryMedia)

@Composable
private fun MediaGrid(items: List<GalleryMedia>, onSelect: (GalleryMedia) -> Unit) {
    LazyVerticalGrid(columns = GridCells.Adaptive(112.dp), contentPadding = PaddingValues(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        items(items, key = { it.id }) { item ->
            Box(Modifier.aspectRatio(1f).clickable { onSelect(item) }) {
                AsyncImage(model = item.uri, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                if (item.isVideo) Icon(Icons.Rounded.PlayCircle, null, Modifier.align(Alignment.BottomEnd).padding(7.dp), tint = Color.White)
            }
        }
    }
}

@Composable
private fun SettingsScreen(themeMode: Int, onThemeChange: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("المظهر", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("اختار الشكل اللي يريح عينك", color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp)
        listOf("حسب الجهاز", "فاتح", "داكن").forEachIndexed { index, label ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.surface).clickable { onThemeChange(index) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (index == 0) Icons.Rounded.SettingsSuggest else if (index == 1) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(13.dp))
                Text(label, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                RadioButton(selected = themeMode == index, onClick = { onThemeChange(index) })
            }
        }
        HorizontalDivider()
        Text("الخصوصية والأداء", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("تتم قراءة الصور والفيديوهات من ذاكرة جهازك مباشرة. لا تُرفع ملفاتك إلى خوادم خارجية.", color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp)
        Text("OBSIDIAN GALLERY 2.0", color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)
    }
}

@Composable
private fun EmptyState(title: String, subtitle: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().fillMaxHeight().padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.PhotoLibrary, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(46.dp))
        Spacer(Modifier.height(18.dp))
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Button(onClick = onAction) { Text(action) }
        }
    }
}
