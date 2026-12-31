package com.libertyv.core

import com.libertyv.core.audio.PcmTools
import com.libertyv.core.audio.WavReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class PcmAudioTest {
    private fun rms(x: DoubleArray, from: Int, to: Int): Double { var s = 0.0; for (i in from until to) s += x[i] * x[i]; return sqrt(s / (to - from)) }

    @Test
    fun resampleBajaConservaLaAmplitud() {
        val x = DoubleArray(48000) { 0.5 * sin(2 * PI * 1000 * it / 48000.0) }
        val y = PcmTools.resample(x, 48000, 24000)
        assertEquals(24000, y.size)
        assertEquals(0.5 / sqrt(2.0), rms(y, 2000, 22000), 0.01)
    }

    @Test
    fun resampleSubeConservaLaAmplitud() {
        val x = DoubleArray(22050) { 0.4 * sin(2 * PI * 440 * it / 22050.0) }
        val y = PcmTools.resample(x, 22050, 44100)
        assertEquals(0.4 / sqrt(2.0), rms(y, 4000, 40000), 0.01)
    }

    @Test
    fun resampleQuitaLoQueNoCabe() {
        // 20 kHz a 48 kHz bajando a 24 kHz: se pasa de Nyquist (12 kHz) y debe casi desaparecer
        val x = DoubleArray(48000) { 0.5 * sin(2 * PI * 20000 * it / 48000.0) }
        val y = PcmTools.resample(x, 48000, 24000)
        assertTrue(rms(y, 2000, 22000) < 0.02)
    }

    @Test
    fun leeWavDe16BitsEstereo() {
        val n = 100
        val b = ByteBuffer.allocate(44 + n * 4).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()); b.putInt(36 + n * 4); b.put("WAVE".toByteArray())
        b.put("fmt ".toByteArray()); b.putInt(16); b.putShort(1); b.putShort(2); b.putInt(24000); b.putInt(24000 * 4); b.putShort(4); b.putShort(16)
        b.put("data".toByteArray()); b.putInt(n * 4)
        repeat(n) { b.putShort(16384); b.putShort(-16384) }
        val pcm = WavReader.read(b.array())
        assertEquals(24000, pcm.sampleRate)
        assertEquals(n, pcm.samples.size)
        assertTrue(pcm.samples.all { abs(it) < 1e-9 }) // izquierdo y derecho se anulan al mezclar
    }
}
