package com.libertyv.core.audio

/**
 * Reescribe un AWC de Xbox 360 (big endian) cambiando el audio de sus pistas sueltas.
 * Si no se cambia nada, el resultado es idéntico byte a byte al original (comprobado con los AWC del juego).
 * Las canciones (multicanal) se rehacen con [AwcSong].
 *
 * De cada pista reemplazada se rehace todo lo que depende del audio, como lo guarda el juego:
 *  - 0xFA formato: muestras (frames × 512), repetición, frecuencia, volumen, inicio y fin del bucle, final (en grupos
 *    de 128 muestras), códec y primer pico;
 *  - 0xA3 búsqueda: muestras acumuladas al acabar cada paquete;
 *  - 0x36 picos: los de cada 4096 muestras a partir del segundo (solo existe si hay más de uno).
 */
class AwcRewriter(original: ByteArray) {
    /** [pad]: relleno que llevaba delante; [align]: cómo se calcula ese relleno (0 = se copia tal cual). */
    private class Chunk(val tag: Int, var data: ByteArray, val pad: ByteArray, val align: Int)
    private class Stream(val id: Int, val chunks: ArrayList<Chunk>) {
        fun chunk(tag: Int) = chunks.firstOrNull { it.tag == tag }
    }

    private val head: ByteArray                 // los 16 primeros bytes
    private val table: IntArray?                // número de trozo donde empieza cada pista (flag 1)
    private val tableIsCumulative: Boolean
    private val infoIsTableEnd: Boolean
    private val streams: List<Stream>
    private val order: ArrayList<Chunk>         // orden de los trozos en el archivo
    private val tail: ByteArray
    val isMultiChannel: Boolean

    init {
        require(original.size >= 16 && String(original, 0, 4, Charsets.ISO_8859_1) == "TADA") {
            "No es un AWC de Xbox 360 (se esperaba cabecera “TADA”)"
        }
        fun u16(o: Int) = ((original[o].toInt() and 0xFF) shl 8) or (original[o + 1].toInt() and 0xFF)
        fun u32(o: Int) = (u16(o) shl 16) or u16(o + 2)
        val count = u32(8)
        val flags = u32(4) ushr 16
        isMultiChannel = (flags and 4) != 0
        head = original.copyOfRange(0, 16)
        var p = 16
        table = if ((flags and 1) != 0) IntArray(count) { u16(p + 2 * it) }.also { p += 2 * count } else null
        val infos = IntArray(count) { u32(p + 4 * it) }
        p += 4 * count

        class Raw(val stream: Int, val tag: Int, val off: Int, val size: Int)
        val raws = ArrayList<Raw>()
        for (s in 0 until count) repeat(infos[s] ushr 29) {
            val q = (u32(p).toLong() shl 32) or (u32(p + 4).toLong() and 0xFFFFFFFFL); p += 8
            raws.add(Raw(s, (q ushr 56).toInt() and 0xFF, (q and 0xFFFFFFFL).toInt(), ((q ushr 28) and 0xFFFFFFFL).toInt()))
        }
        infoIsTableEnd = u32(12) == p
        tableIsCumulative = table != null && table.indices.all { i -> table[i] == raws.count { it.stream < i } }

        val alignedData = raws.filter { it.tag == TAG_DATA }.all { it.off % PACKET == 0 }
        val dataOff = raws.filter { it.tag == TAG_DATA }.associate { it.stream to it.off }
        val made = HashMap<Raw, Chunk>()
        order = ArrayList()
        var prev = p
        for (r in raws.sortedBy { it.off }) {
            require(r.off >= prev && r.off + r.size <= original.size) { "AWC dañado: un bloque se sale del archivo" }
            val pad = original.copyOfRange(prev, r.off)
            val zeros = pad.all { it == 0.toByte() }
            val rel = dataOff[r.stream] ?: 0
            val align = when {
                zeros && r.tag == TAG_DATA && alignedData && pad.size < PACKET -> PACKET
                zeros && pad.size < 16 && (r.off - rel) % 16 == 0 && !alignedData && r.tag != TAG_DATA && pad.isNotEmpty() -> 16
                zeros && r.tag == TAG_CLIP && !alignedData && pad.size < 16 && (r.off - rel) % 16 == 0 -> 16
                else -> 0
            }
            val c = Chunk(r.tag, original.copyOfRange(r.off, r.off + r.size), pad, align)
            made[r] = c
            order.add(c)
            prev = r.off + r.size
        }
        tail = original.copyOfRange(prev, original.size)
        streams = List(count) { s -> Stream(infos[s] and 0x1FFFFFFF, raws.filter { it.stream == s }.mapTo(ArrayList()) { made.getValue(it) }) }
    }

