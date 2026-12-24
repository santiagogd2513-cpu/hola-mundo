package com.libertyv.core.audio

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Resultado de codificar un audio: paquetes XMA2 de 2048 bytes y cuántos frames tienen. */
class XmaStream(
    val data: ByteArray,
    val frames: Int,
    val sampleRate: Int,
    val kbps: Double,
    /** Muestras que suenan de verdad (sin el arranque ni el relleno del final). */
    val playSamples: Int = maxOf(0, frames * 512 - 512),
    /** Pico de cada 4096 muestras (0..65535), como los guarda el AWC; null si no se conoce el audio sin comprimir. */
    val peaks: IntArray? = null,
)

/** Escribe bits (el más significativo primero). */
internal class BitSink {
    var bytes = ByteArray(256)
    var count = 0
    fun put(value: Long, n: Int) {
        for (i in n - 1 downTo 0) putBit(((value ushr i) and 1L).toInt())
    }
    fun put(value: Int, n: Int) = put(value.toLong() and 0xFFFFFFFFL, n)
    fun putBit(b: Int) {
        if ((count shr 3) >= bytes.size) bytes = bytes.copyOf(bytes.size * 2)
        if (b != 0) bytes[count shr 3] = (bytes[count shr 3].toInt() or (0x80 ushr (count and 7))).toByte()
        count++
    }
    fun vlc(packed: Int) = put((packed ushr 5).toLong(), packed and 31)
    fun bit(i: Int): Int = (bytes[i shr 3].toInt() shr (7 - (i and 7))) and 1
}

/**
 * Codificador propio de XMA2 mono (el formato de audio de GTA V en Xbox 360).
 * Imita lo que hacen los AWC del juego: frames de 512 muestras en 4 subtramas de 128, un primer frame que se descarta,
 * último frame con recorte de relleno y paquetes de 2048 bytes rellenos con unos.
 *
 * Verificado con el decodificador de FFmpeg (ver XmaEncoderTest); falta probarlo en una consola real.
 */
object XmaEncoder {
    private const val N = 128
    private const val FRAME = 512
    private const val PACKET = 2048
    private const val PAYLOAD_BITS = PACKET * 8 - 32
    private const val GAIN = 32768.0
    private const val SF_STEP = 2
    private const val QMAX = 60
    private const val ALPHA = 0.5
    internal const val PEAK = 0.95

    /** Frecuencias que usa el hardware para repartir las bandas (como get_rate de FFmpeg). */
    fun bandRate(rate: Int) = when {
        rate > 44100 -> 48000
        rate > 32000 -> 44100
        rate > 24000 -> 32000
        else -> 24000
    }

    internal fun sfbOffsets(block: Int, rate: Int): IntArray {
        val r = bandRate(rate)
        val off = ArrayList<Int>()
        off.add(0)
        var band = 1
        for (x in XmaTables.CRITICAL_FREQ.indices) {
            if (off[band - 1] >= block) break
            val o = ((block * 2 * XmaTables.CRITICAL_FREQ[x]) / r + 2) and 3.inv()
            if (o > off[band - 1]) {
                off.add(o)
                band++
            }
            if (o >= block) break
        }
        off[off.size - 1] = block
        return off.toIntArray()
    }

    private val COS: Array<DoubleArray> = Array(N) { k ->
        DoubleArray(2 * N) { n -> cos(Math.PI / N * (n + 0.5 + N / 2.0) * (k + 0.5)) }
    }
    private val WIN = DoubleArray(2 * N) { n -> Math.sin(Math.PI * (n + 0.5) / (2 * N)) }

    private fun mdct(x: DoubleArray, start: Int): DoubleArray {
        val out = DoubleArray(N)
        val w = DoubleArray(2 * N) { x[start + it] * WIN[it] }
        for (k in 0 until N) {
            var s = 0.0
            val c = COS[k]
            for (n in 0 until 2 * N) s += c[n] * w[n]
            out[k] = s
        }
        return out
    }

