package com.libertyv.core.rpf

import com.libertyv.core.ConsolePlatform
import com.libertyv.core.compression.XMemCompressOutputStream
import com.libertyv.core.io.DataSource
import java.io.ByteArrayOutputStream
import java.io.FilterOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.ArrayDeque
import java.util.IdentityHashMap
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream

class SaveProgress(val currentName: String, val doneBytes: Long, val totalBytes: Long)

/**
 * Escribe un RPF7 completo, igual que LibertyV:
 * - Los archivos que no han cambiado se copian byte a byte (sin recomprimir).
 * - Los importados se comprimen (Deflate en PS3, LZX/XMemCompress en Xbox 360) y,
 *   si van comprimidos, se cifran con AES. Los scripts (.xsc/.csc) siempre van cifrados.
 * - Los hijos de cada carpeta se guardan en orden ordinal; la tabla de entradas va en anchura.
 * - Cada archivo empieza en un múltiplo de 512 bytes.
 */
object Rpf7Writer {
    private const val DIRECTORY_MARK = 0x7FFFFF
    private const val MAX_24 = 0xFFFFFF

    private class Info(var f1: Int = 0, var f2: Int = 0, var f3: Int = 0, var f4: Int = 0, var f5: Int = 0, var f6: Int = 0)

    /**
     * Guardado rápido: escribe cada archivo cambiado encima de su hueco original y rellena de ceros lo que sobra.
     * No toca la tabla del RPF ni ningún otro dato. [plan] sale de [Rpf7Archive.inPlacePlan].
     */
    fun writeInPlace(plan: List<Rpf7Archive.InPlaceChange>, channel: FileChannel, onProgress: (SaveProgress) -> Unit = {}) {
        val total = plan.sumOf { it.original.storedSize }
        var done = 0L
        val buf = ByteArray(1 shl 20)
        for (c in plan) {
            var pos = 0L
            val start = c.original.offset
            while (pos < c.original.storedSize) {
                val want = minOf(buf.size.toLong(), c.original.storedSize - pos).toInt()
                var got = 0
                if (pos < c.data.size) {
                    got = c.data.read(pos, buf, 0, minOf(want.toLong(), c.data.size - pos).toInt()).coerceAtLeast(0)
                }
                if (got < want) java.util.Arrays.fill(buf, got, want, 0)
                val bb = java.nio.ByteBuffer.wrap(buf, 0, want)
                var at = start + pos
                while (bb.hasRemaining()) at += channel.write(bb, at)
                pos += want
                done += want
                onProgress(SaveProgress(c.original.name, done, total))
            }
        }
        channel.force(false)
    }

    /** Orden de las entradas, tabla de nombres y campos de cada entrada: lo que va en la tabla del RPF. */
    private class Layout(
        val list: List<RpfEntry>,
        val bfs: List<RpfEntry>,
        val info: IdentityHashMap<RpfEntry, Info>,
        val shift: Int,
        val names: ByteArray,
    ) {
        val tocLength: Long get() = 16L * bfs.size + names.size
    }

    private fun layout(root: RpfDirectory): Layout {
        // Orden de los datos y de los nombres: preorden (como LibertyV).
        val list = ArrayList<RpfEntry>()
        fun pre(e: RpfEntry) {
            list.add(e)
            if (e is RpfDirectory) e.ordinalChildren.forEach { pre(it) }
        }
        pre(root)

        // Orden de la tabla: en anchura; los hijos de cada carpeta quedan seguidos.
        val bfs = ArrayList<RpfEntry>()
        val firstChild = IdentityHashMap<RpfEntry, Int>()
        val queue = ArrayDeque<RpfEntry>()
        queue.add(root)
        var next = 1
        while (queue.isNotEmpty()) {
            val e = queue.removeFirst()
            bfs.add(e)
            if (e is RpfDirectory) {
                val kids = e.ordinalChildren
                firstChild[e] = next
                next += kids.size
                queue.addAll(kids)
            }
        }

        val info = IdentityHashMap<RpfEntry, Info>()
        list.forEach { info[it] = Info(f1 = if (it is RpfResource) 1 else 0) }

        // Nombres.
        val totalNameLen = list.sumOf { it.name.length }
        var shift = -1
        for (i in 0 until 8) {
            if (totalNameLen.toLong() + list.size.toLong() * (i + 1) < (1L shl (16 + i))) {
                shift = i
                break
            }
        }
        if (shift < 0) throw RpfException("Demasiados archivos o nombres demasiado largos para un RPF")
        val names = ByteArrayOutputStream()
        val nameOffsets = HashMap<String, Int>()
        for (e in list) {
            val off = nameOffsets.getOrPut(e.name) {
                val o = names.size()
                names.write(e.name.toByteArray(Charsets.ISO_8859_1))
                names.write(0)
                while (names.size() % (1 shl shift) != 0) names.write(0)
                o
            }
            info[e]!!.f4 = off ushr shift
        }
        while (names.size() % 16 != 0) names.write(0)
        val namesBytes = names.toByteArray()
        if (namesBytes.size > 0xFFFFFFF) throw RpfException("La tabla de nombres es demasiado grande")

        for (e in list) if (e is RpfDirectory) {
            val inf = info[e]!!
            inf.f2 = DIRECTORY_MARK
            inf.f3 = 0
            inf.f5 = firstChild[e]!!
            inf.f6 = e.ordinalChildren.size
        }
        return Layout(list, bfs, info, shift, namesBytes)
    }

