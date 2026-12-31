package com.libertyv.core

import com.libertyv.core.audio.AwcFile
import com.libertyv.core.audio.AwcRewriter
import com.libertyv.core.audio.XmaEncoder
import com.libertyv.core.audio.XmaRiff
import com.libertyv.core.io.ByteArraySource
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Modo seguro: mismas pistas que un AWC original, con el audio de varios .xma en orden. Usa LV_AWC si existe. */
class AwcCreateSafeTest {
    @Test
    fun replacesEveryTrackInOrder() {
        val path = System.getenv("LV_AWC")
        assumeTrue(path != null)
        val orig = File(path).readBytes()
        val rw = AwcRewriter(orig)
        val ids = rw.trackIds
        var seed = 3L
        val parts = ids.mapIndexed { i, _ ->
            val secs = 0.5 + i * 0.25
            val pcm = DoubleArray((24000 * secs).toInt()) { seed = (seed * 1103515245L + 12345L) and 0x7fffffffL; ((((seed shr 8) and 0xFFFF).toInt() - 32768) / 32768.0) * 0.2 }
            XmaRiff.read(XmaRiff.wrap(XmaEncoder.encodeForBitrate(pcm, 24000, 48)))
        }
        for ((i, id) in ids.withIndex()) rw.replaceTrack(id, parts[i])
        val out = rw.build()
        val awc = AwcFile(ByteArraySource(out), ConsolePlatform.XBOX360)
        assertEquals(ids.size, awc.tracks.size)
        for ((i, id) in ids.withIndex()) {
            val t = awc.tracks.first { it.id == id }
            assertEquals(parts[i].frames * 512L, t.sampleCount)
            assertEquals(24000, t.sampleRate)
        }
        println("Pistas: ${ids.size} · original ${orig.size} B → nuevo ${out.size} B")
    }
}
