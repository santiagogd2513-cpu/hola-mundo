package com.libertyv.core.audio

import java.io.ByteArrayOutputStream

/**
 * Crea un AWC «multicanal de streaming» para Xbox 360: el formato de las canciones de la radio
 * (por ejemplo RADIO_02_POP\ADULT_EDUCATION.awc). Cada canal es una pista mono en XMA con su propio id
 * (hash de «cancion_left», «cancion_right»), y el audio va en bloques de tamaño fijo que el juego lee de
 * uno en uno mientras suena.
 *
 * Estructura (sacada del AWC original de la TU0):
 *  - Cabecera «TADA», flags 0xFF04 (multicanal), flujo 0 con tres trozos:
 *    0x48 información de canales, 0x55 datos, 0xA3 muestra inicial de cada bloque.
 *  - Cada bloque mide [bigChunkSize] (0x7C800 en el original) y empieza con una cabecera por canal
 *    (primer paquete, número de paquetes, muestras a saltar, muestras) y la tabla de búsqueda
 *    (muestra de inicio de cada paquete), rellena hasta 2048. Después van los paquetes XMA de cada canal.
 *
 * Cada bloque se codifica por separado, así que no hay muestras a saltar (0) y el juego puede empezar
 * la canción en cualquier bloque (la radio empieza las canciones por la mitad).
 */
object AwcStreamWriter {
    private const val PACKET = 2048
    const val DEFAULT_BIG_CHUNK = 0x7C800
    const val DEFAULT_BLOCK_SAMPLES = 0xC0000
    private const val TAG_INFO = 0x48
    private const val TAG_DATA = 0x55
    private const val TAG_BLOCK_STARTS = 0xA3

    /**
     * Un canal: [size] muestras que se piden por tramos con [segment], para no tener la canción entera en coma flotante.
     * [headroom] null = el general de la canción.
     */
    class Channel(val id: Int, val size: Int, val headroom: Int? = null, val segment: (from: Int, to: Int) -> DoubleArray) {
        constructor(name: String, samples: DoubleArray) : this(idOf(name), samples.size, null, { a, b -> samples.copyOfRange(a, b) })
    }

    /** Un trozo más que se guarda tal cual (los marcadores del locutor, por ejemplo), en el flujo de id [id]. */
    class Extra(val id: Int, val tag: Int, val data: ByteArray)

    fun idOf(name: String): Int = AwcFile.jenkinsHash(name.lowercase()) and 0x1FFFFFFF

    class Result(val bytes: ByteArray, val blocks: Int, val samples: Int, val kbpsPerChannel: Double)

    private class Encoded(val data: ByteArray, val packetSeek: IntArray)

    /** Muestra de inicio (relativa al bloque) del primer frame de cada paquete. */
    private fun seekOf(data: ByteArray): IntArray {
        val packets = data.size / PACKET
        var frame = 0
        return IntArray(packets) { p ->
            val start = maxOf(0, (frame - 1) * 512)
            frame += (data[p * PACKET].toInt() and 0xFF) ushr 2
            start
        }
    }

    private fun encodeBlock(seg: DoubleArray, rate: Int, kbps: Int, maxBytes: Int): Encoded {
        var c = 0
        val secs = seg.size.toDouble() / rate
        var last: XmaStream? = null
        while (c <= 60) {
            if (Thread.interrupted()) throw InterruptedException()
            val s = XmaEncoder.encode(seg, rate, c)
            last = s
            val rateOk = s.data.size * 8 / maxOf(secs, 1e-9) / 1000 <= kbps
            if (s.data.size <= maxBytes && rateOk) break
            if (s.data.size <= maxBytes && c >= 48) break
            c += 3
        }
        val s = last!!
        require(s.data.size <= maxBytes) { "Un bloque no cabe ni con la compresión máxima" }
        return Encoded(s.data, seekOf(s.data))
    }

