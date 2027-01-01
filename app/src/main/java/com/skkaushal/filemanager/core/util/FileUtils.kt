package com.skkaushal.filemanager.core.util

import java.io.File

// Walks the folder tree (skipping hidden folders and Android/) and returns matching files, newest first.
fun scan(base: File, match: (File) -> Boolean): List<File> {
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

fun formatSize(bytes: Long): String {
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