    /** Campos de la tabla para un archivo guardado en [start] que ocupa [stored] bytes. */
    private fun fillFile(inf: Info, e: RpfFileEntry, start: Long, stored: Long) {
        if ((start ushr 9) >= DIRECTORY_MARK) throw RpfException("El RPF sería demasiado grande (más de 4 GB)")
        inf.f2 = (start ushr 9).toInt()
        when (e) {
            is RpfResource -> {
                if (stored >= MAX_24) throw RpfException("“${e.path}” comprimido ocupa demasiado (máx. 16 MB)")
                inf.f3 = stored.toInt()
                inf.f5 = e.systemFlag
                inf.f6 = e.graphicsFlag
            }
            is RpfRegularFile -> {
                if (e.isCompressed) {
                    if (stored > MAX_24) throw RpfException("“${e.path}” comprimido ocupa demasiado (máx. 16 MB)")
                    if (stored == 0L) throw RpfException("“${e.path}”: datos comprimidos vacíos")
                    inf.f3 = stored.toInt()
                    inf.f5 = e.uncompressedSize.toInt()
                    inf.f6 = if (e.isEncrypted) 1 else 0
                } else {
                    if (stored > 0xFFFFFFFFL) throw RpfException("“${e.path}” es demasiado grande")
                    inf.f3 = 0
                    inf.f5 = stored.toInt()
                    inf.f6 = if (e.isEncrypted) 1 else 0
                }
            }
        }
    }

    /** Cabecera (16 bytes) y tabla cifrada, en [channel] desde el principio. */
    private fun writeToc(archive: Rpf7Archive, l: Layout, channel: FileChannel) {
        val toc = ByteArray(l.tocLength.toInt())
        l.bfs.forEachIndexed { i, e ->
            val inf = l.info[e]!!
            val o = i * 16
            val f12 = ((inf.f1 and 1) shl 23) or (inf.f2 and 0x7FFFFF)
            toc[o] = (f12 ushr 16).toByte(); toc[o + 1] = (f12 ushr 8).toByte(); toc[o + 2] = f12.toByte()
            toc[o + 3] = (inf.f3 ushr 16).toByte(); toc[o + 4] = (inf.f3 ushr 8).toByte(); toc[o + 5] = inf.f3.toByte()
            toc[o + 6] = (inf.f4 ushr 8).toByte(); toc[o + 7] = inf.f4.toByte()
            putBe32(toc, o + 8, inf.f5)
            putBe32(toc, o + 12, inf.f6)
        }
        l.names.copyInto(toc, 16 * l.bfs.size)
        val rounds = if ((archive.headerFlag ushr 28) == 15) 16 else 1
        archive.aes.encryptInPlace(toc, 0, toc.size, rounds)

        val header = ByteArray(16)
        "RPF7".toByteArray(Charsets.ISO_8859_1).copyInto(header)
        putBe32(header, 4, l.bfs.size)
        putBe32(header, 8, (archive.platform.platformBit shl 31) or ((l.shift and 7) shl 28) or l.names.size)
        putBe32(header, 12, archive.headerFlag)

        channel.write(ByteBuffer.wrap(header), 0)
        var at = 16L
        val bb = ByteBuffer.wrap(toc)
        while (bb.hasRemaining()) at += channel.write(bb, at)
    }

