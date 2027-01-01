package com.obsidian.gallery

import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun MediaViewer(item: Any, onClose: () -> Unit) {
    val media = item as? GalleryMediaCompat
    // Viewer is supplied by GalleryHome through a lightweight URI adapter below.
    ViewerSurface(uri = (item as? android.net.Uri) ?: android.net.Uri.EMPTY, onClose = onClose)
}

private data class GalleryMediaCompat(val uri: android.net.Uri)

@Composable
private fun ViewerSurface(uri: android.net.Uri, onClose: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.ArrowBack, "رجوع") }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { }) { Icon(Icons.Rounded.Share, "مشاركة") }
        }
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                scale = (scale * zoom).coerceIn(1f, 5f)
                offsetX += pan.x
                offsetY += pan.y
                if (scale == 1f) { offsetX = 0f; offsetY = 0f }
            }
        }, contentAlignment = Alignment.Center) {
            AsyncImage(model = uri, contentDescription = null, modifier = Modifier.fillMaxWidth().graphicsLayer(scaleX = scale, scaleY = scale, translationX = offsetX, translationY = offsetY), contentScale = ContentScale.Fit)
        }
    }
}
