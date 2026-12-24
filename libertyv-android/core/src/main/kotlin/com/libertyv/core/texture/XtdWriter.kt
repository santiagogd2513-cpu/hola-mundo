package com.libertyv.core.texture

/**
 * Escribe una imagen en una textura de un .xtd (solo el nivel principal; los mipmaps no se tocan).
 * Formatos: A8R8G8B8, DXT1, DXT3, DXT5.
 */
object XtdWriter {
    val WRITABLE = setOf(XtdReader.FMT_8888, XtdReader.FMT_DXT1, XtdReader.FMT_DXT3, XtdReader.FMT_DXT5)

    fun canWrite(t: XtdTexture) = t.format in WRITABLE

    /** Mete [argb] (ancho × alto de la textura) en [file]. Lanza IllegalArgumentException si no se puede. */
    fun replace(file: XtdFile, t: XtdTexture, argb: IntArray) {
        require(canWrite(t)) { "Formato ${t.formatName} no soportado para escribir" }
        require(argb.size == t.width * t.height) { "La imagen no tiene el tamaño de la textura" }
        val w = t.width
        val h = t.height
        val fmt = t.format
        val block = fmt != XtdReader.FMT_8888
        val logBpb = when (fmt) { XtdReader.FMT_DXT1 -> 3; XtdReader.FMT_8888 -> 2; else -> 4 }
        val bpb = 1 shl logBpb
        val bw = if (block) (w + 3) / 4 else w
        val bh = if (block) (h + 3) / 4 else h
        val lin = ByteArray(bw * bh * bpb)
        if (!block) {
            for (i in 0 until w * h) {
                lin[i * 4] = (argb[i] ushr 24).toByte(); lin[i * 4 + 1] = (argb[i] shr 16).toByte()
                lin[i * 4 + 2] = (argb[i] shr 8).toByte(); lin[i * 4 + 3] = argb[i].toByte()
            }
        } else {
            val px = IntArray(16)
            for (by in 0 until bh) for (bx in 0 until bw) {
                for (i in 0 until 16) px[i] = argb[minOf(h - 1, by * 4 + (i shr 2)) * w + minOf(w - 1, bx * 4 + (i and 3))]
                encodeBlock(px, fmt, lin, (by * bw + bx) * bpb)
            }
        }
        val start = if (t.base >= 0x60000000) t.base - 0x60000000 else t.base
        val aw = (bw + 31) / 32 * 32
        val gfx = file.gfx.copyOf()
        for (y in 0 until bh) for (x in 0 until bw) {
            val pos = if (t.tiled) start + XtdReader.tiledOffset(x, y, aw, logBpb) else start + (y * bw + x) * bpb
            require(pos + bpb <= gfx.size) { "La textura no cabe en los datos gráficos" }
            System.arraycopy(lin, (y * bw + x) * bpb, gfx, pos, bpb)
        }
        // El intercambio de bytes es su propio inverso, y se aplica por palabras sobre la zona escrita.
        if (t.endian != 0) swapRegion(gfx, start, t, aw, bh, logBpb, bw)
        file.gfx = gfx
    }

    private fun swapRegion(gfx: ByteArray, start: Int, t: XtdTexture, aw: Int, bh: Int, logBpb: Int, bw: Int) {
        // Los datos del bloque ya están en orden "lógico"; hay que dejarlos en el orden de la consola,
        // aplicando el mismo intercambio por palabra que usa la lectura sobre los bytes escritos.
        val bpb = 1 shl logBpb
        for (y in 0 until bh) for (x in 0 until bw) {
            val pos = if (t.tiled) start + XtdReader.tiledOffset(x, y, aw, logBpb) else start + (y * bw + x) * bpb
            val part = XtdReader.swap(gfx.copyOfRange(pos, pos + bpb), t.endian)
            System.arraycopy(part, 0, gfx, pos, bpb)
        }
    }

    /** Recurso RSC7 completo con la gráfica modificada. */
    fun toRsc7(file: XtdFile): ByteArray {
        val out = ByteArray(16 + file.sys.size + file.gfx.size)
        "RSC7".toByteArray(Charsets.ISO_8859_1).copyInto(out)
        fun put(o: Int, v: Int) { out[o] = (v ushr 24).toByte(); out[o + 1] = (v ushr 16).toByte(); out[o + 2] = (v ushr 8).toByte(); out[o + 3] = v.toByte() }
        put(4, ((file.gfxFlag ushr 28) and 0xF) or (((file.sysFlag ushr 28) and 0xF) shl 4))
        put(8, file.sysFlag); put(12, file.gfxFlag)
        file.sys.copyInto(out, 16)
        file.gfx.copyInto(out, 16 + file.sys.size)
        return out
    }

