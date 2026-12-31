package com.bdfiles.core

import java.io.File

/**
 * Las copias de los paquetes de Xbox 360 que se cambian. Van a «BD Files/Copias», en la raíz de la misma memoria
 * (el celular, la microSD o la USB), y nunca al lado del paquete: la consola carga cualquier paquete del juego que
 * encuentre en la carpeta, sin mirar cómo termina el nombre, y puede quedarse con la copia vieja.
 *
 * Se guardan todas, sin límite, numeradas: «….copia0» es la original (la de antes del primer cambio), «….copia1» la
 * siguiente, y así. Al pegar una de vuelta recupera su nombre de siempre ([cleanName]). Si la que se va a guardar es
 * idéntica a una que ya está, no se repite: una TU pesa cientos de megas.
 */
object Backups {
    const val FOLDER = "BD Files/Copias"

    private val ANDROID_ROOT = Regex("^(/storage/emulated/\\d+|/storage/[^/]+|/sdcard)(?=/)")
    private val STRAY = Regex("^(.+)\\.copia\\d*$")
    private val VERSION = Regex("^(.+)\\.copia(\\d+)$")

    /** Raíz de la memoria donde está [file], o null si no es una memoria del celular (la caché de la app, por ejemplo). */
    @Volatile
    var rootOf: (File) -> File? = { f -> ANDROID_ROOT.find(f.absolutePath)?.let { File(it.value) } }

    /** Dónde quedó la última copia guardada, para contarlo al terminar. */
    @Volatile
    var last: File? = null

    /** Carpeta de las copias de [file]. Lleva las dos carpetas de arriba: todas las TU se llaman casi igual. */
    private fun dirFor(file: File): File? {
        val root = rootOf(file) ?: return null
        val above = generateSequence(file.absoluteFile.parentFile) { it.parentFile }
            .takeWhile { it != root.absoluteFile }.take(2).map { it.name }.toList().asReversed()
        val dir = File(root, FOLDER + "/" + above.joinToString(" ").ifEmpty { "Raíz" })
        return dir.takeIf { it.isDirectory || it.mkdirs() }
    }

    /** Una copia guardada. [moved] es false si ya había una igual: entonces el archivo sigue en su sitio. */
    class Stored(val file: File, val version: Int, val moved: Boolean)

    /** Las versiones guardadas del paquete [name] en [dir], por número. */
    private fun versions(dir: File, name: String): Map<Int, File> =
        dir.listFiles().orEmpty().mapNotNull { f ->
            val n = VERSION.find(f.name)?.takeIf { it.groupValues[1] == name }?.groupValues?.get(2)?.toIntOrNull()
            if (n == null || !f.isFile) null else n to f
        }.toMap()

    /** Las copias guardadas de [file], la más nueva primero. */
    fun of(file: File): List<File> =
        dirFor(file)?.let { versions(it, file.name) }.orEmpty().entries.sortedByDescending { it.key }.map { it.value }

    /** El número siguiente al más alto: borrar una copia vieja no hace que otra ocupe su puesto. */
    private fun nextFile(dir: File, name: String): Pair<Int, File> {
        val n = (versions(dir, name).keys.maxOrNull() ?: -1) + 1
        return n to File(dir, "$name.copia$n")
    }

    /** Guarda [file] como la versión siguiente. Null si no se pudo: el archivo sigue en su sitio. */
    fun store(file: File): Stored? {
        val dir = dirFor(file) ?: return null
        val same = versions(dir, file.name).entries.firstOrNull { it.value.length() == file.length() && sameContent(it.value, file) }
        val stored = if (same != null) Stored(same.value, same.key, moved = false) else {
            val (n, target) = nextFile(dir, file.name)
            if (!file.renameTo(target)) return null
            Stored(target, n, moved = true)
        }
        last = stored.file
        return stored
    }

    private fun sameContent(a: File, b: File): Boolean = runCatching {
        a.inputStream().use { x -> b.inputStream().use { y -> sameStreams(x, y) } }
    }.getOrDefault(false)

    /** El número de versión de una copia guardada, o null si no es una. */
    fun versionOf(file: File): Int? =
        if ("/$FOLDER/" in file.absolutePath) VERSION.find(file.name)?.groupValues?.get(2)?.toIntOrNull() else null

    /** El nombre con el que se pega [path] en otra parte: una copia guardada recupera el suyo, sin el «.copia3». */
    fun cleanName(path: String): String {
        val name = path.substringAfterLast('/')
        return if ("/$FOLDER/" in path) VERSION.find(name)?.groupValues?.get(1) ?: name else name
    }

    /** Para contarlo: «la versión 2» o «la versión 0, la original», y cuánto ocupan todas. */
    fun describe(file: File): String {
        val n = versionOf(file) ?: return "en “${shortPath(file)}”"
        val all = versions(file.parentFile!!, cleanName(file.path)).values
        return "como versión $n${if (n == 0) " (la original)" else ""} en “${shortPath(file)}”. " +
            if (all.size == 1) "Es la única copia (${formatSize(file.length())})"
            else "Hay ${all.size} copias, ${formatSize(all.sumOf { it.length() })} en total"
    }

    /** Copias que versiones anteriores de BD Files dejaron al lado de su paquete. */
    fun strays(files: List<File>): List<File> {
        val names = files.map { it.name }.toSet()
        return files.filter { f ->
            val base = STRAY.find(f.name)?.groupValues?.get(1)
            base != null && base in names && f.isFile && "/$FOLDER/" !in f.absolutePath &&
                runCatching { StfsPackage.isStfs(f) && StfsPackage.isStfs(File(f.parentFile, base)) }.getOrDefault(false)
        }
    }

    /** Lleva una copia vieja a la carpeta de copias sin reemplazar ninguna. */
    fun moveStray(stray: File): File? {
        val dir = dirFor(stray) ?: return null
        val base = STRAY.find(stray.name)?.groupValues?.get(1) ?: return null
        return nextFile(dir, base).second.takeIf { stray.renameTo(it) }
    }

    /** Ruta corta para enseñarla: «BD Files/Copias/…». */
    fun shortPath(file: File): String = file.absolutePath.substringAfter(FOLDER, "").let { if (it.isEmpty()) file.name else FOLDER + it }
}

/** true si los dos flujos traen exactamente lo mismo. */
internal fun sameStreams(a: java.io.InputStream, b: java.io.InputStream, check: () -> Unit = {}): Boolean {
    val p = ByteArray(256 * 1024)
    val q = ByteArray(256 * 1024)
    fun fill(s: java.io.InputStream, buf: ByteArray): Int {
        var got = 0
        while (got < buf.size) {
            val n = s.read(buf, got, buf.size - got)
            if (n < 0) break
            got += n
        }
        return got
    }
    while (true) {
        check()
        val n = fill(a, p)
        if (n != fill(b, q)) return false
        if (n == 0) return true
        for (i in 0 until n) if (p[i] != q[i]) return false
    }
}
