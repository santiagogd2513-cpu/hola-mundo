package com.bdfiles.core

import java.io.ByteArrayInputStream
import java.io.File
import java.io.FilterInputStream
import java.io.InputStream
import java.io.OutputStream
import org.apache.commons.compress.archivers.zip.ZipFile

/**
 * El interior de un comprimido (zip, rar, 7z, tar…) o de un paquete de Xbox 360 visto como
 * una carpeta más, para recorrerlo con el explorador de siempre.
 *
 * - Leer y extraer funciona con todo.
 * - Borrar, renombrar y meter archivos (reemplazando) funciona en ZIP y en paquetes de Xbox 360.
 *   Los demás formatos son de solo lectura.
 */
class ArchiveSource(
    val archiveFile: File,
    /** El origen donde está el archivo (para volver atrás y para extraer al lado). */
    val originSourceId: String,
) : FileSource {

    private val isPackage = !Archives.isArchive(archiveFile.name)

    /** true si es un paquete de Xbox 360 (TU, juego instalado…), no un comprimido normal. */
    val isXboxPackage: Boolean get() = isPackage
    private val format = Archives.formatOf(archiveFile.name)

    override val id: String = idFor(archiveFile)
    override val title: String = archiveFile.name
    override val rootPath: String = "/"
    override val canWrite: Boolean = isPackage || format?.canWrite == true

    private class Node(val path: String, val name: String, val isDir: Boolean, val size: Long, val modified: Long)
    private class Index(val children: Map<String, List<Node>>, val nodes: Map<String, Node>)

    @Volatile private var cached: Index? = null

    private fun index(): Index = cached ?: synchronized(this) { cached ?: load().also { cached = it } }

    private fun load(): Index {
        val raw: List<Triple<String, Boolean, Pair<Long, Long>>> = if (isPackage) {
            StfsPackage.open(archiveFile).use { p ->
                p.entries.map { Triple(it.path, it.isDir, it.size to 0L) }
            }
        } else {
            Archives.listEntries(archiveFile).map { Triple(it.path, it.isDir, it.size to it.modified) }
        }
        val nodes = HashMap<String, Node>()
        val kids = HashMap<String, MutableList<Node>>()
        fun ensureDir(path: String) {
            if (path == "/" || nodes.containsKey(path)) return
            val parent = parentOf(path) ?: "/"
            ensureDir(parent)
            val n = Node(path, nameOf(path), true, 0, 0)
            nodes[path] = n
            kids.getOrPut(parent) { ArrayList() }.add(n)
        }
        kids["/"] = ArrayList()
        for ((p, dir, sm) in raw) {
            val path = "/" + p.trim('/').replace('\\', '/')
            if (path == "/") continue
            val existing = nodes[path]
            if (dir) {
                ensureDir(path)
                continue
            }
            if (existing != null) continue
            val parent = parentOf(path) ?: "/"
            ensureDir(parent)
            val n = Node(path, nameOf(path), false, sm.first, sm.second)
            nodes[path] = n
            kids.getOrPut(parent) { ArrayList() }.add(n)
        }
        return Index(kids, nodes)
    }

    private fun invalidate() {
        cached = null
    }

    private fun item(n: Node) = FileItem(
        name = n.name,
        path = n.path,
        isDir = n.isDir,
        size = n.size,
        lastModified = n.modified,
        readOnly = !canWrite,
        sourceId = id,
    )

    private fun clean(path: String) = path.trim('/')

    private fun normal(path: String): String = if (path.isEmpty() || path == "/") "/" else "/" + clean(path)

    override fun list(path: String): List<FileItem> {
        val idx = index()
        val p = normal(path)
        if (p != "/" && idx.nodes[p]?.isDir != true) throw UserError("No existe la carpeta “${nameOf(p)}” dentro del comprimido")
        return idx.children[p].orEmpty().map { item(it) }
    }

    override fun stat(path: String): FileItem? {
        val p = normal(path)
        if (p == "/") return FileItem("/", "/", true, readOnly = !canWrite, sourceId = id)
        return index().nodes[p]?.let { item(it) }
    }

    // ------------------------------------------------------------ leer

    override fun openRead(path: String): InputStream {
        val p = normal(path)
        val node = index().nodes[p]
        if (node == null || node.isDir) throw UserError("“${nameOf(p)}” no está dentro del comprimido")
        val entryPath = clean(p)
        return when {
            isPackage -> {
                val pkg = StfsPackage.open(archiveFile)
                try {
                    val e = pkg.entries.firstOrNull { it.path == entryPath && !it.isDir }
                        ?: throw UserError("“${nameOf(p)}” no está dentro del paquete")
                    val input = pkg.openRead(e)
                    object : FilterInputStream(input) {
                        override fun close() {
                            runCatching { super.close() }
                            pkg.close()
                        }
                    }
                } catch (e: Exception) {
                    pkg.close()
                    throw e
                }
            }
            format == ArchiveFormat.ZIP -> {
                val zip = ZipFile.builder().setFile(archiveFile).get()
                val e = zip.getEntry(entryPath)
                if (e == null) {
                    zip.close()
                    throw UserError("“${nameOf(p)}” no está dentro del comprimido")
                }
                object : FilterInputStream(zip.getInputStream(e)) {
                    override fun close() {
                        runCatching { super.close() }
                        runCatching { zip.close() }
                    }
                }
            }
            else -> {
                // 7z, RAR y TAR no dejan abrir un archivo suelto con facilidad: se saca a un temporal.
                val tmp = File.createTempFile("arc", ".tmp")
                try {
                    Archives.extractSingle(archiveFile, entryPath, tmp)
                } catch (e: Exception) {
                    tmp.delete()
                    throw e
                }
                object : FilterInputStream(tmp.inputStream().buffered()) {
                    override fun close() {
                        runCatching { super.close() }
                        tmp.delete()
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------ escribir

    private fun readOnly(): Nothing = throw UserError(
        "Este tipo de comprimido (${format?.label ?: "paquete"}) es de solo lectura: " +
            "se puede mirar y extraer, pero no cambiar.",
    )

    /** Para contar los pasos que siguen a la copia (armar el paquete y comprobarlo), que tardan lo suyo. */
    @Volatile var onStep: ((OpProgress) -> Unit)? = null

    /** Lo que tuvo de malo el último cambio aunque saliera adelante (el paquete de base ya venía dañado, por ejemplo). */
    @Volatile var lastWarnings: List<String> = emptyList()
        private set

    /**
     * Meter un archivo: se copia aparte y solo cuando llegó entero se toca el comprimido. Si se corta o se cancela, el
     * comprimido queda como estaba.
     */
    override fun writeFrom(
        path: String,
        input: InputStream,
        size: Long,
        onProgress: (Long) -> Unit,
        checkCancelled: () -> Unit,
    ) {
        if (!canWrite) readOnly()
        val p = normal(path)
        val dir = File.createTempFile("arcw", "").let { f -> f.delete(); f.mkdirs(); f }
        val tmp = File(dir, nameOf(p))
        try {
            var total = 0L
            tmp.outputStream().use { out ->
                val buf = ByteArray(256 * 1024)
                while (true) {
                    checkCancelled()
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    total += n
                    onProgress(total)
                }
            }
            if (size > 0 && total != size) {
                throw UserError(
                    "“${nameOf(p)}” pesa ${formatSize(size)} y se leyeron ${formatSize(total)}: se cortó, o todavía se estaba " +
                        "descargando o extrayendo. No se metió nada y “$title” sigue como estaba.",
                )
            }
            if (tmp.length() != total) throw UserError("No hubo espacio para copiar “${nameOf(p)}”. “$title” sigue como estaba.")
            commit(p, tmp, { onStep?.invoke(it) }) { runCatching { checkCancelled() }.isFailure }
        } finally {
            tmp.delete()
            dir.delete()
        }
    }

    /** Guarda en un temporal con el nombre del archivo y, al cerrar, lo mete en el comprimido (si se escribió todo). */
    override fun openWrite(path: String, size: Long): OutputStream {
        if (!canWrite) readOnly()
        val p = normal(path)
        val dir = File.createTempFile("arcw", "").let { f -> f.delete(); f.mkdirs(); f }
        val tmp = File(dir, nameOf(p))
        val out = tmp.outputStream().buffered(256 * 1024)
        return object : FilterOutputStreamCompat(out) {
            override fun close() {
                if (closed) return
                closed = true
                try {
                    try { super.flush() } finally { out.close() }
                    if (broken) throw UserError("No se pudo copiar “${nameOf(p)}” entero. “$title” sigue como estaba.")
                    if (size >= 0 && tmp.length() != size) {
                        throw UserError("“${nameOf(p)}” llegó incompleto (${formatSize(tmp.length())} de ${formatSize(size)}). “$title” sigue como estaba.")
                    }
                    commit(p, tmp, {}, { false })
                } finally {
                    tmp.delete()
                    dir.delete()
                }
            }
        }
    }

    private fun commit(path: String, tmp: File, report: (OpProgress) -> Unit, isCancelled: () -> Boolean) {
        lastWarnings = emptyList()
        val entryPath = clean(path)
        if (isPackage) {
            if (index().nodes[normal(path)] == null) {
                val where = entryPath.substringBeforeLast('/', "").ifEmpty { "la raíz del paquete" }
                throw UserError(
                    "“${nameOf(path)}” no existe en $where. En un paquete solo se pueden reemplazar archivos que " +
                        "ya están dentro. Entra primero en la carpeta donde está el archivo (por ejemplo disc001 " +
                        "o disc002) y pega ahí.",
                )
            }
            lastWarnings = StfsOps.replace(archiveFile, entryPath, tmp, report, isCancelled, backupOnce = true).errors
        } else {
            val inside = entryPath.substringBeforeLast('/', "")
            Archives.addToZip(archiveFile, listOf(tmp), inside, report, isCancelled)
        }
        invalidate()
    }

    override fun mkdirs(path: String) {
        if (!canWrite) readOnly()
        val p = normal(path)
        if (isPackage) {
            if (p != "/" && index().nodes[p]?.isDir != true) {
                throw UserError(
                    "No se puede pegar la carpeta “${nameOf(p)}” en un paquete de Xbox 360: ahí solo se pueden " +
                        "reemplazar archivos que ya existen, no crear carpetas.\n\n" +
                        "Copia el archivo suelto (por ejemplo, el update.rpf editado), entra en la carpeta " +
                        "disc001 o disc002 del paquete y pégalo ahí.",
                )
            }
        }
        // En un ZIP las carpetas existen en cuanto hay archivos dentro.
    }

    override fun createFile(path: String) {
        if (!canWrite) readOnly()
        throw UserError("No se pueden crear archivos vacíos dentro de un comprimido. Copia el archivo y pégalo aquí.")
    }

    override fun delete(path: String) {
        if (!canWrite) readOnly()
        val entryPath = clean(normal(path))
        if (entryPath.isEmpty()) throw UserError("No se puede borrar el comprimido desde dentro")
        if (isPackage) {
            StfsOps.delete(archiveFile, entryPath)
        } else {
            Archives.removeFromZip(archiveFile, setOf(entryPath), {}, { false })
        }
        invalidate()
    }

    override fun rename(path: String, newName: String) {
        if (!canWrite) readOnly()
        val entryPath = clean(normal(path))
        if (isPackage) StfsOps.rename(archiveFile, entryPath, newName)
        else Archives.renameInZip(archiveFile, entryPath, newName)
        invalidate()
    }

    override fun freeSpace(): Long = archiveFile.usableSpace

    override fun totalSpace(): Long = archiveFile.totalSpace

    companion object {
        fun idFor(file: File) = "arc:" + file.absolutePath

        /** true si [file] se puede abrir como carpeta: comprimido conocido o paquete de Xbox 360 entero. */
        fun canOpen(file: File): Boolean =
            Archives.isArchive(file.name) || StfsPackage.isCompletePackage(file)
    }
}

/** Un OutputStream que reenvía a otro, con un aviso de cerrado para no cerrar dos veces. */
private open class FilterOutputStreamCompat(private val target: OutputStream) : OutputStream() {
    @Volatile protected var closed = false
    /** Si algo no se pudo escribir, lo que hay no sirve aunque después se cierre sin quejarse. */
    @Volatile protected var broken = false
    override fun write(b: Int) = watch { target.write(b) }
    override fun write(b: ByteArray, off: Int, len: Int) = watch { target.write(b, off, len) }
    private inline fun watch(block: () -> Unit) = try { block() } catch (e: Exception) { broken = true; throw e }
    override fun flush() = target.flush()
}
