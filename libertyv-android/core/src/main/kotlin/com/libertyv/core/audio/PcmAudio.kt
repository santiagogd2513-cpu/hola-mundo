package com.libertyv.core.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Audio mono en coma flotante (-1..1) con su frecuencia de muestreo. */
class PcmAudio(val sampleRate: Int, val samples: DoubleArray) {
    val seconds: Double get() = samples.size.toDouble() / sampleRate
}

/** Audio de 16 bits con sus canales intercalados: ocupa la cuarta parte que en coma flotante (canciones enteras). */
class PcmShorts(val sampleRate: Int, val channels: Int, val data: ShortArray, count: Int = data.size) {
    val frames: Int = count / channels
    val seconds: Double get() = frames.toDouble() / sampleRate
}

object PcmTools {
    /** Un canal de [pcm] (o la mezcla a mono si [channel] es null) a la frecuencia [to]. */
    fun channel(pcm: PcmShorts, channel: Int?, to: Int, check: () -> Unit = {}): FloatArray {
        val d = pcm.data; val c = pcm.channels
        return if (channel != null) resampleFast(pcm.frames, pcm.sampleRate, to, check) { d[it * c + channel] / 32768.0 }
        else resampleFast(pcm.frames, pcm.sampleRate, to, check) { i ->
            var s = 0.0
            for (k in 0 until c) s += d[i * c + k] / 32768.0
            s / c
        }
    }

    /** El mismo filtro que [resample], con los coeficientes calculados una sola vez por fase (decenas de veces más rápido). */
    inline fun resampleFast(size: Int, from: Int, to: Int, check: () -> Unit, get: (Int) -> Double): FloatArray {
        if (from == to) return FloatArray(size) { get(it).toFloat() }
        val f = ResampleFilter(from, to)
        val out = FloatArray((size / (from.toDouble() / to)).toInt())
        for (n in out.indices) {
            if (n and 0xFFFF == 0) check()
            val pos = n.toLong() * from
            val base = (pos / to).toInt()
            val w = f.phase((pos % to).toInt())
            var acc = 0.0
            for (k in w.indices) {
                val i = base + k - f.before
                if (i in 0 until size) acc += get(i) * w[k]
            }
            out[n] = acc.toFloat()
        }
        return out
    }

    class ResampleFilter(from: Int, private val to: Int) {
        private val cutoff = min(1.0, to.toDouble() / from) * 0.97
        private val half = 24.0 / cutoff
        val before = floor(half).toInt()
        private val step = run { var a = from; var b = to; while (b != 0) { val t = a % b; a = b; b = t }; a }
        private val table = arrayOfNulls<DoubleArray>(to / step)

        fun phase(rest: Int): DoubleArray = table[rest / step] ?: DoubleArray(2 * before + 2) { k ->
            val d = rest.toDouble() / to - (k - before)
            if (abs(d) >= half) 0.0 else {
                val a = d * cutoff
                val s = if (abs(a) < 1e-12) 1.0 else sin(PI * a) / (PI * a)
                s * (0.42 + 0.5 * kotlin.math.cos(PI * d / half) + 0.08 * kotlin.math.cos(2 * PI * d / half)) * cutoff
            }
        }.also { table[rest / step] = it }
    }

    /** Mezcla a mono intercalado de [channels] canales. */
    fun toMono(interleaved: DoubleArray, channels: Int): DoubleArray {
        if (channels <= 1) return interleaved
        val n = interleaved.size / channels
        return DoubleArray(n) { i ->
            var s = 0.0
            for (c in 0 until channels) s += interleaved[i * channels + c]
            s / channels
        }
    }

    /** Cambia la frecuencia con un filtro sinc con ventana (con filtro antialiasing si se baja). */
    fun resample(x: DoubleArray, from: Int, to: Int): DoubleArray {
        if (from == to || x.isEmpty()) return x
        val ratio = from.toDouble() / to
        val cutoff = min(1.0, to.toDouble() / from) * 0.97
        val half = 24.0 / cutoff // semianchura del filtro en muestras de entrada
        val outN = (x.size / ratio).toInt()
        return DoubleArray(outN) { n ->
            val t = n * ratio
            val lo = max(0, floor(t - half).toInt() + 1)
            val hi = min(x.size - 1, floor(t + half).toInt())
            var acc = 0.0
            for (i in lo..hi) {
                val d = t - i
                val a = d * cutoff
                val s = if (abs(a) < 1e-12) 1.0 else sin(PI * a) / (PI * a)
                val w = 0.42 + 0.5 * kotlin.math.cos(PI * d / half) + 0.08 * kotlin.math.cos(2 * PI * d / half) // Blackman
                acc += x[i] * s * w * cutoff
            }
            acc
        }
    }
}

/** Lee WAV (PCM de 8/16/24/32 bits o coma flotante de 32). */
object WavReader {
    class NotWav(msg: String) : Exception(msg)

    fun isWav(b: ByteArray) = b.size >= 12 && String(b, 0, 4, Charsets.ISO_8859_1) == "RIFF" && String(b, 8, 4, Charsets.ISO_8859_1) == "WAVE"

    fun read(b: ByteArray): PcmAudio {
        val w = open(b)
        return PcmAudio(w.rate, PcmTools.toMono(DoubleArray(w.count) { w.at(it) }, w.channels))
    }

    /** El WAV con sus canales por separado, en 16 bits. */
    fun readShorts(b: ByteArray): PcmShorts {
        val w = open(b)
        return PcmShorts(w.rate, w.channels, ShortArray(w.count) { Math.rint(w.at(it) * 32768.0).coerceIn(-32768.0, 32767.0).toInt().toShort() })
    }

    private class Opened(val rate: Int, val channels: Int, val count: Int, val at: (Int) -> Double)

    private fun open(b: ByteArray): Opened {
        if (!isWav(b)) throw NotWav("No es un WAV")
        fun u16(o: Int) = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)
        fun u32(o: Int) = u16(o) or (u16(o + 2) shl 16)
        var p = 12
        var tag = 0; var channels = 0; var rate = 0; var bits = 0
        var dataOff = -1; var dataLen = 0
        while (p + 8 <= b.size) {
            val id = String(b, p, 4, Charsets.ISO_8859_1)
            val len = u32(p + 4)
            val body = p + 8
            if (id == "fmt ") {
                tag = u16(body); channels = u16(body + 2); rate = u32(body + 4); bits = u16(body + 14)
                if (tag == 0xFFFE && len >= 26) tag = u16(body + 24)
            } else if (id == "data") {
                dataOff = body
                dataLen = if (len < 0 || body + len > b.size) b.size - body else len
                break
            }
            p = body + len + (len and 1)
        }
        if (dataOff < 0 || channels <= 0 || rate <= 0) throw NotWav("WAV incompleto")
        val bytesPer = bits / 8
        if (bytesPer !in 1..4 || (tag != 1 && tag != 3)) throw NotWav("Formato de WAV no admitido (código $tag, $bits bits)")
        val n = dataLen / bytesPer
        return Opened(rate, channels, n) { i ->
            val o = dataOff + i * bytesPer
            when {
                tag == 3 && bits == 32 -> java.lang.Float.intBitsToFloat(u32(o)).toDouble()
                bits == 8 -> ((b[o].toInt() and 0xFF) - 128) / 128.0
                bits == 16 -> (u16(o).toShort().toInt()) / 32768.0
                bits == 24 -> ((((b[o + 2].toInt() shl 16) or ((b[o + 1].toInt() and 0xFF) shl 8) or (b[o].toInt() and 0xFF))) / 8388608.0)
                else -> u32(o) / 2147483648.0
            }
        }
    }
}
