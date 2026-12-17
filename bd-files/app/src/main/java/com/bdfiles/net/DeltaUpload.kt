package com.bdfiles.net

import com.bdfiles.core.UserError
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.InputStream
import java.util.zip.Adler32
import java.util.zip.CRC32

/**
 * Reemplazar un archivo grande en la consola mandando solo lo que cambió (necesita FTP 360 V2.0).
 *
 * 1. La consola lee su copia y da las sumas (CRC32 + Adler-32) de cada trozo de 64 KB.
 * 2. El móvil calcula lo mismo con su archivo.
 * 3. Solo se suben los trozos distintos, cada tramo seguido en su sitio (SITE ESCRIBIR), y se recorta si el nuevo es
 *    más corto.
 * 4. Se vuelven a pedir las sumas de lo escrito para comprobar que quedó igual que en el móvil.
 *
 * Si se corta a mitad, basta con repetirlo: vuelve a comparar y manda lo que falte.
 *
 * Al terminar bien se guardan las sumas de lo que quedó en la consola ([memory]). La próxima vez, si el archivo de la
 * consola tiene el mismo tamaño y fecha y 16 trozos al azar coinciden, no hace falta que la consola lo lea entero.
 */
object DeltaUpload {
    const val PIECE = 64 * 1024

    enum class Phase { REMOTE, LOCAL, SENDING, CHECKING }

    class Stats(val sentBytes: Long, val changedPieces: Int, val totalPieces: Int, val runs: Int, val remembered: Boolean = false)

    /** Lo que BD Files sabe que quedó en la consola la última vez: así no hace falta que la consola lea todo otra vez. */
    private class Memory(val size: Long, val date: String, val piece: Int, val sums: ByteArray)

    private fun readMemory(f: File?): Memory? = runCatching {
        if (f == null || !f.exists()) return null
        DataInputStream(f.inputStream().buffered()).use { d ->
            if (d.readInt() != 0x42445331) return null  // "BDS1"
            val size = d.readLong()
            val date = d.readUTF()
            val piece = d.readInt()
            val n = d.readInt()
            val sums = ByteArray(n)
            d.readFully(sums)
            Memory(size, date, piece, sums)
        }
    }.getOrNull()

    private fun writeMemory(f: File?, m: Memory) {
        if (f == null) return
        runCatching {
            f.parentFile?.mkdirs()
            val tmp = File(f.parentFile, f.name + ".tmp")
            DataOutputStream(tmp.outputStream().buffered()).use { d ->
                d.writeInt(0x42445331); d.writeLong(m.size); d.writeUTF(m.date); d.writeInt(m.piece)
                d.writeInt(m.sums.size); d.write(m.sums)
            }
            if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
        }
    }

    /**
     * ¿Sigue la consola con lo que BD Files mandó la última vez? Mismo tamaño, misma fecha y 16 trozos sueltos
     * (el primero, el último y otros al azar) con las mismas sumas.
     */
    private fun stillThere(client: FtpClient, path: String, m: Memory, size: Long, date: String?, piece: Int): Boolean {
        if (date == null || m.size != size || m.date != date || m.piece != piece) return false
        val pieces = m.sums.size / 8
        if (pieces.toLong() != (size + piece - 1) / piece) return false
        if (pieces == 0) return true
        val pick = sortedSetOf(0, pieces - 1)
        val rnd = java.util.Random()
        while (pick.size < minOf(16, pieces)) pick.add(rnd.nextInt(pieces))
        for (i in pick) {
            val got = client.pieceSums(path, piece, i.toLong(), 1) ?: return false
            if (!same(got, 0, m.sums, i)) return false
        }
        return true
    }

    /** Las mismas sumas que da FTP 360: por cada trozo, CRC32 y Adler-32 en big-endian. */
    fun localSums(input: InputStream, piece: Int, onBytes: (Long) -> Unit = {}, checkCancelled: () -> Unit = {}): Pair<ByteArray, Long> {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(piece)
        var total = 0L
        val crc = CRC32()
        val adler = Adler32()
        while (true) {
            checkCancelled()
            var got = 0
            while (got < piece) {
                val n = input.read(buf, got, piece - got)
                if (n < 0) break
                got += n
            }
            if (got == 0) break
            crc.reset(); crc.update(buf, 0, got)
            adler.reset(); adler.update(buf, 0, got)
            putBe32(out, crc.value)
            putBe32(out, adler.value)
            total += got
            onBytes(total)
            if (got < piece) break
        }
        return out.toByteArray() to total
    }

    private fun putBe32(out: java.io.ByteArrayOutputStream, v: Long) {
        out.write((v ushr 24).toInt()); out.write((v ushr 16).toInt()); out.write((v ushr 8).toInt()); out.write(v.toInt())
    }