    private fun analyze(x: DoubleArray): List<DoubleArray> {
        val pad = DoubleArray(N + x.size + 3 * N)
        System.arraycopy(x, 0, pad, N, x.size)
        val nb = (x.size + N - 1) / N + 2
        return List(nb) { mdct(pad, it * N) }
    }

    // ------------------------------------------------------------------ codificación de un frame

    private fun largeVal(bw: BitSink, v: Int) {
        when {
            v < (1 shl 8) -> { bw.put(0, 1); bw.put(v, 8) }
            v < (1 shl 16) -> { bw.put(2, 2); bw.put(v, 16) }
            v < (1 shl 24) -> { bw.put(6, 3); bw.put(v, 24) }
            else -> { bw.put(7, 3); bw.put(v, 31) }
        }
    }

    private val coef0 = lookupMap(XmaTables.COEF0_SYMS, XmaTables.COEF0)
    private val coef1 = lookupMap(XmaTables.COEF1_SYMS, XmaTables.COEF1)
    private val look0 = runLevelMap(XmaTables.LOOK0)
    private val look1 = runLevelMap(XmaTables.LOOK1)
    private val vec4 = lookupMap(XmaTables.VEC4_KEYS, XmaTables.VEC4)
    private val vec2 = lookupMap(XmaTables.VEC2_KEYS, XmaTables.VEC2)

    private fun lookupMap(keys: IntArray, vals: IntArray): HashMap<Int, Int> {
        val m = HashMap<Int, Int>()
        for (i in keys.indices) m[keys[i]] = vals[i]
        return m
    }

    private fun runLevelMap(a: IntArray): HashMap<Int, Int> {
        val m = HashMap<Int, Int>()
        for (v in a) m[((v ushr 24) shl 8) or ((v ushr 16) and 0xFF)] = v and 0xFFFF
        return m
    }

    /** Codifica con run-level q[start..]; con bw == null solo cuenta los bits. Devuelve los bits. */
    private fun runLevel(q: IntArray, start: Int, table: Int, bw: BitSink?): Int {
        val coef = if (table == 0) coef0 else coef1
        val look = if (table == 0) look0 else look1
        val out = bw ?: BitSink()
        val base = out.count
        var pos = start
        val esc = 32 - Integer.numberOfLeadingZeros(N - 1)
        for (p in start until N) {
            val v = q[p]
            if (v == 0) continue
            val run = p - pos
            val lvl = abs(v)
            val sym = if (lvl < 256) look[(run shl 8) or lvl] else null
            if (sym != null) out.vlc(coef.getValue(sym))
            else {
                out.vlc(coef.getValue(0))
                largeVal(out, lvl)
                when {
                    run == 0 -> out.put(0, 1)
                    run <= 4 -> { out.put(2, 2); out.put(run - 1, 2) }
                    else -> { out.put(6, 3); out.put(run - 4, esc) }
                }
            }
            out.put(if (v > 0) 1 else 0, 1)
            pos = p + 1
        }
        if (pos < N) out.vlc(coef.getValue(1))
        return out.count - base
    }

    private fun putCoefs(bw: BitSink, q: IntArray) {
        val mag = IntArray(N) { abs(q[it]) }
        var g = 0
        var cur = N
        while (g < N) {
            if (mag[g] == 0 || mag[g + 1] == 0 || mag[g + 2] == 0 || mag[g + 3] == 0) {
                cur = g + 4
                break
            }
            g += 4
        }
        val start = cur
        val t0 = if (start < N) runLevel(q, start, 0, null) else 0
        val t1 = if (start < N) runLevel(q, start, 1, null) else 0
        val table = if (t0 <= t1) 0 else 1
        bw.put(table, 1)
        var gi = 0
        while (gi < start) {
            val v0 = mag[gi]; val v1 = mag[gi + 1]; val v2 = mag[gi + 2]; val v3 = mag[gi + 3]
            val packed = (v0 shl 12) or (v1 shl 8) or (v2 shl 4) or v3
            val c4 = if (max(max(v0, v1), max(v2, v3)) <= 15) vec4[packed] else null
            if (c4 != null) bw.vlc(c4)
            else {
                bw.vlc(XmaTables.VEC4_ESC)
                for (i in intArrayOf(0, 2)) {
                    val a = mag[gi + i]; val b = mag[gi + i + 1]
                    val c2 = if (max(a, b) <= 15) vec2[(a shl 4) or b] else null
                    if (c2 != null) bw.vlc(c2)
                    else {
                        bw.vlc(XmaTables.VEC2_ESC)
                        for (value in intArrayOf(a, b)) {
                            if (value >= 100) { bw.vlc(XmaTables.VEC1[100]); largeVal(bw, value - 100) }
                            else bw.vlc(XmaTables.VEC1[value])
                        }
                    }
                }
            }
            for (i in 0 until 4) if (mag[gi + i] != 0) bw.put(if (q[gi + i] > 0) 1 else 0, 1)
            gi += 4
        }
        if (start < N) runLevel(q, start, table, bw)
    }

