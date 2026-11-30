package com.bdfiles.core

import com.github.junrar.Archive as RarArchive
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.zip.ZipFile
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream

enum class ArchiveFormat(val label: String, val canWrite: Boolean) {
    ZIP("ZIP", true),
    SEVEN_Z("7z", false),
    RAR("RAR", false),
    TAR("TAR", false),
    TAR_GZ("TAR.GZ", false),
    TAR_BZ2("TAR.BZ2", false),
    TAR_XZ("TAR.XZ", false),
}

class ArchiveEntry(
    /** Ruta dentro del comprimido, con "/". */
    val path: String,
    val isDir: Boolean,
    val size: Long,
    val modified: Long,
)

object Archives {

    /** Traduce los fallos de la librería de RAR a algo que se entienda. */
    private fun rarProblem(e: Throwable): UserError {
        val kind = e.javaClass.simpleName
        val msg = (e.message ?: "").lowercase(Locale.ROOT)
        return when {
            kind.contains("V5", true) || msg.contains("rar5") || msg.contains("v5") ->
                UserError(
                    "Este RAR es del tipo nuevo (RAR 5), el que crea WinRAR por defecto, y la " +
                        "librería libre que usa BD Files todavía no lo sabe leer.\n\n" +
                        "Los RAR antiguos (RAR 4) sí se abren. Si puedes, vuelve a crearlo como ZIP o 7z, " +
                        "o como RAR 4.",
                )
            kind.contains("Encrypted", true) || msg.contains("password") || msg.contains("encrypt") ->
                UserError("Este RAR tiene contraseña y BD Files todavía no sabe abrirlos.")
            kind.contains("Crc", true) -> UserError("El RAR está dañado (falla la comprobación CRC).")
            else -> UserError("No se pudo leer el RAR: ${e.message ?: kind}")
        }
    }

    private fun openRar(file: File): RarArchive =
        try {
            RarArchive(file)
        } catch (e: UserError) {
            throw e
        } catch (e: Exception) {
            throw rarProblem(e)
        }

    /** Extensiones que tratamos como comprimidos (los .jar y .apk también son ZIP). */
    private val ZIP_LIKE = setOf("zip", "jar", "apk", "xapk", "apks", "epub", "cbz")

