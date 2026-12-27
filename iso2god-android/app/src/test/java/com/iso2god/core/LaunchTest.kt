package com.iso2god.core

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class LaunchTest {
    private fun xex(id: Long, flags: Long = 1, size: Int = 0x100, header: Int = 0x100): ByteArray {
        val b = ByteArray(size)
        fun p(o: Int, v: Long) { for (i in 0..3) b[o + i] = (v shr (24 - 8 * i)).toByte() }
        "XEX2".toByteArray().copyInto(b); p(4, flags); p(8, header.toLong()); p(0x14, 1); p(0x18, 0x40006); p(0x1C, header - 0x40L)
        p(header - 0x40, 0x11223344); p(header - 0x34, id); b[header - 0x2E] = 1; b[header - 0x2D] = 1
        return b
    }
    private fun file(name: String, d: ByteArray) =
        XisoWriter.Node(name, false, d.size.toLong(), open = { ByteArrayInputStream(d) }, openRandom = { ByteArrayReader(d) })
    private fun dir(name: String, vararg k: XisoWriter.Node) = XisoWriter.Node(name, true, children = k.toList())
    private fun image(c: Launch.Choice): IsoReport {
        val out = ByteArrayOutputStream()
        XisoWriter.write(XisoWriter.plan(c.root()), out, { _, _, _ -> }, { false })
        return IsoJob.analyze(ByteArrayReader(out.toByteArray()))
    }

    @Test fun rootDefaultIsUsedAsIs() {
        val root = dir("GTA", file("default.xex", xex(0x545408A7)), file("otro.xex", xex(5)), dir("x", file("default.xex", xex(6))))
        val f = Launch.find(root)
        assertEquals("default.xex", f.best!!.path); assertEquals(1, f.choices.size)
        assertSame(root, f.best!!.root())
    }

    @Test fun brokenRootDefaultIsNotReplacedByAnother() {
        val f = Launch.find(dir("r", file("default.xex", ByteArray(200)), dir("x", file("default.xex", xex(6)))))
        assertNull(f.best); assertTrue(f.problem!!.contains("default.xex"))
    }

    @Test fun otherNameBecomesDefault() {
        val prog = xex(0x584E4331)
        val f = Launch.find(dir("XenonCast", file("XenonCast.XEX", prog), file("a.txt", ByteArray(9)), file("zz.bin", ByteArray(3000))))
        val c = f.best!!
        assertTrue(c.renamed)
        val r = image(c)
        assertEquals("584E4331", r.xex!!.titleIdHex)
        assertEquals(setOf("default.xex", "a.txt", "zz.bin"), r.volume.entries.map { it.path }.toSet())
        val direct = XisoWriter.VirtualIso(XisoWriter.plan(c.root())).use { IsoJob.analyze(it).xex!!.titleIdHex }
        assertEquals("584E4331", direct)
    }

    @Test fun insideOtherFolders() {
        val f = Launch.find(dir("Descarga", file("LEEME.txt", ByteArray(5)),
            dir("Apps", dir("Casa", file("casa.xex", xex(7)), dir("media", file("m.bin", ByteArray(10)))))))
        val c = f.best!!
        assertEquals("Apps/Casa", c.folderPath)
        assertEquals(setOf("default.xex", "media", "media/m.bin"), image(c).volume.entries.map { it.path }.toSet())
    }

    @Test fun pluginsAndPatchesAreSkipped() {
        val f = Launch.find(dir("r", file("plugin.xex", xex(1, 0xA)), file("parche.xex", xex(2, 0x41)), file("app.xex", xex(3))))
        assertEquals("app.xex", f.best!!.path); assertEquals(1, f.choices.size)
        val only = Launch.find(dir("r", file("plugin.xex", xex(1, 0xA))))
        assertNull(only.best); assertTrue(only.problem!!.contains("plugin"))
    }

    @Test fun severalAsk() {
        assertNull(Launch.find(dir("r", file("a.xex", xex(1)), file("b.xex", xex(2)))).best)
        val juegos = Launch.find(dir("r", dir("B", file("default.xex", xex(2))), dir("A", file("default.xex", xex(1)))))
        assertNull(juegos.best); assertEquals(listOf("A/default.xex", "B/default.xex"), juegos.choices.map { it.path })
        // un solo default.xex y lo demás adentro: ese; con otro afuera o al lado, se pregunta
        assertEquals("A/default.xex", Launch.find(dir("r", dir("A", file("default.xex", xex(1)), dir("t", file("x.xex", xex(2)))))).best!!.path)
        assertNull(Launch.find(dir("r", dir("B", file("x.xex", xex(2))), dir("A", file("default.xex", xex(1))))).best)
        assertNull(Launch.find(dir("r", file("x.xex", xex(2)), dir("A", file("default.xex", xex(1))))).best)
    }

    @Test fun nothingAndLongHeader() {
        val none = Launch.find(dir("r", file("a.txt", ByteArray(4)), dir("vacia")))
        assertTrue(none.choices.isEmpty()); assertNull(none.problem)
        assertEquals("00000009", Launch.find(dir("r", file("l.xex", xex(9, size = 200_000, header = 150_000)))).best!!.info.titleIdHex)
    }
}
