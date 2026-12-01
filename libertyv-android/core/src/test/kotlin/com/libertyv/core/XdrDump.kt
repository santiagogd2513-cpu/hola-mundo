package com.libertyv.core

import com.libertyv.core.model.MeshRenderer
import com.libertyv.core.model.XdrReader
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Desarrollo: lee los .xdr de LV_XDR_DIR y escribe PNG de cada uno en LV_XDR_OUT. */
class XdrDump {
    @Test
    fun render() {
        val dir = System.getenv("LV_XDR_DIR"); val out = System.getenv("LV_XDR_OUT")
        assumeTrue(dir != null && out != null)
        File(out).mkdirs()
        var ok = 0; var fail = 0
        val log = StringBuilder()
        for (f in File(dir).listFiles()!!.filter { it.name.endsWith(".xdr") }.sortedBy { it.name }) {
            try {
                val model = XdrReader.parseRsc7(f.readBytes())
                val r = MeshRenderer(model)
                val w = 360; val h = 360
                val img = BufferedImage(w * 2, h, BufferedImage.TYPE_INT_ARGB)
                img.setRGB(0, 0, w, h, r.render(w, h, 0.6f, 0.4f, 1f), 0, w)
                img.setRGB(w, 0, w, h, r.render(w, h, 2.2f, 0.9f, 1f), 0, w)
                ImageIO.write(img, "png", File(out, f.name + ".png"))
                log.append("${f.name}: ${model.meshes.size} mallas, ${model.vertexCount} vértices, ${model.triangleCount} triángulos\n")
                ok++
            } catch (e: Throwable) {
                log.append("${f.name}: FALLO ${e.message}\n"); fail++
            }
        }
        File(out, "log.txt").writeText(log.toString() + "ok=$ok fallos=$fail\n")
    }
}
