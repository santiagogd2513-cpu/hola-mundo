package com.libertyv.core

import com.libertyv.core.io.FileChannelSource
import com.libertyv.core.rpf.NestedSearch
import com.libertyv.core.rpf.Rpf7Archive
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

/** Desarrollo: busca LV_QUERY en LV_RPF (con todos sus RPF anidados) y escribe los resultados en LV_OUT. */
class NestedSearchReal {
    @Test
    fun run() {
        val rpf = System.getenv("LV_RPF"); val keyFile = System.getenv("LV_KEY"); val q = System.getenv("LV_QUERY"); val out = System.getenv("LV_OUT")
        assumeTrue(rpf != null && keyFile != null && q != null && out != null)
        val key = File(keyFile).readBytes()
        val raf = RandomAccessFile(rpf, "r")
        val a = Rpf7Archive.open(FileChannelSource(raf.channel, raf), ConsolePlatform.XBOX360, key, File(rpf).name)
        val sb = StringBuilder()
        val t0 = System.currentTimeMillis()
        val st = NestedSearch.search(a, q, { src, n -> Rpf7Archive.open(src, ConsolePlatform.XBOX360, key, n) }, onHit = { sb.append(it.displayPath).append('\n') })
        sb.append("RPF recorridos=${st.archives} omitidos=${st.skipped} resultados=${st.hits} ms=${System.currentTimeMillis() - t0}\n")
        File(out).writeText(sb.toString())
    }
}
