package com.iso2god.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Carpeta → ISO, ISO → GOD y GOD → ISO, con juegos de juguete. */
class ConvertTest {

    private fun be32(b: ByteArray, o: Int, v: Long) { for (i in 0..3) b[o + i] = (v shr (24 - 8 * i)).toByte() }

    private val xex = ByteArray(0x100).also {
        "XEX2".toByteArray().copyInto(it, 0)
        be32(it, 8, 0x100)
        be32(it, 0x14, 1)
        be32(it, 0x18, 0x00040006); be32(it, 0x1C, 0x40)
        be32(it, 0x40, 0x11223344)
        be32(it, 0x44, 0x20000500)
        be32(it, 0x4C, 0x545408A7)
        it[0x50] = 2; it[0x51] = 0; it[0x52] = 1; it[0x53] = 2
    }

    private fun file(name: String, data: ByteArray) =
        XisoWriter.Node(name, false, data.size.toLong(), open = { ByteArrayInputStream(data) }, openRandom = { ByteArrayReader(data) })

    private fun dir(name: String, vararg kids: XisoWriter.Node) = XisoWriter.Node(name, true, children = kids.toList())

    /** Juego de juguete con lo difícil: carpeta vacía, archivo vacío, mayúsculas mezcladas y una carpeta con
     *  muchos archivos (su tabla ocupa varios sectores). */
    private val contents = LinkedHashMap<String, ByteArray>()
    private fun game(): XisoWriter.Node {
        contents.clear()
        fun f(path: String, data: ByteArray): XisoWriter.Node { contents[path] = data; return file(path.substringAfterLast('/'), data) }
        val many = (0 until 300).map { i -> f("dlc/Archivo_${"%03d".format(i)}_con_nombre_largo.dat", ByteArray(i * 37) { (it xor i).toByte() }) }
        return dir("",
            f("default.xex", xex),
            f("zz.bin", ByteArray(5000) { (it * 7).toByte() }),
            f("Vacio.txt", ByteArray(0)),
            dir("media", f("media/a.txt", "hola parce".toByteArray()), f("media/B.TXT", ByteArray(2048) { 9 }), dir("vacia")),
            dir("dlc", *many.toTypedArray()),
            f("update.rpf", ByteArray(300_000) { (it * 31 + 5).toByte() }),
        )
    }

    private fun buildIso(): ByteArray {
        val plan = XisoWriter.plan(game())
        val out = ByteArrayOutputStream()
        XisoWriter.write(plan, out, { _, _, _ -> }, { false })
        val img = out.toByteArray()
        assertEquals(plan.imageBytes, img.size.toLong())
        return img
    }

    private fun checkSame(img: ByteArray) {
        val r = ByteArrayReader(img)
        val vol = Xdvdfs.open(r)
        assertEquals(Xdvdfs.Layout.REBUILT, vol.layout)
        val files = vol.files.associateBy { it.path }
        assertEquals(contents.keys.toSet(), files.keys)
        for ((path, data) in contents) {
            val e = files.getValue(path)
            assertEquals(path, data.size.toLong(), e.size)
            val got = ByteArray(data.size)
            if (data.isNotEmpty()) r.readFully(vol.offsetOf(e), got)
            assertArrayEquals(path, data, got)
        }
        assertNotNull(vol.find("media/vacia"))
        val rep = IsoJob.analyze(r)
        assertEquals("545408A7", rep.xex!!.titleIdHex)
        assertTrue(rep.warnings.toString(), rep.warnings.isEmpty())
    }

    @Test fun folderToIso() = checkSame(buildIso())

    /** Busca un nombre como lo hace la consola: bajando por el árbol (izquierda si es menor, derecha si es mayor). */
    private fun treeFind(img: ByteArray, dirSector: Long, dirSize: Long, name: String): Boolean {
        val t = img.copyOfRange((dirSector * 2048).toInt(), (dirSector * 2048 + dirSize).toInt())
        var o = 0
        repeat(64) {
            val nl = t[o + 13].toInt() and 0xFF
            val here = String(t, o + 14, nl, Charsets.ISO_8859_1)
            val c = XisoWriter.compareNames(name, here)
            if (c == 0) return true
            val next = if (c < 0) Xdvdfs.u16(t, o) else Xdvdfs.u16(t, o + 2)
            if (next == 0) return false
            o = next * 4
        }
        return false
    }

