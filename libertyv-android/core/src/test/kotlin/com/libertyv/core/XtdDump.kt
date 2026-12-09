package com.libertyv.core

import com.libertyv.core.texture.XtdReader
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Vuelca las texturas de un .xtd (LV_XTD) a RGBA crudo en LV_XTD_OUT para compararlas con la referencia en Python. */
class XtdDump {
    @Test
    fun dump() {
        val src = System.getenv("LV_XTD")
        val out = System.getenv("LV_XTD_OUT")
        assumeTrue(src != null && out != null)
        val f = XtdReader.parse(File(src).readBytes())
        File(out).mkdirs()
        for ((i, t) in f.textures.withIndex()) {
            val px = XtdReader.decode(f, t) ?: continue
            val b = ByteArray(px.size * 4)
            for (k in px.indices) {
                b[k * 4] = (px[k] shr 16).toByte(); b[k * 4 + 1] = (px[k] shr 8).toByte()
                b[k * 4 + 2] = px[k].toByte(); b[k * 4 + 3] = (px[k] shr 24).toByte()
            }
            File(out, "$i.${t.width}x${t.height}.rgba").writeBytes(b)
        }
    }
}
