package com.bdfiles.core

import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.util.Calendar
import java.util.Collections
import java.util.zip.CRC32
import java.util.zip.Deflater

/*
 * Cambiar un ZIP sin volver a escribirlo entero.
 *
 * Un ZIP es una fila de archivos comprimidos y, al final, una lista de lo que hay. Para meter algo basta con escribirlo
 * donde empieza la lista y poner la lista otra vez detrás. Si se cancela, se recorta por donde estaba y se devuelve la
 * lista de antes: un ZIP de 32 GB no necesita otros 32 GB libres para que le entre una foto.
 */

private const val U32 = 0xFFFFFFFFL
private const val BIG = 0xF0000000L
private const val COPY = 1 shl 20

private fun ByteArray.u16(o: Int) = (this[o].toInt() and 255) or ((this[o + 1].toInt() and 255) shl 8)
private fun ByteArray.u32(o: Int) = u16(o).toLong() or (u16(o + 2).toLong() shl 16)
private fun ByteArray.u64(o: Int) = u32(o) or (u32(o + 4) shl 32)

/** Para escribir números al revés, como los guarda el ZIP. */
private class Le(size: Int = 64) {
    private val out = java.io.ByteArrayOutputStream(size)
    fun n(v: Long, bytes: Int) = apply { for (i in 0 until bytes) out.write((v shr (8 * i)).toInt()) }
    fun n(v: Int, bytes: Int) = n(v.toLong(), bytes)
    fun b(v: ByteArray) = apply { out.write(v, 0, v.size) }
    fun done(): ByteArray = out.toByteArray()
}

/** Quita de [extra] los campos con número [id]. */
private fun without(extra: ByteArray, id: Int): ByteArray {
    val out = Le(extra.size)
    var p = 0
    while (p + 4 <= extra.size) {
        val end = p + 4 + extra.u16(p + 2)
        if (end > extra.size) break
        if (extra.u16(p) != id) out.b(extra.copyOfRange(p, end))
        p = end
    }
    return out.done()
}

/** Un archivo de la lista, con sus datos tal como están guardados. */
internal class ZipItem(private val raw: ByteArray) {
    val flags = raw.u16(8)
    val method = raw.u16(10)
    private val time = raw.u32(12)
    val crc = raw.u32(16)
    val packed: Long
    val size: Long
    val offset: Long
    val name: String
    private val nameBytes: ByteArray
    private val extra: ByteArray
    private val comment: ByteArray
    val isDir: Boolean get() = name.endsWith("/")
    val path: String get() = name.trimEnd('/')

    init {
        val n = raw.u16(28); val m = raw.u16(30); val k = raw.u16(32)
        nameBytes = raw.copyOfRange(46, 46 + n)
        extra = raw.copyOfRange(46 + n, 46 + n + m)
        comment = raw.copyOfRange(46 + n + m, 46 + n + m + k)
        name = String(nameBytes, Charsets.UTF_8)
        var c = raw.u32(20); var s = raw.u32(24); var o = raw.u32(42)
        var p = 0
        while (p + 4 <= extra.size) {
            val len = extra.u16(p + 2)
            if (extra.u16(p) == 1 && p + 4 + len <= extra.size) {
                var q = p + 4
                fun next(): Long { if (q + 8 > p + 4 + len) throw IOException("lista dañada"); return extra.u64(q).also { q += 8 } }
                if (s == U32) s = next()
                if (c == U32) c = next()
                if (o == U32) o = next()
            }
            p += 4 + len
        }
        packed = c; size = s; offset = o
    }

    /** Su renglón de la lista: el mismo si nada cambió, o rehecho si se movió o cambió de nombre. */
    fun row(at: Long = offset, newName: String? = null): ByteArray {
        if (at == offset && newName == null) return raw
        val nm = newName?.toByteArray(Charsets.UTF_8) ?: nameBytes
        // El nombre en otro alfabeto (0x7075) ya no valdría si el archivo se llama distinto.
        var ex = without(extra, 1)
        if (newName != null) ex = without(ex, 0x7075)
        return zipRow(raw.u16(4), raw.u16(6), if (newName != null) flags or 0x800 else flags, method, time, crc, packed, size, nm, ex,
            comment, raw.u16(36), raw.u32(38), at)
    }

