package com.bdfiles

import com.bdfiles.core.ArchiveSource
import com.bdfiles.core.Archives
import com.bdfiles.core.CancelledException
import com.bdfiles.core.Leftovers
import com.bdfiles.core.ZipAppender
import com.bdfiles.core.ZipList
import com.bdfiles.core.ZipNotes
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.random.Random

/** Cambiar un ZIP sin volver a escribirlo entero. */
class ZipInPlaceTest {
    private lateinit var tmp: File
    private lateinit var zip: File
    private val big = Random(1).nextBytes(3_000_000)

    @Before fun setUp() {
        tmp = File.createTempFile("bdzip", "").let { it.delete(); it.mkdirs(); it }
        zip = File(tmp, "cosas.zip")
        ZipOutputStream(zip.outputStream()).use { o ->
            fun add(n: String, d: ByteArray) { o.putNextEntry(ZipEntry(n)); o.write(d); o.closeEntry() }
            o.setComment("mi comentario")
            add("a.txt", "hola".toByteArray()); add("carpeta/", ByteArray(0)); add("carpeta/ñandú.bin", big); add("carpeta/sub/c.txt", "tres".toByteArray())
        }
    }

    @After fun tearDown() { ZipNotes.dir = null; Leftovers.dir = null; tmp.deleteRecursively() }

    /** Leído con el lector de Java por la lista, y también de corrido sin mirar la lista. */
    private fun read(f: File = zip): Map<String, ByteArray> {
        val byList = ZipFile(f).use { z -> z.entries().asSequence().filter { !it.isDirectory }.associate { it.name to z.getInputStream(it).readBytes() } }
        assertTrue(Archives.test(f, {}, { false }).ok)
        return byList
    }

    private fun straight(f: File): Map<String, ByteArray> = ZipInputStream(f.inputStream()).use { z ->
        generateSequence { z.nextEntry }.filter { !it.isDirectory }.associate { it.name to z.readBytes() }
    }

    private fun same(expected: Map<String, ByteArray>, got: Map<String, ByteArray>) {
        assertEquals(expected.keys, got.keys)
        for ((k, v) in expected) assertArrayEquals(k, v, got[k])
    }

    private fun file(n: String, d: ByteArray) = File(tmp, n).apply { writeBytes(d) }

    @Test fun meterNoTocaLoQueYaEstabaNiUsaOtroArchivo() {
        val before = zip.readBytes()
        val start = RandomAccessFile(zip, "r").use { ZipList.read(it)!!.start }.toInt()
        val was = read()
        val x = file("nuevo ü.bin", Random(2).nextBytes(500_000)); val y = file("foto.jpg", big); val e = file("vacio.txt", ByteArray(0))
        Archives.addToZip(zip, listOf(x, y, e), "carpeta", {
            assertFalse(File(tmp, "cosas.zip.tmp").exists())
        }, { false })
        assertArrayEquals(before.copyOf(start), zip.readBytes().copyOf(start))
        val want = was + mapOf("carpeta/nuevo ü.bin" to x.readBytes(), "carpeta/foto.jpg" to big, "carpeta/vacio.txt" to ByteArray(0))
        same(want, read()); same(want, straight(zip))
        ZipFile(zip).use { assertEquals("mi comentario", it.comment) }
    }

    @Test fun reemplazarYDeshacer() {
        val before = zip.readBytes()
        val s = ArchiveSource(zip, "local")
        s.writeFrom("/a.txt", "otra cosa".byteInputStream(), 9, {}, {})
        assertEquals("otra cosa", String(s.openRead("/a.txt").readBytes()))
        assertEquals(1, s.list("/").count { it.name == "a.txt" })
        s.discard("/a.txt")
        assertArrayEquals(before, zip.readBytes())
    }

    @Test fun cancelarOFallarLoDejaIdentico() {
        val before = zip.readBytes()
        for (n in listOf(1, 3, 12)) {
            var k = 0
            val r = runCatching { Archives.addToZip(zip, listOf(file("x.bin", big)), "", {}, { ++k >= n }) }
            assertTrue("$r", r.exceptionOrNull() is CancelledException)
            assertArrayEquals(before, zip.readBytes())
        }
        val s = ArchiveSource(zip, "local")
        assertTrue(runCatching { s.writeFrom("/x.bin", big.inputStream(), 5_000_000, {}, {}) }.isFailure)
        s.discard("/x.bin")
        assertArrayEquals(before, zip.readBytes())
        for (what in listOf<(() -> Boolean) -> Unit>(
            { c -> Archives.removeFromZip(zip, setOf("a.txt"), {}, c) },
            { c -> Archives.renameInZip(zip, "carpeta", "otra", {}, c) },
            { c -> Archives.copyWithinZip(zip, setOf("a.txt"), "carpeta", false, {}, c) },
        )) {
            var k = 0
            assertTrue(runCatching { what { ++k >= 2 } }.exceptionOrNull() is CancelledException)
            assertArrayEquals(before, zip.readBytes())
        }
        assertEquals(setOf("cosas.zip", "x.bin"), tmp.list()!!.toSet())
    }

