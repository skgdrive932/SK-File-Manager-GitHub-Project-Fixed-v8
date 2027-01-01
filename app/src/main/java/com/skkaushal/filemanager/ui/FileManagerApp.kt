@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.skkaushal.filemanager.ui

import com.skkaushal.filemanager.MainActivity
import com.skkaushal.filemanager.core.util.formatSize
import com.skkaushal.filemanager.core.util.scan
import com.skkaushal.filemanager.domain.model.*
import com.skkaushal.filemanager.ui.components.*
import com.skkaushal.filemanager.ui.theme.*

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FileManagerApp(activity: MainActivity, accessGranted: Boolean) {
            val root = Environment.getExternalStorageDirectory()
            var path by remember { mutableStateOf(root) }
            var browsing by remember { mutableStateOf(false) }
            var category by remember { mutableStateOf<Category?>(null) }
            var refresh by remember { mutableIntStateOf(0) }
            var search by remember { mutableStateOf("") }
            var clip by remember { mutableStateOf<Clip?>(null) }
            var sheetFor by remember { mutableStateOf<File?>(null) }
            var detailsFor by remember { mutableStateOf<File?>(null) }
            var renameFor by remember { mutableStateOf<File?>(null) }
            var deleteFor by remember { mutableStateOf<File?>(null) }
            var creating by remember { mutableStateOf(false) }
            val snackbar = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val access = accessGranted
            val currentCat = category

            fun say(msg: String) {
                scope.launch { snackbar.showSnackbar(msg) }
            }

            fun goBack() {
                when {
                    currentCat != null -> category = null
                    path != root -> path = path.parentFile ?: root
                    else -> browsing = false
                }
            }

            BackHandler(enabled = currentCat != null || browsing) { goBack() }

            val entries = remember(path, refresh, search, access, browsing) {
                if (!access || !browsing) emptyList() else (path.listFiles()?.toList() ?: emptyList())
                    .filter { it.name.contains(search, true) }
                    .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            }

            val categoryFiles by produceState<List<File>?>(null, currentCat, refresh, access) {
                value = null
                val cat = currentCat
                if (cat != null && access) {
                    value = withContext(Dispatchers.IO) {
                        scan(if (cat == Category.DOWNLOADS) File(root, "Download") else root, cat.match)
                    }
                }
            }

            val relative = path.relativeToOrNull(root)?.invariantSeparatorsPath ?: ""
            val crumbs = if (relative.isEmpty() || relative == ".") "Internal storage"
                else "Internal storage › " + relative.split("/").joinToString(" › ")

            fun paste(c: Clip) {
                val dest = File(path, c.file.name)
                when {
                    dest.exists() -> say("A file with this name already exists here")
                    c.file.isDirectory && (path == c.file || path.absolutePath.startsWith(c.file.absolutePath + "/")) ->
                        say("A folder can't be moved or copied into itself")
                    else -> scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                if (c.mode == ClipMode.MOVE) {
                                    if (c.file.renameTo(dest)) {
                                        "Moved ${c.file.name}"
                                    } else {
                                        check(c.file.copyRecursively(dest, overwrite = false)) {
                                            "Copy operation failed"
                                        }
                                        if (c.file.deleteRecursively()) "Moved ${c.file.name}"
                                        else "Copied ${c.file.name}, but the original could not be removed"
                                    }
                                } else {
                                    check(c.file.copyRecursively(dest, overwrite = false)) {
                                        "Copy operation failed"
                                    }
                                    "Copied ${c.file.name}"
                                }
                            }.getOrElse { "Could not paste: ${it.message ?: "operation failed"}" }
                        }
                        if (result.startsWith("Moved ") || result.startsWith("Copied ")) clip = null
                        say(result)
                        refresh++
                    }
                }
            }

            fun renameItem(f: File, newName: String) {
                when {
                    newName.isBlank() || newName.contains('/') || newName == "." || newName == ".." ->
                        say("Enter a valid name")
                    newName == f.name -> Unit
                    File(f.parentFile, newName).exists() -> say("A file with this name already exists")
                    f.renameTo(File(f.parentFile, newName)) -> {
                        say("Renamed to $newName")
                        refresh++
                    }
                    else -> say("Rename failed")
                }
            }

            val title = when {
                currentCat != null -> currentCat.label
                browsing && path != root -> path.name
                browsing -> "Files"
                else -> "SK File Manager"
            }

            MaterialTheme(colorScheme = appScheme) {
                Scaffold(
                    containerColor = navy,
                    snackbarHost = { SnackbarHost(snackbar) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        title,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(crumbs, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = mint)
                                }
                            },
                            navigationIcon = {
                                if (currentCat != null || browsing) {
                                    IconButton(onClick = { goBack() }) { Icon(Icons.Default.ArrowBack, "Back") }
                                }
                            },
                            actions = {
                                IconButton(onClick = { refresh++ }) { Icon(Icons.Default.Refresh, "Refresh") }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = navy,
                                titleContentColor = Color.White,
                                navigationIconContentColor = Color.White,
                                actionIconContentColor = Color.White
                            )
                        )
                    }
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp)) {
                        if (!access) {
                            Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Storage permission required", color = Color.White)
                                    Spacer(Modifier.height(8.dp))
                                    Button(onClick = {
                                        runCatching {
                                            activity.startActivity(
                                                Intent(
                                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                                    Uri.parse("package:$activity.packageName")
                                                )
                                            )
                                        }.onFailure {
                                            say("Open Settings > Apps > SK File Manager > Allow access to manage all files")
                                        }
                                    }) { Text("Grant access") }
                                }
                            }
                        } else if (!browsing && currentCat == null) {
                            // HOME
                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                                    Column(Modifier.padding(14.dp)) {
                                        val total = root.totalSpace.coerceAtLeast(1)
                                        val free = root.usableSpace
                                        Text("Internal storage", color = Color.White, fontWeight = FontWeight.Bold)
                                        LinearProgressIndicator(
                                            progress = { ((total - free).toFloat() / total).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            color = mint
                                        )
                                        Text(
                                            "${formatSize(total - free)} used • ${formatSize(free)} free",
                                            color = Color.LightGray,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                val tiles = listOf(
                                    HomeTile("Images", Icons.Default.Image) { category = Category.IMAGES },
                                    HomeTile("Videos", Icons.Default.Movie) { category = Category.VIDEOS },
                                    HomeTile("Audio", Icons.Default.MusicNote) { category = Category.AUDIO },
                                    HomeTile("PDF", Icons.Default.Description) { category = Category.PDF },
                                    HomeTile("Downloads", Icons.Default.Download) { category = Category.DOWNLOADS },
                                    HomeTile("Large files", Icons.Default.Storage) { category = Category.LARGE },
                                    HomeTile("Browse folders", Icons.Default.Folder) {
                                        browsing = true
                                        path = root
                                        search = ""
                                    }
                                )
                                tiles.chunked(2).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        row.forEach { t -> TileCard(t, Modifier.weight(1f)) }
                                        if (row.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        } else {
                            // CATEGORY or BROWSE
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Search") }
                            )

                            if (browsing && currentCat == null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                                    Button(onClick = { creating = true }) {
                                        Icon(Icons.Default.CreateNewFolder, null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("New folder")
                                    }
                                    OutlinedButton(onClick = { path = root; search = "" }) { Text("Root") }
                                }

                                clip?.let { c ->
                                    val canPaste = !(c.file.isDirectory &&
                                        (path == c.file || path.absolutePath.startsWith(c.file.absolutePath + "/")))
                                    Card(colors = CardDefaults.cardColors(containerColor = panel), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(12.dp)) {
                                            Text(
                                                (if (c.mode == ClipMode.MOVE) "Move: " else "Copy: ") + c.file.name,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text("Open the destination folder, then tap Paste here", color = Color.LightGray, fontSize = 12.sp)
                                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                                TextButton(onClick = { clip = null }) { Text("Cancel") }
                                                Button(onClick = { paste(c) }, enabled = canPaste) {
                                                    Icon(Icons.Default.ContentPaste, null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Paste here")
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }

                                if (entries.isEmpty()) {
                                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Text(if (search.isBlank()) "This folder is empty" else "No matches", color = Color.LightGray)
                                    }
                                } else {
                                    FileLazyList(
                                        entries = entries,
                                        sectioned = true,
                                        modifier = Modifier.weight(1f),
                                        onOpen = { f ->
                                            if (f.isDirectory) path = f
                                            else if (!activity.openFile(f)) say("No app found to open this file")
                                        },
                                        onMore = { sheetFor = it }
                                    )
                                }
                            } else if (currentCat != null) {
                                val list = categoryFiles?.filter { it.name.contains(search, true) }
                                if (list == null) {
                                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = mint)
                                    }
                                } else if (list.isEmpty()) {
                                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Text("Nothing found", color = Color.LightGray)
                                    }
                                } else {
                                    Text(
                                        "${list.size} items",
                                        color = Color.LightGray,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                    FileLazyList(
                                        entries = list,
                                        sectioned = false,
                                        modifier = Modifier.weight(1f),
                                        onOpen = { f -> if (!activity.openFile(f)) say("No app found to open this file") },
                                        onMore = { sheetFor = it }
                                    )
                                }
                            }
                        }

                        Text(
                            "Made by SK Kaushal",
                            color = mint,
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(8.dp),
                            fontSize = 11.sp
                        )
                    }
                }

                sheetFor?.let { f ->
                    ModalBottomSheet(onDismissRequest = { sheetFor = null }) {
                        Column(Modifier.padding(bottom = 24.dp)) {
                            Text(
                                f.name,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                            if (!f.isDirectory) {
                                SheetItem("Open", Icons.Default.OpenInNew) {
                                    sheetFor = null
                                    if (!activity.openFile(f)) say("No app found to open this file")
                                }
                                SheetItem("Share", Icons.Default.Share) {
                                    sheetFor = null
                                    if (!activity.shareFile(f)) say("Could not share this file")
                                }
                            }
                            SheetItem("Rename", Icons.Default.Edit) {
                                sheetFor = null
                                renameFor = f
                            }
                            SheetItem("Copy", Icons.Default.ContentCopy) {
                                sheetFor = null
                                clip = Clip(f, ClipMode.COPY)
                                say("Browse to a folder and tap Paste here")
                            }
                            SheetItem("Move", Icons.Default.DriveFileMove) {
                                sheetFor = null
                                clip = Clip(f, ClipMode.MOVE)
                                say("Browse to a folder and tap Paste here")
                            }
                            SheetItem("Details", Icons.Default.Info) {
                                sheetFor = null
                                detailsFor = f
                            }
                            SheetItem("Delete", Icons.Default.Delete, danger = true) {
                                sheetFor = null
                                deleteFor = f
                            }
                        }
                    }
                }

                detailsFor?.let { f ->
                    DetailsDialog(f, onDismiss = { detailsFor = null })
                }

                renameFor?.let { f ->
                    NameDialog(
                        title = "Rename",
                        initial = f.name,
                        confirmText = "Rename",
                        onConfirm = { newName ->
                            renameFor = null
                            renameItem(f, newName)
                        },
                        onDismiss = { renameFor = null }
                    )
                }

                if (creating) {
                    NameDialog(
                        title = "New folder",
                        initial = "",
                        confirmText = "Create",
                        onConfirm = { name ->
                            creating = false
                            val ok = name.isNotBlank() && !name.contains('/') && name != "." && name != ".." &&
                                runCatching { File(path, name).mkdir() }.getOrDefault(false)
                            say(if (ok) "Folder created" else "Could not create folder")
                            refresh++
                        },
                        onDismiss = { creating = false }
                    )
                }

                deleteFor?.let { f ->
                    AlertDialog(
                        onDismissRequest = { deleteFor = null },
                        title = { Text("Delete ${f.name}?") },
                        text = {
                            Text(
                                if (f.isDirectory) "This folder and everything inside it will be deleted permanently."
                                else "This file will be deleted permanently."
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                deleteFor = null
                                val ok = runCatching { f.deleteRecursively() }.getOrDefault(false)
                                say(if (ok) "Deleted ${f.name}" else "Delete failed")
                                refresh++
                            }) { Text("Delete", color = dangerRed) }
                        },
                        dismissButton = { TextButton(onClick = { deleteFor = null }) { Text("Cancel") } }
                    )
                }
            }
}