    val trackIds: List<Int> get() = streams.filter { it.chunk(TAG_DATA) != null }.map { it.id }

    /** Trozos que no son audio de una canción (marcadores del locutor…): se conservan al rehacerla. */
    internal fun extraChunks(): List<AwcStreamWriter.Extra> =
        streams.drop(1).flatMap { s -> s.chunks.map { AwcStreamWriter.Extra(s.id, it.tag, it.data) } }

    internal fun chunkOf(stream: Int, tag: Int): ByteArray? = streams.getOrNull(stream)?.chunk(tag)?.data

    private fun streamOf(id: Int): Stream =
        requireNotNull(streams.firstOrNull { it.id == id && it.chunk(TAG_DATA) != null }) { "No hay ninguna pista con ID $id" }

    /** Bytes de audio que ocupa la pista ahora (el presupuesto para un audio nuevo que deba caber en el mismo hueco). */
    fun trackDataSize(id: Int): Int = streamOf(id).chunk(TAG_DATA)!!.data.size

    /** Duración y frecuencia que declara la pista. */
    fun trackInfo(id: Int): Pair<Long, Int> {
        val f = streamOf(id).chunk(TAG_FORMAT)!!.data
        return (Be.u32(f, 0).toLong() and 0xFFFFFFFFL) to Be.u16(f, 8)
    }

    /** true si el juego repite la pista sin parar (motores, sirenas…): su audio nuevo hay que codificarlo como bucle. */
    fun isLoop(id: Int): Boolean = streamOf(id).chunk(TAG_FORMAT)!!.data.let { it.size >= 8 && Be.u32(it, 4) >= 0 }

    /** Pone en la pista [id] el audio XMA2 ya codificado. */
    fun replaceTrack(id: Int, xma: XmaStream) {
        require(!isMultiChannel) { "Este AWC es una canción: sus canales se cambian rehaciendo la canción entera." }
        val s = streamOf(id)
        val format = s.chunk(TAG_FORMAT)!!
        val loop = isLoop(id)
        val meta = TrackMeta(xma, loop)
        val old = format.data
        val fresh = meta.format(headroom = if (old.size >= 12) Be.s16(old, 10) else 0)
        // Se respeta lo que mida el formato original: sin picos mide 20 y con ellos 24.
        format.data = old.copyOf().also { o ->
            for (i in 0 until minOf(o.size, 24)) if (i !in 10..11) o[i] = fresh[i]
        }
        s.chunk(TAG_DATA)!!.data = xma.data
        s.chunk(TAG_SEEK)?.data = meta.seek
        val peaks = s.chunk(TAG_PEAKS)
        if (old.size >= 24 && meta.morePeaks.isNotEmpty()) {
            if (peaks != null) peaks.data = meta.morePeaks else addPeaks(s, meta.morePeaks)
        } else if (peaks != null) {
            s.chunks.remove(peaks); order.remove(peaks)
        }
    }

    private fun addPeaks(s: Stream, data: ByteArray) {
        if (s.chunks.size >= 7) return // no caben más trozos en la pista: el juego usa solo el primer pico
        val c = Chunk(TAG_PEAKS, data, ByteArray(0), 0)
        val sorted = s.chunks.zipWithNext().all { (a, b) -> a.tag < b.tag }
        if (sorted) s.chunks.add(s.chunks.indexOfFirst { it.tag > TAG_PEAKS }.let { if (it < 0) s.chunks.size else it }, c) else s.chunks.add(c)
        val after = s.chunks.filter { it.tag == TAG_FORMAT || it.tag == TAG_SEEK }.maxOf { order.indexOf(it) }
        order.add(after + 1, c)
    }

