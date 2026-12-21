package com.iso2god.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.OutputStream

/** ISO de juguete armada a mano: raíz con default.xex, una carpeta «media» con un archivo, y zz.bin. */
class IsoTest {

    private fun le16(b: ByteArray, o: Int, v: Int) { b[o] = v.toByte(); b[o + 1] = (v shr 8).toByte() }
    private fun le32(b: ByteArray, o: Int, v: Long) { for (i in 0..3) b[o + i] = (v shr (8 * i)).toByte() }
    private fun be32(b: ByteArray, o: Int, v: Long) { for (i in 0..3) b[o + i] = (v shr (24 - 8 * i)).toByte() }

    private fun entry(t: ByteArray, o: Int, left: Int, right: Int, sector: Long, size: Long, dir: Boolean, name: String) {
        le16(t, o, left); le16(t, o + 2, right)
        le32(t, o + 4, sector); le32(t, o + 8, size)
        t[o + 12] = if (dir) 0x10 else 0x80.toByte()
        t[o + 13] = name.length.toByte()
        name.toByteArray().copyInto(t, o + 14)
    }

    private val xex = ByteArray(0x100).also {
        "XEX2".toByteArray().copyInto(it, 0)
        be32(it, 8, 0x100)        // el programa empieza en 0x100
        be32(it, 0x14, 1)         // un encabezado opcional
        be32(it, 0x18, 0x00040006); be32(it, 0x1C, 0x40)
        be32(it, 0x40, 0x11223344)   // Media ID
        be32(it, 0x44, 0x20000500)   // versión 2.0.5.0
        be32(it, 0x48, 0)
        be32(it, 0x4C, 0x545408A7)   // Title ID (el de GTA V)
        it[0x52] = 1; it[0x53] = 2   // disco 1 de 2
    }
    private val txt = "hola parce".toByteArray()
    private val big = ByteArray(5000) { (it * 7).toByte() }  // más de un sector

    private fun build(base: Int): ByteArray {
        val s = 2048
        val img = ByteArray(base + 40 * s)
        val d = base + 32 * s
        "MICROSOFT*XBOX*MEDIA".toByteArray().copyInto(img, d)
        "MICROSOFT*XBOX*MEDIA".toByteArray().copyInto(img, d + 0x7EC)
        le32(img, d + 20, 33); le32(img, d + 24, s.toLong())
        // raíz (sector 33): media en la cima, default.xex a la izquierda, zz.bin a la derecha
        val root = ByteArray(s) { 0xFF.toByte() }
        entry(root, 0, 20 / 4, 48 / 4, 34, s.toLong(), true, "media")
        entry(root, 20, 0, 0, 35, xex.size.toLong(), false, "default.xex")
        entry(root, 48, 0, 0, 37, big.size.toLong(), false, "zz.bin")
        root.copyInto(img, base + 33 * s)
        val media = ByteArray(s) { 0xFF.toByte() }
        entry(media, 0, 0, 0, 36, txt.size.toLong(), false, "a.txt")
        media.copyInto(img, base + 34 * s)
        xex.copyInto(img, base + 35 * s)
        txt.copyInto(img, base + 36 * s)
        big.copyInto(img, base + 37 * s)
        return img
    }

    @Test fun leeIsoReconstruida() = check(0, Xdvdfs.Layout.REBUILT)

    @Test fun leeDiscoXgd3() = check(0x2080000, Xdvdfs.Layout.XGD3)

    private fun check(base: Int, layout: Xdvdfs.Layout) {
        val img = build(base)
        val rep = IsoJob.analyze(ByteArrayReader(img))
        assertEquals(layout, rep.volume.layout)
        assertEquals(listOf("default.xex", "media", "zz.bin", "media/a.txt"), rep.volume.entries.map { it.path })
        assertNull(rep.xexProblem)
        val x = assertNotNull(rep.xex).let { rep.xex!! }
        assertEquals("545408A7", x.titleIdHex)
        assertEquals("11223344", x.mediaIdHex)
        assertEquals("2.0.5.0", x.versionText)
        assertEquals(1, x.discNumber); assertEquals(2, x.discCount)
        assertTrue(rep.warnings.isEmpty())

        val files = HashMap<String, ByteArrayOutputStream>()
        val dirs = ArrayList<String>()
        val n = IsoJob.extract(ByteArrayReader(img), rep.volume, object : IsoJob.Sink {
            override fun mkdir(path: String) { dirs.add(path) }
            override fun create(path: String, size: Long): OutputStream = ByteArrayOutputStream().also { files[path] = it }
        }, { _, _, _ -> }, { false })
        assertEquals(3, n)
        assertEquals(listOf("media"), dirs)
        assertArrayEquals(xex, files["default.xex"]!!.toByteArray())
        assertArrayEquals(txt, files["media/a.txt"]!!.toByteArray())
        assertArrayEquals(big, files["zz.bin"]!!.toByteArray())
    }

    @Test fun avisaSiEstaIncompleta() {
        val img = build(0).copyOf(37 * 2048 + 100)   // se corta a mitad de zz.bin
        val rep = IsoJob.analyze(ByteArrayReader(img))
        assertTrue(rep.warnings.any { it.contains("incompleta") })
    }

    @Test fun rechazaLoQueNoEsXbox() {
        try {
            Xdvdfs.open(ByteArrayReader(ByteArray(200_000)))
            fail()
        } catch (e: Xdvdfs.NotXboxIso) { }
    }
}
