package com.bdfiles.covers

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.roundToInt

/** Las imágenes DDS normales de PC (cabecera de 128 bytes, puntos en orden): lo que Freestyle guarda por dentro. */
object Dds {
    const val HEADER = 128

    /** Comprime a DXT5. Ancho y alto tienen que ser múltiplos de 4. */
    fun encode(p: Picture): ByteArray {
        require(p.width % 4 == 0 && p.height % 4 == 0)
        val body = p.width * p.height
        val out = ByteBuffer.allocate(HEADER + body).order(ByteOrder.LITTLE_ENDIAN)
        out.put("DDS ".toByteArray(Charsets.US_ASCII))
        out.putInt(4, 124).putInt(8, 0x81007).putInt(12, p.height).putInt(16, p.width).putInt(20, body)
        out.putInt(76, 32).putInt(80, 4)
        out.position(84); out.put("DXT5".toByteArray(Charsets.US_ASCII))
        out.putInt(108, 0x1000)
        out.position(HEADER)
        val block = IntArray(16)
        for (by in 0 until p.height step 4) for (bx in 0 until p.width step 4) {
            for (i in 0 until 16) block[i] = p.argb[(by + i / 4) * p.width + bx + i % 4]
            putAlpha(out, block)
            putColor(out, block)
        }
        return out.array()
    }

    private fun putAlpha(out: ByteBuffer, block: IntArray) {
        var hi = 0; var lo = 255
        for (c in block) { val a = c ushr 24; if (a > hi) hi = a; if (a < lo) lo = a }
        out.put(hi.toByte()); out.put(lo.toByte())
        var bits = 0L
        if (hi != lo) for (i in 0 until 16) {
            // 0 = hi, 1 = lo, y del 2 al 7 los seis pasos de en medio.
            val step = ((hi - (block[i] ushr 24)) * 7f / (hi - lo)).roundToInt()
            val code = when (step) { 0 -> 0; 7 -> 1; else -> step + 1 }
            bits = bits or (code.toLong() shl (3 * i))
        }
        for (i in 0 until 6) out.put((bits shr (8 * i)).toByte())
    }

    private fun pack(r: Float, g: Float, b: Float): Int =
        ((r * 31 / 255).roundToInt().coerceIn(0, 31) shl 11) or
            ((g * 63 / 255).roundToInt().coerceIn(0, 63) shl 5) or
            (b * 31 / 255).roundToInt().coerceIn(0, 31)

    private fun red(c: Int) = (c shr 11 and 31).let { it shl 3 or (it shr 2) }
    private fun green(c: Int) = (c shr 5 and 63).let { it shl 2 or (it shr 4) }
    private fun blue(c: Int) = (c and 31).let { it shl 3 or (it shr 2) }

    private class Fit(val c0: Int, val c1: Int, val codes: IntArray, val error: Long)

    /** Para dos extremos dados, el mejor de los cuatro tonos para cada punto. Siempre con c0 ≥ c1. */
    private fun match(a: Int, b: Int, block: IntArray): Fit {
        val c0 = maxOf(a, b); val c1 = minOf(a, b)
        val r = IntArray(4); val g = IntArray(4); val bl = IntArray(4)
        r[0] = red(c0); g[0] = green(c0); bl[0] = blue(c0); r[1] = red(c1); g[1] = green(c1); bl[1] = blue(c1)
        for ((k, w) in listOf(2 to 2, 3 to 1)) {
            r[k] = (r[0] * w + r[1] * (3 - w)) / 3; g[k] = (g[0] * w + g[1] * (3 - w)) / 3; bl[k] = (bl[0] * w + bl[1] * (3 - w)) / 3
        }
        val codes = IntArray(16)
        var total = 0L
        for (i in 0 until 16) {
            val c = block[i]
            var best = Int.MAX_VALUE
            for (k in 0 until 4) {
                val dr = (c shr 16 and 255) - r[k]; val dg = (c shr 8 and 255) - g[k]; val db = (c and 255) - bl[k]
                val e = dr * dr + dg * dg + db * db
                if (e < best) { best = e; codes[i] = k }
            }
            total += best
        }
        return Fit(c0, c1, codes, total)
    }

