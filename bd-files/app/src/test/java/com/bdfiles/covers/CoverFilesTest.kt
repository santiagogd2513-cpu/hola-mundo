package com.bdfiles.covers

import com.bdfiles.core.UserError
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import kotlin.math.log10
import kotlin.math.sin
import kotlin.random.Random

/** Una imagen con degradados, bordes y letras gruesas, parecida a una carátula. */
fun samplePicture(w: Int, h: Int, seed: Int = 1) = Picture(w, h, IntArray(w * h) { i ->
    val x = i % w; val y = i / w
    val r = 255 * x / w; val g = 255 * y / h
    val b = (127 + 120 * sin((x + seed * 13) / 17.0) * sin(y / 23.0)).toInt()
    if ((x / 40 + y / 40 + seed) % 7 == 0) -0x101 else (255 shl 24) or (r shl 16) or (g shl 8) or b
})

fun psnr(a: Picture, b: Picture): Double {
    var e = 0.0
    for (i in a.argb.indices) for (s in listOf(0, 8, 16)) ((a.argb[i] shr s and 255) - (b.argb[i] shr s and 255)).let { e += it * it }
    return if (e == 0.0) 99.0 else 10 * log10(255.0 * 255 * a.argb.size * 3 / e)
}

/** Un «.assets» como los que hace Freestyle: con capturas y con una clase que no conocemos. */
fun freestyleAssets(types: Map<Int, Picture>, unknown: ByteArray = Random(5).nextBytes(5000), shots: Int = 2): ByteArray {
    var d = ByteArray(Fsda.HEADER)
    "FSDA".toByteArray().copyInto(d)
    var mask = 32
    var n = 0
    fun add(type: Int, body: ByteArray, slot: Int) {
        val at = d.size
        d = d.copyOf(at + slot); body.copyInto(d, at)
        ByteBuffer.wrap(d).putInt(24 + n * 16, type).putInt(28 + n * 16, at).putInt(32 + n * 16, slot).putInt(36 + n * 16, slot)
        n++; mask = mask or type
    }
    for ((t, p) in types) add(t, Dds.encode(p), p.width * p.height * 4 + 128)
    add(64, unknown, unknown.size)
    for (i in 0 until shots) {
        val at = d.size
        d = d.copyOf(at + 700); for (k in 0 until 700) d[at + k] = (k + i).toByte()
        ByteBuffer.wrap(d).putInt(184 + i * 16, at).putInt(188 + i * 16, 700).putInt(192 + i * 16, 700)
    }
    ByteBuffer.wrap(d).putInt(4, 1).putInt(12, mask).putInt(16, n).putInt(20, shots)
    return d
}

class CoverFilesTest {
    private fun word(d: ByteArray, at: Int) = ByteBuffer.wrap(d).getInt(at)

    @Test
    fun `la imagen comprimida se parece mucho a la de verdad`() {
        for (s in CoverSlot.entries) {
            val p = samplePicture(s.width, s.height)
            val dds = Dds.encode(p)
            assertEquals(128 + s.width * s.height, dds.size)
            val back = Dds.decode(dds)!!
            assertEquals(s.width, back.width); assertEquals(s.height, back.height)
            assertTrue("${s.name} ${psnr(p, back)}", psnr(p, back) > 34)
        }
        val flat = Picture.solid(8, 8, 0xFF3366CC.toInt())
        assertTrue(psnr(flat, Dds.decode(Dds.encode(flat))!!) > 38)
    }

    @Test
    fun `respeta la transparencia de los iconos`() {
        val p = Picture(64, 64, IntArray(4096) { i -> ((i % 64) * 4 shl 24) or 0xFF8800 })
        val back = Dds.decode(Dds.encode(p))!!
        for (i in p.argb.indices) assertTrue(kotlin.math.abs((p.argb[i] ushr 24) - (back.argb[i] ushr 24)) <= 3)
    }

    @Test
    fun `cambia lo pedido y deja lo demas identico`() {
        val old = freestyleAssets(linkedMapOf(1 to samplePicture(64, 64), 2 to samplePicture(1920, 1080), 4 to samplePicture(420, 96), 8 to samplePicture(220, 300), 128 to samplePicture(900, 600)))
        val copy = old.copyOf()
        val new = CoverSlot.complete(mapOf(CoverSlot.FULL to samplePicture(900, 600, 3)))
        assertEquals(setOf(CoverSlot.FULL, CoverSlot.FRONT), new.keys)
        val d = Fsda.put(old, new.mapKeys { it.key.type })
        assertArrayEquals("no se toca el original", copy, old)
        assertEquals(old.size, d.size)
        assertArrayEquals("cabecera y tablas", old.copyOf(Fsda.HEADER), d.copyOf(Fsda.HEADER))
        val touched = (0 until 6).filter { word(old, 24 + it * 16) in listOf(8, 128) }.map { word(old, 28 + it * 16) until word(old, 28 + it * 16) + word(old, 32 + it * 16) }
        for (i in d.indices) if (d[i] != old[i]) assertTrue("cambió $i", touched.any { i in it })
        val p = Fsda.pictures(d, listOf(1, 2, 4, 8, 128))
        assertTrue(psnr(p[128]!!, samplePicture(900, 600, 3)) > 34)
        assertEquals(1920, p[2]!!.width)
    }

    @Test
    fun `un fondo mas pequeno cabe donde estaba el grande`() {
        val old = freestyleAssets(linkedMapOf(2 to samplePicture(1920, 1080), 1 to samplePicture(64, 64)))
        val d = Fsda.put(old, mapOf(2 to samplePicture(1280, 720, 2)))
        assertEquals(old.size, d.size)
        assertEquals(1280, Fsda.pictures(d, listOf(2))[2]!!.width)
    }

