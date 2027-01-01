package com.obsidian.gallery

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhotoEditor(item: GalleryMedia, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(item.id) {
        source = withContext(Dispatchers.IO) {
            runCatching { context.contentResolver.openInputStream(item.uri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }
    }

    val preview = remember(source, brightness, contrast, saturation, rotation) {
        source?.let { original ->
            runCatching {
                val matrix = ColorMatrix().apply { setToSaturation(saturation) }
                val c = contrast
                val b = brightness * 255f
                val adjust = ColorMatrix(floatArrayOf(
                    c, 0f, 0f, 0f, b,
                    0f, c, 0f, 0f, b,
                    0f, 0f, c, 0f, b,
                    0f, 0f, 0f, 1f, 0f
                ))
                matrix.postConcat(adjust)
                val output = Bitmap.createBitmap(original.width, original.height, Bitmap.Config.ARGB_8888)
                Canvas(output).drawBitmap(original, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(matrix) })
                if (rotation % 360 == 0) output else {
                    val rotated = Bitmap.createBitmap(output, 0, 0, output.width, output.height, android.graphics.Matrix().apply { postRotate(rotation.toFloat()) }, true)
                    if (rotated !== output) output.recycle()
                    rotated
                }
            }.getOrNull()
        }
    }

    DisposableEffect(preview) {
        onDispose { if (preview != null && preview !== source && !preview.isRecycled) preview.recycle() }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, enabled = !busy) { Icon(Icons.Rounded.Close, "إغلاق") }
            Column(Modifier.weight(1f)) {
                Text("استوديو الصور", fontWeight = FontWeight.Bold)
                Text("تعديل غير مدمر • الأصل محفوظ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            TextButton(onClick = {
                brightness = 0f; contrast = 1f; saturation = 1f; rotation = 0
            }, enabled = !busy) { Text("إعادة ضبط") }
            Button(onClick = {
                val image = preview
                if (image != null && !busy) {
                    busy = true
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            runCatching {
                                val name = "OBSIDIAN_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
                                val values = ContentValues().apply {
                                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/OBSIDIAN")
                                    put(MediaStore.Images.Media.IS_PENDING, 1)
                                }
                                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("تعذر إنشاء الملف")
                                try {
                                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                                        check(image.compress(Bitmap.CompressFormat.JPEG, 94, stream)) { "تعذر حفظ الصورة" }
                                    } ?: error("تعذر فتح الملف")
                                    values.clear()
                                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                                    context.contentResolver.update(uri, values, null, null)
                                    uri
                                } catch (e: Exception) {
                                    context.contentResolver.delete(uri, null, null)
                                    throw e
                                }
                            }
                        }
                        busy = false
                        message = if (saved.isSuccess) "تم حفظ نسخة في Pictures/OBSIDIAN" else saved.exceptionOrNull()?.message ?: "فشل الحفظ"
                    }
                }
            }, enabled = preview != null && !busy) {
                if (busy) CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp) else Text("حفظ")
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            when {
                source == null -> CircularProgressIndicator()
                preview == null -> Text("تعذر فتح الصورة")
                else -> Image(preview.asImageBitmap(), "معاينة التعديل", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        }

        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { rotation = (rotation - 90 + 360) % 360 }, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.RotateLeft, null); Spacer(Modifier.width(6.dp)); Text("يسار") }
                OutlinedButton(onClick = { rotation = (rotation + 90) % 360 }, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.RotateRight, null); Spacer(Modifier.width(6.dp)); Text("يمين") }
            }
            EditorSlider("الإضاءة", brightness, -0.5f, 0.5f, " ${(brightness * 100).toInt()}%") { brightness = it }
            EditorSlider("التباين", contrast, 0.5f, 1.8f, " ${(contrast * 100).toInt()}%") { contrast = it }
            EditorSlider("التشبع", saturation, 0f, 2f, " ${(saturation * 100).toInt()}%") { saturation = it }
        }
    }
    message?.let { text ->
        AlertDialog(onDismissRequest = { message = null }, confirmButton = { TextButton(onClick = { message = null }) { Text("حسناً") } }, title = { Text("استوديو OBSIDIAN") }, text = { Text(text) })
    }
}

@Composable
private fun EditorSlider(label: String, value: Float, min: Float, max: Float, valueText: String, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontWeight = FontWeight.Medium)
            Text(valueText.trim(), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium)
        }
        Slider(value = value, onValueChange = onChange, valueRange = min..max)
    }
}
