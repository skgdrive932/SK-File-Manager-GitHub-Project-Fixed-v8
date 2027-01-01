package com.skkaushal.filemanager

import com.skkaushal.filemanager.ui.FileManagerApp
import java.io.File

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider

class MainActivity : ComponentActivity() {
    private var accessGranted by mutableStateOf(Environment.isExternalStorageManager())

    override fun onResume() {
        super.onResume()
        accessGranted = Environment.isExternalStorageManager()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FileManagerApp(activity = this, accessGranted = accessGranted) }
    }

    private fun uriFor(f: File): Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)

    private fun mimeOf(f: File): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: "*/*"

    fun openFile(f: File): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uriFor(f), mimeOf(f))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    fun shareFile(f: File): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeOf(f)
                putExtra(Intent.EXTRA_STREAM, uriFor(f))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Share ${f.name}"))
            true
        } catch (e: Exception) {
            false
        }
    }
}

// Walks the folder tree (skipping hidden folders and Android/) and returns matching files, newest first.
private fun scan(base: File, match: (File) -> Boolean): List<File> {
    val out = ArrayList<File>()
    val stack = ArrayDeque<File>()
    stack.add(base)
    while (stack.isNotEmpty() && out.size < 3000) {
        val dir = stack.removeLast()
        val children = dir.listFiles() ?: continue
        for (c in children) {
            if (c.isDirectory) {
                if (!c.name.startsWith(".") && c.name != "Android") stack.add(c)
            } else if (match(c)) {
                out.add(c)
            }
        }
    }
    return out.sortedByDescending { it.lastModified() }
}

@Composable
private fun TileCard(t: HomeTile, modifier: Modifier) {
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
private fun SectionHeader(text: String) {
    Text(
        text,
        color = mint,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
    )
}

@Composable
private fun FileLazyList(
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
private fun FileRow(f: File, onOpen: () -> Unit, onMore: () -> Unit) {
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
private fun FileThumb(f: File) {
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

private fun decodeThumb(f: File): ImageBitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.absolutePath, bounds)
    val sample = maxOf(1, minOf(bounds.outWidth, bounds.outHeight) / 128)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(f.absolutePath, opts)?.asImageBitmap()
} catch (e: Exception) {
    null
}

private fun iconFor(f: File): ImageVector {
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
private fun SheetItem(label: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) {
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
private fun NameDialog(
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
private fun DetailsDialog(f: File, onDismiss: () -> Unit) {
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
private fun DetailRow(label: String, value: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, color = Color.LightGray, fontSize = 12.sp)
        Text(value, color = Color.White)
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var i = -1
    do {
        value /= 1024.0
        i++
    } while (value >= 1024 && i < units.lastIndex)
    return "%.1f %s".format(value, units[i])
}
