package com.libertyv.core.texture

/**
 * Lector de diccionarios de texturas de GTA V para Xbox 360 (.xtd).
 * Entrada: el recurso ya descomprimido, con su cabecera RSC7 de 16 bytes
 * ("RSC7", versión, flags de sistema, flags de gráficos; todo big-endian).
 */
class XtdTexture(
    val name: String,
    val width: Int,
    val height: Int,
    val format: Int,
    val endian: Int,
    val tiled: Boolean,
    /** Dirección base dentro del segmento gráfico. */
    val base: Int,
    val hash: Int,
    /** true si es solo una referencia a una textura de otro diccionario (no trae píxeles). */
    val isReference: Boolean = false,
) {
    val formatName: String get() = if (isReference) "referencia" else XtdReader.FORMAT_NAMES[format] ?: "0x" + format.toString(16)
    val supported: Boolean get() = !isReference && format in XtdReader.SUPPORTED
}

class XtdFile(
    val textures: List<XtdTexture>,
    internal val sys: ByteArray,
    internal var gfx: ByteArray,
    internal val sysFlag: Int,
    internal val gfxFlag: Int,
)

object XtdReader {
    const val FMT_8888 = 0x06
    const val FMT_DXT1 = 0x12
    const val FMT_DXT3 = 0x13
    const val FMT_DXT5 = 0x14
    const val FMT_DXN = 0x31
    const val FMT_8 = 0x02

    val FORMAT_NAMES = mapOf(
        0x06 to "A8R8G8B8", 0x12 to "DXT1", 0x13 to "DXT3", 0x14 to "DXT5", 0x31 to "DXN (ATI2)",
        0x3A to "DXT3A", 0x3B to "DXT5A", 0x02 to "L8", 0x0A to "L8A8", 0x04 to "R5G6B5",
        0x0F to "A4R4G4B4", 0x03 to "A1R5G5B5", 0x08 to "A8", 0x1A to "A16B16G16R16",
    )
    const val FMT_565 = 0x04
    const val FMT_4444 = 0x0F
    const val FMT_1555 = 0x03
    const val FMT_88 = 0x0A
    const val FMT_A8 = 0x08
    const val FMT_DXT3A = 0x3A
    const val FMT_DXT5A = 0x3B
    val SUPPORTED = setOf(
        FMT_8888, FMT_DXT1, FMT_DXT3, FMT_DXT5, FMT_DXN, FMT_8, FMT_565, FMT_4444, FMT_1555, FMT_88, FMT_A8, FMT_DXT3A, FMT_DXT5A,
    )

    private fun beU16(b: ByteArray, o: Int) = ((b[o].toInt() and 0xFF) shl 8) or (b[o + 1].toInt() and 0xFF)

    private fun be32(b: ByteArray, o: Int) =
        ((b[o].toInt() and 0xFF) shl 24) or ((b[o + 1].toInt() and 0xFF) shl 16) or
            ((b[o + 2].toInt() and 0xFF) shl 8) or (b[o + 3].toInt() and 0xFF)

    internal fun segmentSize(flag: Int, baseSize: Int): Int {
        val b = baseSize shl (flag and 0xF)
        var sz = (((flag ushr 17) and 0x7F) + (((flag ushr 11) and 0x3F) shl 1) + (((flag ushr 7) and 0xF) shl 2) +
            (((flag ushr 5) and 3) shl 3) + (((flag ushr 4) and 1) shl 4)) * b
        for (i in 0 until 4) if (((flag ushr (24 + i)) and 1) == 1) sz += b shr (1 + i)
        return sz
    }

    /** Archivo RSC7 completo (con su cabecera de 16 bytes). */
    fun parse(data: ByteArray): XtdFile {
        require(data.size > 16 && String(data, 0, 4, Charsets.ISO_8859_1) == "RSC7") { "No es un recurso RSC7" }
        return parse(data, 16, be32(data, 8), be32(data, 12))
    }

