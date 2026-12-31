package com.bdcaptura

import android.media.MediaCodec
import android.media.MediaFormat
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CintaTest {
    class DeMentiras : Caja {
        val pistas = ArrayList<MediaFormat>()
        val van = ArrayList<Triple<Int, Long, Int>>()
        var abierta = false
        var cerrada = false
        override fun pista(f: MediaFormat): Int { assertFalse(abierta); pistas += f; return pistas.size - 1 }
        override fun empieza() { abierta = true }
        override fun mete(pista: Int, d: ByteBuffer, i: MediaCodec.BufferInfo) {
            assertTrue(abierta && !cerrada)
            van.lastOrNull { it.first == pista }?.let { assertTrue("la hora se devolvió", i.presentationTimeUs > it.second) }
            van += Triple(pista, i.presentationTimeUs, i.flags)
        }
        override fun cierra() { cerrada = true }
    }

    private val cajas = ArrayList<DeMentiras>()
    private var listas = 0
    private fun cinta(sonido: Boolean, tope: Long = Long.MAX_VALUE) = Cinta(sonido, { DeMentiras().also { cajas += it } }, { listas++ }, tope)
    private val v = MediaFormat.createVideoFormat("video/avc", 1280, 720)
    private val s = MediaFormat.createAudioFormat("audio/mp4a-latm", 48000, 2)
    private fun Cinta.imagen(us: Long, clave: Boolean, n: Int = 100) = escribe(ByteBuffer.allocateDirect(n), MediaCodec.BufferInfo().apply { set(0, n, us, if (clave) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0) }, true)
    private fun Cinta.ruido(us: Long) = escribe(ByteBuffer.allocateDirect(10), MediaCodec.BufferInfo().apply { set(0, 10, us, 0) }, false)

    @Test fun esperaAlSonidoYQuedanALaMismaHora() {
        val c = cinta(true)
        c.formatoVideo(v)
        c.imagen(1_000_000, true); c.imagen(1_016_000, false)
        assertTrue(cajas.isEmpty())
        c.ruido(990_000); c.ruido(1_005_000)
        c.formatoSonido(s)
        c.ruido(1_026_000); c.imagen(1_033_000, false)
        c.acaba()
        val x = cajas.single()
        assertEquals(2, x.pistas.size)
        assertEquals(listOf(0L, 16_000L, 33_000L), x.van.filter { it.first == 0 }.map { it.second })
        assertEquals("el sonido de antes de la primera imagen se bota", listOf(5_000L, 26_000L), x.van.filter { it.first == 1 }.map { it.second })
        assertTrue(x.cerrada); assertEquals(1, listas)
    }

    @Test fun sinSonidoNoSePierdeElVideo() {
        val c = cinta(true)
        c.formatoVideo(v); c.imagen(5, true); c.imagen(9, false)
        c.noEsperes()
        c.imagen(20, false); c.ruido(21)
        c.acaba()
        assertEquals(1, cajas.single().pistas.size); assertEquals(3, cajas.single().van.size)
    }

    @Test fun cortisimo() {
        val c = cinta(true); c.formatoVideo(v); c.imagen(5, true); c.acaba()
        assertEquals(1, cajas.single().van.size)
        val d = cinta(false); d.acaba(); assertEquals("sin nada no se crea archivo", 1, cajas.size)
    }

    @Test fun sigueEnOtroArchivoAntesDelTope() {
        val c = cinta(true, 1000)
        c.formatoVideo(v); c.formatoSonido(s)
        for (i in 0 until 60) { c.imagen(i * 16_000L, i % 10 == 0); c.ruido(i * 16_000L + 3) }
        c.acaba()
        assertTrue(cajas.size > 2); assertEquals(cajas.size, listas)
        cajas.forEach { x -> assertTrue(x.cerrada); assertEquals(0L, x.van.first().second); assertEquals("cada archivo empieza en imagen completa", MediaCodec.BUFFER_FLAG_KEY_FRAME, x.van.first().third) }
        assertEquals("no se perdió nada", 120, cajas.sumOf { it.van.size })
    }

    @Test fun horasRepetidas() {
        val c = cinta(false); c.formatoVideo(v)
        c.imagen(100, true); c.imagen(100, false); c.imagen(90, false); c.imagen(200, false)
        c.acaba()       // la caja de mentiras revisa que la hora nunca se devuelva
        assertEquals(3, cajas.single().van.size)
    }
}