    companion object {
        fun lengthAt(cd: ByteArray, p: Int) = 46 + cd.u16(p + 28) + cd.u16(p + 30) + cd.u16(p + 32)
    }
}

private fun zipRow(
    madeBy: Int, needs: Int, flags: Int, method: Int, time: Long, crc: Long, packed: Long, size: Long,
    name: ByteArray, extra: ByteArray, comment: ByteArray, internal: Int, external: Long, offset: Long,
): ByteArray {
    val big = Le()
    if (size >= U32) big.n(size, 8)
    if (packed >= U32) big.n(packed, 8)
    if (offset >= U32) big.n(offset, 8)
    val b = big.done()
    val ex = if (b.isEmpty()) extra else Le().n(1, 2).n(b.size, 2).b(b).b(extra).done()
    return Le(46 + name.size + ex.size).n(0x02014b50, 4).n(madeBy, 2).n(if (b.isEmpty()) needs else maxOf(needs, 45), 2)
        .n(flags, 2).n(method, 2).n(time, 4).n(crc, 4).n(minOf(packed, U32), 4).n(minOf(size, U32), 4)
        .n(name.size, 2).n(ex.size, 2).n(comment.size, 2).n(0, 2).n(internal, 2).n(external, 4).n(minOf(offset, U32), 4)
        .b(name).b(ex).b(comment).done()
}

/** La lista del final de un ZIP. */
internal class ZipList(val start: Long, val items: List<ZipItem>, val comment: ByteArray) {
    companion object {
        /** null si [raf] no termina en una lista entera y en su sitio. */
        fun read(raf: RandomAccessFile): ZipList? = try { parse(raf) } catch (_: IOException) { null } catch (_: RuntimeException) { null }

        private fun parse(raf: RandomAccessFile): ZipList? {
            val length = raf.length()
            val tail = ByteArray(minOf(length, 65557L + 20 + 56).toInt())
            raf.seek(length - tail.size); raf.readFully(tail)
            var p = tail.size - 22
            while (p >= 0 && !(tail.u32(p) == 0x06054b50L && p + 22 + tail.u16(p + 20) == tail.size)) p--
            if (p < 0) return null
            var count = tail.u16(p + 10).toLong()
            var size = tail.u32(p + 12)
            var start = tail.u32(p + 16)
            var end = length - tail.size + p
            if (tail.u16(p + 4).let { it != 0 && it != 0xFFFF }) return null // partido en varios discos
            if (p >= 20 && tail.u32(p - 20) == 0x07064b50L) {
                end = tail.u64(p - 12)
                val z = ByteArray(56)
                raf.seek(end); raf.readFully(z)
                if (z.u32(0) != 0x06064b50L) return null
                count = z.u64(32); size = z.u64(40); start = z.u64(48)
            }
            if (start + size != end || size > Int.MAX_VALUE - 64) return null
            val cd = ByteArray(size.toInt())
            raf.seek(start); raf.readFully(cd)
            val items = ArrayList<ZipItem>()
            var q = 0
            while (q < cd.size) {
                if (cd.u32(q) != 0x02014b50L) return null
                val n = ZipItem.lengthAt(cd, q)
                items.add(ZipItem(cd.copyOfRange(q, q + n)))
                q += n
            }
            if (items.size.toLong() != count) return null
            return ZipList(start, items, tail.copyOfRange(p + 22, tail.size))
        }

        /** Los bytes del final: la lista de [rows], que empieza en [start], y lo que la cierra. */
        fun bytes(start: Long, rows: List<ByteArray>, comment: ByteArray): ByteArray {
            val size = rows.sumOf { it.size.toLong() }
            if (size > Int.MAX_VALUE - 4096) throw UserError("El ZIP tiene demasiados archivos")
            val out = Le(size.toInt() + 98 + comment.size)
            rows.forEach { out.b(it) }
            val n = rows.size.toLong()
            if (n >= 0xFFFF || size >= U32 || start >= U32) {
                out.n(0x06064b50, 4).n(44L, 8).n(45, 2).n(45, 2).n(0, 4).n(0, 4).n(n, 8).n(n, 8).n(size, 8).n(start, 8)
                out.n(0x07064b50, 4).n(0, 4).n(start + size, 8).n(1, 4)
            }
            return out.n(0x06054b50, 4).n(0, 2).n(0, 2).n(minOf(n, 0xFFFFL), 2).n(minOf(n, 0xFFFFL), 2)
                .n(minOf(size, U32), 4).n(minOf(start, U32), 4).n(comment.size, 2).b(comment).done()
        }
    }
}

