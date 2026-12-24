package com.libertyv.core

import com.libertyv.core.texture.XtdFile
import com.libertyv.core.texture.XtdReader
import com.libertyv.core.texture.XtdTexture
import com.libertyv.core.texture.XtdWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XtdWriterTest {
    private fun image(w: Int, h: Int) = IntArray(w * h) { i ->
        val x = i % w; val y = i / w
        (((x * 255 / w) shl 16) or ((y * 255 / h) shl 8) or ((x + y) * 255 / (w + h))) or ((if (x > w / 2) 255 else 90) shl 24)
    }

    private fun roundTrip(fmt: Int, w: Int, h: Int, endian: Int, tiled: Boolean): Pair<IntArray, IntArray> {
        val t = XtdTexture("t", w, h, fmt, endian, tiled, 0x60000000, 0)
        val f = XtdFile(listOf(t), ByteArray(0), ByteArray(1 shl 20), 0, 0)
        val img = image(w, h).let { im -> if (fmt == XtdReader.FMT_DXT1) IntArray(im.size) { im[it] or (0xFF shl 24) } else im }
        XtdWriter.replace(f, t, img)
        return img to XtdReader.decode(f, t)!!
    }

    private fun maxErr(a: IntArray, b: IntArray, alpha: Boolean): Int {
        var m = 0
        for (i in a.indices) for (s in (if (alpha) listOf(24, 16, 8, 0) else listOf(16, 8, 0))) {
            m = maxOf(m, Math.abs(((a[i] ushr s) and 255) - ((b[i] ushr s) and 255)))
        }
        return m
    }

    @Test fun argbIsExact() {
        for (e in 0..3) for (tiled in listOf(true, false)) {
            val (a, b) = roundTrip(XtdReader.FMT_8888, 64, 64, e, tiled)
            assertEquals(0, maxErr(a, b, true))
        }
    }

    @Test fun dxtRoundTripIsClose() {
        for (fmt in listOf(XtdReader.FMT_DXT1, XtdReader.FMT_DXT3, XtdReader.FMT_DXT5)) for (e in 0..3) for (tiled in listOf(true, false)) {
            val (a, b) = roundTrip(fmt, 128, 64, e, tiled)
            val err = maxErr(a, b, fmt != XtdReader.FMT_DXT1)
            assertTrue("fmt=$fmt endian=$e tiled=$tiled err=$err", err < 40)
        }
    }

    @Test fun nonPowerOfTwoAndSmall() {
        val (a, b) = roundTrip(XtdReader.FMT_DXT5, 36, 20, 1, true)
        assertTrue(maxErr(a, b, true) < 40)
    }
}
