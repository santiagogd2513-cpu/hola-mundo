package com.bdfiles.core

import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Error pensado para enseñárselo al usuario tal cual. */
open class UserError(message: String) : IOException(message)

/** Este destino no sabe seguir un archivo desde la mitad: hay que mandarlo desde el principio. */
class CannotContinue(message: String) : IOException(message)

/**
 * Un sitio del que leer y en el que escribir archivos: el almacenamiento del móvil,
 * una tarjeta por SAF, rutas del sistema por Shizuku o un servidor FTP.
 */
interface FileSource : Closeable {
    /** Identificador estable, p. ej. "local" o "ftp:Mi Xbox". */
    val id: String

    /** Nombre que se le enseña al usuario. */
    val title: String

    /** Carpeta por la que se empieza. */
    val rootPath: String

    val canWrite: Boolean get() = true

    /**
     * true si está al otro lado de la red. En esos casos recorrer carpetas es lento,
     * así que no se mide el tamaño total antes de empezar.
     */
    val isRemote: Boolean get() = false

    fun list(path: String): List<FileItem>

    fun stat(path: String): FileItem?

    fun openRead(path: String): InputStream

    /** Abre para escribir, creando o vaciando el archivo. [size] ayuda a algunos orígenes (FTP). */
    fun openWrite(path: String, size: Long = -1): OutputStream

    /**
     * Escribe lo que venga de [input] en [path], avisando de los bytes que lleva.
     * Los orígenes de red lo sustituyen para subir según leen, en vez de guardar
     * el archivo entero en memoria.
     */
    fun writeFrom(
        path: String,
        input: InputStream,
        size: Long,
        onProgress: (Long) -> Unit,
        checkCancelled: () -> Unit,
    ) {
        openWrite(path, size).use { out ->
            val buf = ByteArray(256 * 1024)
            var total = 0L
            while (true) {
                checkCancelled()
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                total += n
                onProgress(total)
            }
            out.flush()
        }
    }

    /** Como [openRead], pero empezando en [offset]. Quien pueda saltar de una vez lo sustituye. */
    fun openReadAt(path: String, offset: Long): InputStream {
        val input = openRead(path)
        try {
            var left = offset
            val buf = ByteArray(256 * 1024)
            while (left > 0) {
                val n = input.read(buf, 0, minOf(left, buf.size.toLong()).toInt())
                if (n < 0) throw IOException("El archivo original es más corto que antes")
                left -= n
            }
            return input
        } catch (e: Exception) {
            runCatching { input.close() }
            throw e
        }
    }

    /** true si en [dir] se puede copiar con un nombre provisional y ponerle el suyo al terminar. */
    fun allowsPartial(dir: String): Boolean = false

    /** true si [writePart] sabe seguir un archivo a medias en [path]. */
    fun canContinue(path: String): Boolean = false

    /**
     * Escribe [input] en [path] a partir de [offset] (0 = desde el principio; lo que hubiera después se tira).
     * [onSafe] avisa cada tanto de que lo escrito hasta ahí ya quedó guardado. [onProgress] cuenta desde el principio
     * del archivo, no desde [offset].
     */
    fun writePart(
        path: String,
        input: InputStream,
        size: Long,
        offset: Long,
        onProgress: (Long) -> Unit,
        checkCancelled: () -> Unit,
        onSafe: (Long) -> Unit,
    ) {
        if (offset != 0L) throw CannotContinue("Aquí no se puede seguir un archivo a medias")
        writeFrom(path, input, size, onProgress, checkCancelled)
    }

    /** A qué velocidad fue lo que se envió desde la última vez que se preguntó, o "" si no se midió. */
    fun speedNote(): String = ""

    /** Se asegura de que [path] quedó guardado de verdad, y no en la memoria del celular esperando turno. */
    fun settle(path: String) {}

    /** true si lo escrito se queda un rato en la memoria del celular antes de llegar al disco: hay que usar [settle]. */
    val waitsForDisk: Boolean get() = false

    /** Lo mismo que [settle] para todo lo demás de una vez: los archivos pequeños y los nombres. */
    fun settleRest() {}