/**
 * Las notas para que un ZIP a medio cambiar tenga arreglo: antes de tocarlo se anota desde dónde y qué iba al final. Si el
 * celular se apaga o Android mata la app, al volver se recorta y se pone ese final.
 */
object ZipNotes {
    /** Dónde se guardan; null (en las pruebas) = no se guardan. */
    @Volatile var dir: File? = null
    private val busy = Collections.synchronizedSet(HashSet<String>())

    internal class Note(val zip: File, val key: String, val file: File?)

    private fun keyOf(zip: File) = runCatching { zip.canonicalPath }.getOrDefault(zip.absolutePath)

    /** Aparta [zip] para una sola tarea. */
    internal fun take(zip: File): String {
        val key = keyOf(zip)
        if (!busy.add(key)) throw UserError("Otra tarea está cambiando “${zip.name}”. Espera a que termine.")
        return key
    }

    internal fun free(key: String) { busy.remove(key) }

    /** Lo que hay justo antes de [start]: para saber que sigue siendo el mismo archivo. */
    private fun mark(raf: RandomAccessFile, start: Long): Long {
        val crc = CRC32()
        val buf = ByteArray(4096)
        for (from in listOf(0L, maxOf(0L, start - buf.size))) {
            val n = minOf(buf.size.toLong(), start - from).toInt()
            raf.seek(from); raf.readFully(buf, 0, n); crc.update(buf, 0, n)
        }
        return crc.value
    }

    /** Anota que, si algo falla, [zip] tiene que quedar cortado en [start] y con [tail] al final. */
    internal fun write(zip: File, key: String, raf: RandomAccessFile, start: Long, tail: ByteArray): Note {
        val folder = dir ?: return Note(zip, key, null)
        folder.mkdirs()
        val f = File(folder, "%08x-%d".format(key.hashCode(), System.nanoTime()))
        val tmp = File(folder, f.name + ".x")
        FileOutputStream(tmp).use { o ->
            val d = DataOutputStream(o.buffered())
            d.writeUTF(zip.absolutePath); d.writeLong(start); d.writeLong(mark(raf, start)); d.writeInt(tail.size); d.write(tail)
            d.flush(); o.fd.sync()
        }
        if (!tmp.renameTo(f)) throw UserError("No hay espacio en el celular ni para anotar el cambio")
        return Note(zip, key, f)
    }

    internal fun done(note: Note?) { note?.file?.delete() }

    /** Arregla los ZIP que se quedaron a medias. Devuelve sus nombres. */
    @Synchronized
    fun heal(): List<String> = dir?.listFiles().orEmpty().mapNotNull { f ->
        if (f.name.endsWith(".x")) { f.delete(); null } else runCatching { healOne(f) }.getOrNull()
    }

    private fun healOne(f: File): String? {
        val path: String; val start: Long; val mark: Long; val tail: ByteArray
        try {
            DataInputStream(f.inputStream().buffered()).use { d ->
                path = d.readUTF(); start = d.readLong(); mark = d.readLong()
                tail = ByteArray(d.readInt()); d.readFully(tail)
            }
        } catch (_: IOException) { f.delete(); return null }
        val zip = File(path)
        if (!zip.exists()) return null // la memoria no está puesta: se deja para otra vez
        val key = keyOf(zip)
        if (!busy.add(key)) return null
        try {
            RandomAccessFile(zip, "rw").use { raf ->
                // Si abre bien es que alcanzó a terminar, o que ya es otro archivo: no se toca.
                if (ZipList.read(raf) != null || raf.length() < start || mark(raf, start) != mark) { f.delete(); return null }
                restore(raf, start, tail)
                raf.fd.sync()
            }
            f.delete()
            return zip.name
        } finally { busy.remove(key) }
    }