    /** Páginas system + graphics seguidas (sin cabecera), como las da un recurso del RPF. */
    fun parse(data: ByteArray, start: Int, sysFlag: Int, gfxFlag: Int): XtdFile {
        val sysSize = segmentSize(sysFlag, 8192)
        val gfxSize = segmentSize(gfxFlag, 8192)
        require(start + sysSize <= data.size) { "Segmento de sistema fuera del archivo" }
        val sys = data.copyOfRange(start, start + sysSize)
        val gfx = data.copyOfRange(start + sysSize, minOf(data.size, start + sysSize + gfxSize))
        val arr = be32(sys, 0x18) and 0x0FFFFFFF
        val count = be32(sys, 0x1C) ushr 16
        val hashesOff = be32(sys, 0x10) and 0x0FFFFFFF
        val list = ArrayList<XtdTexture>()
        for (i in 0 until count) {
            val p = be32(sys, arr + 4 * i) and 0x0FFFFFFF
            val namePtr = be32(sys, p + 0x20) and 0x0FFFFFFF
            var e = namePtr
            while (e < sys.size && sys[e].toInt() != 0) e++
            val name = String(sys, namePtr, e - namePtr, Charsets.ISO_8859_1)
            val dw0 = be32(sys, p + 0x5C)
            val dw1 = be32(sys, p + 0x60)
            val dw2 = be32(sys, p + 0x64)
            val w = (dw2 and 0x1FFF) + 1
            val h = ((dw2 ushr 13) and 0x1FFF) + 1
            val fmt = dw1 and 0x3F
            // Las "referencias" son objetos más pequeños: el tamaño está en +0x38 y no hay formato de GPU.
            val ref = fmt !in FORMAT_NAMES || w > 8192 || h > 8192
            val hash = be32(sys, hashesOff + 4 * i)
            list.add(
                if (ref) {
                    XtdTexture(name, beU16(sys, p + 0x38).coerceAtLeast(1), beU16(sys, p + 0x3A).coerceAtLeast(1), 0, 0, false, 0, hash, isReference = true)
                } else {
                    XtdTexture(name, w, h, fmt, (dw1 ushr 6) and 3, ((dw0 ushr 31) and 1) == 1, (dw1 ushr 12) shl 12, hash)
                },
            )
        }
        return XtdFile(list, sys, gfx, sysFlag, gfxFlag)
    }

