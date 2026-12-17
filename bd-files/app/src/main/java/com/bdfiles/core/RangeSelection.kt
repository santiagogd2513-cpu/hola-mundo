package com.bdfiles.core

/**
 * Selección por rango: con algo ya seleccionado, mantener presionado otro archivo
 * marca todo lo que hay entre el último que se tocó (el ancla) y ese, en el orden
 * en que se ven en la lista, hacia arriba o hacia abajo.
 */
object RangeSelection {
    /**
     * Lo que hay que añadir a la selección. Si el ancla ya no está en la lista
     * (otra carpeta, se borró…), solo se añade [target].
     */
    fun between(list: List<FileItem>, anchorKey: String?, target: FileItem): List<FileItem> {
        val to = list.indexOfFirst { it.key == target.key }
        if (to < 0) return listOf(target)
        val from = if (anchorKey == null) -1 else list.indexOfFirst { it.key == anchorKey }
        if (from < 0) return listOf(target)
        val lo = minOf(from, to)
        val hi = maxOf(from, to)
        return list.subList(lo, hi + 1).toList()
    }

    /** Une sin repetir, conservando el orden: primero lo que ya estaba, luego lo nuevo. */
    fun merge(current: List<FileItem>, add: List<FileItem>): List<FileItem> {
        val seen = current.mapTo(HashSet()) { it.key }
        return current + add.filter { seen.add(it.key) }
    }
}