    internal fun restore(raf: RandomAccessFile, start: Long, tail: ByteArray) {
        raf.setLength(start)
        raf.seek(start)
        raf.write(tail)
    }
}

/** Para deshacer lo último que se metió: el final que tenía el ZIP, y lo que mide ahora. */
class ZipUndo internal constructor(private val zip: File, private val start: Long, private val tail: ByteArray, private val length: Long) {
    fun undo() {
        val key = ZipNotes.take(zip)
        try {
            RandomAccessFile(zip, "rw").use { raf ->
                if (raf.length() != length) return // alguien más lo cambió después
                val note = ZipNotes.write(zip, key, raf, start, tail)
                ZipNotes.restore(raf, start, tail)
                ZipNotes.done(note)
            }
        } finally { ZipNotes.free(key) }
    }
}

/**
 * Mete archivos al final de un ZIP que ya existe. Hasta [commit] nada es definitivo: [close] sin él lo deja como estaba.
 */
internal class ZipAppender(private val zip: File) : Closeable {
    private val key = ZipNotes.take(zip)
    private var raf: RandomAccessFile? = null
    private val list: ZipList
    private val oldTail: ByteArray
    private val note: ZipNotes.Note?
    private val rows = ArrayList<ByteArray>()
    private var at = 0L
    private var finished = false

    val items: List<ZipItem> get() = list.items

    init {
        try {
            val r = RandomAccessFile(zip, "rw").also { raf = it }
            list = ZipList.read(r) ?: throw cannotChange(zip)
            oldTail = ByteArray((r.length() - list.start).toInt())
            r.seek(list.start); r.readFully(oldTail)
            note = ZipNotes.write(zip, key, r, list.start, oldTail)
            at = list.start
            r.seek(at)
        } catch (e: Throwable) {
            runCatching { raf?.close() }
            ZipNotes.free(key)
            throw e
        }
    }

    // ---- el archivo que se está metiendo
    private var name = ByteArray(0)
    private var time = 0L
    private var method = 8
    private var wide = false
    private var dataAt = 0L
    private var read = 0L
    private val crc = CRC32()
    private var deflater: Deflater? = null
    private val out = ByteArray(256 * 1024)

    private fun header(crc: Long, packed: Long, size: Long): ByteArray {
        val h = Le().n(0x04034b50, 4).n(if (wide) 45 else 20, 2).n(0x800, 2).n(method, 2).n(time, 4).n(crc, 4)
        if (!wide) return h.n(packed, 4).n(size, 4).n(name.size, 2).n(0, 2).b(name).done()
        return h.n(U32, 4).n(U32, 4).n(name.size, 2).n(20, 2).b(name).n(1, 2).n(16, 2).n(size, 8).n(packed, 8).done()
    }

    /** Empieza un archivo. [size] = -1 si no se sabe cuánto va a pesar. */
    fun begin(path: String, modified: Long, size: Long) {
        name = path.toByteArray(Charsets.UTF_8)
        if (name.size > 0xFFFF) throw UserError("El nombre es demasiado largo para un ZIP")
        time = dosTime(modified)
        wide = size < 0 || size > BIG
        method = if (path.substringAfterLast('.', "").lowercase() in PACKED) 0 else 8
        deflater = if (method == 8) Deflater(6, true) else null
        crc.reset(); read = 0
        raf!!.write(header(0, 0, 0))
        dataAt = raf!!.filePointer
    }

    fun write(b: ByteArray, off: Int, len: Int) {
        if (len <= 0) return
        crc.update(b, off, len)
        read += len
        val d = deflater ?: return raf!!.write(b, off, len)
        d.setInput(b, off, len)
        while (!d.needsInput()) {
            val n = d.deflate(out)
            if (n > 0) raf!!.write(out, 0, n)
        }
    }

