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
    fun laCopiaVaAparteYSoloQuedaLaUltima() {
        val tu = makePackage("tu00000009_00000000", 1)
        for (once in listOf(true, false)) for (seed in listOf(14, 15, 16)) {
            val before = content(tu)
            change(tu, seed, once)
            assertArrayEquals(data(30_000, seed), content(tu))
            assertEquals(listOf(tu.name), folder.list()!!.toList())       // junto al paquete no queda nada
            assertEquals(listOf(tu.name), copies.list()!!.toList())       // y copia, una sola
            assertArrayEquals(before, content(File(copies, tu.name)))     // la de justo antes
            assertEquals("BD Files/Copias/545408A7 000B0000/" + tu.name, Backups.shortPath(Backups.last!!))
        }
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
        assertEquals(2, copies.list()!!.size)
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
