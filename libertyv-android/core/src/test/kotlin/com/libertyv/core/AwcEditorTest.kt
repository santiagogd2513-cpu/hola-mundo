package com.libertyv.core

import com.libertyv.core.audio.AwcBuilder
import com.libertyv.core.audio.AwcFile
import com.libertyv.core.audio.AwcRewriter
import com.libertyv.core.audio.AwcSong
import com.libertyv.core.audio.AwcStreamWriter
import com.libertyv.core.audio.PcmShorts
import com.libertyv.core.audio.PcmTools
import com.libertyv.core.audio.XmaEncoder
import com.libertyv.core.io.ByteArraySource
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class AwcEditorTest {
    private fun tone(n: Int, hz: Double = 440.0, rate: Int = 32000) = DoubleArray(n) { 0.4 * sin(2 * PI * hz * it / rate) }
    private fun u16(b: ByteArray, o: Int) = ((b[o].toInt() and 0xFF) shl 8) or (b[o + 1].toInt() and 0xFF)
    private fun u32(b: ByteArray, o: Int) = (u16(b, o) shl 16) or u16(b, o + 2)

    private class Chunk(val tag: Int, val off: Int, val size: Int)

    /** Trozos de cada pista, por id. */
    private fun chunks(b: ByteArray): Map<Int, List<Chunk>> {
        val n = u32(b, 8)
        var p = 16 + if (u16(b, 4) and 1 != 0) 2 * n else 0
        val infos = List(n) { u32(b, p + 4 * it) }
        p += 4 * n
        return infos.associate { i ->
            (i and 0x1FFFFFFF) to List(i ushr 29) {
                val q = (u32(b, p).toLong() shl 32) or (u32(b, p + 4).toLong() and 0xFFFFFFFFL); p += 8
                Chunk((q ushr 56).toInt() and 0xFF, (q and 0xFFFFFFF).toInt(), ((q ushr 28) and 0xFFFFFFF).toInt())
            }
        }
    }

    private fun sample(): ByteArray = AwcBuilder.build(
        listOf(
            AwcBuilder.Track(900, XmaEncoder.encode(tone(20000), 32000, 12)),
            AwcBuilder.Track(5, XmaEncoder.encode(tone(1000), 32000, 12)),
            AwcBuilder.Track(70, XmaEncoder.encode(tone(12800), 32000, 12, loop = true), loop = true),
        ),
    )

    @Test
    fun elAwcDesdeCeroSeLeeYLlevaLosDatosDelJuego() {
        val b = sample()
        val awc = AwcFile(ByteArraySource(b), ConsolePlatform.XBOX360)
        assertEquals(listOf(5, 70, 900), awc.tracks.map { it.id }) // ordenadas por id: el juego busca por mitades
        assertEquals(listOf(0, 3, 7), List(3) { u16(b, 16 + 2 * it) }) // la corta no lleva más picos
        val all = chunks(b)
        for ((id, list) in all) {
            assertEquals(list.map { it.tag }.sorted(), list.map { it.tag })
            val data = list.first { it.tag == 0x55 }
            assertEquals(0, data.off % 2048)
            val f = list.first { it.tag == 0xFA }.off
            val seek = list.first { it.tag == 0xA3 }
            assertEquals(data.size / 2048, seek.size / 4)
            assertEquals(u32(b, f), u32(b, seek.off + seek.size - 4)) // la última búsqueda es el total de muestras
            assertEquals(5, b[f + 19].toInt())
            val end = u16(b, f + 16)
            val (len, loop) = when (id) { 900 -> 20000 to false; 5 -> 1000 to false; else -> 12800 to true }
            assertEquals(len / 128, end)
            assertEquals(if (loop) 0 else -1, u32(b, f + 4))
            assertEquals(if (loop) 3 else 0, u16(b, f + 12))
            assertEquals(if (loop) end + 3 else 0, u16(b, f + 14))
            assertEquals(maxOf(1, end * 128 / 4096) - 1, (list.firstOrNull { it.tag == 0x36 }?.size ?: 0) / 2)
        }
        assertArrayEquals(b, AwcRewriter(b).build())
    }

    @Test
    fun reemplazarRehaceFinPicosYBusquedaSinTocarLasDemas() {
        val b = sample()
        val rw = AwcRewriter(b)
        assertTrue(rw.isLoop(70)); assertFalse(rw.isLoop(5))
        rw.replaceTrack(5, XmaEncoder.encode(tone(50000), 32000, 0))   // ahora necesita trozo de picos
        rw.replaceTrack(900, XmaEncoder.encode(tone(1000), 32000, 12)) // y esta ya no
        val out = rw.build()
        val all = chunks(out)
        assertEquals(listOf(0x36, 0x55, 0xA3, 0xFA), all.getValue(5).map { it.tag })
        assertEquals(listOf(0x55, 0xA3, 0xFA), all.getValue(900).map { it.tag })
        assertEquals(listOf(0, 4, 8), List(3) { u16(out, 16 + 2 * it) })
        assertTrue(all.values.flatten().filter { it.tag == 0x55 }.all { it.off % 2048 == 0 })
        assertEquals(50000 / 128, u16(out, all.getValue(5).first { it.tag == 0xFA }.off + 16))
        val seek = all.getValue(5).first { it.tag == 0xA3 }
        assertEquals(u32(out, all.getValue(5).first { it.tag == 0xFA }.off), u32(out, seek.off + seek.size - 4))
        // la que no se tocó sigue con los mismos bytes
        val before = chunks(b).getValue(70).first { it.tag == 0x55 }
        val after = all.getValue(70).first { it.tag == 0x55 }
        assertArrayEquals(b.copyOfRange(before.off, before.off + before.size), out.copyOfRange(after.off, after.off + after.size))
        assertEquals(3, AwcFile(ByteArraySource(out), ConsolePlatform.XBOX360).tracks.size)
        assertArrayEquals(out, AwcRewriter(out).build())
    }

    @Test
    fun losNombresYLosNumerosDanElId() {
        assertEquals(1234, AwcBuilder.parseId(" 1234 "))
        assertEquals(0x1F, AwcBuilder.parseId("0x1f"))
        assertEquals(AwcStreamWriter.idOf("hola"), AwcBuilder.parseId("HOLA"))
        for (bad in listOf("", "0", "0xzz", "99999999999", "536870912")) assertNull(bad, AwcBuilder.parseId(bad))
        val x = XmaEncoder.encode(tone(1000), 32000, 12)
        try { AwcBuilder.build(listOf(AwcBuilder.Track(1, x), AwcBuilder.Track(1, x))); fail() } catch (_: IllegalArgumentException) {}
    }

    @Test
    fun laCancionRehechaConservaIdsVolumenYMarcadores() {
        val n = 60000
        fun mark(at: Int) = byteArrayOf(8, 0xDB.toByte(), 0xA0.toByte(), 0xF8.toByte(), 1, 2, 3, 4) + byteArrayOf(0, (at shr 16).toByte(), (at shr 8).toByte(), at.toByte(), 0, 0, 0, 0)
        val left = AwcStreamWriter.idOf("prueba_left")
        val right = AwcStreamWriter.idOf("prueba_right")
        fun ch(id: Int, hr: Int) = AwcStreamWriter.Channel(id, n, hr) { a, b -> tone(n).copyOfRange(a, b) }
        val original = AwcStreamWriter.build(
            listOf(ch(left, -9), ch(right, -1)), 31999, blockSamples = 25000, bigChunkSize = 0x20000,
            extras = listOf(AwcStreamWriter.Extra(left, 0xBD, mark(0) + mark(1000) + mark(n - 500) + mark(n - 1))),
        ).bytes
        assertArrayEquals(original, AwcRewriter(original).build())
        val t = AwcSong.Template(original)
        assertEquals(listOf(left, right), t.channelIds)
        assertEquals(31999, t.rate); assertEquals(n, t.samples)

        val longer = AwcSong.Audio(FloatArray(100000) { 0.3f * sin(it / 9.0).toFloat() })
        val shorter = AwcSong.Audio(FloatArray(80000) { 0.3f * sin(it / 7.0).toFloat() })
        val one = AwcSong.rebuild(t, listOf(longer, shorter), 100000, threads = 1).bytes
        val out = AwcSong.rebuild(t, listOf(longer, shorter), 100000, threads = 4).bytes
        assertArrayEquals(one, out) // con varios núcleos sale lo mismo
        val awc = AwcFile(ByteArraySource(out), ConsolePlatform.XBOX360)
        assertEquals(listOf(left, right), awc.tracks.map { it.id })
        assertTrue(awc.tracks.all { it.sampleCount == 100000L && it.sampleRate == 31999 && it.blocks!!.size == 4 })
        val c = chunks(out)
        val info = c.getValue(0).first { it.tag == 0x48 }.off
        assertEquals(-9, u16(out, info + 20).toShort().toInt()); assertEquals(-1, u16(out, info + 36).toShort().toInt())
        val m = c.getValue(left).single { it.tag == 0xBD }.off
        assertEquals(listOf(0, 1000, 99500, 99999), List(4) { u32(out, m + 16 * it + 8) })
    }

    @Test
    fun elRemuestreoRapidoDaLoMismoQueElDeSiempre() {
        val x = DoubleArray(9000) { 0.5 * sin(it / 5.0) + 0.2 * sin(it / 2.3) }
        for ((from, to) in listOf(44100 to 32000, 48000 to 31999, 22050 to 32000)) {
            val slow = PcmTools.resample(x, from, to)
            val fast = PcmTools.resampleFast(x.size, from, to, {}) { x[it] }
            assertTrue(kotlin.math.abs(slow.size - fast.size) <= 1)
            for (i in 0 until minOf(slow.size, fast.size)) assertEquals(slow[i], fast[i].toDouble(), 1e-5)
        }
        val st = PcmShorts(32000, 2, shortArrayOf(100, 300, -200, 400, 7), 4)
        assertEquals(2, st.frames)
        assertEquals(listOf(300, 400), PcmTools.channel(st, 1, 32000).map { Math.round(it * 32768) })
        assertEquals(listOf(200, 100), PcmTools.channel(st, null, 32000).map { Math.round(it * 32768) })
    }
}