    /**
     * Reemplaza [path], que ya existe, mandando solo los trozos que cambiaron. [open] abre el archivo nuevo (se lee
     * dos veces). Devuelve null si este destino no sabe hacerlo: entonces se copia entero como siempre.
     */
    fun writeChanges(
        path: String,
        size: Long,
        open: () -> InputStream,
        report: (phase: String, done: Long, total: Long) -> Unit,
        checkCancelled: () -> Unit,
    ): ChangeStats? = null

    fun mkdirs(path: String)

    fun createFile(path: String)

    /** Borra; si es carpeta, con todo lo que tenga dentro. */
    fun delete(path: String)

    /** Borra varias cosas de una sola vez, si aquí sale más barato que una por una. false = no sabe. */
    fun deleteAll(paths: List<String>, report: (OpProgress) -> Unit, isCancelled: () -> Boolean): Boolean = false

    /** Tira lo que se acababa de escribir en [path] y no sirvió (se canceló o no pasó la comprobación). */
    fun discard(path: String) = delete(path)

    /** Se canceló y sigue esperando: soltar ya mismo lo que tenga abierto, desde otro hilo. */
    fun breakNow() {}

    fun rename(path: String, newName: String)

    /** Mover dentro del mismo origen. Devuelve false si hay que copiar y borrar. */
    fun moveWithin(from: String, to: String): Boolean = false

    /**
     * Copiar o mover sin que nada pase por el móvil: el servidor lo hace solo (FTP 360 V2.2, entre cualquier par de
     * discos o USB de la consola). [to] es la ruta completa que va a tener; si ya existe, un archivo se reemplaza y una
     * carpeta se junta. Devuelve null si este sitio no sabe hacerlo (entonces se copia como siempre).
     */
    fun copyInside(
        from: String,
        to: String,
        move: Boolean,
        verify: Boolean,
        onProgress: (InsideProgress) -> Unit,
        checkCancelled: () -> Unit,
    ): InsideResult? = null

    /** Espacio libre en bytes, o -1 si no se sabe. */
    fun freeSpace(): Long = -1

    /** Espacio total en bytes, o -1 si no se sabe. */
    fun totalSpace(): Long = -1

    override fun close() {}
}

/** Por dónde va una copia que hace el servidor solo ([FileSource.copyInside]). */
class InsideProgress(val doneBytes: Long, val totalBytes: Long, val doneFiles: Long, val totalFiles: Long, val name: String) {
    /** Mientras el servidor mide lo que hay que pasar, todavía no copia. */
    val measuring: Boolean get() = doneBytes == 0L && doneFiles == 0L
}

/** Cómo terminó: cuántos archivos y bytes, y cuántos originales no se dejaron borrar al mover. */
class InsideResult(val files: Long, val bytes: Long, val keptOriginals: Int, val verified: Boolean)

/** Lo que se mandó al reemplazar solo lo que cambió. */
class ChangeStats(val sentBytes: Long, val changedPieces: Int, val totalPieces: Int, val remembered: Boolean = false)

/** Une una carpeta con un nombre usando "/" (sin barras repetidas). */
fun joinPath(parent: String, name: String): String = when {
    parent.isEmpty() || parent == "/" -> "/$name"
    parent.endsWith("/") -> "$parent$name"
    else -> "$parent/$name"
}

fun parentOf(path: String): String? {
    if (path == "/" || path.isEmpty()) return null
    val p = path.trimEnd('/').substringBeforeLast('/', "")
    return if (p.isEmpty()) "/" else p
}

fun nameOf(path: String): String = path.trimEnd('/').substringAfterLast('/').ifEmpty { "/" }

/** Busca un nombre libre: "foto.jpg" -> "foto (2).jpg". */
fun uniqueName(existing: Set<String>, name: String): String {
    if (name !in existing) return name
    val base = name.substringBeforeLast('.', name)
    val ext = name.substringAfterLast('.', "")
    var i = 2
    while (true) {
        val candidate = if (ext.isEmpty()) "$base ($i)" else "$base ($i).$ext"
        if (candidate !in existing) return candidate
        i++
    }
}