    /** Escribe el RPF en [channel] (se vacía antes). [onProgress] puede lanzar para cancelar. */
    fun write(archive: Rpf7Archive, channel: FileChannel, onProgress: (SaveProgress) -> Unit = {}) {
        val l = layout(archive.root)
        val files = l.list.filterIsInstance<RpfFileEntry>()
        val totalBytes = files.sumOf { it.size }
        var doneBytes = 0L
        val headerLen = 16L + l.tocLength
        channel.truncate(0)
        val out = PositionedOutputStream(channel, align512(headerLen))
        out.padTo(align512(headerLen))

        for (e in files) {
            val start = out.position
            if ((start ushr 9) >= DIRECTORY_MARK) throw RpfException("El RPF sería demasiado grande (más de 4 GB)")
            val base = doneBytes
            onProgress(SaveProgress(e.path, base, totalBytes))
            writeEntryData(archive, e, NonClosingOutputStream(out)) { n ->
                onProgress(SaveProgress(e.path, base + n, totalBytes))
            }
            val stored = out.position - start
            out.padTo(align512(out.position))
            doneBytes = base + e.size
            fillFile(l.info[e]!!, e, start, stored)
        }
        out.flush()
        val end = out.position
        writeToc(archive, l, channel)
        channel.truncate(end)
        channel.force(false)
        onProgress(SaveProgress("", totalBytes, totalBytes))
    }

    /** Lo que hizo [writeStable], para contárselo al usuario. */
    class StableReport(val writtenFiles: Int, val writtenBytes: Long, val inPlace: Int, val atEnd: Int, val newLength: Long)

