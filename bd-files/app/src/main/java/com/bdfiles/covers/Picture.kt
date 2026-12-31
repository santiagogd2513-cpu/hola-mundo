package com.bdfiles.covers

import kotlin.math.abs
import kotlin.math.roundToInt

/** Una imagen en memoria: un entero ARGB por punto, de arriba abajo. */
class Picture(val width: Int, val height: Int, val argb: IntArray) {
    init { require(width > 0 && height > 0 && argb.size == width * height) }

    val ratio: Double get() = width.toDouble() / height

    fun crop(x: Int, y: Int, w: Int, h: Int): Picture {
        val out = IntArray(w * h)
        for (row in 0 until h) argb.copyInto(out, row * w, (y + row) * width + x, (y + row) * width + x + w)
        return Picture(w, h, out)
    }

    /** Pone [other] encima, con su esquina en ([x], [y]). */
    fun paste(other: Picture, x: Int, y: Int): Picture {
        val out = argb.copyOf()
        for (row in 0 until other.height) other.argb.copyInto(out, (y + row) * width + x, row * other.width, (row + 1) * other.width)
        return Picture(width, height, out)
    }

    /**
     * La deja del tamaño pedido. Si la forma es casi la misma (menos de un 8 % de diferencia) se ajusta entera; si no,
     * se recorta lo que sobra a los lados o arriba y abajo, para no estirarla.
     */
    fun fit(w: Int, h: Int): Picture {
        val want = w.toDouble() / h
        val base = when {
            abs(ratio / want - 1) < 0.08 -> this
            ratio > want -> { val cw = (height * want).roundToInt().coerceIn(1, width); crop((width - cw) / 2, 0, cw, height) }
            else -> { val ch = (width / want).roundToInt().coerceIn(1, height); crop(0, (height - ch) / 2, width, ch) }
        }
        return base.resize(w, h)
    }

    fun resize(w: Int, h: Int): Picture {
        if (w == width && h == height) return this
        val xs = weights(width, w)
        val ys = weights(height, h)
        // Los colores se promedian multiplicados por su transparencia: si no, el borde de un icono coge un halo.
        val mid = FloatArray(w * height * 4)
        for (y in 0 until height) for (x in 0 until w) {
            var a = 0f; var r = 0f; var g = 0f; var b = 0f
            val k = xs[x]
            for (i in k.values.indices) {
                val c = argb[y * width + k.first + i]
                val ca = (c ushr 24) * k.values[i]
                a += ca; r += (c shr 16 and 255) * ca; g += (c shr 8 and 255) * ca; b += (c and 255) * ca
            }
            val o = (y * w + x) * 4
            mid[o] = a; mid[o + 1] = r; mid[o + 2] = g; mid[o + 3] = b
        }
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val k = ys[y]
            for (x in 0 until w) {
                var a = 0f; var r = 0f; var g = 0f; var b = 0f
                for (i in k.values.indices) {
                    val o = ((k.first + i) * w + x) * 4
                    val f = k.values[i]
                    a += mid[o] * f; r += mid[o + 1] * f; g += mid[o + 2] * f; b += mid[o + 3] * f
                }
                fun part(v: Float) = if (a <= 0f) 0 else (v / a).roundToInt().coerceIn(0, 255)
                out[y * w + x] = (a.roundToInt().coerceIn(0, 255) shl 24) or (part(r) shl 16) or (part(g) shl 8) or part(b)
            }
        }
        return Picture(w, h, out)
    }

    /** El color medio, sin transparencia. [dark] entre 0 (negro) y 1 (tal cual). */
    fun average(dark: Double = 1.0): Int {
        var r = 0L; var g = 0L; var b = 0L
        for (c in argb) { r += c shr 16 and 255; g += c shr 8 and 255; b += c and 255 }
        fun part(v: Long) = (v * dark / argb.size).roundToInt().coerceIn(0, 255)
        return (255 shl 24) or (part(r) shl 16) or (part(g) shl 8) or part(b)
    }

    private class Weights(val first: Int, val values: FloatArray)

    companion object {
        fun solid(w: Int, h: Int, color: Int) = Picture(w, h, IntArray(w * h) { color })

        /** Cuánto pesa cada punto de antes en cada punto nuevo (un triángulo que se ensancha al reducir). */
        private fun weights(from: Int, to: Int): Array<Weights> {
            val scale = from.toDouble() / to
            val reach = maxOf(1.0, scale)
            return Array(to) { i ->
                val center = (i + 0.5) * scale - 0.5
                val a = kotlin.math.ceil(center - reach).toInt().coerceIn(0, from - 1)
                val b = kotlin.math.floor(center + reach).toInt().coerceIn(a, from - 1)
                val v = FloatArray(b - a + 1) { maxOf(0.0, 1 - abs(a + it - center) / reach).toFloat() }
                val sum = v.sum()
                if (sum <= 0f) Weights(center.roundToInt().coerceIn(0, from - 1), floatArrayOf(1f))
                else Weights(a, FloatArray(v.size) { v[it] / sum })
            }
        }
    }
}