    /** Decodifica la textura a píxeles ARGB (0xAARRGGBB), o null si el formato no está soportado. */
    fun decode(file: XtdFile, t: XtdTexture): IntArray? {
        if (!t.supported) return null
        val w = t.width
        val h = t.height
        val start = if (t.base >= 0x60000000) t.base - 0x60000000 else t.base
        if (start < 0 || start > file.gfx.size) return null
        val logBpb = when (t.format) {
            FMT_DXT1, FMT_DXT3A, FMT_DXT5A -> 3
            FMT_DXT3, FMT_DXT5, FMT_DXN -> 4
            FMT_8888 -> 2
            FMT_565, FMT_4444, FMT_1555, FMT_88 -> 1
            else -> 0
        }
        val block = t.format in setOf(FMT_DXT1, FMT_DXT3, FMT_DXT5, FMT_DXN, FMT_DXT3A, FMT_DXT5A)
        val bw = if (block) (w + 3) / 4 else w
        val bh = if (block) (h + 3) / 4 else h
        val need = bw * bh * (1 shl logBpb)
        val avail = minOf(file.gfx.size - start, if (t.tiled) needTiled(bw, bh, logBpb) else need)
        val raw = swap(file.gfx.copyOfRange(start, start + avail), t.endian)
        val lin = if (t.tiled) untile(raw, bw, bh, logBpb) else raw.copyOf(need)
        val out = IntArray(w * h)
        when (t.format) {
            FMT_8888 -> for (i in 0 until w * h) {
                out[i] = ((lin[i * 4].toInt() and 0xFF) shl 24) or ((lin[i * 4 + 1].toInt() and 0xFF) shl 16) or
                    ((lin[i * 4 + 2].toInt() and 0xFF) shl 8) or (lin[i * 4 + 3].toInt() and 0xFF)
            }
            FMT_8 -> for (i in 0 until w * h) {
                val v = lin[i].toInt() and 0xFF
                out[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
            FMT_A8 -> for (i in 0 until w * h) {
                val v = lin[i].toInt() and 0xFF
                out[i] = (v shl 24) or 0xFFFFFF
            }
            FMT_88 -> for (i in 0 until w * h) {
                val l = lin[i * 2].toInt() and 0xFF
                val a = lin[i * 2 + 1].toInt() and 0xFF
                out[i] = (a shl 24) or (l shl 16) or (l shl 8) or l
            }
            FMT_565, FMT_4444, FMT_1555 -> for (i in 0 until w * h) {
                val v = ((lin[i * 2].toInt() and 0xFF) shl 8) or (lin[i * 2 + 1].toInt() and 0xFF)
                out[i] = when (t.format) {
                    FMT_565 -> (0xFF shl 24) or rgb565(v)
                    FMT_4444 -> (((v shr 12) and 15) * 17 shl 24) or (((v shr 8) and 15) * 17 shl 16) or (((v shr 4) and 15) * 17 shl 8) or ((v and 15) * 17)
                    else -> ((if ((v shr 15) and 1 == 1) 255 else 0) shl 24) or (((v shr 10) and 31) * 255 / 31 shl 16) or (((v shr 5) and 31) * 255 / 31 shl 8) or ((v and 31) * 255 / 31)
                }
            }
            else -> decodeBlocks(lin, bw, bh, w, h, t.format, out)
        }
        return out
    }

    private fun needTiled(bw: Int, bh: Int, logBpb: Int): Int {
        val aw = (bw + 31) / 32 * 32
        val ah = (bh + 31) / 32 * 32
        return aw * ah * (1 shl logBpb)
    }

    internal fun swap(d: ByteArray, endian: Int): ByteArray {
        val b = d.copyOf()
        when (endian) {
            1 -> { var i = 0; while (i + 1 < d.size) { b[i] = d[i + 1]; b[i + 1] = d[i]; i += 2 } }
            2 -> { var i = 0; while (i + 3 < d.size) { for (k in 0..3) b[i + k] = d[i + 3 - k]; i += 4 } }
            3 -> { var i = 0; while (i + 3 < d.size) { b[i] = d[i + 2]; b[i + 1] = d[i + 3]; b[i + 2] = d[i]; b[i + 3] = d[i + 1]; i += 4 } }
        }
        return b
    }

    /** Deshace el "tiling" de la GPU de Xbox 360. bw/bh en bloques (o píxeles si no está comprimida). */
    /** Posición (en bytes) dentro de los datos con "tiling" del bloque (x, y). */
    internal fun tiledOffset(x: Int, y: Int, aw: Int, logBpb: Int): Int {
        val macroX = (x shr 5) shl (logBpb + 7)
        val macroY = ((y shr 5) * (aw shr 5)) shl (logBpb + 7)
        val micro = ((x and 7) + ((y and 0xE) shl 2)) shl logBpb
        val off = macroX + macroY + ((micro and 0xF.inv()) shl 1) + (micro and 0xF) + ((y and 1) shl 4)
        val t = (((off and 0x1FF.inv()) shl 3) + ((y and 16) shl 7) + ((off and 0x1C0) shl 2) +
            (((((y and 8) shr 2) + (x shr 3)) and 3) shl 6) + (off and 0x3F)) shr logBpb
        return t shl logBpb
    }

    internal fun untile(data: ByteArray, bw: Int, bh: Int, logBpb: Int): ByteArray {
        val aw = (bw + 31) / 32 * 32
        val bpb = 1 shl logBpb
        val out = ByteArray(bw * bh * bpb)
        for (y in 0 until bh) {
            for (x in 0 until bw) {
                val macroX = (x shr 5) shl (logBpb + 7)
                val macroY = ((y shr 5) * (aw shr 5)) shl (logBpb + 7)
                val micro = ((x and 7) + ((y and 0xE) shl 2)) shl logBpb
                val off = macroX + macroY + ((micro and 0xF.inv()) shl 1) + (micro and 0xF) + ((y and 1) shl 4)
                val t = (((off and 0x1FF.inv()) shl 3) + ((y and 16) shl 7) + ((off and 0x1C0) shl 2) +
                    (((((y and 8) shr 2) + (x shr 3)) and 3) shl 6) + (off and 0x3F)) shr logBpb
                val s = t * bpb
                if (s + bpb <= data.size) System.arraycopy(data, s, out, (y * bw + x) * bpb, bpb)
            }
        }
        return out
    }

    private fun rgb565(c: Int): Int {
        val r = (c shr 11) and 31
        val g = (c shr 5) and 63
        val b = c and 31
        return ((r * 255 + 15) / 31 shl 16) or ((g * 255 + 31) / 63 shl 8) or ((b * 255 + 15) / 31)
    }

    private fun u16(b: ByteArray, o: Int) = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)

    private fun decodeBlocks(lin: ByteArray, bw: Int, bh: Int, w: Int, h: Int, fmt: Int, out: IntArray) {
        val size = if (fmt == FMT_DXT1 || fmt == FMT_DXT3A || fmt == FMT_DXT5A) 8 else 16
        val px = IntArray(16)
        for (by in 0 until bh) for (bx in 0 until bw) {
            val o = (by * bw + bx) * size
            if (o + size > lin.size) continue
            if (fmt == FMT_DXT5A) {
                val a = alphaBlock(lin, o)
                for (i in 0 until 16) px[i] = (0xFF shl 24) or (a[i] shl 16) or (a[i] shl 8) or a[i]
            } else if (fmt == FMT_DXT3A) {
                for (i in 0 until 16) {
                    val v = ((lin[o + i / 2].toInt() shr (4 * (i % 2))) and 15) * 17
                    px[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
                }
            } else if (fmt == FMT_DXN) {
                val r = alphaBlock(lin, o)
                val g = alphaBlock(lin, o + 8)
                for (i in 0 until 16) {
                    val x = r[i] / 255f * 2 - 1
                    val y = g[i] / 255f * 2 - 1
                    val z = kotlin.math.sqrt(maxOf(0f, 1 - x * x - y * y))
                    px[i] = (0xFF shl 24) or (r[i] shl 16) or (g[i] shl 8) or ((z * 0.5f + 0.5f) * 255f).toInt()
                }
            } else {
                val co = if (fmt == FMT_DXT1) o else o + 8
                val c0 = u16(lin, co)
                val c1 = u16(lin, co + 2)
                val p = IntArray(4)
                p[0] = rgb565(c0); p[1] = rgb565(c1)
                var opaque4 = fmt != FMT_DXT1 || c0 > c1
                fun mix(a: Int, b: Int, wa: Int, wb: Int, d: Int): Int {
                    val r = (((a shr 16) and 255) * wa + ((b shr 16) and 255) * wb) / d
                    val g = (((a shr 8) and 255) * wa + ((b shr 8) and 255) * wb) / d
                    val bl = ((a and 255) * wa + (b and 255) * wb) / d
                    return (r shl 16) or (g shl 8) or bl
                }
                if (opaque4) { p[2] = mix(p[0], p[1], 2, 1, 3); p[3] = mix(p[0], p[1], 1, 2, 3) }
                else { p[2] = mix(p[0], p[1], 1, 1, 2); p[3] = 0 }
                val bits = (lin[co + 4].toInt() and 0xFF) or ((lin[co + 5].toInt() and 0xFF) shl 8) or
                    ((lin[co + 6].toInt() and 0xFF) shl 16) or ((lin[co + 7].toInt() and 0xFF) shl 24)
                val alpha = when (fmt) {
                    FMT_DXT3 -> IntArray(16) { i -> val v = (lin[o + i / 2].toInt() shr (4 * (i % 2))) and 15; v * 17 }
                    FMT_DXT5 -> alphaBlock(lin, o)
                    else -> IntArray(16) { 255 }
                }
                for (i in 0 until 16) {
                    val sel = (bits ushr (2 * i)) and 3
                    val a = if (fmt == FMT_DXT1) (if (!opaque4 && sel == 3) 0 else 255) else alpha[i]
                    px[i] = (a shl 24) or (p[sel] and 0xFFFFFF)
                }
            }
            for (i in 0 until 16) {
                val x = bx * 4 + (i and 3)
                val y = by * 4 + (i shr 2)
                if (x < w && y < h) out[y * w + x] = px[i]
            }
        }
    }

    /** Bloque de 8 bytes de interpolación de un canal (DXT5 alfa / DXN). */
    private fun alphaBlock(b: ByteArray, o: Int): IntArray {
        val a0 = b[o].toInt() and 0xFF
        val a1 = b[o + 1].toInt() and 0xFF
        val t = IntArray(8)
        t[0] = a0; t[1] = a1
        if (a0 > a1) for (i in 1..6) t[i + 1] = ((7 - i) * a0 + i * a1) / 7
        else { for (i in 1..4) t[i + 1] = ((5 - i) * a0 + i * a1) / 5; t[6] = 0; t[7] = 255 }
        var bits = 0L
        for (i in 0 until 6) bits = bits or ((b[o + 2 + i].toLong() and 0xFF) shl (8 * i))
        return IntArray(16) { i -> t[((bits ushr (3 * i)) and 7).toInt()] }
    }
}