    @Test fun treeSearchFindsEverything() {
        val img = buildIso()
        val vol = Xdvdfs.open(ByteArrayReader(img))
        val dirs = mapOf("" to (vol.rootSector to vol.rootSize)) +
            vol.entries.filter { it.isDir }.associate { it.path + "/" to (it.sector to it.size) }
        for (e in vol.entries) {
            val parent = e.path.substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }
            val (sec, size) = dirs.getValue(parent)
            assertTrue(e.path, treeFind(img, sec, size, e.name))
            assertTrue(e.path, treeFind(img, sec, size, e.name.uppercase()))
        }
        assertTrue(!treeFind(img, vol.rootSector, vol.rootSize, "noexiste.bin"))
    }

    @Test fun badNamesAreRejected() {
        try {
            XisoWriter.plan(dir("", file("canción.mp3", ByteArray(3))))
            fail()
        } catch (e: IOException) { assertTrue(e.message!!.contains("tildes")) }
        try {
            XisoWriter.plan(dir("", file("a.txt", ByteArray(1)), file("A.TXT", ByteArray(1))))
            fail()
        } catch (e: IOException) { assertTrue(e.message!!.contains("mismo nombre")) }
    }

    /** Partes en memoria: el escritor guarda en cualquier posición. */
    private class MemPart : God.PartWriter {
        var data = ByteArray(0)
        override fun write(pos: Long, b: ByteArray, off: Int, len: Int) {
            val end = (pos + len).toInt()
            if (end > data.size) data = data.copyOf(end)
            System.arraycopy(b, off, data, pos.toInt(), len)
        }
        override fun close() {}
    }

    private fun roundTrip(img: ByteArray, geo: God.Geometry): Pair<God.Result, List<MemPart>> {
        val r = ByteArrayReader(img)
        val rep = IsoJob.analyze(r)
        val parts = HashMap<Int, MemPart>()
        val res = God.fromIso(r, rep.volume, rep.xex!!, "Juego de prueba", { i -> MemPart().also { parts[i] = it } }, { _, _ -> }, { false }, geo)
        assertEquals(res.partCount, parts.size)
        return res to (0 until res.partCount).map { parts.getValue(it) }
    }

    private fun backToIso(parts: List<MemPart>, geo: God.Geometry): ByteArray {
        val out = ByteArrayOutputStream()
        God.toIso(parts.size, { i -> ByteArrayInputStream(parts[i].data) }, out, 0, { _, _ -> }, { false }, geo)
        return out.toByteArray()
    }

    @Test fun isoToGodAndBackRealSize() {
        val img = buildIso()
        val (res, parts) = roundTrip(img, God.REAL)
        assertEquals(1, res.partCount)
        assertEquals("11223344", res.fileName)
        val back = backToIso(parts, God.REAL)
        checkSame(back)
        // lo que vuelve es la ISO hasta el final del último archivo, rellena hasta el sector
        assertArrayEquals(img.copyOf(back.size), back)
        val info = God.readHeader(res.header)!!
        assertEquals("545408A7", info.titleIdHex)
        assertEquals("11223344", info.mediaIdHex)
        assertEquals("Juego de prueba", info.title)
        assertEquals(1, info.partCount)
        assertEquals(1, info.discNumber); assertEquals(2, info.discCount)
        assertEquals(0xB000, res.header.size)
    }

    /** Con grupos chiquitos salen muchos trozos: así se prueba la cadena entre trozos. */
    @Test fun manyPartsChain() {
        val geo = God.Geometry(blocksPerSubpart = 3, subpartsPerPart = 2)
        val img = buildIso()
        val (res, parts) = roundTrip(img, geo)
        assertTrue(res.partCount > 5)
        checkSame(backToIso(parts, geo))
        // un byte cambiado en medio de un trozo: tiene que darse cuenta
        val bad = parts.map { p -> MemPart().also { it.data = p.data.copyOf() } }
        bad[2].data[God.BLOCK * 2 + 100] = (bad[2].data[God.BLOCK * 2 + 100] + 1).toByte()
        try { backToIso(bad, geo); fail() } catch (e: IOException) { assertTrue(e.message, e.message!!.contains("Data0002")) }
        // trozos cambiados de orden: también
        val swapped = listOf(parts[0], parts[2], parts[1]) + parts.drop(3)
        try { backToIso(swapped, geo); fail() } catch (e: IOException) { assertTrue(e.message, e.message!!.contains("anterior")) }
    }

    /** Carpeta → GOD directo: la ISO «virtual» tiene que dar exactamente los mismos bytes que la escrita. */
    @Test fun folderToGodDirect() {
        val img = buildIso()
        val plan = XisoWriter.plan(game())
        XisoWriter.VirtualIso(plan).use { v ->
            assertEquals(img.size.toLong(), v.size)
            val all = ByteArray(img.size)
            // leído en pedazos raros, para pasar por los bordes de archivos y rellenos
            var pos = 0
            val steps = intArrayOf(1, 7, 2048, 4095, 13, 70000)
            var k = 0
            while (pos < all.size) {
                val n = minOf(steps[k++ % steps.size], all.size - pos)
                v.readFully(pos.toLong(), all, pos, n)
                pos += n
            }
            assertArrayEquals(img, all)
            val geo = God.Geometry(blocksPerSubpart = 3, subpartsPerPart = 2)
            val rep = IsoJob.analyze(v)
            val parts = HashMap<Int, MemPart>()
            val res = God.fromIso(v, rep.volume, rep.xex!!, "Juego de prueba", { i -> MemPart().also { parts[i] = it } }, { _, _ -> }, { false }, geo)
            val (res2, parts2) = roundTrip(img, geo)
            assertArrayEquals(res2.header, res.header)
            for (i in 0 until res.partCount) assertArrayEquals(parts2[i].data, parts.getValue(i).data)
        }
    }
}
