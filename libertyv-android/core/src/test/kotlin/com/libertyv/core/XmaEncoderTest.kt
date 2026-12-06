package com.libertyv.core

import com.libertyv.core.audio.AwcFile
import com.libertyv.core.audio.AwcRewriter
import com.libertyv.core.audio.XmaEncoder
import com.libertyv.core.io.ByteArraySource
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class XmaEncoderTest {
    /** Misma señal que tools/gta5-audio (gen_ref.py): ruido congruencial con envolvente, solo aritmética exacta. */
    private fun signal(n: Int, seed: Long): DoubleArray {
        var st = seed
        return DoubleArray(n) { i ->
            st = (st * 1103515245L + 12345L) and 0x7fffffffL
            val v = ((st shr 8) and 0xFFFF).toInt() - 32768
            val amp = ((i / 200) % 5 + 1) / 10.0
            (v / 32768.0) * amp
        }
    }

    private fun resource(name: String) = javaClass.getResourceAsStream("/$name")!!.readBytes()

    @Test
    fun igualQueElCodificadorDePython24k() {
        val x = signal(6000, 12345)
        val got = XmaEncoder.encode(x, 24000, 12)
        assertArrayEquals(resource("xma_ref_24k.bin"), got.data)
        assertEquals(14, got.frames)
    }

    @Test
    fun igualQueElCodificadorDePython44kConSilencio() {
        val x = signal(9000, 777)
        for (i in 3000 until 5000) x[i] = 0.0
        val got = XmaEncoder.encode(x, 44100, 0)
        assertArrayEquals(resource("xma_ref_44k.bin"), got.data)
        assertEquals(20, got.frames)
    }

    @Test
    fun losPaquetesSonDe2048Bytes() {
        val got = XmaEncoder.encode(signal(20000, 5), 32000, 6)
        assertEquals(0, got.data.size % 2048)
        assertTrue(got.kbps > 0)
    }

    @Test
    fun buscaElPesoPedido() {
        val x = signal(48000, 9)
        val s = XmaEncoder.encodeForBitrate(x, 24000, 56)
        assertTrue("pesa ${s.kbps} kbps", s.kbps <= 56.5)
    }

    // ---- AWC sintético: dos pistas con su formato, datos y relleno

    private fun syntheticAwc(): ByteArray {
        val b = ByteBuffer.allocate(8192)
        b.put("TADA".toByteArray())
        b.putInt((0xFF01 shl 16) or 1) // flags: tabla de ids
        b.putInt(2)
        b.putInt(0)
        b.putShort(0).putShort(0) // tabla de ids
        b.putInt((3 shl 29) or 111)
        b.putInt((3 shl 29) or 222)
        val fmt = AwcFile.tag("format"); val dat = AwcFile.tag("data")
        fun chunk(tag: Int, off: Long, size: Long) = b.putLong((tag.toLong() shl 56) or (size shl 28) or off)
        // trozos: format1, data1, otro1 | format2, data2, otro2; con huecos de relleno
        chunk(fmt, 200, 24); chunk(dat, 224, 2048); chunk(0x36, 2272, 2)
        chunk(fmt, 2280, 24); chunk(dat, 2304, 4096); chunk(0x36, 6400, 4)
        fun put(off: Int, bytes: ByteArray) { b.position(off); b.put(bytes) }
        fun fmtBytes(samples: Int, rate: Int) = ByteBuffer.allocate(24).putInt(samples).putInt(-1).putShort(rate.toShort()).array()
        put(200, fmtBytes(1000, 24000)); put(224, ByteArray(2048) { 7 }); put(2272, byteArrayOf(1, 2))
        put(2280, fmtBytes(2000, 32000)); put(2304, ByteArray(4096) { 9 }); put(6400, byteArrayOf(3, 4, 5, 6))
        return b.array().copyOf(6404 + 12)
    }

    @Test
    fun reescribirSinCambiarNadaDejaElAwcIdentico() {
        val awc = syntheticAwc()
        assertArrayEquals(awc, AwcRewriter(awc).build())
    }

    @Test
    fun reemplazarUnaPistaLaDejaLeibleConLaNuevaDuracion() {
        val awc = syntheticAwc()
        val rw = AwcRewriter(awc)
        assertEquals(listOf(111, 222), rw.trackIds)
        val xma = XmaEncoder.encode(signal(12000, 3), 24000, 12)
        rw.replaceTrack(222, xma)
        val out = rw.build()
        val parsed = AwcFile(ByteArraySource(out), ConsolePlatform.XBOX360)
        val t111 = parsed.tracks.first { it.id == 111 }
        val t222 = parsed.tracks.first { it.id == 222 }
        assertEquals(1000L, t111.sampleCount) // la otra pista no cambia
        assertEquals(xma.frames * 512L, t222.sampleCount)
        assertEquals(24000, t222.sampleRate)
        // los datos de la otra pista siguen en su sitio
        val again = AwcRewriter(out)
        assertEquals(24000L * 0 + xma.frames * 512L, again.trackInfo(222).first)
        assertEquals(1000L, again.trackInfo(111).first)
        assertArrayEquals(out, again.build()) // y vuelve a salir idéntico
    }
}

