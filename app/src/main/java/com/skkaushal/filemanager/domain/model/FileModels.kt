package com.skkaushal.filemanager.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

val imageExt = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")
val videoExt = setOf("mp4", "mkv", "avi", "3gp", "webm", "mov")
val audioExt = setOf("mp3", "wav", "ogg", "m4a", "flac", "aac")
val textExt = setOf("txt", "md", "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "json", "xml")
val dateFmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

enum class ClipMode { COPY, MOVE }
data class Clip(val file: File, val mode: ClipMode)
data class HomeTile(val label: String, val icon: ImageVector, val onClick: () -> Unit)

enum class Category(val label: String, val icon: ImageVector, val match: (File) -> Boolean) {
    IMAGES("Images", Icons.Default.Image, { !it.isDirectory && it.extension.lowercase() in imageExt }),
    VIDEOS("Videos", Icons.Default.Movie, { !it.isDirectory && it.extension.lowercase() in videoExt }),
    AUDIO("Audio", Icons.Default.MusicNote, { !it.isDirectory && it.extension.lowercase() in audioExt }),
    PDF("PDF", Icons.Default.Description, { !it.isDirectory && it.extension.lowercase() == "pdf" }),
    DOWNLOADS("Downloads", Icons.Default.Download, { !it.isDirectory }),
    LARGE("Large files (100 MB+)", Icons.Default.Storage, { !it.isDirectory && it.length() >= 100L * 1024 * 1024 })
}
