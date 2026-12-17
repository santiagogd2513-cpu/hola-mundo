package com.libertyv.core

import com.libertyv.core.audio.AwcFile
import com.libertyv.core.audio.AwcStreamWriter
import com.libertyv.core.io.ByteArraySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class AwcStreamWriterTest {
    private fun tone(n: Int, rate: Int, hz: Double) = DoubleArray(n) { 0.4 * sin(2 * PI * hz * it / rate) }

    @Test
    fun seLeeComoMulticanalConSusBloques() {
        val rate = 32000
        val n = 100_000 // 3 bloques de 40000 (el último más corto)
        val left = AwcStreamWriter.Channel("prueba_left", tone(n, rate, 440.0))
        val right = AwcStreamWriter.Channel("prueba_right", tone(n, rate, 660.0))
        val r = AwcStreamWriter.build(listOf(left, right), rate, blockSamples = 40_000, bigChunkSize = 0x20000)
        assertEquals(3, r.blocks)

        val awc = AwcFile(ByteArraySource(r.bytes), ConsolePlatform.XBOX360)
        assertTrue(awc.isMultiChannel)
        assertEquals(2, awc.tracks.size)
        val byId = awc.tracks.associateBy { it.id }
        for (ch in listOf(left, right)) {
            val t = byId[ch.id] ?: error("falta ${ch.name}")
            assertEquals(rate, t.sampleRate)
            assertEquals(n.toLong(), t.sampleCount)
            val blocks = t.blocks!!
            assertEquals(3, blocks.size)
            assertEquals(n, blocks.sumOf { it.samples })
            assertTrue(blocks.all { it.skipSamples == 0 && it.data.size % 2048 == 0L && it.data.size > 0 })
        }
        // Mismo id que usa el juego: hash de «cancion_left» recortado a 29 bits.
        assertEquals(0x113CA58E, AwcStreamWriter.Channel("ADULT_EDUCATION_LEFT", DoubleArray(0)).id)
        assertEquals(0x0F15571E, AwcStreamWriter.Channel("adult_education_right", DoubleArray(0)).id)
    }

    @Test
    fun cabeceraComoLaDelJuego() {
        val n = 5000
        val r = AwcStreamWriter.build(
            listOf(AwcStreamWriter.Channel("a_left", tone(n, 32000, 300.0)), AwcStreamWriter.Channel("a_right", tone(n, 32000, 500.0))),
            32000,
        )
        val b = r.bytes
        fun u32(o: Int) = ((b[o].toInt() and 0xFF) shl 24) or ((b[o + 1].toInt() and 0xFF) shl 16) or
            ((b[o + 2].toInt() and 0xFF) shl 8) or (b[o + 3].toInt() and 0xFF)
        assertEquals(0x54414441, u32(0))
        assertEquals(0xFF040001.toInt(), u32(4))
        assertEquals(3, u32(8))
        // 16 + 3 ids + 3 trozos. El original mide 0x3C porque además lleva los marcadores del DJ (un trozo más).
        assertEquals(0x34, u32(12))
        assertEquals(0x60000000, u32(16)) // flujo 0 con 3 trozos
        assertEquals(0x800 + AwcStreamWriter.DEFAULT_BIG_CHUNK, b.size)
    }
}