    @Test
    fun `lo que no tenia va al final`() {
        val old = freestyleAssets(linkedMapOf(1 to samplePicture(64, 64)))
        val d = Fsda.put(old, mapOf(128 to samplePicture(900, 600), 4 to samplePicture(420, 96)))
        assertEquals(old.size + 900 * 600 * 4 + 128 + 420 * 96 * 4 + 128, d.size)
        assertArrayEquals(old.copyOfRange(Fsda.HEADER, old.size), d.copyOfRange(Fsda.HEADER, old.size))
        assertEquals(4, word(d, 16)); assertEquals(1 or 32 or 64 or 128 or 4, word(d, 12)); assertEquals(2, word(d, 20))
        // Las capturas siguen apuntadas igual.
        assertArrayEquals(old.copyOfRange(184, 504), d.copyOfRange(184, 504))
        // Una segunda vez ya cabe: no sigue engordando.
        assertEquals(d.size, Fsda.put(d, mapOf(128 to samplePicture(900, 600, 4))).size)
    }

    @Test
    fun `si el hueco apuntado se mete en la siguiente no la pisa`() {
        val old = freestyleAssets(linkedMapOf(8 to samplePicture(220, 300), 1 to samplePicture(64, 64)))
        // Como si Freestyle hubiera guardado las imágenes pegadas, apuntando el tamaño sin comprimir.
        val iconAt = word(old, 28 + 16)
        ByteBuffer.wrap(old).putInt(28, iconAt - 1000)
        val d = Fsda.put(old, mapOf(8 to samplePicture(220, 300, 2)))
        assertArrayEquals(old.copyOfRange(iconAt, iconAt + 4000), d.copyOfRange(iconAt, iconAt + 4000))
        assertTrue(d.size > old.size)
        assertTrue(psnr(Fsda.pictures(d, listOf(8))[8]!!, samplePicture(220, 300, 2)) > 34)
    }

    @Test
    fun `desde cero`() {
        val all = CoverSlot.entries.associate { it.type to samplePicture(it.width, it.height, it.type) }
        val d = Fsda.put(null, all)
        assertEquals(5, word(d, 16)); assertEquals(1 or 2 or 4 or 8 or 128, word(d, 12)); assertEquals(0, word(d, 20))
        val back = Fsda.pictures(d, all.keys)
        for ((t, p) in all) assertTrue(psnr(p, back[t]!!) > 34)
    }

    @Test
    fun `un archivo danado no se toca`() {
        for (bad in listOf(ByteArray(0), ByteArray(4000), "RXEA".toByteArray() + ByteArray(4000), freestyleAssets(mapOf(1 to samplePicture(64, 64))).also { it[19] = 99 })) {
            assertThrows(UserError::class.java) { Fsda.put(bad, mapOf(1 to samplePicture(64, 64))) }
        }
        // Una imagen que apunta afuera se ignora al leer y no se pisa nada al escribir.
        val off = freestyleAssets(mapOf(1 to samplePicture(64, 64)))
        ByteBuffer.wrap(off).putInt(28, Int.MAX_VALUE - 5)
        assertEquals(0, Fsda.pictures(off, listOf(1)).size)
        assertEquals(off.size + 64 * 64 * 4 + 128, Fsda.put(off, mapOf(1 to samplePicture(64, 64))).size)
        assertNull(Dds.decode(ByteArray(200)))
    }

    @Test
    fun `adivina para que es cada imagen`() {
        fun g(n: String, w: Int, h: Int) = CoverSlot.guess(n, w, h)
        assertEquals(CoverSlot.ICON, g("XenonCast-1-Game-Icon.png", 64, 64))
        assertEquals(CoverSlot.BANNER, g("XenonCast-2-Game-Banner.jpg", 420, 96))
        assertEquals(CoverSlot.FRONT, g("XenonCast-3-Box-Art.jpg", 220, 300))
        assertEquals(CoverSlot.FULL, g("XenonCast-4-Full-Box-Art.jpg", 900, 600))
        assertEquals(CoverSlot.BACKGROUND, g("XenonCast-5-Background.jpg", 1280, 720))
        assertEquals(CoverSlot.FULL, g("cover.png", 900, 600))
        assertEquals(CoverSlot.BACKGROUND, g("captura.jpg", 1920, 1080))
    }

    @Test
    fun `el frente solo arma la completa y no se estira una foto de otra forma`() {
        val front = Picture.solid(300, 420, 0xFF00FF00.toInt())
        val all = CoverSlot.complete(mapOf(CoverSlot.FRONT to front))
        val full = all[CoverSlot.FULL]!!
        assertEquals(900, full.width)
        assertEquals(0xFF00FF00.toInt(), full.argb[300 * 900 + 700])
        assertEquals(0xFF007300.toInt(), full.argb[300 * 900 + 100])
        // Franjas verdes a los lados: al recortar al centro desaparecen.
        val wide = Picture(400, 100, IntArray(40000) { if (it % 400 in 100 until 300) 0xFFFF0000.toInt() else 0xFF00FF00.toInt() })
        assertTrue(wide.fit(64, 64).argb.all { it == 0xFFFF0000.toInt() })
    }

    @Test
    fun `cambiar de tamano conserva los colores`() {
        for ((w, h) in listOf(300 to 200, 1800 to 1200, 901 to 599)) {
            val c = 0xFF405060.toInt()
            assertTrue(Picture.solid(900, 600, c).resize(w, h).argb.all { it == c })
        }
        val p = samplePicture(1800, 1200)
        assertTrue(kotlin.math.abs((p.average() and 255) - (p.resize(225, 150).average() and 255)) <= 2)
    }
}
