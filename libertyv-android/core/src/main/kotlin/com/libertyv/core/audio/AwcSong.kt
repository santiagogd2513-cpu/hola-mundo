package com.libertyv.core.audio

import com.libertyv.core.ConsolePlatform
import com.libertyv.core.io.ByteArraySource

/**
 * Canciones de la radio (AWC multicanal): crear una desde cero o rehacer una que ya existe con otro audio.
 * Al rehacerla se conservan los ids, la frecuencia, el volumen, el tamaño de los bloques y los marcadores del locutor,
 * que es lo que el juego usa para encontrarla.
 */
object AwcSong {
    const val DEFAULT_RATE = 32000

    /** Audio nuevo de un canal, ya a la frecuencia de la canción (valores de -1 a 1). */
    class Audio(val size: Int, val at: (Int) -> Float) {
        constructor(x: FloatArray) : this(x.size, { x[it] })
        constructor(x: ShortArray, count: Int = x.size) : this(count, { x[it] / 32768f })
    }

    private fun channel(id: Int, a: Audio, total: Int, headroom: Int?) =
        AwcStreamWriter.Channel(id, total, headroom) { from, to -> DoubleArray(to - from) { i -> if (from + i < a.size) a.at(from + i).toDouble() else 0.0 } }

    fun create(
        name: String, left: Audio, right: Audio, rate: Int = DEFAULT_RATE, kbps: Int = 80, threads: Int = 1,
        onBlock: (Int, Int) -> Unit = { _, _ -> },
    ): AwcStreamWriter.Result {
        val n = maxOf(left.size, right.size)
        return AwcStreamWriter.build(
            listOf(
                channel(AwcStreamWriter.idOf(name + "_left"), left, n, null),
                channel(AwcStreamWriter.idOf(name + "_right"), right, n, null),
            ),
            rate, kbps, threads = threads, onBlock = onBlock,
        )
    }

    /** Datos de la canción original que hacen falta para rehacerla. */
    class Template(bytes: ByteArray) {
        private val rw = AwcRewriter(bytes)
        /** Ids de los canales en su orden (el primero es el izquierdo). */
        val channelIds: List<Int>
        val rate: Int
        val samples: Int
        internal val bigChunk: Int
        internal val headrooms: List<Int>
        internal val blockSamples: Int
        internal val extras: List<AwcStreamWriter.Extra>

        init {
            require(rw.isMultiChannel) { "Este AWC no es una canción" }
            val info = requireNotNull(rw.chunkOf(0, 0x48)) { "La canción no trae la información de sus canales" }
            bigChunk = Be.u32(info, 4)
            val n = Be.u32(info, 8)
            require(n in 1..32 && info.size >= 12 + 16 * n) { "Información de canales dañada" }
            channelIds = List(n) { Be.u32(info, 12 + 16 * it) and 0x1FFFFFFF }
            samples = (0 until n).maxOf { Be.u32(info, 16 + 16 * it) }
            headrooms = List(n) { Be.s16(info, 20 + 16 * it) }
            rate = Be.u16(info, 22)
            require((0 until n).all { Be.u16(info, 22 + 16 * it) == rate }) { "Los canales van a frecuencias distintas: no se puede rehacer" }
            val starts = rw.chunkOf(0, 0xA3)
            val second = if (starts != null && starts.size >= 8) Be.u32(starts, 4) else AwcStreamWriter.DEFAULT_BLOCK_SAMPLES
            blockSamples = second.coerceIn(512, 0x400000)
            extras = rw.extraChunks()
        }
    }

    /**
     * Rehace la canción con [audio] (un audio por canal, en el orden de [Template.channelIds]); los canales que no se
     * cambian se pasan decodificados. [length]: muestras que va a durar.
     */
    fun rebuild(
        t: Template, audio: List<Audio>, length: Int, kbps: Int = 80, threads: Int = 1, onBlock: (Int, Int) -> Unit = { _, _ -> },
    ): AwcStreamWriter.Result {
        require(audio.size == t.channelIds.size) { "Faltan canales" }
        return AwcStreamWriter.build(
            audio.mapIndexed { i, a -> channel(t.channelIds[i], a, length, t.headrooms[i]) },
            t.rate, kbps, blockSamples = t.blockSamples, bigChunkSize = t.bigChunk,
            extras = t.extras.map { if (it.tag == TAG_MARKERS) AwcStreamWriter.Extra(it.id, it.tag, moveMarkers(it.data, t.samples, length)) else it },
            threads = threads, onBlock = onBlock,
        )
    }

    /**
     * Marcadores del locutor (registros de 16 bytes con la muestra en el tercer número): los de la primera mitad se quedan
     * donde están y los del final mantienen su distancia al final.
     */
    internal fun moveMarkers(data: ByteArray, oldLength: Int, newLength: Int): ByteArray {
        if (oldLength == newLength || data.size % 16 != 0) return data
        val out = data.copyOf()
        for (o in out.indices step 16) {
            val at = Be.u32(out, o + 8)
            val moved = if (at > oldLength / 2) newLength - (oldLength - at) else at
            Be.putU32(out, o + 8, moved.coerceIn(0, maxOf(0, newLength - 1)))
        }
        return out
    }

    private const val TAG_MARKERS = 0xBD

    /** Lee el resultado de vuelta para no guardar nunca un AWC roto. */
    fun check(bytes: ByteArray): AwcFile = AwcFile(ByteArraySource(bytes), ConsolePlatform.XBOX360)
}