    private fun to565(r: Int, g: Int, b: Int) = ((r * 31 + 127) / 255 shl 11) or ((g * 63 + 127) / 255 shl 5) or ((b * 31 + 127) / 255)
    private fun from565(c: Int): IntArray {
        val r = (c shr 11) and 31; val g = (c shr 5) and 63; val b = c and 31
        return intArrayOf((r * 255 + 15) / 31, (g * 255 + 31) / 63, (b * 255 + 15) / 31)
    }

    private fun encodeBlock(px: IntArray, fmt: Int, out: ByteArray, o: Int) {
        var co = o
        when (fmt) {
            XtdReader.FMT_DXT3 -> {
                for (i in 0 until 8) {
                    val a0 = (px[2 * i] ushr 24) and 0xFF
                    val a1 = (px[2 * i + 1] ushr 24) and 0xFF
                    out[o + i] = ((a0 + 8) / 17 or (((a1 + 8) / 17) shl 4)).toByte()
                }
                co = o + 8
            }
            XtdReader.FMT_DXT5 -> {
                encodeAlpha(IntArray(16) { (px[it] ushr 24) and 0xFF }, out, o)
                co = o + 8
            }
        }
        // Color: caja delimitadora en RGB.
        var minR = 255; var minG = 255; var minB = 255; var maxR = 0; var maxG = 0; var maxB = 0
        var anyTransparent = false
        for (p in px) {
            if (fmt == XtdReader.FMT_DXT1 && ((p ushr 24) and 0xFF) < 128) { anyTransparent = true; continue }
            val r = (p shr 16) and 255; val g = (p shr 8) and 255; val b = p and 255
            if (r < minR) minR = r; if (g < minG) minG = g; if (b < minB) minB = b
            if (r > maxR) maxR = r; if (g > maxG) maxG = g; if (b > maxB) maxB = b
        }
        if (minR > maxR) { minR = 0; minG = 0; minB = 0; maxR = 0; maxG = 0; maxB = 0 }
        // Pequeño recorte hacia dentro de la caja: mejora el error medio.
        val ir = (maxR - minR) / 16; val ig = (maxG - minG) / 16; val ib = (maxB - minB) / 16
        var c0 = to565(maxR - ir, maxG - ig, maxB - ib)
        var c1 = to565(minR + ir, minG + ig, minB + ib)
        val threeColor = fmt == XtdReader.FMT_DXT1 && anyTransparent
        if (threeColor) { if (c0 > c1) { val t = c0; c0 = c1; c1 = t } }
        else if (c0 < c1) { val t = c0; c0 = c1; c1 = t }
        val e0 = from565(c0); val e1 = from565(c1)
        val pal = Array(4) { IntArray(3) }
        pal[0] = e0; pal[1] = e1
        if (!threeColor && c0 != c1) {
            pal[2] = IntArray(3) { (2 * e0[it] + e1[it]) / 3 }
            pal[3] = IntArray(3) { (e0[it] + 2 * e1[it]) / 3 }
        } else if (threeColor) {
            pal[2] = IntArray(3) { (e0[it] + e1[it]) / 2 }
            pal[3] = IntArray(3)
        } else { pal[2] = e0; pal[3] = e0 }
        var bits = 0
        for (i in 0 until 16) {
            val p = px[i]
            val sel = if (threeColor && ((p ushr 24) and 0xFF) < 128) 3 else {
                var best = 0; var bd = Int.MAX_VALUE
                val limit = if (threeColor) 3 else 4
                for (k in 0 until limit) {
                    val dr = ((p shr 16) and 255) - pal[k][0]; val dg = ((p shr 8) and 255) - pal[k][1]; val db = (p and 255) - pal[k][2]
                    val d = dr * dr + dg * dg + db * db
                    if (d < bd) { bd = d; best = k }
                }
                best
            }
            bits = bits or (sel shl (2 * i))
        }
        out[co] = c0.toByte(); out[co + 1] = (c0 shr 8).toByte(); out[co + 2] = c1.toByte(); out[co + 3] = (c1 shr 8).toByte()
        for (k in 0 until 4) out[co + 4 + k] = (bits ushr (8 * k)).toByte()
    }

    private fun encodeAlpha(a: IntArray, out: ByteArray, o: Int) {
        val mn = a.min(); val mx = a.max()
        // Modo de 8 valores: a0 > a1.
        val a0 = mx; val a1 = mn
        val t = IntArray(8)
        t[0] = a0; t[1] = a1
        if (a0 > a1) for (i in 1..6) t[i + 1] = ((7 - i) * a0 + i * a1) / 7 else for (i in 2..7) t[i] = a0
        out[o] = a0.toByte(); out[o + 1] = a1.toByte()
        var bits = 0L
        for (i in 0 until 16) {
            var best = 0; var bd = Int.MAX_VALUE
            for (k in 0 until 8) { val d = Math.abs(a[i] - t[k]); if (d < bd) { bd = d; best = k } }
            bits = bits or (best.toLong() shl (3 * i))
        }
        for (k in 0 until 6) out[o + 2 + k] = (bits ushr (8 * k)).toByte()
    }
}
