package com.obsidian.gallery

import android.content.ContentUris
import android.provider.MediaStore
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage

internal data class GalleryMedia(val id: Long, val uri: android.net.Uri, val isVideo: Boolean, val date: Long)

@Composable
fun GalleryHome(hasAccess: Boolean, onRequestAccess: () -> Unit) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var media by remember { mutableStateOf<List<GalleryMedia>>(emptyList()) }
    var selected by remember { mutableStateOf<GalleryMedia?>(null) }

    LaunchedEffect(hasAccess) {
        if (hasAccess) {
            val found = mutableListOf<GalleryMedia>()
            val collection = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.MEDIA_TYPE, MediaStore.Files.FileColumns.DATE_ADDED)
            val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
            val args = arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(), MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString())
            runCatching {
                context.contentResolver.query(collection, projection, selection, args, "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                    val typeCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
                    val dateCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
                    while (c.moveToNext()) {
                        val id = c.getLong(idCol)
                        val type = c.getInt(typeCol)
                        found += GalleryMedia(id, ContentUris.withAppendedId(collection, id), type == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO, c.getLong(dateCol))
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
                listOf(Icons.Rounded.PhotoLibrary to "المكتبة", Icons.Rounded.Album to "الألبومات", Icons.Rounded.AutoFixHigh to "الاستوديو", Icons.Rounded.Settings to "الإعدادات").forEachIndexed { index, pair ->
                    NavigationBarItem(selected = selectedTab == index, onClick = { selectedTab = index }, icon = { Icon(pair.first, null) }, label = { Text(pair.second) })
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("OBSIDIAN", color = MaterialTheme.colorScheme.onBackground, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text(listOf("مساحتك البصرية", "مجموعاتك", "اصنع صورتك", "تحكم بالتجربة")[selectedTab], color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                }
                IconButton(onClick = { }) { Icon(Icons.Rounded.Search, "بحث") }
                IconButton(onClick = { }) { Icon(Icons.Rounded.MoreVert, "المزيد") }
            }
            when (selectedTab) {
                0 -> {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("كل اللحظات", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("${media.size} عنصر", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                    }
                    if (!hasAccess) EmptyState("اسمح بالوصول إلى صورك وفيديوهاتك", "تبقى ملفاتك على جهازك. لا يتم رفعها إلى أي مكان.", "السماح بالوصول", onRequestAccess)
                    else if (media.isEmpty()) EmptyState("مكتبتك جاهزة", "ستظهر صورك وفيديوهاتك هنا بمجرد توفرها.")
                    else LazyVerticalGrid(columns = GridCells.Adaptive(112.dp), contentPadding = PaddingValues(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        items(media, key = { it.id }) { item ->
                            Box(Modifier.aspectRatio(1f).clickable { selected = item }) {
                                AsyncImage(model = item.uri, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                if (item.isVideo) Icon(Icons.Rounded.PlayCircle, null, Modifier.align(Alignment.BottomEnd).padding(7.dp), tint = Color.White)
                            }
                        }
                    }
                }
                1 -> EmptyState("ألبوماتك", "إدارة الألبومات قادمة في المرحلة التالية.")
                2 -> EmptyState("استوديو الإبداع", "نبني الآن أدوات تحرير غير تدميرية مع التراجع والتصدير.")
                else -> EmptyState("إعدادات OBSIDIAN", "الثيم واللغة والإيماءات والخصوصية.")
            }
        }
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
