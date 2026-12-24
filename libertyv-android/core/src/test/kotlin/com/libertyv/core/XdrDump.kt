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
        for (f in File(dir).listFiles()!!.filter { it.name.substringAfterLast('.') in setOf("xdr", "xdd", "xft") }.sortedBy { it.name }) {
            try {
                val bytes = f.readBytes()
                fun be(o: Int) = ((bytes[o].toInt() and 0xFF) shl 24) or ((bytes[o + 1].toInt() and 0xFF) shl 16) or ((bytes[o + 2].toInt() and 0xFF) shl 8) or (bytes[o + 3].toInt() and 0xFF)
                val ext = f.name.substringAfterLast('.')
                val model = when (ext) {
                    "xdd" -> XdrReader.parseDictionary(bytes, 16, be(8), be(12)).also { log.append("  ${it.size} dibujables\n") }.let { l -> XdrReader.combine(l.map { it.second }) }
                    "xft" -> XdrReader.parseFragment(bytes, 16, be(8), be(12))
                    else -> XdrReader.parseRsc7(bytes)
                }
                val xtdFile = File(dir, f.name.substringBeforeLast('.') + ".xtd").takeIf { it.exists() }
                    ?: File(dir, f.name.substringBeforeLast('.').removeSuffix("_hi") + ".xtd").takeIf { it.exists() }
                val xtd = xtdFile?.let { runCatching { com.libertyv.core.texture.XtdReader.parse(it.readBytes()) }.getOrNull() }
                val r = MeshRenderer(model)
                r.textures = MeshRenderer.texturesFor(model, xtd)
                log.append("  texturas: ${model.shaderTextures} -> ${r.textures.keys}\n")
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
