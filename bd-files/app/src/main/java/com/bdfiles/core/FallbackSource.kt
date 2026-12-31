package com.bdfiles.core

import java.io.InputStream
import java.io.OutputStream

/**
 * Almacenamiento normal que, cuando Android cierra una carpeta
 * (`Android/data`, `Android/obb` y demás), pasa solo a usar Shizuku.
 *
 * Así el usuario no tiene que saber nada: entra y funciona si Shizuku está activo.
 */
class FallbackSource(
    private val primary: FileSource,
    private val shizuku: () -> FileSource?,
) : FileSource {

    override val id: String get() = primary.id
    override val title: String get() = primary.title
    override val rootPath: String get() = primary.rootPath
    override val isRemote: Boolean get() = primary.isRemote

    /** Carpetas donde ya se sabe que hay que tirar de Shizuku. */
    private val needsShizuku = java.util.Collections.synchronizedSet(HashSet<String>())

    /** true si esta carpeta es de las que Android bloquea a las apps. */
    private fun isBlockedByAndroid(path: String): Boolean {
        val p = path.replace('\\', '/')
        return p.contains("/Android/data") || p.contains("/Android/obb") ||
            p.startsWith("/data") || p.startsWith("/system") ||
            p.startsWith("/vendor") || p.startsWith("/product")
    }

    private fun helper(): FileSource? = shizuku()

    /**
     * Ejecuta con el acceso normal y, si falla, lo intenta con Shizuku.
     *
     * En las carpetas que Android cierra se va directo a Shizuku: el sistema
     * las deja "abrir" pero las enseña vacías, así que fiarse de que no dé error
     * llevaba a mostrar una carpeta vacía en vez de su contenido.
     */
    private inline fun <T> withFallback(path: String, block: (FileSource) -> T): T {
        if (isBlockedByAndroid(path) || path in needsShizuku) {
            val s = helper()
            if (s != null) {
                return try {
                    val result = block(s)
                    needsShizuku.add(path)
                    result
                } catch (e: Exception) {
                    // Si Shizuku tampoco puede, se prueba por las malas.
                    runCatching { block(primary) }.getOrElse { throw explain(path, e) }
                }
            }
        }
        return try {
            block(primary)
        } catch (first: Exception) {
            val s = helper() ?: throw explain(path, first)
            try {
                val result = block(s)
                needsShizuku.add(path)
                result
            } catch (second: Exception) {
                throw if (second is UserError) second else explain(path, first)
            }
        }
    }

    /** Mensaje que explica por qué no se pudo y qué hacer. */
    private fun explain(path: String, cause: Exception): UserError {
        if (isBlockedByAndroid(path)) {
            return UserError(
                "Android no deja que las apps entren en esta carpeta.\n\n" +
                    "Hay dos formas de abrirla: activar Shizuku (Ajustes → Shizuku) y darle permiso a BD Files, " +
                    "o dar permiso de carpeta a Android/data en Ajustes → Carpetas con permiso → «Android/data sin Shizuku» " +
                    "(solo funciona en Android 11 y 12).",
            )
        }
        return if (cause is UserError) cause else UserError(cause.message ?: "No se pudo abrir la carpeta")
    }

    override fun list(path: String): List<FileItem> {
        val items = withFallback(path) { it.list(path) }
        // Android devuelve estas carpetas vacías en vez de dar error: si Shizuku
        // puede ver algo más, se enseña lo suyo.
        if (items.isEmpty() && isBlockedByAndroid(path)) {
            val s = helper()
            if (s != null) {
                val viaShizuku = runCatching { s.list(path) }.getOrDefault(emptyList())
                if (viaShizuku.isNotEmpty()) {
                    needsShizuku.add(path)
                    return viaShizuku.map { it.copy(sourceId = id) }
                }
            }
        }
        return items.map {
            // Las entradas siempre se presentan como de este almacenamiento,
            // para que la navegación y la selección sigan funcionando igual.
            if (it.sourceId == id) it else it.copy(sourceId = id)
        }
    }

    override fun stat(path: String): FileItem? =
        runCatching { withFallback(path) { it.stat(path) } }.getOrNull()?.let {
            if (it.sourceId == id) it else it.copy(sourceId = id)
        }

    override fun openRead(path: String): InputStream = withFallback(path) { it.openRead(path) }

    override fun openWrite(path: String, size: Long): OutputStream =
        withFallback(path) { it.openWrite(path, size) }

    override fun writeFrom(
        path: String,
        input: InputStream,
        size: Long,
        onProgress: (Long) -> Unit,
        checkCancelled: () -> Unit,
    ) = writeOnce(path, input) { s, counted -> s.writeFrom(path, counted, size, onProgress, checkCancelled) }

    /**
     * Escribir no se puede repetir: si falla cuando ya se leyó algo de [input], intentarlo con Shizuku dejaría un
     * archivo al que le falta el principio. Solo se cambia de camino si no se llegó a leer nada.
     */
    private fun writeOnce(path: String, input: InputStream, block: (FileSource, InputStream) -> Unit) {
        var touched = false
        val watched = object : java.io.FilterInputStream(input) {
            override fun read(): Int { touched = true; return super.read() }
            override fun read(b: ByteArray, off: Int, len: Int): Int { touched = true; return super.read(b, off, len) }
        }
        var broken: Exception? = null
        withFallback(path) { s ->
            if (broken == null) {
                try {
                    block(s, watched)
                } catch (e: Exception) {
                    if (!touched && e !is CancelledException) throw e
                    broken = e
                }
            }
        }
        broken?.let { throw it }
    }

    private fun usesShizuku(path: String) = (isBlockedByAndroid(path) || path in needsShizuku) && helper() != null

    override fun openReadAt(path: String, offset: Long): InputStream = withFallback(path) { it.openReadAt(path, offset) }

    override fun allowsPartial(dir: String): Boolean = true

    override fun canContinue(path: String): Boolean = !usesShizuku(path) && primary.canContinue(path)

    override fun writePart(
        path: String,
        input: InputStream,
        size: Long,
        offset: Long,
        onProgress: (Long) -> Unit,
        checkCancelled: () -> Unit,
        onSafe: (Long) -> Unit,
    ) = writeOnce(path, input) { s, counted ->
        s.writePart(path, counted, size, offset, onProgress, checkCancelled, onSafe)
    }

    override fun settle(path: String) { if (!usesShizuku(path)) primary.settle(path) }

    override val waitsForDisk: Boolean get() = primary.waitsForDisk

    override fun settleRest() = primary.settleRest()

    override fun mkdirs(path: String) = withFallback(path) { it.mkdirs(path) }

    override fun createFile(path: String) = withFallback(path) { it.createFile(path) }

    override fun delete(path: String) = withFallback(path) { it.delete(path) }

    override fun rename(path: String, newName: String) = withFallback(path) { it.rename(path, newName) }

    override fun moveWithin(from: String, to: String): Boolean =
        runCatching { withFallback(from) { it.moveWithin(from, to) } }.getOrDefault(false)

    override fun freeSpace(): Long = primary.freeSpace()

    override fun totalSpace(): Long = primary.totalSpace()

    override fun close() {
        runCatching { primary.close() }
    }
}