    private fun putScaleFactors(bw: BitSink, sf: IntArray) {
        bw.put(SF_STEP - 1, 2)
        var v = 45 / SF_STEP
        for (b in sf.indices) {
            val d = max(-60, min(60, sf[b] - v))
            bw.vlc(XmaTables.SF[d + 60])
            v += d
        }
    }

    /** Un frame: 4 subtramas (q == null: silencio) con su paso de cuantificación. Termina con el bit "more_frames" = 1. */
    private fun frameBits(
        subs: List<Pair<IntArray?, Int>>,
        sf: IntArray,
        trimStart: Int? = null,
        trimEnd: Int? = null,
    ): BitSink {
        val bw = BitSink()
        bw.put(0, 15) // longitud, se rellena al final
        bw.put(1, 1) // diseño fijo
        repeat(3) { bw.put(1, 1); bw.put(1, 1) } // 3 subtramas de 128 (la cuarta va implícita)
        bw.put(0, 8) // drc
        if (trimStart == null && trimEnd == null) bw.put(0, 1)
        else {
            bw.put(1, 1)
            if (trimStart == null) bw.put(0, 1) else { bw.put(1, 1); bw.put(trimStart, 10) }
            if (trimEnd == null) bw.put(0, 1) else { bw.put(1, 1); bw.put(trimEnd, 10) }
        }
        var sent = false
        for ((k, sub) in subs.withIndex()) {
            val q = sub.first
            val qs = sub.second
            bw.put(0, 1); bw.put(0, 1) // cabecera extendida, bit reservado
            if (q == null || q.all { it == 0 }) { bw.put(0, 1); continue }
            bw.put(1, 1) // transmite coeficientes
            bw.put(0, 1) // num_vec_coeffs sin transmitir
            val step = qs - 90
            check(step in -31..30) { "paso de cuantificación fuera de rango" }
            bw.put(step and 0x3F, 6)
            if (!sent) {
                if (k > 0) bw.put(1, 1)
                putScaleFactors(bw, sf)
                sent = true
            } else bw.put(0, 1)
            putCoefs(bw, q)
        }
        bw.put(1, 1) // bit de relleno
        bw.put(1, 1) // more_frames
        // la longitud del frame va en sus 15 primeros bits
        val len = bw.count
        for (i in 0 until 15) {
            val bit = (len ushr (14 - i)) and 1
            if (bit != 0) bw.bytes[i shr 3] = (bw.bytes[i shr 3].toInt() or (0x80 ushr (i and 7))).toByte()
        }
        return bw
    }