    /** Termina el archivo empezado. Devuelve cuánto se leyó. */
    fun end(): Long {
        val r = raf!!
        deflater?.let { d ->
            d.finish()
            while (!d.finished()) { val n = d.deflate(out); if (n > 0) r.write(out, 0, n) }
            d.end()
        }
        deflater = null
        val end = r.filePointer
        val packed = end - dataAt
        if (!wide && (packed >= U32 || read >= U32)) throw UserError("El archivo resultó más grande de lo que decía")
        r.seek(at); r.write(header(crc.value, packed, read)); r.seek(end)
        rows.add(zipRow(if (wide) 45 else 20, if (wide) 45 else 20, 0x800, method, time, crc.value, packed, read, name,
            ByteArray(0), ByteArray(0), 0, 0, at))
        at = end
        return read
    }

    /** Repite al final un archivo que ya está en el ZIP, con otro nombre y sin descomprimirlo. */
    fun again(item: ZipItem, newName: String, onBytes: (Long) -> Unit) {
        val n = copyRaw(raf!!, item, newName, raf!!, at, onBytes)
        rows.add(item.row(at, newName))
        at += n
        raf!!.seek(at)
    }

    /** Pone la lista nueva: lo de antes menos lo que diga [drop], y lo que se metió. */
    fun commit(drop: (ZipItem) -> Boolean): ZipUndo {
        val tail = ZipList.bytes(at, items.filterNot(drop).map { it.row() } + rows, list.comment)
        val r = raf!!
        r.seek(at); r.write(tail)
        r.setLength(at + tail.size)
        finished = true
        ZipNotes.done(note)
        return ZipUndo(zip, list.start, oldTail, at + tail.size)
    }

    override fun close() {
        val r = raf ?: return
        raf = null
        try {
            deflater?.end()
            if (!finished) {
                // Si ni esto se puede (sacaron la memoria), la nota se queda y se arregla después.
                ZipNotes.restore(r, list.start, oldTail)
                ZipNotes.done(note)
            }
        } finally {
            runCatching { r.close() }
            ZipNotes.free(key)
        }
    }

    private companion object {
        /** Lo que ya viene comprimido se guarda tal cual: apretarlo otra vez solo gasta tiempo. */
        val PACKED = setOf("zip", "7z", "rar", "gz", "bz2", "xz", "apk", "jar", "xapk", "apks", "mp4", "mkv", "webm", "mov", "bik",
            "mp3", "m4a", "ogg", "opus", "wma", "jpg", "jpeg", "png", "webp", "heic")
    }
}

internal fun cannotChange(zip: File) = UserError(
    "“${zip.name}” está dañado, a medias o partido en varios archivos: se puede mirar, pero no cambiar.\n\n" +
        "Extráelo y vuelve a comprimirlo.",
)

private fun dosTime(ms: Long): Long {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    val y = c.get(Calendar.YEAR)
    if (y < 1980 || y > 2107) return (1L shl 21) or (1L shl 16)
    return ((y - 1980).toLong() shl 25) or ((c.get(Calendar.MONTH) + 1).toLong() shl 21) or (c.get(Calendar.DAY_OF_MONTH).toLong() shl 16) or
        (c.get(Calendar.HOUR_OF_DAY).toLong() shl 11) or (c.get(Calendar.MINUTE).toLong() shl 5) or (c.get(Calendar.SECOND) / 2).toLong()
}

/** Dónde acaba un archivo del ZIP, con su cabecera y lo que lleve detrás. */
private fun endOf(raf: RandomAccessFile, item: ZipItem): Long {
    val h = ByteArray(30)
    raf.seek(item.offset); raf.readFully(h)
    if (h.u32(0) != 0x04034b50L) throw UserError("El ZIP está dañado en “${item.name}”")
    val end = item.offset + 30 + h.u16(26) + h.u16(28) + item.packed
    if (h.u16(6) and 8 == 0) return end
    // Detrás puede ir una ficha con la suma y los tamaños, con firma o sin ella, de números cortos o largos.
    val t = ByteArray(24)
    raf.seek(end)
    var got = 0
    while (got < t.size) { val n = raf.read(t, got, t.size - got); if (n < 0) break; got += n }
    val p = if (t.u32(0) == 0x08074b50L && t.u32(4) == item.crc) 4 else 0
    if (t.u32(p) != item.crc) return end
    val short = t.u32(p + 4) == item.packed && t.u32(p + 8) == item.size
    val long = t.u64(p + 4) == item.packed
    // Con un archivo vacío las dos lecturas cuadran: en la larga lo que sigue todavía son ceros, no otro archivo.
    return end + p + if (long && (!short || t.u32(p + 12) == 0L)) 20 else 12
}

