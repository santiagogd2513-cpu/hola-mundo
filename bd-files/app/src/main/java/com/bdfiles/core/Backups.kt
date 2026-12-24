package com.bdfiles.core

import java.io.File

/**
 * Las copias de los paquetes de Xbox 360 que se cambian. Van a «BD Files/Copias», en la raíz de la misma memoria
 * (el celular, la microSD o la USB), y nunca al lado del paquete: la consola carga cualquier paquete del juego que
 * encuentre en la carpeta, sin mirar cómo termina el nombre, y puede quedarse con la copia vieja.
 *
 * De cada paquete se guarda solo la última copia, con su nombre de siempre, para devolverla sin renombrar nada.
 */
object Backups {
    const val FOLDER = "BD Files/Copias"

    private val ANDROID_ROOT = Regex("^(/storage/emulated/\\d+|/storage/[^/]+|/sdcard)(?=/)")
    private val STRAY = Regex("^(.+)\\.copia\\d*$")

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

    /** Manda [file] a su carpeta de copias y reemplaza la copia anterior. Null si no se pudo: el archivo sigue en su sitio. */
    fun store(file: File): File? {
        val target = File(dirFor(file) ?: return null, file.name)
        val previous = File(target.parentFile, target.name + ".anterior")
        if (previous.exists() && !target.exists()) previous.renameTo(target)
        if (target.exists()) {
            previous.delete()
            if (!target.renameTo(previous)) return null
        }
        if (!file.renameTo(target)) {
            previous.renameTo(target)
            return null
        }
        previous.delete()
        last = target
        return target
    }

    /** Copias que versiones anteriores de BD Files dejaron al lado de su paquete. */
    fun strays(files: List<File>): List<File> {
        val names = files.map { it.name }.toSet()
        return files.filter { f ->
            val base = STRAY.find(f.name)?.groupValues?.get(1)
            base != null && base in names && f.isFile &&
                runCatching { StfsPackage.isStfs(f) && StfsPackage.isStfs(File(f.parentFile, base)) }.getOrDefault(false)
        }
    }

    /** Lleva una copia vieja a la carpeta de copias sin reemplazar ninguna. */
    fun moveStray(stray: File): File? {
        val dir = dirFor(stray) ?: return null
        val base = STRAY.find(stray.name)?.groupValues?.get(1) ?: return null
        var target = File(dir, base)
        var i = 2
        while (target.exists()) target = File(dir, "$base ($i)").also { i++ }
        return target.takeIf { stray.renameTo(it) }
    }

    /** Ruta corta para enseñarla: «BD Files/Copias/…». */
    fun shortPath(file: File): String = file.absolutePath.substringAfter(FOLDER, "").let { if (it.isEmpty()) file.name else FOLDER + it }
}
