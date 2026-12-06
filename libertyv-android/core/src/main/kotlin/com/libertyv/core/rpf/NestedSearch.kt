package com.libertyv.core.rpf

import com.libertyv.core.io.DataSource

/** Un resultado de la búsqueda: los RPF por los que hay que pasar (rutas dentro de cada uno) y el archivo. */
class DeepHit(
    /** Ruta de cada RPF anidado, empezando por el que está dentro del RPF abierto. Vacía = está en el abierto. */
    val chain: List<String>,
    val entryPath: String,
    val name: String,
    val size: Long,
    val isDirectory: Boolean,
) {
    /** Ruta legible: "a.rpf › b.rpf › carpeta/archivo". */
    val displayPath: String get() = (chain.map { it.substringAfterLast('/') } + entryPath).joinToString(" › ")
}

/**
 * Busca por nombre en un RPF y en todos los RPF que tenga dentro, en cualquier nivel.
 * Solo lee los índices: los RPF anidados se abren sin extraerlos si están guardados sin comprimir (lo normal).
 */
object NestedSearch {
    class Stats(var archives: Int = 0, var skipped: Int = 0, var hits: Int = 0, var truncated: Boolean = false)

    fun search(
        root: Rpf7Archive,
        query: String,
        open: (DataSource, String) -> Rpf7Archive,
        maxDepth: Int = 8,
        limit: Int = 2000,
        onArchive: (String) -> Unit = {},
        onHit: (DeepHit) -> Unit,
        cancelled: () -> Boolean = { false },
    ): Stats {
        val stats = Stats()
        val q = query.trim()
        if (q.isEmpty()) return stats
        fun walk(a: Rpf7Archive, chain: List<String>, depth: Int) {
            stats.archives++
            onArchive(chain.lastOrNull()?.substringAfterLast('/') ?: a.root.name)
            // Carpetas y archivos con el nombre buscado.
            val stack = ArrayDeque<RpfEntry>()
            stack.addAll(a.root.children)
            val nested = ArrayList<RpfFileEntry>()
            while (stack.isNotEmpty()) {
                if (cancelled()) return
                val e = stack.removeLast()
                if (e.name.contains(q, ignoreCase = true)) {
                    if (stats.hits >= limit) { stats.truncated = true; return }
                    stats.hits++
                    onHit(DeepHit(chain, e.path, e.name, (e as? RpfFileEntry)?.size ?: 0, e is RpfDirectory))
                }
                if (e is RpfDirectory) stack.addAll(e.children)
                else if (e is RpfFileEntry && e.extension == "rpf") nested.add(e)
            }
            if (depth >= maxDepth) { stats.skipped += nested.size; return }
            for (n in nested) {
                if (cancelled() || stats.truncated) return
                val slice = a.plainSlice(n)
                if (slice == null) { stats.skipped++; continue }
                val child = try { open(slice, n.name) } catch (_: Throwable) { stats.skipped++; continue }
                walk(child, chain + n.path, depth + 1)
            }
        }
        walk(root, emptyList(), 0)
        return stats
    }
}
