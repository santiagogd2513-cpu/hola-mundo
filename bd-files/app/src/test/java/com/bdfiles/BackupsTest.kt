package com.bdfiles

import com.bdfiles.core.Backups
import com.bdfiles.core.StfsItem
import com.bdfiles.core.StfsOps
import com.bdfiles.core.StfsPackage
import com.bdfiles.core.StfsWriter
import java.io.File
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** La copia de un paquete nunca queda al lado: la consola cargaría cualquiera de los dos. */
class BackupsTest {
    private val original = Backups.rootOf
    private val root = File(System.getProperty("java.io.tmpdir"), "copias-" + System.nanoTime())
    private val folder = File(root, "Content/0000000000000000/545408A7/000B0000")
    private val copies = File(root, "BD Files/Copias/545408A7 000B0000")

    @Before
    fun abre() {
        folder.mkdirs()
        Backups.rootOf = { f -> root.takeIf { f.absolutePath.startsWith(it.absolutePath + "/") } }
    }

    @After
    fun cierra() {
        Backups.rootOf = original
        root.deleteRecursively()
    }

    private fun data(n: Int, seed: Int) = ByteArray(n) { (it * 31 + seed).toByte() }

    private fun makePackage(name: String, seed: Int): File {
        val h = ByteArray(0xB000)
        "LIVE".toByteArray().copyInto(h)
        h[0x342] = 0xAD.toByte(); h[0x343] = 0x0E; h[0x37B] = 1; h[0x379] = 0x24
        val c = data(20_000, seed)
        val out = File(folder, name)
        StfsWriter.build(h, listOf(StfsItem("update.rpf", 0xFFFF, false, c.size.toLong(), { c.inputStream() })), out)
        return out
    }

    private fun content(f: File) = StfsPackage.open(f).use { p -> p.openRead(p.entries.first()).readBytes() }

    private fun change(f: File, seed: Int, once: Boolean) {
        val nuevo = File(root, "nuevo.bin").apply { writeBytes(data(30_000, seed)) }
        assertTrue(StfsOps.replace(f, "update.rpf", nuevo, {}, { false }, backupOnce = once).ok)
    }

    @Test
    fun lasCopiasVanAparteNumeradasYSinLimite() {
        val tu = makePackage("tu00000009_00000000", 1)
        val before = ArrayList<ByteArray>()
        for ((i, seed) in (14..26).withIndex()) {
            before.add(content(tu))
            change(tu, seed, once = i % 2 == 0)
            assertArrayEquals(data(30_000, seed), content(tu))
            assertEquals(listOf(tu.name), folder.list()!!.toList())       // junto al paquete no queda nada
            assertEquals(i + 1, copies.list()!!.size)
            for ((n, c) in before.withIndex()) assertArrayEquals(c, content(File(copies, tu.name + ".copia$n")))
            assertEquals("BD Files/Copias/545408A7 000B0000/" + tu.name + ".copia$i", Backups.shortPath(Backups.last!!))
        }
        assertEquals(12, Backups.versionOf(Backups.last!!))
        assertTrue("(la original)" in Backups.describe(File(copies, tu.name + ".copia0")))
        assertTrue("13 copias" in Backups.describe(Backups.last!!))
    }

    @Test
    fun unaIgualNoSeGuardaDosVecesYLosNumerosNoSeReusan() {
        val tu = makePackage("tu00000009_00000000", 1)
        val virgen = tu.readBytes()
        change(tu, 14, true)
        tu.writeBytes(virgen)                                             // otra vez con la original, como hay que hacer
        change(tu, 15, true)
        assertArrayEquals(data(30_000, 15), content(tu))
        assertEquals(listOf(tu.name + ".copia0"), copies.list()!!.toList())
        change(tu, 16, true); change(tu, 17, true)
        File(copies, tu.name + ".copia1").delete()
        change(tu, 18, true)
        assertEquals(listOf("0", "2", "3"), copies.list()!!.map { it.substringAfter(".copia") }.sorted())
        assertEquals(listOf(tu.name), folder.list()!!.toList())
    }