class XmaRiffTest {
    @Test
    fun elContenedorTieneLasMedidasCorrectas() {
        val xma = com.libertyv.core.audio.XmaStream(ByteArray(4096) { 1 }, 20, 24000, 56.0)
        val b = java.nio.ByteBuffer.wrap(com.libertyv.core.audio.XmaRiff.wrap(xma)).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(b.array(), 0, 4))
        assertEquals(b.array().size - 8, b.getInt(4))
        assertEquals("WAVE", String(b.array(), 8, 4))
        assertEquals("fmt ", String(b.array(), 12, 4))
        assertEquals(52, b.getInt(16))
        assertEquals(0x166, b.getShort(20).toInt())
        assertEquals(24000, b.getInt(24))
        assertEquals(34, b.getShort(36).toInt())          // cbSize
        assertEquals(20 * 512, b.getInt(38 + 2 + 4))      // SamplesEncoded
        assertEquals(2, b.getShort(38 + 32).toInt())      // BlockCount
        assertEquals("data", String(b.array(), 12 + 8 + 52, 4))
        assertEquals(4096, b.getInt(12 + 8 + 52 + 4))
    }
}

class XmaRiffReadTest {
    @Test
    fun leeLoQueEscribe() {
        var st = 5L
        val pcm = DoubleArray(24000) { st = (st * 1103515245L + 12345L) and 0x7fffffffL; ((((st shr 8) and 0xFFFF).toInt() - 32768) / 32768.0) * 0.3 }
        val x = com.libertyv.core.audio.XmaEncoder.encodeForBitrate(pcm, 24000, 48)
        val back = com.libertyv.core.audio.XmaRiff.read(com.libertyv.core.audio.XmaRiff.wrap(x))
        assertEquals(x.sampleRate, back.sampleRate)
        assertEquals(x.frames, back.frames)
        org.junit.Assert.assertArrayEquals(x.data, back.data)
    }
}

class XmaFitTest {
    private fun noise(n: Int): DoubleArray { var st = 99L; return DoubleArray(n) { st = (st * 1103515245L + 12345L) and 0x7fffffffL; ((((st shr 8) and 0xFFFF).toInt() - 32768) / 32768.0) * 0.4 } }

    @Test
    fun caeDentroDelPresupuestoSubiendoElRuido() {
        val x = noise(24000 * 3)
        val normal = XmaEncoder.encode(x, 24000, 0)
        val s = XmaEncoder.encodeToFit(x, 24000, normal.data.size / 2)
        assertTrue("${s.data.size} > ${normal.data.size / 2}", s.data.size <= normal.data.size / 2)
        assertEquals(0, s.data.size % 2048)
    }

    @Test
    fun siNiAsiCabeRecortaElFinal() {
        // un tono con armónicos (se comprime bien) de 6 s no cabe en 2 paquetes ni con mucho ruido
        val x = DoubleArray(24000 * 6) { i -> 0.3 * Math.sin(2 * Math.PI * 220 * i / 24000.0) + 0.2 * Math.sin(2 * Math.PI * 1500 * i / 24000.0) + noise(1)[0] * 0.0 }
        val s = XmaEncoder.encodeToFit(x, 24000, 4096)
        assertTrue("pesa ${s.data.size}", s.data.size <= 4096)
        assertTrue(s.frames * 512 < x.size) // más corto que el original
    }
}
