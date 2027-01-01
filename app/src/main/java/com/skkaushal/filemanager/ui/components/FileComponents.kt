package com.skkaushal.filemanager.ui.components

import com.skkaushal.filemanager.domain.model.*
import com.skkaushal.filemanager.core.util.formatSize
import com.skkaushal.filemanager.ui.theme.*

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date

@Composable
fun TileCard(t: HomeTile, modifier: Modifier) {
    Card(
        onClick = t.onClick,
        modifier = modifier.height(120.dp),
        colors = CardDefaults.cardColors(containerColor = panel)
    ) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(t.icon, null, tint = mint, modifier = Modifier.size(36.dp))
            Text(t.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text,
        color = mint,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
    )
}

@Composable
fun FileLazyList(
    entries: List<File>,
    sectioned: Boolean,
    modifier: Modifier,
    onOpen: (File) -> Unit,
    onMore: (File) -> Unit
) {
    val folders = entries.filter { it.isDirectory }
    val files = entries.filter { !it.isDirectory }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        if (sectioned) {
            if (folders.isNotEmpty()) {
                item { SectionHeader("Folders (${folders.size})") }
                items(folders, key = { it.absolutePath }) { f ->
                    FileRow(f, { onOpen(f) }, { onMore(f) })
                }
            }
            if (files.isNotEmpty()) {
                item { SectionHeader("Files (${files.size})") }
                items(files, key = { it.absolutePath }) { f ->
                    FileRow(f, { onOpen(f) }, { onMore(f) })
                }
            }
        } else {
            items(entries, key = { it.absolutePath }) { f ->
                FileRow(f, { onOpen(f) }, { onMore(f) })
            }
        }
    }
}

@Composable
fun FileRow(f: File, onOpen: () -> Unit, onMore: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(panel, RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileThumb(f)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (f.isDirectory) "Folder • ${dateFmt.format(Date(f.lastModified()))}"
                else "${formatSize(f.length())} • ${dateFmt.format(Date(f.lastModified()))}",
                color = Color.LightGray,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onMore) { Icon(Icons.Default.MoreVert, "More", tint = Color.White) }
    }
}

@Composable
fun FileThumb(f: File) {
    val ext = f.extension.lowercase()
    val isImage = !f.isDirectory && ext in imageExt
    val bitmap by produceState<ImageBitmap?>(initialValue = null, f, isImage) {
        value = if (isImage) withContext(Dispatchers.IO) { decodeThumb(f) } else null
    }
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF22344F)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(iconFor(f), null, tint = mint)
        }
    }
}

fun decodeThumb(f: File): ImageBitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.absolutePath, bounds)
    val sample = maxOf(1, minOf(bounds.outWidth, bounds.outHeight) / 128)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(f.absolutePath, opts)?.asImageBitmap()
} catch (e: Exception) {
    null
}

fun iconFor(f: File): ImageVector {
    val ext = f.extension.lowercase()
    return when {
        f.isDirectory -> Icons.Default.Folder
        ext in imageExt -> Icons.Default.Image
        ext in videoExt -> Icons.Default.Movie
        ext in audioExt -> Icons.Default.MusicNote
        ext in textExt -> Icons.Default.Description
        else -> Icons.Default.InsertDriveFile
    }
}

@Composable
fun SheetItem(label: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) {
    val tint = if (danger) dangerRed else mint
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint)
        Spacer(Modifier.width(16.dp))
        Text(label, color = if (danger) dangerRed else Color.White)
    }
}

@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("Name") }
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text.trim()) }) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DetailsDialog(f: File, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Details") },
        text = {
            Column {
                DetailRow("Name", f.name)
                DetailRow("Type", if (f.isDirectory) "Folder" else f.extension.uppercase().ifEmpty { "File" })
                if (f.isDirectory) {
                    DetailRow("Contents", "${f.listFiles()?.size ?: 0} items")
                } else {
                    DetailRow("Size", formatSize(f.length()))
                }
                DetailRow("Location", f.parentFile?.absolutePath ?: "-")
                DetailRow("Modified", dateFmt.format(Date(f.lastModified())))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } }
    )
}

@Composable
fun DetailRow(label: String, value: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, color = Color.LightGray, fontSize = 12.sp)
        Text(value, color = Color.White)
    }
}
