package com.bdfiles.core

import java.io.File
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
    private val shizuku: () -> ShizukuSource?,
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

    private fun helper(): ShizukuSource? = shizuku()

    /** Ejecuta con el acceso normal y, si falla, lo intenta con Shizuku. */
    private inline fun <T> withFallback(path: String, block: (FileSource) -> T): T {
        val useShizukuFirst = path in needsShizuku ||
            (isBlockedByAndroid(path) && !canReadDirectly(path))
        if (useShizukuFirst) {
            val s = helper()
            if (s != null) {
                needsShizuku.add(path)
                return block(s)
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

    private fun canReadDirectly(path: String): Boolean =
        runCatching { File(path).listFiles() != null }.getOrDefault(false)

    /** Mensaje que explica por qué no se pudo y qué hacer. */
    private fun explain(path: String, cause: Exception): UserError {
        if (isBlockedByAndroid(path)) {
            return UserError(
                "Android no deja que las apps entren en esta carpeta.\n\n" +
                    "Para abrirla hace falta Shizuku: actívalo en Ajustes → Shizuku y dale " +
                    "permiso a BD Files. Después podrás entrar aquí con normalidad.",
            )
        }
        return if (cause is UserError) cause else UserError(cause.message ?: "No se pudo abrir la carpeta")
    }

    override fun list(path: String): List<FileItem> =
        withFallback(path) { it.list(path) }.map {
            // Las entradas siempre se presentan como de este almacenamiento,
            // para que la navegación y la selección sigan funcionando igual.
            if (it.sourceId == id) it else it.copy(sourceId = id)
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
    ) = withFallback(path) { it.writeFrom(path, input, size, onProgress, checkCancelled) }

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