    fun build(): ByteArray {
        val total = streams.sumOf { it.chunks.size }
        val tableEnd = 16 + (if (table != null) 2 * streams.size else 0) + 4 * streams.size + 8 * total
        val offs = java.util.IdentityHashMap<Chunk, Int>()
        val streamOf = java.util.IdentityHashMap<Chunk, Stream>()
        for (s in streams) for (c in s.chunks) streamOf[c] = s
        var pos = tableEnd
        for (c in order) {
            pos += when (c.align) {
                0 -> c.pad.size
                PACKET -> (PACKET - pos % PACKET) % PACKET
                else -> {
                    val base = streamOf.getValue(c).chunk(TAG_DATA)?.let { offs[it] } ?: 0
                    Math.floorMod(base - pos, c.align)
                }
            }
            offs[c] = pos
            pos += c.data.size
        }
        val out = ByteArray(pos + tail.size)
        System.arraycopy(head, 0, out, 0, 16)
        if (infoIsTableEnd) Be.putU32(out, 12, tableEnd)
        var p = 16
        if (table != null) {
            var acc = 0
            for ((i, s) in streams.withIndex()) {
                Be.putU16(out, p, if (tableIsCumulative) acc else table[i]); p += 2
                acc += s.chunks.size
            }
        }
        for (s in streams) { Be.putU32(out, p, (s.chunks.size shl 29) or s.id); p += 4 }
        for (s in streams) for (c in s.chunks) { Be.putChunk(out, p, c.tag, c.data.size, offs.getValue(c)); p += 8 }
        for (c in order) {
            val o = offs.getValue(c)
            if (c.align == 0) System.arraycopy(c.pad, 0, out, o - c.pad.size, c.pad.size)
            System.arraycopy(c.data, 0, out, o, c.data.size)
        }
        System.arraycopy(tail, 0, out, pos, tail.size)
        return out
    }

    companion object {
        internal const val PACKET = 2048
        internal val TAG_DATA = AwcFile.tag("data")
        internal val TAG_FORMAT = AwcFile.tag("format")
        internal const val TAG_SEEK = 0xA3
        internal const val TAG_PEAKS = 0x36
        internal const val TAG_CLIP = 0x41 // movimiento de la boca
    }
}

/** Lo que el juego guarda junto a los datos de una pista suelta. */
internal class TrackMeta(private val xma: XmaStream, private val loop: Boolean) {
    private val packets = xma.data.size / 2048
    private val playEnd = maxOf(1, xma.playSamples / 128)
    private val allPeaks: IntArray = maxOf(1, playEnd * 128 / 4096).let { n ->
        // Sin conocer el audio (un .xma ya hecho) se pone un pico alto normal, para que el juego no lo tome por silencio.
        IntArray(n) { xma.peaks?.getOrNull(it) ?: 52000 }
    }

    init {
        require(playEnd + 3 <= 0xFFFF) {
            "El audio dura demasiado para una pista suelta (máximo ${65532 * 128 / xma.sampleRate} segundos a ${xma.sampleRate} Hz). " +
                "Baja la frecuencia o hazlo como canción."
        }
    }

    fun format(headroom: Int): ByteArray = ByteArray(24).also { f ->
        Be.putU32(f, 0, xma.frames * 512)
        Be.putU32(f, 4, if (loop) 0 else -1)
        Be.putU16(f, 8, xma.sampleRate)
        Be.putU16(f, 10, headroom)
        Be.putU16(f, 12, if (loop) 3 else 0)
        Be.putU16(f, 14, if (loop) playEnd + 3 else 0)
        Be.putU16(f, 16, playEnd)
        f[18] = 0
        f[19] = 5 // XMA2
        Be.putU16(f, 20, allPeaks[0])
    }

    /** Muestras acumuladas al acabar cada paquete. */
    val seek: ByteArray = ByteArray(4 * packets).also { s ->
        var n = 0
        for (i in 0 until packets) { n += ((xma.data[i * 2048].toInt() and 0xFF) ushr 2) * 512; Be.putU32(s, 4 * i, n) }
    }

    val morePeaks: ByteArray = ByteArray(2 * (allPeaks.size - 1)).also { b ->
        for (i in 1 until allPeaks.size) Be.putU16(b, 2 * (i - 1), allPeaks[i])
    }
}

internal object Be {
    fun u16(b: ByteArray, o: Int) = ((b[o].toInt() and 0xFF) shl 8) or (b[o + 1].toInt() and 0xFF)
    fun s16(b: ByteArray, o: Int) = u16(b, o).toShort().toInt()
    fun u32(b: ByteArray, o: Int) = (u16(b, o) shl 16) or u16(b, o + 2)
    fun putU16(b: ByteArray, o: Int, v: Int) { b[o] = (v ushr 8).toByte(); b[o + 1] = v.toByte() }
    fun putU32(b: ByteArray, o: Int, v: Int) { putU16(b, o, v ushr 16); putU16(b, o + 2, v) }
    fun putChunk(b: ByteArray, o: Int, tag: Int, size: Int, off: Int) {
        require(size in 0..0xFFFFFFF && off in 0..0xFFFFFFF) { "El AWC pasa de 256 MB" }
        val q = (tag.toLong() shl 56) or (size.toLong() shl 28) or off.toLong()
        putU32(b, o, (q ushr 32).toInt()); putU32(b, o + 4, q.toInt())
    }
}
