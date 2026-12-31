package com.libertyv.core

import com.libertyv.core.audio.FsbException
import com.libertyv.core.audio.FsbFile
import com.libertyv.core.audio.XmaTools
import com.libertyv.core.io.ByteArraySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class FsbTest {
    private fun sampleHeader(name: String, samples: Int, bytes: Int, mode: Int, rate: Int, channels: Int): ByteArray {
        val b = ByteBuffer.allocate(112).order(ByteOrder.LITTLE_ENDIAN)
        b.putShort(112)
        b.put(name.toByteArray().copyOf(30))
        b.putInt(samples); b.putInt(bytes); b.putInt(0); b.putInt(samples - 1); b.putInt(mode); b.putInt(rate)
        b.putShort(255); b.putShort(128); b.putShort(255); b.putShort(channels.toShort())
        return b.array()
    }

    private fun packets(frames: IntArray): ByteArray {
        val out = ByteArray(2048 * frames.size)
        for ((i, f) in frames.withIndex()) out[2048 * i] = (f shl 2).toByte()
        return out
    }

    private fun fsb(): ByteArray {
        val d1 = packets(intArrayOf(17, 12))        // 2 paquetes
        val d2 = packets(intArrayOf(9))             // 1 paquete
        val hdrs = sampleHeader("Motor_Loop", 30000, d1.size, 0x01000000, 36000, 1) +
            sampleHeader("Estereo", 1000, d2.size, 0x01000000, 44100, 2)
        val b = ByteBuffer.allocate(0x30 + hdrs.size + d1.size + d2.size).order(ByteOrder.LITTLE_ENDIAN)
        b.put("FSB4".toByteArray()); b.putInt(2); b.putInt(hdrs.size); b.putInt(d1.size + d2.size); b.putInt(0x40000); b.putInt(0x40)
        b.position(0x30); b.put(hdrs); b.put(d1); b.put(d2)
        return b.array()
    }

    @Test
    fun leeLaTablaDeSonidos() {
        val f = FsbFile(ByteArraySource(fsb()))
        assertEquals(2, f.samples.size)
        val a = f.samples[0]
        assertEquals("Motor_Loop", a.name)
        assertEquals(36000, a.sampleRate)
        assertEquals(30000L, a.sampleCount)
        assertTrue(a.isXma && a.usable)
        assertEquals(0x30L + 224, a.dataOffset)
        assertEquals(4096, a.dataSize)
        assertEquals(0x30L + 224 + 4096, f.samples[1].dataOffset)
        assertFalse(f.samples[1].usable) // estéreo: por ahora no
    }

    @Test
    fun cuentaLosFramesDeXma() {
        val f = FsbFile(ByteArraySource(fsb()))
        assertEquals(29, XmaTools.frameCount(f.readData(f.samples[0])))
        assertEquals(9, XmaTools.frameCount(f.readData(f.samples[1])))
    }

    @Test
    fun rechazaLoQueNoEsUnFsb4() {
        val bad = ByteArray(200); "FSB5".toByteArray().copyInto(bad)
        try { FsbFile(ByteArraySource(bad)); throw AssertionError("debía fallar") } catch (e: FsbException) {
            assertTrue(e.message!!.contains("FSB4"))
        }
    }

    @Test
    fun rechazaDatosQueSeSalenDelArchivo() {
        val b = fsb().copyOf(0x30 + 224 + 1000)
        try { FsbFile(ByteArraySource(b)); throw AssertionError("debía fallar") } catch (e: FsbException) { /* bien */ }
    }
}