    private fun pack(frames: List<BitSink>): ByteArray {
        val packets = ArrayList<List<BitSink>>()
        var cur = ArrayList<BitSink>()
        var used = 0
        for (f in frames) {
            if (used + f.count > PAYLOAD_BITS) {
                packets.add(cur); cur = ArrayList(); used = 0
            }
            cur.add(f); used += f.count
        }
        if (cur.isNotEmpty()) packets.add(cur)
        val out = ByteArray(packets.size * PACKET)
        for ((pi, fr) in packets.withIndex()) {
            val base = pi * PACKET
            val h = (fr.size shl 26) or (1 shl 8)
            out[base] = (h ushr 24).toByte(); out[base + 1] = (h ushr 16).toByte()
            out[base + 2] = (h ushr 8).toByte(); out[base + 3] = h.toByte()
            var pos = 0
            for ((fi, f) in fr.withIndex()) {
                val last = fi == fr.size - 1
                for (i in 0 until f.count) {
                    val bit = if (last && i == f.count - 1) 0 else f.bit(i)
                    if (bit != 0) {
                        val p = 32 + pos
                        out[base + (p shr 3)] = (out[base + (p shr 3)].toInt() or (0x80 ushr (p and 7))).toByte()
                    }
                    pos++
                }
            }
            while (pos < PAYLOAD_BITS) { // relleno de unos
                val p = 32 + pos
                out[base + (p shr 3)] = (out[base + (p shr 3)].toInt() or (0x80 ushr (p and 7))).toByte()
                pos++
            }
        }
        return out
    }

    // ------------------------------------------------------------------ audio completo

    /** [coarse]: decibelios extra de paso (más = archivo más pequeño y más ruido). */
    internal fun encodeFrames(samples: DoubleArray, rate: Int, coarse: Int, loop: Boolean = false): List<BitSink> {
        val off = sfbOffsets(N, rate)
        val nb = off.size - 1
        var x = samples
        val m = x.maxOfOrNull { abs(it) } ?: 0.0
        if (m > PEAK) { val g = PEAK / m; x = DoubleArray(x.size) { samples[it] * g } }
        val length = x.size
        if (loop) {
            // Bucle exacto, como los motores del juego: delante va el final del bucle (se recorta) y detrás el principio,
            // así lo que suena es justo el audio y el final empalma con el comienzo.
            require(length >= 512 && length % N == 0) { "Un bucle necesita al menos 512 muestras, en múltiplos de 128" }
            val y = x
            x = DoubleArray(length + 512) { y[(it - 256 + length) % length] }
        }
        val neg = DoubleArray(x.size) { -x[it] } // el signo va invertido (comprobado con el decodificador)
        val blocks = ArrayList(analyze(neg))
        while (blocks.size % 4 != 0) blocks.add(DoubleArray(N))
        val frames = ArrayList<BitSink>()
        if (!loop) frames.add(frameBits(List(4) { Pair(null, 90) }, IntArray(nb), trimStart = 512))
        val top = 45 / SF_STEP
        var lastSubs: List<Pair<IntArray?, Int>> = emptyList()
        var lastSf = IntArray(nb)
        for (f in blocks.indices step 4) {
            val blk = blocks.subList(f, f + 4)
            val e = DoubleArray(nb) { i ->
                var s = 0.0
                for (b in blk) { var t = 0.0; for (j in off[i] until off[i + 1]) t += b[j] * b[j]; s += t / (off[i + 1] - off[i]) }
                sqrt(s / 4) + 1e-9
            }
            val emax = e.max()
            val sfRaw = IntArray(nb) { i ->
                val r = 20 * log10(max(e[i] / emax, 1e-3))
                top + Math.rint(ALPHA * r / SF_STEP).toInt()
            }
            val shift = sfRaw.max() - top
            val sf = IntArray(nb) { sfRaw[it] - shift }
            val mxSf = sf.max()
            val subs = ArrayList<Pair<IntArray?, Int>>()
            for (b in blk) {
                val bandstep = DoubleArray(N)
                for (i in 0 until nb) for (j in off[i] until off[i + 1]) bandstep[j] = -((mxSf - sf[i]) * SF_STEP).toDouble()
                var mx = 0.0
                for (j in 0 until N) mx = max(mx, abs(b[j]) * GAIN / 10.0.pow(bandstep[j] / 20))
                if (mx < 0.5) { subs.add(Pair(null, 90)); continue }
                var qs = ceil(20 * log10(mx / QMAX)).toInt() + coarse
                qs = min(max(qs, 59), 120)
                val q = IntArray(N) { j ->
                    val v = Math.rint(b[j] * GAIN / 10.0.pow((qs + bandstep[j]) / 20)).toInt()
                    min(max(v, -(QMAX + 30)), QMAX + 30)
                }
                subs.add(Pair(q, qs))
            }
            frames.add(frameBits(subs, sf, trimStart = if (frames.isEmpty()) 512 else null))
            lastSubs = subs; lastSf = sf
        }
        if (loop) {
            val cut = frames.size * 512 - 384 - length
            check(cut in 0 until 1024) { "Recorte del bucle fuera de rango" }
            frames[frames.size - 1] = frameBits(lastSubs, lastSf, trimStart = if (frames.size == 1) 512 else null, trimEnd = cut)
            return frames
        }
        val tail = (frames.size - 1) * 512 - 256 - x.size
        if (tail in 0 until 1024) frames[frames.size - 1] = frameBits(lastSubs, lastSf, trimEnd = tail)
        return frames
    }

