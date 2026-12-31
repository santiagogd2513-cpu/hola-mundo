package com.bdfiles.core

import java.util.Locale

/** Un archivo o carpeta, venga de donde venga (almacenamiento, tarjeta, Shizuku o FTP). */
data class FileItem(
    val name: String,
    /** Ruta completa dentro de su origen. */
    val path: String,
    val isDir: Boolean,
    val size: Long = 0,
    val lastModified: Long = 0,
    val isHidden: Boolean = name.startsWith("."),
    /** true si no se puede escribir en él. */
    val readOnly: Boolean = false,
    /** Identificador del origen al que pertenece. */
    val sourceId: String = "local",
) {
    val extension: String
        get() = if (isDir) "" else name.substringAfterLast('.', "").lowercase(Locale.ROOT)

    val parentPath: String
        get() = path.substringBeforeLast('/', "").ifEmpty { "/" }

    val key: String get() = "$sourceId|$path"
}

enum class SortBy(val label: String) {
    NAME("Nombre"),
    SIZE("Tamaño"),
    DATE("Fecha"),
    TYPE("Tipo"),
}

object FileSorting {
    /**
     * Ordena la lista: primero las carpetas ancladas, luego el resto de carpetas,
     * luego los archivos. Dentro de cada grupo, según [by].
     */
    fun sort(
        items: List<FileItem>,
        by: SortBy,
        descending: Boolean,
        foldersFirst: Boolean,
        pinned: Set<String>,
        displayName: (FileItem) -> String = { it.name },
    ): List<FileItem> {
        val base = Comparator<FileItem> { a, b ->
            val r = when (by) {
                SortBy.NAME -> displayName(a).compareTo(displayName(b), ignoreCase = true)
                SortBy.SIZE -> a.size.compareTo(b.size)
                SortBy.DATE -> a.lastModified.compareTo(b.lastModified)
                SortBy.TYPE -> a.extension.compareTo(b.extension).let {
                    if (it != 0) it else a.name.compareTo(b.name, ignoreCase = true)
                }
            }
            if (descending) -r else r
        }
        val full = Comparator<FileItem> { a, b ->
            val pa = if (a.key in pinned) 0 else 1
            val pb = if (b.key in pinned) 0 else 1
            when {
                pa != pb -> pa - pb
                foldersFirst && a.isDir != b.isDir -> if (a.isDir) -1 else 1
                else -> base.compare(a, b)
            }
        }
        return items.sortedWith(full)
    }
}

/**
 * Tamaños legibles con precisión: 1.42 MB, 820.25 KB, 7.208 GB. Se corta (no se redondea), así nunca dice que
 * un archivo pesa más de lo que pesa: 1023.999 KB sale «1023.99 KB», no «1024.00 KB». Unidades de 1024, como
 * Windows y la Xbox 360.
 */
fun formatSize(bytes: Long): String = when {
    bytes < 0 -> "—"
    bytes < 1024 -> "$bytes B"
    bytes < 1L shl 20 -> fixedUnits(bytes, 1L shl 10, 2) + " KB"
    bytes < 1L shl 30 -> fixedUnits(bytes, 1L shl 20, 2) + " MB"
    bytes < 1L shl 40 -> fixedUnits(bytes, 1L shl 30, 3) + " GB"
    else -> fixedUnits(bytes, 1L shl 40, 3) + " TB"
}

/** bytes / unit con [decimals] decimales cortados, solo con enteros (sin errores de coma flotante). */
private fun fixedUnits(bytes: Long, unit: Long, decimals: Int): String {
    var scale = 1L
    repeat(decimals) { scale *= 10 }
    val whole = bytes / unit
    val fraction = (bytes % unit) * scale / unit  // resto < 2^40 y escala <= 1000: no se desborda
    return "$whole." + fraction.toString().padStart(decimals, '0')
}

/** Los bytes exactos con separador de miles: «1 499 136 bytes». */
fun formatBytes(bytes: Long): String {
    if (bytes < 0) return "—"
    val digits = bytes.toString()
    val grouped = StringBuilder()
    digits.forEachIndexed { i, c ->
        if (i > 0 && (digits.length - i) % 3 == 0) grouped.append(' ')
        grouped.append(c)
    }
    return "$grouped ${if (bytes == 1L) "byte" else "bytes"}"
}

/** Tamaño legible más los bytes exactos: «1.42 MB (1 499 136 bytes)». */
fun formatSizeExact(bytes: Long): String =
    if (bytes in 0 until 1024) formatBytes(bytes) else "${formatSize(bytes)} (${formatBytes(bytes)})"

fun formatSpeed(bytesPerSecond: Double): String = when {
    bytesPerSecond <= 0 -> "—"
    bytesPerSecond < 1024 -> String.format(Locale.US, "%.0f B/s", bytesPerSecond)
    bytesPerSecond < 1024 * 1024 -> String.format(Locale.US, "%.0f KB/s", bytesPerSecond / 1024)
    else -> String.format(Locale.US, "%.1f MB/s", bytesPerSecond / 1048576)
}

/** Duración corta: 45 s, 3:20, 1:05:00 */
fun formatDuration(seconds: Long): String {
    if (seconds < 0) return "—"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return when {
        h > 0 -> String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        m > 0 -> String.format(Locale.US, "%d:%02d", m, s)
        else -> "$s s"
    }
}

fun formatDate(millis: Long): String {
    if (millis <= 0) return ""
    val d = java.util.Date(millis)
    return java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(d)
}