    fun build(
        channels: List<Channel>,
        rate: Int,
        kbps: Int = 80,
        blockSamples: Int = DEFAULT_BLOCK_SAMPLES,
        bigChunkSize: Int = DEFAULT_BIG_CHUNK,
        headroom: Int = -45,
        extras: List<Extra> = emptyList(),
        threads: Int = 1,
        onBlock: (Int, Int) -> Unit = { _, _ -> },
    ): Result {
        require(channels.isNotEmpty()) { "Sin canales" }
        val n = channels[0].size
        require(channels.all { it.size == n }) { "Los canales deben tener las mismas muestras" }
        require(n > 0) { "Audio vacío" }
        require(rate in 8000..48000)
        require(bigChunkSize % PACKET == 0)
        val ids = channels.map { it.id }
        require(ids.toSet().size == ids.size && 0 !in ids) { "Nombres de canal repetidos" }

        require(extras.all { it.id in ids && it.tag != TAG_INFO && it.tag != TAG_DATA && it.tag != TAG_BLOCK_STARTS }) { "Trozo extra sin canal" }

        val blockCount = (n + blockSamples - 1) / blockSamples
        // La cabecera de un bloque ocupa 2048 mientras haya menos de ~500 paquetes: se reserva eso.
        val perChannel = ((bigChunkSize - PACKET) / channels.size) / PACKET * PACKET

        // Un solo ajuste de volumen para toda la canción: si lo hiciera cada bloque, el volumen saltaría entre bloques.
        var peak = 0.0
        for (ch in channels) for (b in 0 until blockCount) {
            for (v in ch.segment(b * blockSamples, minOf(n, (b + 1) * blockSamples))) peak = maxOf(peak, kotlin.math.abs(v))
        }
        val gain = if (peak > XmaEncoder.PEAK) XmaEncoder.PEAK / peak * 0.999999 else 1.0

        val pool = java.util.concurrent.Executors.newFixedThreadPool(threads.coerceIn(1, 8))
        try {
            return assemble(channels, ids, n, rate, blockCount, blockSamples, bigChunkSize, headroom, extras, onBlock) { ch, from, to ->
                pool.submit(java.util.concurrent.Callable {
                    val seg = ch.segment(from, to)
                    if (gain != 1.0) for (i in seg.indices) seg[i] *= gain
                    encodeBlock(seg, rate, kbps, perChannel)
                })
            }
        } catch (e: java.util.concurrent.ExecutionException) {
            throw e.cause ?: e
        } finally {
            pool.shutdownNow()
        }
    }

