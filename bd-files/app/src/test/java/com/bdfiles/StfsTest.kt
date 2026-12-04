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

    /** Un archivo de relleno de [n] bytes que no se guarda entero en memoria: el byte p vale p*31. */
    private fun stream(n: Long): java.io.InputStream = object : java.io.InputStream() {
        var pos = 0L
        override fun read(): Int = if (pos < n) (((pos++) * 31) and 0xFF).toInt() else -1
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (pos >= n) return -1
            val k = minOf(len.toLong(), n - pos).toInt()
            for (i in 0 until k) b[off + i] = (((pos + i) * 31) and 0xFF).toByte()
            pos += k
            return k
        }
    }

    /**
     * Paquete de más de 28 900 bloques (varias tablas de nivel 1 y una de nivel 2).
     * Las posiciones se comprueban a mano, contra lo que se vio en una TU real de 348 MB:
     * tabla superior en 29071, nivel 1 número 1 en 29072, nivel 0 del grupo 170 en 29073
     * y el primer dato de ese grupo en 29074.
     */
    @Test
    fun paqueteGrandeConTablaSuperior() {
        val dir = tmpDir()
        val size = 29_400L * 4096
        val items = listOf(StfsItem("grande.bin", 0xFFFF, false, size, { stream(size) }))
        val f = File(dir, "grande")
        StfsWriter.build(header(), items, f)
        val sha = java.security.MessageDigest.getInstance("SHA-1")
        java.io.RandomAccessFile(f, "r").use { raf ->
            fun block(pos: Long): ByteArray { val b = ByteArray(4096); raf.seek(0xB000L + pos * 4096); raf.readFully(b); return b }
            val top = ByteArray(20); raf.seek(0x381); raf.readFully(top)
            assertArrayEquals("la huella de la tabla superior es la del bloque 29071", top, sha.digest(block(29071)))
            val l1b = block(29072); val l0g170 = block(29073)
            assertArrayEquals("nivel 1 número 1 contiene la huella del grupo 170", sha.digest(l0g170), l1b.copyOfRange(0, 20))
            assertArrayEquals("el primer dato del grupo 170 está en 29074", sha.digest(block(29074)), l0g170.copyOfRange(0, 20))
            assertArrayEquals("la tabla superior contiene la huella del nivel 1 número 1", sha.digest(l1b), block(29071).copyOfRange(24, 44))
            val total = 29_400 + 1
            assertEquals("cola de la superior = bloques totales", total, java.nio.ByteBuffer.wrap(block(29071), 4080, 4).int)
            assertEquals("cola del nivel 1 número 1", total - 28900, java.nio.ByteBuffer.wrap(l1b, 4080, 4).int)
        }
        StfsPackage.open(f).use { p ->
            assertEquals(29_401, p.totalBlocks)
            assertTrue(p.canRewrite)
            val e = p.entries.single { it.name == "grande.bin" }
            assertEquals(size, e.size)
            val errs = p.verify()
            assertTrue(errs.toString(), errs.isEmpty())
            // lectura de un tramo que cae después del límite de 28 900 bloques
            val skip = 29_000L * 4096 + 1
            val buf = ByteArray(4096)
            p.openRead(e).use { input ->
                var skipped = 0L
                while (skipped < skip) { val k = input.skip(skip - skipped); if (k <= 0) break; skipped += k }
                assertEquals(4096, input.readNBytes(buf, 0, 4096))
            }
            for (i in 0 until 4096) assertEquals((((skip + i) * 31) and 0xFF).toByte(), buf[i])
        }
        // y se puede editar: cambiar el archivo por otro y volver a comprobar
        val nuevo = File(dir, "nuevo.bin").apply { writeBytes(data(10_000, 3)) }
        val r = StfsOps.replace(f, "grande.bin", nuevo, {}, { false })
        assertTrue(r.ok)
        StfsPackage.open(f).use { assertTrue(it.verify().isEmpty()); assertEquals(10_000L, it.entries.single { e -> e.name == "grande.bin" }.size) }
    }
}
