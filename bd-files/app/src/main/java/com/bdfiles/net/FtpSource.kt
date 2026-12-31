package com.bdfiles.net

import com.bdfiles.core.ChangeStats
import com.bdfiles.core.FileItem
import com.bdfiles.core.FileSource
import com.bdfiles.core.InsideProgress
import com.bdfiles.core.InsideResult
import com.bdfiles.core.PARTIAL_SUFFIX
import com.bdfiles.core.UserError
import com.bdfiles.core.joinPath
import com.bdfiles.core.parentOf
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/** Datos guardados de un servidor FTP. */
data class FtpServerConfig(
    val name: String,
    val host: String,
    val port: Int = 21,
    val user: String = "anonymous",
    val password: String = "",
    val deviceType: FtpDeviceType = FtpDeviceType.PC_OTHER,
    val passive: Boolean = deviceType.defaultPassive,
    val startPath: String = deviceType.startPath,
    /** Operaciones a la vez. Las consolas solo aguantan una. */
    val connections: Int = deviceType.defaultConnections,
) {
    val id: String get() = "ftp:$name"

    /** El número de conexiones que se usará de verdad (las consolas siempre 1). */
    val effectiveConnections: Int
        get() = if (deviceType.connectionsLocked) 1 else connections.coerceIn(1, 4)
}

/** Flujo que deja cancelar la subida a mitad. */
private class CancellableStream(
    private val inner: InputStream,
    private val checkCancelled: () -> Unit,
) : InputStream() {
    override fun read(): Int {
        checkCancelled()
        return inner.read()
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        checkCancelled()
        return inner.read(b, off, len)
    }

    override fun close() = inner.close()
}