    /**
     * [loop]: el audio se va a repetir sin parar (motores, sirenas…); se recorta a un múltiplo de 128 muestras.
     */
    fun encode(input: DoubleArray, rate: Int, coarse: Int, loop: Boolean = false): XmaStream {
        val samples = if (loop) input.copyOf(input.size / N * N) else input
        val fr = encodeFrames(samples, rate, coarse, loop)
        val data = pack(fr)
        val secs = samples.size.toDouble() / rate
        return XmaStream(data, fr.size, rate, data.size * 8 / max(secs, 1e-9) / 1000, samples.size, peaksOf(samples))
    }

    private fun peaksOf(x: DoubleArray): IntArray {
        val g = (x.maxOfOrNull { abs(it) } ?: 0.0).let { if (it > PEAK) PEAK / it else 1.0 }
        return IntArray(max(1, x.size / 4096)) { k ->
            var m = 0.0
            for (i in k * 4096 until min(x.size, (k + 1) * 4096)) m = max(m, abs(x[i]))
            min(65535, (m * g * 65536).toInt())
        }
    }

    /** Busca el menor "coarse" cuyo resultado no pase de [kbps] (el del juego ronda 56 kbps a 24 kHz). */
    fun encodeForBitrate(samples: DoubleArray, rate: Int, kbps: Int, loop: Boolean = false, onStep: (Int) -> Unit = {}): XmaStream {
        var best: XmaStream? = null
        val secs = samples.size.toDouble() / rate
        var c = 0
        while (c <= 48) {
            onStep(c)
            val s = encode(samples, rate, c, loop)
            best = s
            if (s.data.size * 8 / max(secs, 1e-9) / 1000 <= kbps) break
            c += 3
        }
        return best!!
    }

    /**
     * Codifica para que los datos no pasen de [maxBytes]: primero subiendo el ruido permitido y, si ni así cabe,
     * recortando el final del audio (con un fundido corto). Sirve para que el AWC quepa en el hueco del original.
     */
    fun encodeToFit(samples: DoubleArray, rate: Int, maxBytes: Int, loop: Boolean = false, onStep: (Int) -> Unit = {}): XmaStream {
        var x = samples
        while (true) {
            var last: XmaStream? = null
            var c = 0
            while (c <= 48) {
                onStep(c)
                val s = encode(x, rate, c, loop)
                last = s
                if (s.data.size <= maxBytes) return s
                c += 3
            }
            if (x.size < rate / 4) return last!!
            val n = (x.size * 0.85).toInt()
            val fade = minOf(n, rate * 30 / 1000)
            x = DoubleArray(n) { i -> if (i >= n - fade) samples[i] * (n - i).toDouble() / fade else samples[i] }
        }
    }

    /** Formato de la frecuencia: redondeada, el AWC la guarda en 16 bits. */
    fun clampRate(rate: Int) = rate.coerceIn(8000, 48000)

    internal fun roundHalfEven(v: Double) = Math.rint(v).roundToInt()
}