    @Test
    fun laCopiaRecuperaSuNombreAlPegarla() {
        assertEquals("tu00000009_00000000", Backups.cleanName("/storage/emulated/0/BD Files/Copias/545408A7 000B0000/tu00000009_00000000.copia12"))
        assertEquals("notas.copia2", Backups.cleanName("/storage/emulated/0/Download/notas.copia2"))
        assertEquals("tu00000009_00000000", Backups.cleanName("/storage/emulated/0/BD Files/Copias/x/tu00000009_00000000"))
    }

    @Test
    fun avisaSiElPaqueteDeBaseYaVeniaDanado() {
        val h = ByteArray(0xB000)
        "LIVE".toByteArray().copyInto(h)
        h[0x342] = 0xAD.toByte(); h[0x343] = 0x0E; h[0x37B] = 1; h[0x379] = 0x24
        val tu = File(folder, "tu00000009_00000000")
        val x = data(20_000, 1); val y = data(20_000, 2)
        StfsWriter.build(h, listOf(StfsItem("default.xexp", 0xFFFF, false, 20_000L, { x.inputStream() }),
            StfsItem("update.rpf", 0xFFFF, false, 20_000L, { y.inputStream() })), tu)
        val nuevo = File(root, "nuevo.bin").apply { writeBytes(data(30_000, 9)) }
        fun dana(name: String) {
            val pos = StfsPackage.open(tu).use { p -> 0xB000 + com.bdfiles.core.StfsLayout.blockPos(p.blocksOf(p.entries.first { it.name == name }).elementAt(1)) * 4096 + 7 }
            java.io.RandomAccessFile(tu, "rw").use { it.seek(pos); val b = it.read(); it.seek(pos); it.write(b xor 1) }
        }
        dana("update.rpf")                                                // el que se cambia: se cura solo
        assertTrue(StfsOps.replace(tu, "update.rpf", nuevo, {}, { false }).ok)
        dana("default.xexp")
        val r = StfsOps.replace(tu, "update.rpf", nuevo, {}, { false })
        assertTrue(r.errors.toString(), r.errors.single().contains("default.xexp") && "update.rpf" !in r.errors.single())
        assertTrue(StfsPackage.open(tu).use { it.verify() }.isEmpty())    // por esto había que mirarlo antes: ya no se nota
    }

    @Test
    fun encuentraYMueveLasCopiasViejas() {
        val tu = makePackage("tu00000009_00000000", 1)
        val a = makePackage("tu00000009_00000000.copia", 2)
        val b = makePackage("tu00000009_00000000.copia2", 3)
        makePackage("otro.copia", 4)                                      // sin su paquete al lado: no se toca
        File(folder, "notas").writeText("x"); File(folder, "notas.copia").writeText("x")
        assertEquals(setOf(a, b), Backups.strays(folder.listFiles()!!.toList()).toSet())
        assertArrayEquals(data(20_000, 2), content(Backups.moveStray(a)!!))
        assertArrayEquals(data(20_000, 3), content(Backups.moveStray(b)!!))
        assertEquals(setOf(tu.name + ".copia0", tu.name + ".copia1"), copies.list()!!.toSet())
        assertArrayEquals(data(20_000, 1), content(tu))
        assertTrue(Backups.strays(folder.listFiles()!!.toList()).isEmpty())
    }

    @Test
    fun reconoceLasMemoriasDelCelular() {
        assertEquals(File("/storage/emulated/0"), original(File("/storage/emulated/0/XenDroid/x")))
        assertEquals(File("/storage/1A2B-3C4D"), original(File("/storage/1A2B-3C4D/Content/x")))
        assertNull(original(File("/data/user/0/com.bdfiles/cache/x")))
    }
}