/** Un servidor FTP visto como si fuera una carpeta más. */
class FtpSource(
    val config: FtpServerConfig,
    /** Dónde recordar qué quedó en la consola tras mandar solo lo que cambió (null = no se recuerda). */
    private val memoryDir: java.io.File? = null,
) : FileSource {
    override val id: String get() = config.id
    override val title: String get() = config.name
    override val rootPath: String get() = config.startPath
    override val isRemote: Boolean get() = true

    private val client = FtpClient(
        host = config.host,
        port = config.port,
        user = config.user,
        password = config.password,
        deviceType = config.deviceType,
        passive = config.passive,
    )

    /** Se recuerda el último listado para saber si algo es carpeta sin volver a preguntar. */
    private val dirCache = HashMap<String, Boolean>()

    /**
     * Limita cuántas cosas se piden a la vez. En consolas es 1: si se le mandan
     * dos peticiones al mismo tiempo, el servidor de la consola se cuelga.
     */
    private val gate = java.util.concurrent.Semaphore(config.effectiveConnections, true)

    private inline fun <T> oneAtATime(block: () -> T): T {
        gate.acquire()
        try {
            return block()
        } finally {
            gate.release()
        }
    }

    /** Lo hablado con el servidor, para enseñarlo cuando algo falla. */
    val connectionLog: String get() = client.logText

    fun testConnection(): String = oneAtATime {
        client.connect()
        val here = client.pwd()
        val items = client.list(config.startPath)
        val cred = client.workingCredential
        buildString {
            append("Conectado a ${config.host}:${config.port}\n")
            if (cred != null) append("Usuario: ${cred.user}  (${cred.from})\n")
            append("Carpeta actual: $here\n")
            append("${items.size} elementos en ${config.startPath}")
            if (items.isNotEmpty()) {
                append("\n\n")
                append(items.take(6).joinToString("\n") { (if (it.isDir) "📁 " else "📄 ") + it.name })
                if (items.size > 6) append("\n…y ${items.size - 6} más")
            }
            append("\n\nConexiones a la vez: ${config.effectiveConnections}")
        }
    }

    override fun list(path: String): List<FileItem> = try {
        oneAtATime { client.list(path) }.map { e ->
            val full = joinPath(path, e.name)
            dirCache[full] = e.isDir
            FileItem(
                name = e.name,
                path = full,
                isDir = e.isDir,
                size = e.size,
                lastModified = e.modified,
                sourceId = id,
            )
        }
    } catch (e: Exception) {
        throw ftpError(e)
    }

    override fun stat(path: String): FileItem? = try {
        val parent = parentOf(path) ?: return null
        list(parent).firstOrNull { it.path == path }
    } catch (_: Exception) {
        null
    }

    override fun openRead(path: String): InputStream = try {
        oneAtATime { client.openReadStream(path) }
    } catch (e: Exception) {
        throw ftpError(e)
    }

    override fun openReadAt(path: String, offset: Long): InputStream {
        if (offset > 0) {
            try {
                return oneAtATime { client.openReadStream(path, offset) }
            } catch (_: Exception) {
                // Sin REST: se baja desde el principio y se tira lo que ya se tenía.
            }
        }
        return super.openReadAt(path, offset)
    }

    /** Si este servidor sabe cambiar nombres (null = todavía no se ha probado). */
    private var renames: Boolean? = null

    /**
     * No todos los servidores saben cambiar un nombre, y descubrirlo después de subir 5 GB sería tarde: se prueba una
     * vez con un archivo vacío.
     */
    override fun allowsPartial(dir: String): Boolean {
        renames?.let { return it }
        val a = joinPath(dir, "bdfiles-prueba1$PARTIAL_SUFFIX")
        val b = joinPath(dir, "bdfiles-prueba2$PARTIAL_SUFFIX")
        val ok = runCatching {
            oneAtATime {
                client.upload(a, ByteArrayInputStream(ByteArray(0)))
                try {
                    client.rename(a, b)
                } catch (e: Exception) {
                    runCatching { client.deleteFile(a) }
                    throw e
                }
                client.deleteFile(b)
            }
        }.isSuccess
        // Si lo que pasó fue que se cayó la conexión, eso no dice nada del servidor: se probará otra vez.
        if (ok || client.isConnected) renames = ok
        return ok
    }

    override fun canContinue(path: String): Boolean = true

    override fun writePart(
        path: String,
        input: InputStream,
        size: Long,
        offset: Long,
        onProgress: (Long) -> Unit,
        checkCancelled: () -> Unit,
        onSafe: (Long) -> Unit,
    ) {
        var safe = offset
        val start = System.nanoTime()
        try {
            oneAtATime {
                client.uploadAt(path, CancellableStream(input, checkCancelled), offset, size) { total ->
                    onProgress(total)
                    if (total - safe >= SAFE_STEP) { safe = total; onSafe(total) }
                }
            }
            measured(size - offset, System.nanoTime() - start)
        } catch (e: com.bdfiles.core.CancelledException) {
            throw e
        } catch (e: com.bdfiles.core.CannotContinue) {
            throw e
        } catch (e: Exception) {
            throw ftpError(e)
        }
    }

    /**
     * FTP no deja escribir "poco a poco" de forma sencilla, así que se guarda
     * en memoria y se sube entero al cerrar. Para archivos muy grandes conviene
     * usar copiar/mover, que sí sube directamente desde disco.
     */
    override fun openWrite(path: String, size: Long): OutputStream = object : ByteArrayOutputStream() {
        override fun close() {
            super.close()
            try {
                oneAtATime { client.upload(path, ByteArrayInputStream(toByteArray())) }
            } catch (e: Exception) {
                throw ftpError(e)
            }
        }
    }

    /**
     * Sube leyendo del flujo según va, sin guardar nada en memoria, y avisando
     * del avance. Es lo que usa copiar y mover.
     */
    override fun writeFrom(
        path: String,
        input: InputStream,
        size: Long,
        onProgress: (Long) -> Unit,
        checkCancelled: () -> Unit,
    ) {
        try {
            oneAtATime {
                client.uploadAt(path, CancellableStream(input, checkCancelled), 0, size, onProgress)
            }
        } catch (e: com.bdfiles.core.CancelledException) {
            throw e
        } catch (e: Exception) {
            throw ftpError(e)
        }
    }

    /** Con FTP 360 V2.0: solo los trozos que cambiaron. Con otros servidores, null (se sube entero). */
    override fun writeChanges(
        path: String,
        size: Long,
        open: () -> InputStream,
        report: (phase: String, done: Long, total: Long) -> Unit,
        checkCancelled: () -> Unit,
    ): ChangeStats? = try {
        var sendStart = 0L
        var sendEnd = 0L
        oneAtATime {
            DeltaUpload.run(client, path, size, open, { phase, done, total ->
                if (phase == DeltaUpload.Phase.SENDING && sendStart == 0L) sendStart = System.nanoTime()
                if (phase == DeltaUpload.Phase.CHECKING && sendEnd == 0L) sendEnd = System.nanoTime()
                report(
                    when (phase) {
                        DeltaUpload.Phase.REMOTE -> "La consola revisa su copia"
                        DeltaUpload.Phase.LOCAL -> "Comparando con el móvil"
                        DeltaUpload.Phase.SENDING -> "Enviando solo lo que cambió"
                        DeltaUpload.Phase.CHECKING -> "Comprobando lo enviado"
                    },
                    done, total,
                )
            }, checkCancelled, memory = memoryFor(path))
        }?.also { if (sendStart > 0) measured(it.sentBytes, sendEnd - sendStart) }
            ?.let { ChangeStats(it.sentBytes, it.changedPieces, it.totalPieces, it.remembered) }
    } catch (e: com.bdfiles.core.CancelledException) {
        throw e
    } catch (e: Exception) {
        throw ftpError(e)
    }

    private var sentBytes = 0L
    private var sentNanos = 0L
    private var sentLanes = 1

    @Synchronized
    private fun measured(bytes: Long, nanos: Long) {
        if (bytes < 1L shl 20) return
        sentBytes += bytes
        sentNanos += nanos
        sentLanes = client.lastLanes
    }

    /** La velocidad de verdad, con lo que la consola tardó en confirmar, y por cuántos carriles fue. */
    @Synchronized
    override fun speedNote(): String {
        if (sentBytes == 0L || sentNanos <= 0L) return ""
        val speed = com.bdfiles.core.formatSpeed(sentBytes / (sentNanos / 1e9))
        val how = if (sentLanes > 1) "por $sentLanes carriles" else "por un solo carril"
        sentBytes = 0L
        sentNanos = 0L
        return "Velocidad media: $speed, $how."
    }

    private fun memoryFor(path: String): java.io.File? {
        val dir = memoryDir ?: return null
        val key = "${config.host}:${config.port}:$path"
        val hex = java.security.MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return java.io.File(dir, "$hex.sumas")
    }

    /** Sube directamente desde un flujo, sin pasar por memoria. */
    fun uploadFrom(path: String, input: InputStream, onProgress: (Long) -> Unit) = try {
        oneAtATime { client.upload(path, input, onProgress) }
    } catch (e: Exception) {
        throw ftpError(e)
    }

    fun downloadTo(path: String, out: OutputStream, onProgress: (Long) -> Unit) = try {
        oneAtATime { client.download(path, out, onProgress) }
    } catch (e: Exception) {
        throw ftpError(e)
    }

    override fun mkdirs(path: String) {
        try {
            // Crea una por una las carpetas que falten.
            val parts = path.trim('/').split('/').filter { it.isNotEmpty() }
            var cur = ""
            for (p in parts) {
                cur = "$cur/$p"
                oneAtATime { runCatching { client.mkdir(cur) } }
            }
        } catch (e: Exception) {
            throw ftpError(e)
        }
    }

    override fun createFile(path: String) {
        try {
            oneAtATime { client.upload(path, ByteArrayInputStream(ByteArray(0))) }
        } catch (e: Exception) {
            throw ftpError(e)
        }
    }

    override fun delete(path: String) {
        try {
            val isDir = dirCache[path] ?: (stat(path)?.isDir ?: false)
            if (isDir) {
                for (child in list(path)) delete(child.path)
                oneAtATime { client.deleteDir(path) }
            } else {
                oneAtATime { client.deleteFile(path) }
            }
        } catch (e: Exception) {
            throw ftpError(e)
        }
    }

    override fun rename(path: String, newName: String) {
        try {
            val parent = parentOf(path) ?: throw UserError("No se puede renombrar la raíz")
            oneAtATime { client.rename(path, joinPath(parent, newName)) }
        } catch (e: Exception) {
            throw ftpError(e)
        }
    }

    override fun moveWithin(from: String, to: String): Boolean = try {
        oneAtATime { client.rename(from, to) }
        true
    } catch (_: Exception) {
        false
    }

    /** null: todavía no se sabe si el servidor copia por dentro (se le pregunta una vez). */
    @Volatile private var copiesInside: Boolean? = null

    override fun copyInside(
        from: String,
        to: String,
        move: Boolean,
        verify: Boolean,
        onProgress: (InsideProgress) -> Unit,
        checkCancelled: () -> Unit,
    ): InsideResult? {
        val knows = copiesInside ?: oneAtATime { "COPIA MUEVE" in client.features() }.also { copiesInside = it }
        if (!knows) return null
        // Conexión aparte (FTP 360 aguanta 8): la de siempre sigue libre para ver carpetas mientras la consola copia.
        val worker = FtpClient(
            host = config.host,
            port = config.port,
            user = client.workingCredential?.user ?: config.user,
            password = client.workingCredential?.password ?: config.password,
            deviceType = config.deviceType,
            passive = config.passive,
        )
        inside = worker
        try {
            return worker.copyInside(from, to, move, verify, onProgress, checkCancelled)
        } catch (e: com.bdfiles.core.CancelledException) {
            throw e
        } catch (e: UserError) {
            throw e
        } catch (e: Exception) {
            throw ftpError(e)
        } finally {
            inside = null
            runCatching { worker.disconnect() }
            dirCache.clear()
        }
    }

    /** Mantiene la conexión viva, pero solo si el servidor no está haciendo otra cosa en este momento. */
    fun keepAlive() {
        if (gate.tryAcquire(config.effectiveConnections)) {
            try { client.keepAlive() } finally { gate.release(config.effectiveConnections) }
        }
    }

    /** La conexión aparte de una copia dentro de la consola, mientras dura. */
    @Volatile private var inside: FtpClient? = null

    override fun breakNow() {
        client.breakNow()
        inside?.breakNow()
    }

    override fun close() = client.disconnect()

    private companion object {
        /** Cada cuánto se anota por dónde va una subida. */
        const val SAFE_STEP = 16L shl 20
    }
}
