package com.bdfiles.core

import java.io.File

/**
 * Lo que se escribe aparte mientras se arma algo grande. Si Android mata la app a mitad de camino, nadie lo borraba y se
 * quedaba ocupando sitio para siempre: ahora se anota antes de crearlo y se limpia al volver a abrir.
 */
object Leftovers {
    @Volatile var dir: File? = null

    /** Anota que se va a crear [temp]. Lo que devuelve se le da a [end]. */
    fun begin(temp: File): File? = dir?.let { d ->
        runCatching {
            d.mkdirs()
            File(d, "${System.nanoTime()}-${temp.name.hashCode()}").apply { writeText(temp.absolutePath) }
        }.getOrNull()
    }

    fun end(note: File?) { note?.delete() }

    /**
     * Al arrancar, antes de cualquier tarea: borra lo que se quedó de la vez pasada. Lo que ya no tiene su original al lado
     * no se toca, porque entonces puede ser lo único que queda.
     */
    fun clean(cache: File, before: Long = System.currentTimeMillis()): Long {
        var freed = 0L
        fun drop(f: File) { val n = sizeOf(f); if (f.deleteRecursively()) freed += n }
        for (note in dir?.listFiles().orEmpty().filter { it.lastModified() <= before }) {
            val f = File(note.readText())
            val of = original(f)
            if (f.exists() && (if (of != null) of.isFile else halfZip(f))) drop(f)
            // Con la memoria sacada no se sabe: se deja anotado.
            if (!f.exists() && f.parentFile?.isDirectory != true) continue
            note.delete()
        }
        for (f in cache.listFiles().orEmpty()) {
            if (f.lastModified() > before) continue
            if (f.name.startsWith("arcw") || (f.name.startsWith("arc") && f.name.endsWith(".tmp"))) drop(f)
            if (f.name == "entrantes") f.listFiles().orEmpty().filter { before - it.lastModified() > 86_400_000L }.forEach { drop(it) }
        }
        return freed
    }

    /** Un ZIP que se estaba creando y no alcanzó a cerrarse: así no lo abre nada. */
    private fun halfZip(f: File): Boolean = Archives.formatOf(f.name) == ArchiveFormat.ZIP &&
        runCatching { java.io.RandomAccessFile(f, "r").use { ZipList.read(it) == null } }.getOrDefault(false)

    private fun sizeOf(f: File): Long = f.walkBottomUp().filter { it.isFile }.sumOf { it.length() }

    /** De quién es la copia a medias [temp], por el nombre. */
    private fun original(temp: File): File? = when {
        temp.name.endsWith(".nuevo.tmp") -> temp.name.removeSuffix(".nuevo.tmp")
        temp.name.endsWith(".nuevo") -> temp.name.removeSuffix(".nuevo")
        temp.name.endsWith(".tmp") -> temp.name.removeSuffix(".tmp")
        else -> null
    }?.let { File(temp.absoluteFile.parentFile, it) }

    /**
     * Restos de versiones viejas, que no se anotaban: «algo.zip.tmp» junto a «algo.zip», o el «.nuevo» de un paquete de Xbox
     * 360, y que por dentro son de verdad un ZIP o un paquete. No borra nada: eso lo decide la persona.
     */
    fun find(root: File, before: Long, isCancelled: () -> Boolean = { false }): List<File> {
        val found = ArrayList<File>()
        fun walk(d: File, depth: Int) {
            if (isCancelled() || depth > 14) return
            for (f in d.listFiles() ?: return) {
                if (f.isDirectory) { if (!(depth == 0 && f.name == "Android")) walk(f, depth + 1); continue }
                if (!f.name.endsWith(".tmp") && !f.name.endsWith(".nuevo")) continue
                val of = original(f)?.takeIf { it.isFile } ?: continue
                if (f.lastModified() > before) continue
                val zip = Archives.formatOf(of.name) == ArchiveFormat.ZIP && !f.name.endsWith(".nuevo") && !f.name.endsWith(".nuevo.tmp")
                val head = runCatching { f.inputStream().use { s -> ByteArray(4).also { s.read(it) } } }.getOrNull() ?: continue
                val text = String(head, Charsets.ISO_8859_1)
                if (if (zip) text == "PK\u0003\u0004" else (text == "LIVE" || text == "PIRS" || text == "CON ") && ".nuevo" in f.name) found.add(f)
            }
        }
        walk(root, 0)
        return found
    }
}
