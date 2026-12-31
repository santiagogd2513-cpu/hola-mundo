package com.libertyv.core

import com.libertyv.core.io.ByteArraySource
import com.libertyv.core.io.FileChannelSource
import com.libertyv.core.rpf.Rpf7Archive
import com.libertyv.core.rpf.RpfFileEntry
import com.libertyv.core.rpf.RpfResource
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

/**
 * Herramienta de desarrollo: extrae un RPF anidado (LV_PATH = ruta/de/carpetas separadas por '|') de LV_RPF
 * a LV_OUT; los recursos salen en formato RSC7. Solo se ejecuta si existen las variables de entorno.
 */
class RpfExtractDump {
    @Test
    fun extract() {
        val rpf = System.getenv("LV_RPF"); val keyFile = System.getenv("LV_KEY"); val out = System.getenv("LV_OUT")
        assumeTrue(rpf != null && keyFile != null && out != null)
        val key = File(keyFile).readBytes()
        val raf = RandomAccessFile(rpf, "r")
        var a = Rpf7Archive.open(FileChannelSource(raf.channel, raf), ConsolePlatform.XBOX360, key, "root")
        val chain = (System.getenv("LV_PATH") ?: "").split("|").filter { it.isNotBlank() }
        for (p in chain) {
            val e = a.root.allFiles().first { it.path.equals(p, true) || it.path.endsWith(p, true) }
            a = Rpf7Archive.open(ByteArraySource(a.openContent(e).use { it.readBytes() }), ConsolePlatform.XBOX360, key, e.name)
        }
        File(out).mkdirs()
        for (e in a.root.allFiles()) {
            val bytes = if (e is RpfResource) a.openRsc7(e).use { it.readBytes() } else a.openContent(e).use { it.readBytes() }
            File(out, e.name).writeBytes(bytes)
        }
    }
}
