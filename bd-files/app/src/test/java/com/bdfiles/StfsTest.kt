package com.bdfiles

import com.bdfiles.core.StfsItem
import com.bdfiles.core.StfsOps
import com.bdfiles.core.StfsPackage
import com.bdfiles.core.StfsWriter
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas con paquetes inventados: no hace falta ningún archivo de un juego. */
class StfsTest {
    private fun header(): ByteArray {
        val h = ByteArray(0xB000)
        "LIVE".toByteArray().copyInto(h)
        // tamaño de cabecera 0xAD0E, tipo de contenido y separación de bloques (solo lectura)
        h[0x340] = 0; h[0x341] = 0; h[0x342] = 0xAD.toByte(); h[0x343] = 0x0E
        h[0x37B] = 1
        h[0x379] = 0x24
        return h
    }

    private fun tmpDir() = File(System.getProperty("java.io.tmpdir"), "stfs-" + System.nanoTime()).apply { mkdirs() }

    private fun data(n: Int, seed: Int) = ByteArray(n) { (it * 31 + seed).toByte() }

    private fun makePackage(dir: File, sizes: List<Int>): Pair<File, List<ByteArray>> {
        val contents = sizes.mapIndexed { i, s -> data(s, i) }
        val items = ArrayList<StfsItem>()
        items.add(StfsItem("carpeta", 0xFFFF, true))
        contents.forEachIndexed { i, c ->
            items.add(StfsItem("f$i.bin", 0, false, c.size.toLong(), { c.inputStream() }))
        }
        val out = File(dir, "paquete")
        StfsWriter.build(header(), items, out)
        return out to contents
    }

    @Test
    fun escribeYLeeDeVuelta() {
        val (f, contents) = makePackage(tmpDir(), listOf(10, 4096, 5000, 123_456))
        assertTrue(StfsPackage.isStfs(f))
        StfsPackage.open(f).use { p ->
            assertEquals(5, p.entries.size)
            contents.forEachIndexed { i, c ->
                val e = p.entries.first { it.path == "carpeta/f$i.bin" }
                assertEquals(c.size.toLong(), e.size)
                assertArrayEquals(c, p.openRead(e).readBytes())
            }
            assertTrue(p.verify().toString(), p.verify().isEmpty())
        }
    }

    @Test
    fun variosGruposDeBloques() {
        // Más de 170 bloques: hay varias tablas y una tabla superior.
        val (f, contents) = makePackage(tmpDir(), listOf(2_000_000, 900_000))
        StfsPackage.open(f).use { p ->
            assertTrue(p.totalBlocks > 340)
            val e = p.entries.first { it.name == "f1.bin" }
            assertArrayEquals(contents[1], p.openRead(e).readBytes())
            assertTrue(p.verify().toString(), p.verify().isEmpty())
        }
    }

    @Test
    fun detectaUnBloqueEstropeado() {
        val (f, _) = makePackage(tmpDir(), listOf(50_000))
        val bytes = f.readBytes()
        bytes[0xB000 + 4096 * 5 + 100] = (bytes[0xB000 + 4096 * 5 + 100].toInt() xor 0x55).toByte()
        f.writeBytes(bytes)
        StfsPackage.open(f).use { p -> assertFalse(p.verify().isEmpty()) }
        assertFalse(StfsOps.test(f, {}, { false }).ok)
    }

    @Test
    fun reemplazaPorOtroMasGrandeYGuardaCopia() {
        val dir = tmpDir()
        val (f, contents) = makePackage(dir, listOf(30_000, 70_000))
        val nuevo = File(dir, "nuevo.bin").apply { writeBytes(data(300_000, 99)) }
        val r = StfsOps.replace(f, "carpeta/f0.bin", nuevo, {}, { false })
        assertTrue(r.ok)
        StfsPackage.open(f).use { p ->
            assertTrue(p.verify().isEmpty())
            assertArrayEquals(nuevo.readBytes(), p.openRead(p.entries.first { it.name == "f0.bin" }).readBytes())
            // lo demás sigue igual
            assertArrayEquals(contents[1], p.openRead(p.entries.first { it.name == "f1.bin" }).readBytes())
        }
        assertTrue(dir.listFiles()!!.any { it.name == "paquete.copia" })
    }

    @Test
    fun reconstruirSinCambiosDaLoMismo() {
        val (f, _) = makePackage(tmpDir(), listOf(1234, 99_999, 4096))
        val out = File(f.parentFile, "otro")
        StfsPackage.open(f).use { StfsWriter.rebuild(it, emptyMap(), out) }
        assertArrayEquals(f.readBytes(), out.readBytes())
    }

    @Test
    fun extraeTodoYSoloLoMarcado() {
        val dir = tmpDir()
        val (f, contents) = makePackage(dir, listOf(500, 9000))
        val all = File(dir, "todo")
        assertTrue(StfsOps.extract(f, all, null, {}, { false }).ok)
        assertArrayEquals(contents[1], File(all, "carpeta/f1.bin").readBytes())
        val one = File(dir, "uno")
        StfsOps.extract(f, one, setOf("carpeta/f0.bin"), {}, { false })
        assertTrue(File(one, "carpeta/f0.bin").exists())
        assertFalse(File(one, "carpeta/f1.bin").exists())
    }
}