/** Copia un archivo del ZIP tal cual, sin descomprimirlo. Devuelve lo que ocupa. */
private fun copyRaw(from: RandomAccessFile, item: ZipItem, newName: String?, to: RandomAccessFile, at: Long, onBytes: (Long) -> Unit): Long {
    val end = endOf(from, item)
    val h = ByteArray(30)
    from.seek(item.offset); from.readFully(h)
    val rest = ByteArray(h.u16(26) + h.u16(28))
    from.readFully(rest)
    val oldName = rest.copyOf(h.u16(26))
    val extra = rest.copyOfRange(h.u16(26), rest.size)
    val name = newName?.toByteArray(Charsets.UTF_8) ?: oldName
    val ex = if (newName != null) without(extra, 0x7075) else extra
    if (newName != null) { h[7] = (h[7].toInt() or 8).toByte() }
    h[26] = name.size.toByte(); h[27] = (name.size shr 8).toByte()
    h[28] = ex.size.toByte(); h[29] = (ex.size shr 8).toByte()
    to.seek(at); to.write(h); to.write(name); to.write(ex)
    var src = item.offset + 30 + rest.size
    var dst = at + 30 + name.size + ex.size
    val buf = ByteArray(COPY)
    while (src < end) {
        val n = minOf(buf.size.toLong(), end - src).toInt()
        from.seek(src); from.readFully(buf, 0, n)
        to.seek(dst); to.write(buf, 0, n)
        src += n; dst += n
        onBytes(n.toLong())
    }
    return dst - at
}

internal object ZipEdit {
    /** Desde aquí, quitar o cambiar poca cosa se hace en la lista, sin volver a escribir todo el ZIP. */
    private const val LIGHT_FROM = 256L shl 20

    /**
     * Cambia nombres o quita archivos. [plan] dice cómo se llama ahora cada uno, o null si se va. Devuelve los bytes que
     * siguen ocupados dentro del ZIP por lo que se quitó (0 si se aprovechó todo).
     */
    fun change(zip: File, action: String, plan: (ZipItem) -> String?, report: (OpProgress) -> Unit, isCancelled: () -> Boolean): Long {
        var total = 0L; var heavy = 0L; var moved = 0L
        val key = ZipNotes.take(zip)
        try {
            RandomAccessFile(zip, "rw").use { raf ->
                val list = ZipList.read(raf) ?: throw cannotChange(zip)
                val keep = list.items.mapNotNull { i -> plan(i)?.let { i to it } }
                if (keep.size == list.items.size && keep.all { it.first.name == it.second }) return 0
                val end = keep.maxByOrNull { it.first.offset }?.let { endOf(raf, it.first) } ?: 0L
                // Lo que se va estaba al final: se recorta y ya, por grande que sea el ZIP.
                if (keep.all { it.first.name == it.second } && end < list.start && keep.size < list.items.size &&
                    list.items.filter { plan(it) == null }.all { it.offset >= end }
                ) {
                    val tail = ZipList.bytes(end, keep.map { it.first.row() }, list.comment)
                    val note = ZipNotes.write(zip, key, raf, end, tail)
                    ZipNotes.restore(raf, end, tail)
                    ZipNotes.done(note)
                    return 0
                }
                total = keep.sumOf { it.first.packed + 200 }
                moved = keep.filter { it.first.name != it.second }.sumOf { it.first.packed }
                heavy = moved + list.items.filter { plan(it) == null }.sumOf { it.packed }
            }
        } finally { ZipNotes.free(key) }
        val free = zip.absoluteFile.parentFile?.usableSpace ?: 0L
        // Poca cosa en un ZIP grande, o no hay sitio para otro: solo se cambia la lista.
        if ((total > LIGHT_FROM && heavy < total / 10) || (free < total + (16L shl 20) && free > moved)) {
            light(zip, action, plan, moved, report, isCancelled)
            return heavy
        }
        if (free < total) throw UserError("Hacen falta ${formatSize(total)} libres para volver a escribir “${zip.name}”, y hay ${formatSize(free)}.")
        rewrite(zip, action, plan, total, report, isCancelled)
        return 0
    }

