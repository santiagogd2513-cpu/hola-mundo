package com.bdfiles.core

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

/** Almacenamiento normal del móvil (y tarjetas montadas a las que se pueda llegar por ruta). */
open class LocalSource(
    override val id: String,
    override val title: String,
    override val rootPath: String,
) : FileSource {

    private fun f(path: String) = File(path)

    override fun list(path: String): List<FileItem> {
        val dir = f(path)
        if (!dir.exists()) throw UserError("La carpeta ya no existe:\n$path")
        if (!dir.isDirectory) throw UserError("“${dir.name}” no es una carpeta")
        val kids = dir.listFiles()
            ?: throw UserError(
                "No se puede leer “${dir.name}”.\n\n" +
                    "Puede que Android no deje entrar ahí. Prueba a dar acceso con SAF " +
                    "(menú ⋮ → Permisos de carpetas) o activa Shizuku.",
            )
        return kids.map { it.toItem() }
    }

    private fun File.toItem() = FileItem(
        name = name,
        path = absolutePath,
        isDir = isDirectory,
        size = if (isDirectory) 0 else length(),
        lastModified = lastModified(),
        readOnly = !canWrite(),
        sourceId = id,
    )

    override fun stat(path: String): FileItem? = f(path).takeIf { it.exists() }?.toItem()

    override fun openRead(path: String): InputStream = FileInputStream(f(path))

    override fun openWrite(path: String, size: Long): OutputStream {
        val file = f(path)
        file.parentFile?.mkdirs()
        return FileOutputStream(file)
    }

    override fun openReadAt(path: String, offset: Long): InputStream {
        val input = FileInputStream(f(path))
        try {
            if (offset > input.channel.size()) throw UserError("El archivo original es más corto que antes")
            input.channel.position(offset)
            return input
        } catch (e: Exception) {
            input.close()
            throw e
        }
    }

    override fun allowsPartial(dir: String): Boolean = true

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
        val file = f(path)
        file.parentFile?.mkdirs()
        RandomAccessFile(file, "rw").use { out ->
            if (offset > out.length()) throw UserError("Lo que había a medias es más corto que antes")
            out.setLength(offset)
            out.seek(offset)
            val buf = ByteArray(256 * 1024)
            var total = offset
            var safe = offset
            while (true) {
                checkCancelled()
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                total += n
                onProgress(total)
                // Solo se anota por dónde va, sin parar a esperar al disco: si al seguir resulta que no alcanzó a
                // guardarse, se nota al releerlo. De que quede guardado se encarga [settle] mientras pasa el siguiente.
                if (total - safe >= NOTE_STEP) {
                    onSafe(total)
                    safe = total
                }
            }
        }
    }

    override fun settle(path: String) {
        RandomAccessFile(f(path), "rw").use { it.fd.sync() }
    }

    override val waitsForDisk: Boolean get() = true

    override fun settleRest() {
        runCatching {
            val p = ProcessBuilder("sync").redirectErrorStream(true).start()
            if (!p.waitFor(REST_SECONDS, TimeUnit.SECONDS)) p.destroy()
        }
    }

    override fun mkdirs(path: String) {
        val file = f(path)
        if (file.exists()) {
            if (!file.isDirectory) throw UserError("Ya existe un archivo llamado “${file.name}”")
            return
        }
        if (!file.mkdirs()) throw UserError("No se pudo crear la carpeta “${file.name}”")
    }

    override fun createFile(path: String) {
        val file = f(path)
        if (file.exists()) throw UserError("Ya existe “${file.name}”")
        file.parentFile?.mkdirs()
        if (!file.createNewFile()) throw UserError("No se pudo crear “${file.name}”")
    }

    override fun delete(path: String) {
        val file = f(path)
        if (!file.exists()) return
        if (!file.deleteRecursively()) {
            throw UserError("No se pudo borrar “${file.name}” del todo (puede estar protegido)")
        }
    }

    override fun rename(path: String, newName: String) {
        val file = f(path)
        val target = File(file.parentFile, newName)
        if (target.exists()) throw UserError("Ya existe “$newName” en esta carpeta")
        if (!file.renameTo(target)) throw UserError("No se pudo renombrar “${file.name}”")
    }

    override fun moveWithin(from: String, to: String): Boolean {
        val src = f(from)
        val dst = f(to)
        if (dst.exists()) return false
        dst.parentFile?.mkdirs()
        return src.renameTo(dst)
    }

    override fun freeSpace(): Long = runCatching { File(rootPath).usableSpace }.getOrDefault(-1)

    override fun totalSpace(): Long = runCatching { File(rootPath).totalSpace }.getOrDefault(-1)

    private companion object {
        /** Cada cuánto se anota por dónde va. */
        const val NOTE_STEP = 64L shl 20
        const val REST_SECONDS = 120L
    }
}
