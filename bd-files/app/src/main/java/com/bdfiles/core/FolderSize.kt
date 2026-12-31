package com.bdfiles.core

/** Lo que lleva sumado el recuento de una carpeta. [done] es false mientras sigue contando o si se canceló. */
data class FolderTally(
    val bytes: Long = 0,
    val files: Long = 0,
    val folders: Long = 0,
    /** Carpetas que no se pudieron leer (sin permiso, error de red...): su contenido no está sumado. */
    val unreadable: Int = 0,
    val done: Boolean = false,
)

/** Suma el tamaño exacto de todo lo que hay dentro de una carpeta, subcarpetas incluidas. */
object FolderSize {
    /** Más hondo que esto no se baja: protege de enlaces que se apuntan a sí mismos. */
    const val MAX_DEPTH = 64

    fun measure(
        source: FileSource,
        path: String,
        isActive: () -> Boolean = { true },
        onProgress: (FolderTally) -> Unit = {},
    ): FolderTally {
        var bytes = 0L
        var files = 0L
        var folders = 0L
        var unreadable = 0
        var reportedAt = 0L
        val pending = ArrayDeque<Pair<String, Int>>()
        pending.addLast(path to 0)
        while (pending.isNotEmpty()) {
            if (!isActive()) return FolderTally(bytes, files, folders, unreadable, done = false)
            val (dir, depth) = pending.removeLast()
            val children = try {
                source.list(dir)
            } catch (e: Exception) {
                unreadable++
                continue
            }
            for (child in children) {
                if (child.isDir) {
                    folders++
                    if (depth + 1 < MAX_DEPTH) pending.addLast(child.path to depth + 1) else unreadable++
                } else {
                    files++
                    if (child.size > 0) bytes += child.size
                }
            }
            if (files + folders - reportedAt >= 200) {
                reportedAt = files + folders
                onProgress(FolderTally(bytes, files, folders, unreadable))
            }
        }
        return FolderTally(bytes, files, folders, unreadable, done = true)
    }
}