    @Test fun siSeApagaElCelularAMitadSeArregla() {
        ZipNotes.dir = File(tmp, "notas")
        val before = zip.readBytes()
        val broken = File(tmp, "roto.zip")
        ZipAppender(zip).use { a ->
            a.begin("x.bin", 0, big.size.toLong()); a.write(big, 0, big.size)
            zip.copyTo(broken) // así queda en el disco si se apaga ahora
            File(tmp, "notas").copyRecursively(File(tmp, "notas2"))
        }
        assertArrayEquals(before, zip.readBytes())
        assertTrue(File(tmp, "notas").list()!!.isEmpty())
        broken.copyTo(zip, overwrite = true)
        assertTrue(runCatching { ZipFile(zip) }.isFailure)
        ZipNotes.dir = File(tmp, "notas2")
        assertEquals(4, Archives.listEntries(zip).size) // al abrirlo se arregla solo
        assertArrayEquals(before, zip.readBytes())
        assertTrue(File(tmp, "notas2").list()!!.isEmpty())
    }

    @Test fun unaNotaViejaNoDanaOtroArchivo() {
        ZipNotes.dir = File(tmp, "notas")
        ZipAppender(zip).use { File(tmp, "notas").copyRecursively(File(tmp, "notas2")) }
        ZipNotes.dir = File(tmp, "notas2")
        val other = Random(9).nextBytes(4_000_000)
        zip.writeBytes(other)
        ZipNotes.heal()
        assertArrayEquals(other, zip.readBytes())
        assertTrue(File(tmp, "notas2").list()!!.isEmpty())
    }

    @Test fun quitarLoUltimoSoloRecorta() {
        val was = read()
        val before = zip.readBytes()
        Archives.addToZip(zip, listOf(file("x.bin", big)), "", {}, { false })
        Archives.removeFromZip(zip, setOf("x.bin"), {}, { false })
        assertArrayEquals(before, zip.readBytes())
        Archives.removeFromZip(zip, setOf("carpeta/ñandú.bin"), {}, { false })
        same(was - "carpeta/ñandú.bin", read())
        assertTrue("tiene que pesar menos", zip.length() < 2000)
        Archives.removeFromZip(zip, setOf("no existe"), {}, { false })
        Archives.removeFromZip(zip, setOf("a.txt", "carpeta"), {}, { false })
        assertEquals(0, Archives.listEntries(zip).size)
        Archives.addToZip(zip, listOf(file("x.bin", big)), "", {}, { false })
        same(mapOf("x.bin" to big), read())
    }

    @Test fun renombrarMoverYCopiar() {
        val was = read()
        Archives.renameInZip(zip, "carpeta", "más")
        same(was.mapKeys { it.key.replace("carpeta/", "más/") }, read())
        same(was.mapKeys { it.key.replace("carpeta/", "más/") }, straight(zip))
        assertTrue(Archives.copyWithinZip(zip, setOf("a.txt"), "más", false, {}, { false }).ok)
        assertTrue(Archives.copyWithinZip(zip, setOf("más/sub"), "", true, {}, { false }).ok)
        assertEquals(setOf("a.txt", "más/a.txt", "más/ñandú.bin", "sub/c.txt"), read().keys)
        assertArrayEquals(big, read()["más/ñandú.bin"])
        assertEquals(listOf("cosas.zip"), tmp.list()!!.toList())
    }

    /** Un ZIP de más de 4 GB (hueco, para no gastar disco): los números largos. */
    @Test fun pasandoDeCuatroGigas() {
        val at = 4_500_000_000L
        val huge = File(tmp, "enorme.zip")
        RandomAccessFile(huge, "rw").use { it.setLength(at); it.seek(at); it.write(ZipList.bytes(at, emptyList(), ByteArray(0))) }
        Archives.addToZip(huge, listOf(file("x.bin", big), file("y.txt", "y".toByteArray())), "d", {}, { false })
        ZipAppender(huge).use { a -> a.begin("ancho.txt", 0, 5_000_000_000L); a.write("w".toByteArray(), 0, 1); a.end(); a.commit { false } }
        val want = mapOf("d/x.bin" to big, "d/y.txt" to "y".toByteArray(), "ancho.txt" to "w".toByteArray())
        same(want, read(huge))
        System.getenv("ZIP_ENORME")?.let { dest -> ProcessBuilder("cp", "--sparse=always", huge.path, dest).start().waitFor() }
        Archives.renameInZip(huge, "d/y.txt", "z.txt") // vuelve a escribir solo lo que hay: ya cabe en números cortos
        same(want.mapKeys { it.key.replace("y.txt", "z.txt") }, read(huge))
        assertTrue(huge.length() < 4_000_000)
    }

    @Test fun losRestosSeLimpianYLoBuenoNo() {
        val cache = File(tmp, "cache").apply { mkdirs() }
        Leftovers.dir = File(tmp, "restos")
        File(cache, "arcw123").apply { mkdirs() }.let { File(it, "a").writeText("x") }
        File(cache, "otra cosa").writeText("x")
        val old = File(tmp, "cosas.zip.tmp").apply { writeBytes(zip.readBytes()) }
        val only = File(tmp, "solo.zip.tmp").apply { writeBytes(zip.readBytes()) }
        File(tmp, "nota.txt.tmp").writeText("x"); File(tmp, "nota.txt").writeText("x")
        val now = System.currentTimeMillis() + 5000
        assertEquals(listOf(old), Leftovers.find(tmp, now))
        Leftovers.begin(old); Leftovers.begin(only); Leftovers.begin(zip)
        Leftovers.clean(cache, now)
        assertFalse(old.exists()); assertTrue(only.exists()); assertTrue(zip.exists())
        assertEquals(listOf("otra cosa"), cache.list()!!.toList())
    }
}
