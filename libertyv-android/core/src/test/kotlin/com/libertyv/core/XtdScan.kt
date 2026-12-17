package com.libertyv.core

import com.libertyv.core.texture.XtdReader
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Desarrollo: recorre los .xtd de LV_XTD_DIR, cuenta formatos y guarda una hoja de PNG con los de LV_XTD_OUT. */
class XtdScan {
    @Test
    fun scan() {
        val dir = System.getenv("LV_XTD_DIR"); val out = System.getenv("LV_XTD_OUT")
        assumeTrue(dir != null && out != null)
        File(out).mkdirs()
        val count = HashMap<String, Int>()
        val seen = HashSet<String>()
        for (f in File(dir).listFiles()!!.filter { it.name.endsWith(".xtd") }.sortedBy { it.name }) {
            val x = try { XtdReader.parse(f.readBytes()) } catch (e: Throwable) { count["FALLO parse"] = (count["FALLO parse"] ?: 0) + 1; continue }
            for (t in x.textures) {
                val k = t.formatName + if (t.isReference) "" else if (t.tiled) " tiled" else " lineal"
                count[k] = (count[k] ?: 0) + 1
                if (seen.add(k) && t.supported) {
                    val px = XtdReader.decode(x, t) ?: continue
                    val img = BufferedImage(t.width, t.height, BufferedImage.TYPE_INT_ARGB)
                    img.setRGB(0, 0, t.width, t.height, px, 0, t.width)
                    ImageIO.write(img, "png", File(out, "${k.replace(' ', '_').replace('(', '_').replace(')', '_')}_${f.name}_${t.name}.png"))
                }
            }
        }
        File(out, "formatos.txt").writeText(count.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}: ${it.value}" })
    }
}
