package com.libertyv.core.audio

/**
 * Reescribe un AWC de Xbox 360 (big endian) cambiando el audio de una pista.
 * Si no se cambia nada, el resultado es idéntico byte a byte al original (comprobado con AwcRewriterTest).
 * Solo admite pistas sueltas, no el multicanal.
 */
class AwcRewriter(original: ByteArray) {
    private class Chunk(val stream: Int, val tag: Int, var data: ByteArray)

    private val header: ByteArray            // cabecera + tabla de ids + infos de pistas
    private val streamIds: IntArray
    private val chunks = ArrayList<Chunk>()
    private val order: List<Int>             // orden de los trozos en el archivo
    private val padBefore = HashMap<Int, ByteArray>()
    private val tail: ByteArray
    private val tagsPerStream: IntArray
    private val tablePos: Int
    val isMultiChannel: Boolean

    init {
        require(original.size >= 16 && String(original, 0, 4, Charsets.ISO_8859_1) == "TADA") {
            "No es un AWC de Xbox 360 (se esperaba cabecera “TADA”)"
        }
        fun u32(o: Int) = ((original[o].toInt() and 0xFF) shl 24) or ((original[o + 1].toInt() and 0xFF) shl 16) or
            ((original[o + 2].toInt() and 0xFF) shl 8) or (original[o + 3].toInt() and 0xFF)
        val num = u32(4)
        val count = u32(8)
        val flags = num ushr 16
        isMultiChannel = (flags and 4) != 0
        var p = 16 + if ((flags and 1) != 0) 2 * count else 0
        streamIds = IntArray(count)
        tagsPerStream = IntArray(count)
        for (i in 0 until count) {
            val v = u32(p); p += 4
            streamIds[i] = v and 0x1FFFFFFF
            tagsPerStream[i] = v ushr 29
        }
        tablePos = p
        val entries = ArrayList<LongArray>() // tag, offset, size
        for (s in 0 until count) repeat(tagsPerStream[s]) {
            val q = (u32(p).toLong() shl 32) or (u32(p + 4).toLong() and 0xFFFFFFFFL); p += 8
            val tag = (q ushr 56).toInt() and 0xFF
            val off = (q and 0xFFFFFFFL).toInt()
            val size = ((q ushr 28) and 0xFFFFFFFL).toInt()
            chunks.add(Chunk(s, tag, ByteArray(0)))
            entries.add(longArrayOf(tag.toLong(), off.toLong(), size.toLong()))
        }
        header = original.copyOfRange(0, tablePos)
        order = entries.indices.sortedBy { entries[it][1] }
        var prev = p
        for (i in order) {
            val off = entries[i][1].toInt()
            val size = entries[i][2].toInt()
            require(off >= prev && off + size <= original.size) { "AWC dañado: un bloque se sale del archivo" }
            padBefore[i] = original.copyOfRange(prev, off)
            chunks[i].data = original.copyOfRange(off, off + size)
            prev = off + size
        }
        tail = original.copyOfRange(prev, original.size)
    }

    val trackIds: List<Int> get() = streamIds.indices.filter { chunk(it, TAG_DATA) != null }.map { streamIds[it] }

    private fun chunk(stream: Int, tag: Int) = chunks.firstOrNull { it.stream == stream && it.tag == tag }

    private fun streamOf(id: Int): Int {
        val s = streamIds.indexOf(id)
        require(s >= 0 && chunk(s, TAG_DATA) != null) { "No hay ninguna pista con ID $id" }
        return s
    }

    /** Bytes de audio que ocupa la pista ahora (el presupuesto para un audio nuevo que deba caber en el mismo hueco). */
    fun trackDataSize(id: Int): Int = chunk(streamOf(id), TAG_DATA)!!.data.size

    /** Duración y frecuencia que declara la pista. */
    fun trackInfo(id: Int): Pair<Long, Int> {
        val f = chunk(streamOf(id), TAG_FORMAT)!!.data
        val samples = ((f[0].toLong() and 0xFF) shl 24) or ((f[1].toLong() and 0xFF) shl 16) or
            ((f[2].toLong() and 0xFF) shl 8) or (f[3].toLong() and 0xFF)
        val rate = ((f[8].toInt() and 0xFF) shl 8) or (f[9].toInt() and 0xFF)
        return samples to rate
    }

    /** Pone en la pista [id] el audio XMA2 ya codificado: actualiza muestras (frames x 512) y frecuencia. */
    fun replaceTrack(id: Int, xma: XmaStream) {
        require(!isMultiChannel) { "Este AWC es multicanal: por ahora solo se puede reemplazar el audio de AWC con pistas sueltas." }
        val s = streamOf(id)
        val fmt = chunk(s, TAG_FORMAT)!!.data.copyOf()
        val samples = xma.frames * 512
        fmt[0] = (samples ushr 24).toByte(); fmt[1] = (samples ushr 16).toByte()
        fmt[2] = (samples ushr 8).toByte(); fmt[3] = samples.toByte()
        fmt[8] = (xma.sampleRate ushr 8).toByte(); fmt[9] = xma.sampleRate.toByte()
        chunk(s, TAG_FORMAT)!!.data = fmt
        chunk(s, TAG_DATA)!!.data = xma.data
    }

    fun build(): ByteArray {
        var total = header.size + chunks.size * 8 + tail.size
        for (i in order) total += padBefore.getValue(i).size + chunks[i].data.size
        val out = ByteArray(total)
        System.arraycopy(header, 0, out, 0, header.size)
        var pos = header.size + chunks.size * 8
        val offs = IntArray(chunks.size)
        for (i in order) {
            val pad = padBefore.getValue(i)
            System.arraycopy(pad, 0, out, pos, pad.size); pos += pad.size
            offs[i] = pos
            System.arraycopy(chunks[i].data, 0, out, pos, chunks[i].data.size); pos += chunks[i].data.size
        }
        System.arraycopy(tail, 0, out, pos, tail.size)
        for ((i, c) in chunks.withIndex()) {
            val q = (c.tag.toLong() shl 56) or (c.data.size.toLong() shl 28) or offs[i].toLong()
            val o = tablePos + 8 * i
            for (b in 0 until 8) out[o + b] = (q ushr (56 - 8 * b)).toByte()
        }
        return out
    }

    companion object {
        private val TAG_DATA = AwcFile.tag("data")
        private val TAG_FORMAT = AwcFile.tag("format")
    }
}