    private fun assemble(
        channels: List<Channel>, ids: List<Int>, n: Int, rate: Int, blockCount: Int, blockSamples: Int, bigChunkSize: Int,
        headroom: Int, extras: List<Extra>, onBlock: (Int, Int) -> Unit,
        start: (Channel, Int, Int) -> java.util.concurrent.Future<Encoded>,
    ): Result {
        val jobs = List(blockCount) { b -> channels.map { start(it, b * blockSamples, minOf(n, (b + 1) * blockSamples)) } }
        val data = ByteArrayOutputStream(blockCount * bigChunkSize)
        val starts = IntArray(blockCount)
        var totalBytes = 0L
        for (b in 0 until blockCount) {
            onBlock(b, blockCount)
            val from = b * blockSamples
            val to = minOf(n, from + blockSamples)
            starts[b] = from
            val enc = jobs[b].map { waitFor(it) { onBlock(b, blockCount) } }
            val counts = enc.map { it.data.size / PACKET }
            val total = counts.sum()
            var headerLen = channels.size * 16 + total * 4
            headerLen += (PACKET - headerLen % PACKET) % PACKET
            val block = ByteArray(bigChunkSize)
            var first = 0
            for ((k, e) in enc.withIndex()) {
                putU32(block, k * 16, first)
                putU32(block, k * 16 + 4, counts[k])
                putU32(block, k * 16 + 8, 0)
                putU32(block, k * 16 + 12, to - from)
                first += counts[k]
            }
            var p = channels.size * 16
            for (e in enc) for (s in e.packetSeek) { putU32(block, p, from + s); p += 4 }
            var q = headerLen
            for (e in enc) {
                System.arraycopy(e.data, 0, block, q, e.data.size)
                q += e.data.size
                totalBytes += e.data.size
            }
            check(q <= bigChunkSize)
            data.write(block)
        }
        val dataBytes = data.toByteArray()

        // Trozos del flujo 0
        val info = ByteArray(12 + 16 * channels.size)
        putU32(info, 0, blockCount)
        putU32(info, 4, bigChunkSize)
        putU32(info, 8, channels.size)
        for ((k, ch) in channels.withIndex()) {
            val o = 12 + 16 * k
            val hr = ch.headroom ?: headroom
            putU32(info, o, ch.id)
            putU32(info, o + 4, n)
            info[o + 8] = (hr shr 8).toByte(); info[o + 9] = hr.toByte()
            info[o + 10] = (rate shr 8).toByte(); info[o + 11] = rate.toByte()
            info[o + 12] = 5 // XMA2
            info[o + 13] = 0
            info[o + 14] = 0; info[o + 15] = 3
        }
        val startsChunk = ByteArray(4 * blockCount)
        for (b in 0 until blockCount) putU32(startsChunk, 4 * b, starts[b])

        // Índice: flujos ordenados por id (el juego los busca por búsqueda binaria), el 0 primero.
        val streamIds = (listOf(0) + ids.sortedBy { it.toLong() and 0xFFFFFFFFL })
        val extraOf = streamIds.map { id -> extras.filter { it.id == id } }
        val tocEnd = 16 + 4 * streamIds.size + 8 * (3 + extras.size)
        val infoOff = tocEnd
        val startsOff = infoOff + info.size
        var dataOff = startsOff + startsChunk.size
        val extraOffs = extraOf.map { l -> l.map { e -> dataOff.also { dataOff += e.data.size } } }
        dataOff += (PACKET - dataOff % PACKET) % PACKET

        val out = ByteArray(dataOff + dataBytes.size)
        out[0] = 'T'.code.toByte(); out[1] = 'A'.code.toByte(); out[2] = 'D'.code.toByte(); out[3] = 'A'.code.toByte()
        putU32(out, 4, 0xFF040001.toInt())
        putU32(out, 8, streamIds.size)
        putU32(out, 12, tocEnd)
        var p = 16
        for ((i, id) in streamIds.withIndex()) { putU32(out, p, ((if (i == 0) 3 else extraOf[i].size) shl 29) or id); p += 4 }
        putU64(out, p, chunkDesc(TAG_INFO, info.size, infoOff)); p += 8
        putU64(out, p, chunkDesc(TAG_DATA, dataBytes.size, dataOff)); p += 8
        putU64(out, p, chunkDesc(TAG_BLOCK_STARTS, startsChunk.size, startsOff)); p += 8
        for ((l, offs) in extraOf.zip(extraOffs)) for ((e, o) in l.zip(offs)) {
            putU64(out, p, chunkDesc(e.tag, e.data.size, o)); p += 8
            System.arraycopy(e.data, 0, out, o, e.data.size)
        }
        System.arraycopy(info, 0, out, infoOff, info.size)
        System.arraycopy(startsChunk, 0, out, startsOff, startsChunk.size)
        System.arraycopy(dataBytes, 0, out, dataOff, dataBytes.size)
        val secs = n.toDouble() / rate
        return Result(out, blockCount, n, totalBytes * 8 / channels.size / secs / 1000)
    }

    /** Espera un bloque avisando cada poco, para que se pueda cancelar a mitad. */
    private fun <T> waitFor(f: java.util.concurrent.Future<T>, tick: () -> Unit): T {
        while (true) {
            try {
                return f.get(250, java.util.concurrent.TimeUnit.MILLISECONDS)
            } catch (e: java.util.concurrent.TimeoutException) {
                tick()
            }
        }
    }

    private fun chunkDesc(tag: Int, size: Int, offset: Int): Long {
        require(size in 0..0xFFFFFFF && offset in 0..0xFFFFFFF)
        return (tag.toLong() shl 56) or (size.toLong() shl 28) or offset.toLong()
    }

    private fun putU32(b: ByteArray, o: Int, v: Int) {
        b[o] = (v ushr 24).toByte(); b[o + 1] = (v ushr 16).toByte(); b[o + 2] = (v ushr 8).toByte(); b[o + 3] = v.toByte()
    }

    private fun putU64(b: ByteArray, o: Int, v: Long) {
        putU32(b, o, (v ushr 32).toInt()); putU32(b, o + 4, v.toInt())
    }
}