    /**
     * Guardar sin mover nada: [channel] tiene que ser el mismo archivo que [archive] (o una copia exacta).
     * - Lo que no cambió se queda donde estaba, byte a byte.
     * - Lo cambiado o nuevo va en el hueco de su original si cabe (o si era lo último del archivo, que puede crecer);
     *   si no, al final.
     * - Si la tabla nueva no cabe antes del primer archivo, esos primeros archivos se mudan al final.
     * Así el archivo cambia solo en unos pocos sitios, y mandar a la consola «solo lo que cambió» es poquito.
     */
    fun writeStable(archive: Rpf7Archive, channel: FileChannel, onProgress: (SaveProgress) -> Unit = {}): StableReport {
        val l = layout(archive.root)
        val files = l.list.filterIsInstance<RpfFileEntry>()
        val dataMin = align512(16L + l.tocLength)
        val oldLength = channel.size()

        // Dónde empiezan los datos que había: sirve para saber cuánto cabe en cada hueco.
        val origOf = IdentityHashMap<RpfFileEntry, RpfFileEntry?>()
        val starts = java.util.TreeSet<Long>()
        for (e in files) {
            val o = if (e.imported == null && e.offset > 0) e else archive.originalOf(e)?.takeIf { it.offset > 0 }
            origOf[e] = o
            if (o != null && o.storedSize > 0) starts.add(o.offset)
        }
        var lastDataEnd = 0L
        for (e in files) origOf[e]?.let { lastDataEnd = maxOf(lastDataEnd, it.offset + it.storedSize) }

        class Piece(val e: RpfFileEntry, val size: Long, val write: (Long) -> Unit)

        fun streamTo(input: InputStream, at: Long): Long {
            val buf = ByteArray(1 shl 20)
            var pos = at
            input.use {
                while (true) {
                    val n = it.read(buf)
                    if (n < 0) break
                    val bb = ByteBuffer.wrap(buf, 0, n)
                    while (bb.hasRemaining()) pos += channel.write(bb, pos)
                }
            }
            return pos - at
        }

        // Primero se preparan los datos (antes de escribir nada, porque algunos se leen del propio archivo).
        val pieces = ArrayList<Piece>()
        for (e in files) {
            val unchanged = e.imported == null
            if (unchanged && (e.storedSize == 0L || e.offset >= dataMin)) {
                fillFile(l.info[e]!!, e, e.offset, e.storedSize)
                continue
            }
            if (unchanged) {
                // Está donde ahora va la tabla: se muda tal cual al final (la tabla se escribe de última, así que
                // todavía se puede leer de su sitio).
                pieces.add(Piece(e, e.storedSize) { at -> streamTo(archive.source.slice(e.offset, e.storedSize).openStream(), at) })
                continue
            }
            val data = e.imported!!
            if (e is RpfRegularFile && !e.isCompressed) {
                pieces.add(Piece(e, data.size) { at ->
                    val n = streamTo(data.openStream(), at)
                    if (n != data.size) throw RpfException("“${e.path}”: se escribieron $n bytes de ${data.size}")
                })
            } else {
                val buf = ByteArrayOutputStream()
                writeEntryData(archive, e, buf, null)
                val bytes = buf.toByteArray()
                pieces.add(Piece(e, bytes.size.toLong()) { at -> streamTo(bytes.inputStream(), at) })
            }
        }

        // Sitio de cada uno: en su hueco si cabe; si no, al final.
        val placed = IdentityHashMap<Piece, Long>()
        var end = align512(maxOf(oldLength, lastDataEnd))
        for (p in pieces) {
            val o = origOf[p.e] ?: continue
            if (p.e.imported == null || o.offset < dataMin) continue
            val next = starts.higher(o.offset)
            val isLast = next == null && o.offset + o.storedSize >= lastDataEnd
            val room = if (next != null) next - o.offset else if (isLast) Long.MAX_VALUE else o.storedSize
            if (p.size <= room) {
                placed[p] = o.offset
                if (isLast) end = maxOf(end, align512(o.offset + p.size))
            }
        }
        var inPlace = placed.size
        for (p in pieces) {
            if (placed.containsKey(p)) continue
            placed[p] = end
            end = align512(end + p.size)
        }

        // Escribir: primero lo que se muda o va al final, luego lo que va en su hueco, y la tabla de última.
        val total = pieces.sumOf { it.size }
        var done = 0L
        val ordered = pieces.sortedBy { if (origOf[it.e]?.offset == placed[it]) 1 else 0 }
        for (p in ordered) {
            val at = placed[p]!!
            onProgress(SaveProgress(p.e.path, done, total))
            p.write(at)
            fillFile(l.info[p.e]!!, p.e, at, p.size)
            done += p.size
        }
        // Que el archivo termine en múltiplo de 512, como los de Rockstar.
        val finalLength = maxOf(oldLength, end)
        if (channel.size() < finalLength) {
            val zeros = ByteBuffer.wrap(ByteArray((finalLength - channel.size()).toInt()))
            var at = channel.size()
            while (zeros.hasRemaining()) at += channel.write(zeros, at)
        }
        writeToc(archive, l, channel)
        channel.force(false)
        onProgress(SaveProgress("", total, total))
        if (inPlace > pieces.size) inPlace = pieces.size
        return StableReport(pieces.size, total, inPlace, pieces.size - inPlace, finalLength)
    }

    /** Bytes de un archivo tal como van dentro del RPF. */
    internal fun writeEntryData(archive: Rpf7Archive, e: RpfFileEntry, out: OutputStream, progress: ((Long) -> Unit)?) {
        val imported = e.imported
        if (imported == null) {
            // Sin cambios: copia exacta.
            archive.source.slice(e.offset, e.storedSize).openStream().use { copy(it, out, progress) }
            return
        }
        when (e) {
            is RpfRegularFile -> {
                if (!e.isCompressed) {
                    imported.openStream().use { copy(it, out, progress) }
                } else {
                    val sink = NonClosingOutputStream(out)
                    val enc = if (e.isEncrypted) archive.aes.encryptingStream(sink) else sink
                    compressing(archive.platform, enc).use { c -> imported.openStream().use { copy(it, c, progress) } }
                }
            }
            is RpfResource -> {
                // Los 16 bytes internos de un recurso oficial no son ceros (parecen aleatorios). LibertyV los pone a cero;
                // aquí se conservan los del recurso original si existe, por si el juego los comprueba.
                val src = if (e.offset > 0) e else archive.originalOf(e)
                val header = if (src != null && src.storedSize >= 16 && src.offset > 0) {
                    runCatching { archive.source.readFully(src.offset, 16) }.getOrNull()
                } else null
                out.write(header ?: ByteArray(16))
                val sink = NonClosingOutputStream(out)
                val enc = if (e.isEncrypted) archive.aes.encryptingStream(sink) else sink
                compressing(archive.platform, enc).use { c -> imported.openStream().use { copy(it, c, progress) } }
            }
        }
    }