    private fun light(zip: File, action: String, plan: (ZipItem) -> String?, moved: Long, report: (OpProgress) -> Unit, isCancelled: () -> Boolean) {
        ZipAppender(zip).use { a ->
            val meter = Meter(action, moved, report, isCancelled)
            for (i in a.items) {
                val n = plan(i)
                if (n != null && n != i.name) { meter.name = i.name; a.again(i, n, meter::add) }
            }
            a.commit { plan(it) != it.name }
        }
    }

    private fun rewrite(zip: File, action: String, plan: (ZipItem) -> String?, total: Long, report: (OpProgress) -> Unit, isCancelled: () -> Boolean) {
        val temp = File(zip.absoluteFile.parentFile, zip.name + ".tmp")
        val key = ZipNotes.take(zip)
        val rest = Leftovers.begin(temp)
        try {
            try {
                val meter = Meter(action, total, report, isCancelled)
                RandomAccessFile(zip, "r").use { from ->
                    val list = ZipList.read(from) ?: throw cannotChange(zip)
                    RandomAccessFile(temp, "rw").use { to ->
                        to.setLength(0)
                        var at = 0L
                        val rows = ArrayList<ByteArray>()
                        for (i in list.items) {
                            val n = plan(i) ?: continue
                            val newName = n.takeIf { it != i.name }
                            meter.name = i.name
                            meter.add(0)
                            rows.add(i.row(at, newName))
                            at += copyRaw(from, i, newName, to, at, meter::add)
                        }
                        to.seek(at); to.write(ZipList.bytes(at, rows, list.comment))
                    }
                }
                if (isCancelled()) throw CancelledException()
            } catch (e: Throwable) {
                temp.delete()
                throw e
            }
            swap(temp, zip)
        } finally {
            Leftovers.end(rest)
            ZipNotes.free(key)
        }
    }

    /** Pone [temp] en lugar de [zip]. Pase lo que pase, al menos uno de los dos queda entero. */
    private fun swap(temp: File, zip: File) {
        if (temp.renameTo(zip)) return
        if (!zip.delete()) { temp.delete(); throw UserError("No se pudo sustituir “${zip.name}”: sigue como estaba.") }
        if (!temp.renameTo(zip)) throw UserError("El comprimido nuevo quedó completo, pero con el nombre “${temp.name}”. Cámbiaselo tú a “${zip.name}”.")
    }

    /** Cuenta los bytes, avisa de cómo va y mira en cada trozo si cancelaron. */
    class Meter(private val action: String, private val total: Long, private val report: (OpProgress) -> Unit, private val isCancelled: () -> Boolean) {
        var name = ""
        var files = 0
        var totalFiles = 0
        private var done = 0L
        private var last = 0L
        private val start = System.currentTimeMillis()

        fun add(n: Long) {
            if (isCancelled()) throw CancelledException()
            done += n
            val now = System.currentTimeMillis()
            if (now - last < 100) return
            last = now
            val secs = ((now - start) / 1000.0).coerceAtLeast(0.1)
            val speed = done / secs
            val all = total.coerceAtLeast(1)
            report(OpProgress(
                action = action, currentName = name.substringAfterLast('/').ifEmpty { name }, doneBytes = done, totalBytes = total,
                doneFiles = files, totalFiles = totalFiles, bytesPerSecond = speed, elapsedSeconds = secs.toLong(),
                remainingSeconds = if (speed > 1) ((all - done).coerceAtLeast(0) / speed).toLong() else -1,
                fraction = (done.toFloat() / all).coerceIn(0f, 1f),
            ))
        }
    }
}