    private fun same(a: ByteArray, ai: Int, b: ByteArray, bi: Int): Boolean {
        if ((ai + 1) * 8 > a.size || (bi + 1) * 8 > b.size) return false
        for (k in 0 until 8) if (a[ai * 8 + k] != b[bi * 8 + k]) return false
        return true
    }

    /** Tramos (inicio, largo) del archivo nuevo cuyos trozos no coinciden con los del servidor. */
    fun changedRuns(local: ByteArray, remote: ByteArray, localSize: Long, piece: Int): List<Pair<Long, Long>> {
        val runs = ArrayList<Pair<Long, Long>>()
        val pieces = local.size / 8
        var i = 0
        while (i < pieces) {
            if (same(local, i, remote, i)) { i++; continue }
            val first = i
            while (i < pieces && !same(local, i, remote, i)) i++
            val start = first.toLong() * piece
            val end = minOf(localSize, i.toLong() * piece)
            runs.add(start to end - start)
        }
        return runs
    }

    private fun skipFully(input: InputStream, count: Long) {
        var left = count
        val buf = ByteArray(64 * 1024)
        while (left > 0) {
            val s = input.skip(left)
            if (s > 0) { left -= s; continue }
            val n = input.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
            if (n < 0) throw UserError("El archivo del móvil se acabó antes de tiempo")
            left -= n
        }
    }

    /**
     * Devuelve null si no se puede hacer así (el archivo no está en el servidor o el servidor no es FTP 360 V2.0):
     * entonces hay que subirlo entero como siempre.
     */
    fun run(
        client: FtpClient,
        path: String,
        size: Long,
        open: () -> InputStream,
        report: (Phase, Long, Long) -> Unit = { _, _, _ -> },
        checkCancelled: () -> Unit = {},
        piece: Int = PIECE,
        memory: File? = null,
    ): Stats? {
        val remoteSize = client.sizeOf(path) ?: return null
        val date = client.mdtm(path)
        val known = readMemory(memory)
        report(Phase.REMOTE, 0, remoteSize)
        val remembered = known != null && stillThere(client, path, known, remoteSize, date, piece)
        val remote = if (remembered) known!!.sums else client.pieceSums(path, piece, 0, 0) { b ->
            checkCancelled()
            report(Phase.REMOTE, minOf(remoteSize, b / 8 * piece), remoteSize)
        } ?: return null
        if (remote.size / 8L != (remoteSize + piece - 1) / piece) {
            throw UserError("La consola dio ${remote.size / 8} sumas para un archivo de $remoteSize bytes; no se tocó nada.")
        }

        val (local, localTotal) = open().use { localSums(it, piece, { b -> report(Phase.LOCAL, b, size) }, checkCancelled) }
        if (localTotal != size) throw UserError("El archivo del móvil cambió mientras se leía; no se tocó nada.")

        val runs = changedRuns(local, remote, size, piece)
        val toSend = runs.sumOf { it.second }
        var sent = 0L
        // Mientras se escribe, lo recordado deja de valer: si se corta, la próxima vez se revisa todo.
        if (runs.isNotEmpty() || remoteSize > size) memory?.delete()
        if (runs.isNotEmpty()) {
            open().use { input ->
                var pos = 0L
                for ((start, len) in runs) {
                    checkCancelled()
                    skipFully(input, start - pos)
                    val base = sent
                    client.writeAt(path, start, input, len) { n ->
                        checkCancelled()
                        report(Phase.SENDING, base + n, toSend)
                    }
                    sent += len
                    pos = start + len
                }
            }
        }
        if (remoteSize > size) client.truncate(path, size)

        // Comprobación: lo escrito tiene que dar las mismas sumas que el archivo del móvil.
        report(Phase.CHECKING, 0, toSend)
        val finalSize = client.sizeOf(path)
        if (finalSize != null && finalSize != size) {
            throw UserError("En la consola quedó con $finalSize bytes y debía tener $size. Repite el envío.")
        }
        val toCheck = if (runs.size > 64) listOf(runs.first().first to runs.last().first + runs.last().second - runs.first().first) else runs
        var checked = 0L
        for ((start, len) in toCheck) {
            checkCancelled()
            val first = start / piece
            val count = (start + len + piece - 1) / piece - first
            val got = client.pieceSums(path, piece, first, count)
                ?: throw UserError("La consola dejó de dar sumas a mitad de la comprobación")
            for (k in 0 until count.toInt()) {
                if (!same(got, k, local, (first + k).toInt())) {
                    throw UserError(
                        "Lo escrito en la consola no coincide (trozo ${first + k}). Repite el envío: solo manda lo que falte.",
                    )
                }
            }
            checked += len
            report(Phase.CHECKING, checked, toSend)
        }
        client.mdtm(path)?.let { writeMemory(memory, Memory(size, it, piece, local)) }
        return Stats(sent, runs.sumOf { ((it.second + piece - 1) / piece).toInt() }, local.size / 8, runs.size, remembered)
    }
}