    fun compressing(platform: ConsolePlatform, out: OutputStream): OutputStream = when (platform) {
        ConsolePlatform.PS3 -> object : DeflaterOutputStream(out, Deflater(Deflater.BEST_COMPRESSION, true), 64 * 1024) {
            override fun close() {
                try {
                    super.close()
                } finally {
                    def.end()
                }
            }
        }
        ConsolePlatform.XBOX360 -> XMemCompressOutputStream(out)
    }

    private fun copy(input: InputStream, out: OutputStream, progress: ((Long) -> Unit)?) {
        val buf = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            total += n
            progress?.invoke(total)
        }
    }

    private fun align512(p: Long) = (p + 511) / 512 * 512

    /**
     * Comprueba un RPF recién escrito: misma estructura que el modelo y, para los archivos
     * importados, mismo contenido (CRC32) tras descomprimir y descifrar.
     * Devuelve la lista de problemas (vacía = todo bien).
     */
    fun verify(
        model: Rpf7Archive,
        written: DataSource,
        key: ByteArray,
        onProgress: (SaveProgress) -> Unit = {},
    ): List<String> {
        val problems = ArrayList<String>()
        val check = Rpf7Archive.open(written, model.platform, key, model.name)
        val files = model.root.allFiles()
        val toCheck = files.filter { it.isImported }
        val total = toCheck.sumOf { it.size }
        var done = 0L
        fun walk(a: RpfDirectory, b: RpfDirectory) {
            if (a.children.size != b.children.size) problems.add("“${a.path}”: número de elementos distinto")
            for (c in a.children) {
                val other = b.get(c.name)
                if (other == null) {
                    problems.add("Falta “${c.path}”")
                    continue
                }
                when (c) {
                    is RpfDirectory -> if (other is RpfDirectory) walk(c, other) else problems.add("“${c.path}” cambió de tipo")
                    is RpfFileEntry -> {
                        if (other !is RpfFileEntry || other.javaClass != c.javaClass) {
                            problems.add("“${c.path}” cambió de tipo")
                        } else if (other.size != c.size) {
                            problems.add("“${c.path}”: tamaño distinto")
                        } else if (c.isImported) {
                            val base = done
                            val crcA = crc(model.openContent(c)) {}
                            val crcB = crc(check.openContent(other)) { n -> onProgress(SaveProgress(c.path, base + n, total)) }
                            if (crcA != crcB) problems.add("“${c.path}”: el contenido no coincide al leerlo de nuevo")
                            done = base + c.size
                        }
                    }
                }
            }
        }
        walk(model.root, check.root)
        return problems
    }

    private fun crc(input: InputStream, progress: (Long) -> Unit): Long = input.use {
        val c = CRC32()
        val buf = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = it.read(buf)
            if (n < 0) break
            c.update(buf, 0, n)
            total += n
            progress(total)
        }
        c.value
    }
}

/** Escribe en un FileChannel a partir de una posición, con búfer. */
private class PositionedOutputStream(private val channel: FileChannel, start: Long) : OutputStream() {
    private val buf = ByteBuffer.allocate(1 shl 20)
    var position: Long = start
        private set
    private var flushedPos = start

    override fun write(b: Int) {
        if (!buf.hasRemaining()) flush()
        buf.put(b.toByte())
        position++
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        var o = off
        var l = len
        while (l > 0) {
            if (!buf.hasRemaining()) flush()
            val n = minOf(l, buf.remaining())
            buf.put(b, o, n)
            o += n
            l -= n
            position += n
        }
    }

    fun padTo(target: Long) {
        while (position < target) {
            val n = minOf(target - position, 4096L).toInt()
            write(ByteArray(n))
        }
    }

    override fun flush() {
        buf.flip()
        while (buf.hasRemaining()) flushedPos += channel.write(buf, flushedPos)
        buf.clear()
    }
}

private class NonClosingOutputStream(out: OutputStream) : FilterOutputStream(out) {
    override fun write(b: ByteArray, off: Int, len: Int) = out.write(b, off, len)
    override fun close() = out.flush()
}