    fun formatOf(name: String): ArchiveFormat? {
        val lower = name.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> ArchiveFormat.TAR_GZ
            lower.endsWith(".tar.bz2") || lower.endsWith(".tbz2") -> ArchiveFormat.TAR_BZ2
            lower.endsWith(".tar.xz") || lower.endsWith(".txz") -> ArchiveFormat.TAR_XZ
            lower.endsWith(".tar") -> ArchiveFormat.TAR
            lower.endsWith(".7z") -> ArchiveFormat.SEVEN_Z
            lower.endsWith(".rar") -> ArchiveFormat.RAR
            lower.substringAfterLast('.', "") in ZIP_LIKE -> ArchiveFormat.ZIP
            else -> null
        }
    }

    fun isArchive(name: String): Boolean = formatOf(name) != null

    /** Lista todo lo que hay dentro del comprimido. */
    fun listEntries(file: File): List<ArchiveEntry> {
        val format = formatOf(file.name) ?: throw UserError("No se reconoce el tipo de comprimido")
        return when (format) {
            ArchiveFormat.ZIP -> ZipFile.builder().setFile(file).get().use { zip ->
                zip.entries.asSequence().map {
                    ArchiveEntry(it.name.trimEnd('/'), it.isDirectory, it.size, it.time)
                }.toList()
            }
            ArchiveFormat.SEVEN_Z -> SevenZFile.builder().setFile(file).get().use { sz ->
                sz.entries.map {
                    ArchiveEntry(it.name.trimEnd('/'), it.isDirectory, it.size, it.lastModifiedDate?.time ?: 0)
                }
            }
            ArchiveFormat.RAR -> openRar(file).use { rar ->
                rar.fileHeaders.map {
                    val name = it.fileName.replace('\\', '/').trimEnd('/')
                    ArchiveEntry(name, it.isDirectory, it.fullUnpackSize, it.mTime?.time ?: 0)
                }
            }
            else -> tarStream(file, format).use { tar ->
                val out = ArrayList<ArchiveEntry>()
                while (true) {
                    val e = tar.nextEntry ?: break
                    out.add(ArchiveEntry(e.name.trimEnd('/'), e.isDirectory, e.size, e.lastModifiedDate?.time ?: 0))
                }
                out
            }
        }
    }

    private fun tarStream(file: File, format: ArchiveFormat): TarArchiveInputStream {
        val raw = BufferedInputStream(file.inputStream(), 64 * 1024)
        val decompressed: InputStream = when (format) {
            ArchiveFormat.TAR_GZ -> GzipCompressorInputStream(raw)
            ArchiveFormat.TAR_BZ2 -> BZip2CompressorInputStream(raw)
            ArchiveFormat.TAR_XZ -> XZCompressorInputStream(raw)
            else -> raw
        }
        return TarArchiveInputStream(decompressed)
    }

    /**
     * Extrae el comprimido en [destDir].
     * Si [only] no es null, solo saca esas rutas de dentro.
     */
    fun extract(
        file: File,
        destDir: File,
        only: Set<String>? = null,
        report: (OpProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): OpResult {
        val format = formatOf(file.name) ?: throw UserError("No se reconoce el tipo de comprimido")
        destDir.mkdirs()
        val entries = listEntries(file).filter { e ->
            !e.isDir && (only == null || only.any { e.path == it || e.path.startsWith("$it/") })
        }
        val total = entries.sumOf { it.size }.coerceAtLeast(1)
        val errors = ArrayList<String>()
        var done = 0L
        var count = 0
        val start = System.currentTimeMillis()

        fun progress(name: String, extra: Long) {
            val elapsed = ((System.currentTimeMillis() - start) / 1000).coerceAtLeast(1)
            val d = done + extra
            val speed = d.toDouble() / elapsed
            report(
                OpProgress(
                    action = "Extrayendo",
                    currentName = name,
                    doneBytes = d,
                    totalBytes = total,
                    doneFiles = count,
                    totalFiles = entries.size,
                    bytesPerSecond = speed,
                    elapsedSeconds = elapsed,
                    remainingSeconds = if (speed > 1) ((total - d) / speed).toLong() else -1,
                    fraction = (d.toFloat() / total).coerceIn(0f, 1f),
                ),
            )
        }

        /** Evita el truco de "../" que escribiría fuera de la carpeta destino. */
        fun safeTarget(entryPath: String): File? {
            val target = File(destDir, entryPath)
            val canonicalDest = destDir.canonicalPath
            return if (target.canonicalPath.startsWith(canonicalDest)) target else null
        }

        fun writeEntry(entryPath: String, input: InputStream, size: Long) {
            val target = safeTarget(entryPath)
            if (target == null) {
                errors.add("$entryPath: ruta no permitida, se omitió")
                return
            }
            target.parentFile?.mkdirs()
            BufferedOutputStream(target.outputStream(), 128 * 1024).use { out ->
                val buf = ByteArray(128 * 1024)
                var written = 0L
                while (true) {
                    if (isCancelled()) throw CancelledException()
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    written += n
                    progress(entryPath.substringAfterLast('/'), written)
                }
            }
            done += size
            count++
        }

        val wanted = entries.map { it.path }.toHashSet()
        when (format) {
            ArchiveFormat.ZIP -> ZipFile.builder().setFile(file).get().use { zip ->
                for (e in zip.entries) {
                    if (isCancelled()) throw CancelledException()
                    val name = e.name.trimEnd('/')
                    if (e.isDirectory) {
                        if (only == null) safeTarget(name)?.mkdirs()
                        continue
                    }
                    if (name !in wanted) continue
                    zip.getInputStream(e).use { writeEntry(name, it, e.size) }
                }
            }
            ArchiveFormat.SEVEN_Z -> SevenZFile.builder().setFile(file).get().use { sz ->
                while (true) {
                    if (isCancelled()) throw CancelledException()
                    val e = sz.nextEntry ?: break
                    val name = e.name.trimEnd('/')
                    if (e.isDirectory) {
                        if (only == null) safeTarget(name)?.mkdirs()
                        continue
                    }
                    if (name !in wanted) continue
                    writeEntry(name, sevenZStream(sz), e.size)
                }
            }
            ArchiveFormat.RAR -> openRar(file).use { rar ->
                for (h in rar.fileHeaders) {
                    if (isCancelled()) throw CancelledException()
                    val name = h.fileName.replace('\\', '/').trimEnd('/')
                    if (h.isDirectory) {
                        if (only == null) safeTarget(name)?.mkdirs()
                        continue
                    }
                    if (name !in wanted) continue
                    val target = safeTarget(name)
                    if (target == null) {
                        errors.add("$name: ruta no permitida, se omitió")
                        continue
                    }
                    target.parentFile?.mkdirs()
                    BufferedOutputStream(target.outputStream(), 128 * 1024).use { out ->
                        try {
                            rar.extractFile(h, out)
                        } catch (e: Exception) {
                            throw rarProblem(e)
                        }
                    }
                    done += h.fullUnpackSize
                    count++
                    progress(name.substringAfterLast('/'), 0)
                }
            }
            else -> tarStream(file, format).use { tar ->
                while (true) {
                    if (isCancelled()) throw CancelledException()
                    val e = tar.nextEntry ?: break
                    val name = e.name.trimEnd('/')
                    if (e.isDirectory) {
                        if (only == null) safeTarget(name)?.mkdirs()
                        continue
                    }
                    if (name !in wanted) continue
                    writeEntry(name, tar, e.size)
                }
            }
        }
        return OpResult(
            "Extraído",
            "$count archivo${if (count == 1) "" else "s"} en “${destDir.name}”.",
            errors,
        )
    }

    /** SevenZFile da los datos con read(), hay que envolverlo en un flujo. */
    private fun sevenZStream(sz: SevenZFile): InputStream = object : InputStream() {
        override fun read(): Int = sz.read()
        override fun read(b: ByteArray, off: Int, len: Int): Int = sz.read(b, off, len)
        override fun close() {} // lo cierra quien abrió el 7z
    }

    /** Crea un ZIP con lo que se le pase. */
    fun createZip(
        items: List<File>,
        target: File,
        report: (OpProgress) -> Unit,
        isCancelled: () -> Boolean,
        level: Int = 6,
    ): OpResult {
        val files = ArrayList<Pair<File, String>>()
        fun walk(f: File, prefix: String) {
            if (isCancelled()) throw CancelledException()
            if (f.isDirectory) {
                val kids = f.listFiles()
                if (kids.isNullOrEmpty()) {
                    files.add(f to "$prefix${f.name}/")
                } else {
                    kids.forEach { walk(it, "$prefix${f.name}/") }
                }
            } else {
                files.add(f to "$prefix${f.name}")
            }
        }
        items.forEach { walk(it, "") }

        val total = files.sumOf { if (it.first.isDirectory) 0 else it.first.length() }.coerceAtLeast(1)
        var done = 0L
        var count = 0
        val start = System.currentTimeMillis()
        val errors = ArrayList<String>()

        target.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(target.outputStream(), 256 * 1024)).use { zip ->
            zip.setLevel(level)
            for ((file, entryName) in files) {
                if (isCancelled()) {
                    runCatching { zip.close() }
                    target.delete()
                    throw CancelledException()
                }
                try {
                    if (file.isDirectory) {
                        zip.putNextEntry(ZipEntry(entryName))
                        zip.closeEntry()
                        continue
                    }
                    val entry = ZipEntry(entryName)
                    entry.time = file.lastModified()
                    zip.putNextEntry(entry)
                    file.inputStream().use { input ->
                        val buf = ByteArray(256 * 1024)
                        var written = 0L
                        while (true) {
                            if (isCancelled()) throw CancelledException()
                            val n = input.read(buf)
                            if (n < 0) break
                            zip.write(buf, 0, n)
                            written += n
                            val elapsed = ((System.currentTimeMillis() - start) / 1000).coerceAtLeast(1)
                            val d = done + written
                            val speed = d.toDouble() / elapsed
                            report(
                                OpProgress(
                                    action = "Comprimiendo",
                                    currentName = file.name,
                                    doneBytes = d,
                                    totalBytes = total,
                                    doneFiles = count,
                                    totalFiles = files.size,
                                    bytesPerSecond = speed,
                                    elapsedSeconds = elapsed,
                                    remainingSeconds = if (speed > 1) ((total - d) / speed).toLong() else -1,
                                    fraction = (d.toFloat() / total).coerceIn(0f, 1f),
                                ),
                            )
                        }
                        done += written
                    }
                    zip.closeEntry()
                    count++
                } catch (e: CancelledException) {
                    throw e
                } catch (e: Exception) {
                    errors.add("${file.name}: ${e.message}")
                }
            }
        }
        return OpResult("Comprimido", "$count archivos en “${target.name}” (${formatSize(target.length())}).", errors)
    }

    /** Añade archivos a un ZIP que ya existe (se reescribe entero, que es como funciona el formato). */
    fun addToZip(
        zipFile: File,
        newFiles: List<File>,
        insideDir: String,
        report: (OpProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): OpResult {
        if (formatOf(zipFile.name) != ArchiveFormat.ZIP) {
            throw UserError("Solo se puede añadir a comprimidos ZIP. Los 7z y RAR solo se pueden leer.")
        }
        val temp = File(zipFile.parentFile, zipFile.name + ".tmp")
        val prefix = insideDir.trim('/').let { if (it.isEmpty()) "" else "$it/" }
        val addedNames = newFiles.map { prefix + it.name }.toSet()
        var count = 0
        try {
            ZipOutputStream(BufferedOutputStream(temp.outputStream(), 256 * 1024)).use { out ->
                ZipFile.builder().setFile(zipFile).get().use { zip ->
                    for (e in zip.entries) {
                        if (isCancelled()) throw CancelledException()
                        if (e.name in addedNames) continue // se reemplaza
                        report(OpProgress("Actualizando comprimido", e.name, indeterminate = true))
                        out.putNextEntry(ZipEntry(e.name).also { it.time = e.time })
                        if (!e.isDirectory) zip.getInputStream(e).use { it.copyTo(out) }
                        out.closeEntry()
                    }
                }
                for (f in newFiles) {
                    if (isCancelled()) throw CancelledException()
                    report(OpProgress("Añadiendo al comprimido", f.name, indeterminate = true))
                    out.putNextEntry(ZipEntry(prefix + f.name).also { it.time = f.lastModified() })
                    f.inputStream().use { it.copyTo(out) }
                    out.closeEntry()
                    count++
                }
            }
            if (!zipFile.delete() || !temp.renameTo(zipFile)) {
                throw UserError("No se pudo sustituir el comprimido original")
            }
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
        return OpResult("Añadido", "$count archivo${if (count == 1) "" else "s"} en “${zipFile.name}”.")
    }

    /** Quita entradas de un ZIP. */
    fun removeFromZip(
        zipFile: File,
        paths: Set<String>,
        report: (OpProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): OpResult {
        if (formatOf(zipFile.name) != ArchiveFormat.ZIP) {
            throw UserError("Solo se puede borrar dentro de comprimidos ZIP.")
        }
        val temp = File(zipFile.parentFile, zipFile.name + ".tmp")
        var removed = 0
        try {
            ZipOutputStream(BufferedOutputStream(temp.outputStream(), 256 * 1024)).use { out ->
                ZipFile.builder().setFile(zipFile).get().use { zip ->
                    for (e in zip.entries) {
                        if (isCancelled()) throw CancelledException()
                        val name = e.name.trimEnd('/')
                        if (name in paths || paths.any { name.startsWith("$it/") }) {
                            removed++
                            continue
                        }
                        report(OpProgress("Actualizando comprimido", e.name, indeterminate = true))
                        out.putNextEntry(ZipEntry(e.name).also { it.time = e.time })
                        if (!e.isDirectory) zip.getInputStream(e).use { it.copyTo(out) }
                        out.closeEntry()
                    }
                }
            }
            if (!zipFile.delete() || !temp.renameTo(zipFile)) {
                throw UserError("No se pudo sustituir el comprimido original")
            }
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
        return OpResult("Borrado del comprimido", "$removed elemento${if (removed == 1) "" else "s"} quitados.")
    }


    /**
     * Copia o mueve cosas de un ZIP a otra carpeta del mismo ZIP.
     * [destDir] vacío = la raíz del comprimido.
     */
    fun copyWithinZip(
        zipFile: File,
        paths: Set<String>,
        destDir: String,
        move: Boolean,
        report: (OpProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): OpResult {
        if (formatOf(zipFile.name) != ArchiveFormat.ZIP) {
            throw UserError("Solo se puede copiar o mover dentro de comprimidos ZIP.")
        }
        val dest = destDir.trim('/').let { if (it.isEmpty()) "" else "$it/" }
        val roots = paths.map { it.trim('/') }
        for (r in roots) {
            if (dest.trimEnd('/') == r || dest.startsWith("$r/")) {
                throw UserError("No se puede meter “${r.substringAfterLast('/')}” dentro de sí misma.")
            }
        }
        fun rootOf(name: String): String? =
            roots.filter { name == it || name.startsWith("$it/") }.maxByOrNull { it.length }
        fun newName(name: String, root: String): String =
            dest + root.substringAfterLast('/') + name.removePrefix(root)

        val temp = File(zipFile.parentFile, zipFile.name + ".tmp")
        var done = 0
        val errors = ArrayList<String>()
        try {
            ZipFile.builder().setFile(zipFile).get().use { zip ->
                val existing = zip.entries.asSequence().map { it.name }.toHashSet()
                ZipOutputStream(BufferedOutputStream(temp.outputStream(), 256 * 1024)).use { out ->
                    for (e in zip.entries) {
                        if (isCancelled()) throw CancelledException()
                        val root = rootOf(e.name.trimEnd('/'))
                        report(OpProgress(if (move) "Moviendo dentro del comprimido" else "Copiando dentro del comprimido", e.name, indeterminate = true))
                        val target = root?.let { newName(e.name, it) }
                        val sameSpot = target == e.name
                        val keepOriginal = root == null || !move || sameSpot
                        if (keepOriginal) {
                            out.putNextEntry(ZipEntry(e.name).also { it.time = e.time })
                            if (!e.isDirectory) zip.getInputStream(e).use { it.copyTo(out) }
                            out.closeEntry()
                        }
                        if (root != null && !sameSpot && target != null) {
                            if (target in existing) {
                                errors.add("${target.trimEnd('/')}: ya existe en esa carpeta, se omitió")
                                if (move) {
                                    // No se pierde el original si no se pudo mover.
                                    out.putNextEntry(ZipEntry(e.name).also { it.time = e.time })
                                    if (!e.isDirectory) zip.getInputStream(e).use { it.copyTo(out) }
                                    out.closeEntry()
                                }
                            } else {
                                out.putNextEntry(ZipEntry(target).also { it.time = e.time })
                                if (!e.isDirectory) zip.getInputStream(e).use { it.copyTo(out) }
                                out.closeEntry()
                                if (!e.isDirectory) done++
                            }
                        }
                    }
                }
            }
            if (!zipFile.delete() || !temp.renameTo(zipFile)) {
                throw UserError("No se pudo sustituir el comprimido original")
            }
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
        val verb = if (move) "movidos" else "copiados"
        return OpResult(
            if (move) "Movido" else "Copiado",
            "$done archivo${if (done == 1) "" else "s"} $verb dentro de “${zipFile.name}”.",
            errors,
        )
    }

    /**
     * Comprueba que el comprimido no está dañado: lee todo lo que hay dentro y
     * verifica las sumas de control (CRC) que guarda cada formato.
     */
    fun test(
        file: File,
        report: (OpProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): OpResult {
        val format = formatOf(file.name) ?: throw UserError("No se reconoce el tipo de comprimido")
        val entries = listEntries(file).filter { !it.isDir }
        val total = entries.sumOf { it.size }.coerceAtLeast(1)
        val errors = ArrayList<String>()
        var done = 0L
        var count = 0
        val start = System.currentTimeMillis()
        val buf = ByteArray(128 * 1024)

        fun progress(name: String, extra: Long) {
            val elapsed = ((System.currentTimeMillis() - start) / 1000).coerceAtLeast(1)
            val d = done + extra
            val speed = d.toDouble() / elapsed
            report(
                OpProgress(
                    action = "Comprobando",
                    currentName = name,
                    doneBytes = d,
                    totalBytes = total,
                    doneFiles = count,
                    totalFiles = entries.size,
                    bytesPerSecond = speed,
                    elapsedSeconds = elapsed,
                    remainingSeconds = if (speed > 1) ((total - d) / speed).toLong() else -1,
                    fraction = (d.toFloat() / total).coerceIn(0f, 1f),
                ),
            )
        }

        when (format) {
            ArchiveFormat.ZIP -> ZipFile.builder().setFile(file).get().use { zip ->
                for (e in zip.entries) {
                    if (isCancelled()) throw CancelledException()
                    if (e.isDirectory) continue
                    val crc = java.util.zip.CRC32()
                    var read = 0L
                    try {
                        zip.getInputStream(e).use { input ->
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                crc.update(buf, 0, n)
                                read += n
                                progress(e.name.substringAfterLast('/'), read)
                            }
                        }
                        when {
                            e.size >= 0 && read != e.size -> errors.add("${e.name}: tamaño incorrecto")
                            e.crc != -1L && crc.value != e.crc -> errors.add("${e.name}: la suma de control no coincide")
                        }
                    } catch (ex: Exception) {
                        errors.add("${e.name}: ${ex.message ?: "no se pudo leer"}")
                    }
                    done += e.size.coerceAtLeast(0)
                    count++
                }
            }
            ArchiveFormat.SEVEN_Z -> SevenZFile.builder().setFile(file).get().use { sz ->
                while (true) {
                    if (isCancelled()) throw CancelledException()
                    val e = sz.nextEntry ?: break
                    if (e.isDirectory) continue
                    var read = 0L
                    try {
                        while (true) {
                            val n = sz.read(buf)
                            if (n < 0) break
                            read += n
                            progress(e.name.substringAfterLast('/'), read)
                        }
                    } catch (ex: Exception) {
                        errors.add("${e.name}: ${ex.message ?: "no se pudo leer"}")
                    }
                    done += e.size.coerceAtLeast(0)
                    count++
                }
            }
            ArchiveFormat.RAR -> openRar(file).use { rar ->
                val sink = object : java.io.OutputStream() {
                    override fun write(b: Int) {}
                    override fun write(b: ByteArray, off: Int, len: Int) {}
                }
                for (h in rar.fileHeaders) {
                    if (isCancelled()) throw CancelledException()
                    if (h.isDirectory) continue
                    val name = h.fileName.replace('\\', '/')
                    progress(name.substringAfterLast('/'), 0)
                    try {
                        rar.extractFile(h, sink)
                    } catch (ex: Exception) {
                        errors.add("$name: ${rarProblem(ex).message?.lineSequence()?.firstOrNull() ?: "dañado"}")
                    }
                    done += h.fullUnpackSize
                    count++
                }
            }
            else -> tarStream(file, format).use { tar ->
                try {
                    while (true) {
                        if (isCancelled()) throw CancelledException()
                        val e = tar.nextEntry ?: break
                        if (e.isDirectory) continue
                        var read = 0L
                        while (true) {
                            val n = tar.read(buf)
                            if (n < 0) break
                            read += n
                            progress(e.name.substringAfterLast('/'), read)
                        }
                        done += e.size
                        count++
                    }
                } catch (ex: CancelledException) {
                    throw ex
                } catch (ex: Exception) {
                    errors.add("El comprimido está dañado o cortado: ${ex.message ?: "error de lectura"}")
                }
            }
        }
        return if (errors.isEmpty()) {
            OpResult("Comprimido en buen estado", "$count archivo${if (count == 1) "" else "s"} comprobados, sin ningún fallo.")
        } else {
            OpResult("Se encontraron problemas", "Se comprobaron $count archivos y hubo fallos:", errors)
        }
    }

    /** Cambia el nombre de un archivo o carpeta dentro de un ZIP (rutas con "/", sin barra inicial). */
    fun renameInZip(zipFile: File, entryPath: String, newName: String) {
        if (formatOf(zipFile.name) != ArchiveFormat.ZIP) {
            throw UserError("Solo se puede renombrar dentro de comprimidos ZIP.")
        }
        val clean = entryPath.trim('/')
        if (newName.isBlank() || newName.contains('/') || newName.contains('\\')) {
            throw UserError("El nombre no es válido")
        }
        val parent = clean.substringBeforeLast('/', "")
        val prefix = if (parent.isEmpty()) "" else "$parent/"
        val newBase = prefix + newName
        val temp = File(zipFile.parentFile, zipFile.name + ".tmp")
        try {
            ZipOutputStream(BufferedOutputStream(temp.outputStream(), 256 * 1024)).use { out ->
                ZipFile.builder().setFile(zipFile).get().use { zip ->
                    val all = zip.entries.asSequence().map { it.name.trimEnd('/') }.toHashSet()
                    if (newBase in all && newBase != clean) throw UserError("Ya existe “$newName” en esa carpeta")
                    for (e in zip.entries) {
                        val name = e.name.trimEnd('/')
                        val renamed = when {
                            name == clean -> newBase
                            name.startsWith("$clean/") -> newBase + name.removePrefix(clean)
                            else -> name
                        }
                        val outName = if (e.isDirectory) "$renamed/" else renamed
                        out.putNextEntry(ZipEntry(outName).also { it.time = e.time })
                        if (!e.isDirectory) zip.getInputStream(e).use { it.copyTo(out) }
                        out.closeEntry()
                    }
                }
            }
            if (!zipFile.delete() || !temp.renameTo(zipFile)) throw UserError("No se pudo sustituir el comprimido original")
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
    }

    /** Saca un archivo concreto del comprimido a un destino (para abrirlo o verlo). */
    fun extractSingle(archive: File, entryPath: String, target: File) {
        val format = formatOf(archive.name) ?: throw UserError("Comprimido no reconocido")
        target.parentFile?.mkdirs()
        when (format) {
            ArchiveFormat.ZIP -> ZipFile.builder().setFile(archive).get().use { zip ->
                val e = zip.getEntry(entryPath) ?: throw UserError("No está “$entryPath” dentro")
                zip.getInputStream(e).use { input -> target.outputStream().use { input.copyTo(it) } }
            }
            ArchiveFormat.RAR -> openRar(archive).use { rar ->
                val h = rar.fileHeaders.firstOrNull {
                    it.fileName.replace('\\', '/').trimEnd('/') == entryPath
                } ?: throw UserError("No está “$entryPath” dentro")
                target.outputStream().use { out ->
                    try {
                        rar.extractFile(h, out)
                    } catch (e: Exception) {
                        throw rarProblem(e)
                    }
                }
            }
            ArchiveFormat.SEVEN_Z -> SevenZFile.builder().setFile(archive).get().use { sz ->
                while (true) {
                    val e = sz.nextEntry ?: throw UserError("No está “$entryPath” dentro")
                    if (e.name.trimEnd('/') != entryPath) continue
                    target.outputStream().use { out ->
                        val buf = ByteArray(128 * 1024)
                        while (true) {
                            val n = sz.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                        }
                    }
                    return
                }
            }
            else -> tarStream(archive, format).use { tar ->
                while (true) {
                    val e = tar.nextEntry ?: throw UserError("No está “$entryPath” dentro")
                    if (e.name.trimEnd('/') != entryPath) continue
                    target.outputStream().use { tar.copyTo(it) }
                    return
                }
            }
        }
    }
}