    private fun putColor(out: ByteBuffer, block: IntArray) {
        val n = 16f
        val m = FloatArray(3)
        val px = Array(16) { i -> val c = block[i]; floatArrayOf((c shr 16 and 255).toFloat(), (c shr 8 and 255).toFloat(), (c and 255).toFloat()) }
        for (p in px) for (k in 0..2) m[k] += p[k] / n
        val cov = Array(3) { FloatArray(3) }
        for (p in px) for (i in 0..2) for (j in 0..2) cov[i][j] += (p[i] - m[i]) * (p[j] - m[j])
        // La dirección en la que más cambia el color del cuadrito; los extremos salen de ahí.
        var v = floatArrayOf(cov[0][0], cov[1][1], cov[2][2]).let { d ->
            val top = d.indices.maxByOrNull { d[it] }!!
            cov[top].copyOf()
        }
        repeat(6) {
            val w = FloatArray(3) { i -> cov[i][0] * v[0] + cov[i][1] * v[1] + cov[i][2] * v[2] }
            val big = w.maxOf { abs(it) }
            if (big > 0f) v = FloatArray(3) { i -> w[i] / big }
        }
        val len = v[0] * v[0] + v[1] * v[1] + v[2] * v[2]
        var best = if (len < 1e-6f) pack(m[0], m[1], m[2]).let { match(it, it, block) } else {
            var lo = Float.MAX_VALUE; var hi = -Float.MAX_VALUE
            for (p in px) {
                val t = ((p[0] - m[0]) * v[0] + (p[1] - m[1]) * v[1] + (p[2] - m[2]) * v[2]) / len
                if (t < lo) lo = t
                if (t > hi) hi = t
            }
            match(pack(m[0] + v[0] * hi, m[1] + v[1] * hi, m[2] + v[2] * hi), pack(m[0] + v[0] * lo, m[1] + v[1] * lo, m[2] + v[2] * lo), block)
        }
        // Con el reparto de tonos ya hecho, se buscan los extremos que mejor lo cumplen (mínimos cuadrados).
        repeat(3) {
            var aa = 0f; var bb = 0f; var ab = 0f
            val ax = FloatArray(3); val bx = FloatArray(3)
            for (i in 0 until 16) {
                val a = when (best.codes[i]) { 0 -> 1f; 1 -> 0f; 2 -> 2f / 3; else -> 1f / 3 }
                val b = 1 - a
                aa += a * a; bb += b * b; ab += a * b
                for (k in 0..2) { ax[k] += a * px[i][k]; bx[k] += b * px[i][k] }
            }
            val det = aa * bb - ab * ab
            if (abs(det) < 1e-4f) return@repeat
            fun first(k: Int) = (ax[k] * bb - bx[k] * ab) / det
            fun second(k: Int) = (bx[k] * aa - ax[k] * ab) / det
            val next = match(pack(first(0), first(1), first(2)), pack(second(0), second(1), second(2)), block)
            if (next.error < best.error) best = next
        }
        out.putShort(best.c0.toShort()); out.putShort(best.c1.toShort())
        var bits = 0
        if (best.c0 != best.c1) for (i in 0 until 16) bits = bits or (best.codes[i] shl (2 * i))
        out.putInt(bits)
    }

    /** Lee la DDS que empieza en [at]. Null si no lo es, si es de otro tipo o si no cabe en los datos. */
    fun decode(data: ByteArray, at: Int = 0): Picture? {
        if (at < 0 || at > data.size - HEADER) return null
        val d = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        if (String(data, at, 4, Charsets.ISO_8859_1) != "DDS ") return null
        val h = d.getInt(at + 12); val w = d.getInt(at + 16)
        if (w !in 1..4096 || h !in 1..4096) return null
        val kind = String(data, at + 84, 4, Charsets.ISO_8859_1)
        val start = at + HEADER
        val out = IntArray(w * h)
        if (d.getInt(at + 80) and 4 == 0) {
            if (d.getInt(at + 88) != 32 || start + w * h * 4 > data.size) return null
            val opaque = d.getInt(at + 104) == 0
            for (i in out.indices) out[i] = d.getInt(start + i * 4).let { if (opaque) it or (255 shl 24) else it }
            return Picture(w, h, out)
        }
        val size = when (kind) { "DXT1" -> 8; "DXT3", "DXT5" -> 16; else -> return null }
        val bw = (w + 3) / 4; val bh = (h + 3) / 4
        if (start + bw * bh * size > data.size) return null
        val alpha = IntArray(16)
        val tones = IntArray(4)
        for (by in 0 until bh) for (bx in 0 until bw) {
            val o = start + (by * bw + bx) * size
            alpha.fill(255)
            if (kind == "DXT5") {
                val a0 = data[o].toInt() and 255; val a1 = data[o + 1].toInt() and 255
                var bits = 0L
                for (i in 0 until 6) bits = bits or ((data[o + 2 + i].toLong() and 255) shl (8 * i))
                for (i in 0 until 16) {
                    val k = (bits shr (3 * i) and 7).toInt()
                    alpha[i] = when {
                        k == 0 -> a0
                        k == 1 -> a1
                        a0 > a1 -> ((8 - k) * a0 + (k - 1) * a1) / 7
                        k == 6 -> 0
                        k == 7 -> 255
                        else -> ((6 - k) * a0 + (k - 1) * a1) / 5
                    }
                }
            } else if (kind == "DXT3") {
                val bits = d.getLong(o)
                for (i in 0 until 16) alpha[i] = (bits shr (4 * i) and 15).toInt() * 17
            }
            val c = o + size - 8
            val c0 = d.getShort(c).toInt() and 0xFFFF; val c1 = d.getShort(c + 2).toInt() and 0xFFFF
            val four = kind != "DXT1" || c0 > c1
            fun mix(p: Int, q: Int, of: Int): Int =
                ((red(c0) * p + red(c1) * q) / of shl 16) or ((green(c0) * p + green(c1) * q) / of shl 8) or ((blue(c0) * p + blue(c1) * q) / of)
            tones[0] = mix(1, 0, 1); tones[1] = mix(0, 1, 1)
            tones[2] = if (four) mix(2, 1, 3) else mix(1, 1, 2)
            tones[3] = if (four) mix(1, 2, 3) else 0
            val codes = d.getInt(c + 4)
            for (i in 0 until 16) {
                val x = bx * 4 + i % 4; val y = by * 4 + i / 4
                if (x >= w || y >= h) continue
                val k = codes ushr (2 * i) and 3
                val a = if (!four && k == 3) 0 else alpha[i]
                out[y * w + x] = (a shl 24) or tones[k]
            }
        }
        return Picture(w, h, out)
    }
}
