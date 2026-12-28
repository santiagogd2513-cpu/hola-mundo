package com.bdfiles

import com.bdfiles.core.ArchiveSource
import com.bdfiles.core.StfsItem
import com.bdfiles.core.StfsPackage
import com.bdfiles.core.StfsWriter
import com.bdfiles.core.UserError
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** El interior de un comprimido o paquete visto como una carpeta. */
class ArchiveSourceTest {
    private fun tmpDir() = File(System.getProperty("java.io.tmpdir"), "arcsrc-" + System.nanoTime()).apply { mkdirs() }
    private fun data(n: Int, seed: Int) = ByteArray(n) { (it * 17 + seed).toByte() }

    private fun makeZip(dir: File): File {
        val z = File(dir, "cosas.zip")
        ZipOutputStream(z.outputStream()).use { out ->
            fun add(name: String, d: ByteArray) { out.putNextEntry(ZipEntry(name)); out.write(d); out.closeEntry() }
            add("leeme.txt", data(100, 1))
            add("fotos/a.jpg", data(5000, 2))
            add("fotos/viajes/b.jpg", data(300, 3))
            add("musica/c.mp3", data(70, 4))
        }
        return z
    }

    @Test
    fun recorreUnZipComoCarpetas() {
        val s = ArchiveSource(makeZip(tmpDir()), "local")
        assertTrue(s.canWrite)
        val root = s.list("/")
        assertEquals(setOf("leeme.txt", "fotos", "musica"), root.map { it.name }.toSet())
        assertTrue(root.first { it.name == "fotos" }.isDir)
        val fotos = s.list("/fotos")
        assertEquals(setOf("a.jpg", "viajes"), fotos.map { it.name }.toSet())
        assertEquals("/fotos/viajes/b.jpg", s.list("/fotos/viajes").single().path)
        assertArrayEquals(data(5000, 2), s.openRead("/fotos/a.jpg").readBytes())
        assertEquals(5000L, s.stat("/fotos/a.jpg")!!.size)
        assertNull(s.stat("/no/existe"))
    }

    @Test
    fun borraRenombraYMeteArchivosEnUnZip() {
        val dir = tmpDir()
        val s = ArchiveSource(makeZip(dir), "local")
        s.delete("/musica")
        assertFalse(s.list("/").any { it.name == "musica" })
        s.rename("/fotos", "imagenes")
        assertTrue(s.list("/").any { it.name == "imagenes" })
        assertArrayEquals(data(300, 3), s.openRead("/imagenes/viajes/b.jpg").readBytes())
        // pegar un archivo nuevo y reemplazar uno que ya existe
        val nuevo = data(2000, 9)
        s.writeFrom("/imagenes/nuevo.bin", nuevo.inputStream(), nuevo.size.toLong(), {}, {})
        assertArrayEquals(nuevo, s.openRead("/imagenes/nuevo.bin").readBytes())
        val otro = data(40, 5)
        s.writeFrom("/leeme.txt", otro.inputStream(), otro.size.toLong(), {}, {})
        assertArrayEquals(otro, s.openRead("/leeme.txt").readBytes())
        assertEquals(1, s.list("/").count { it.name == "leeme.txt" })
    }

    private fun header(): ByteArray {
        val h = ByteArray(0xB000)
        "LIVE".toByteArray().copyInto(h)
        h[0x342] = 0xAD.toByte(); h[0x343] = 0x0E
        h[0x37B] = 1; h[0x379] = 0x24
        return h
    }

    private fun makePackage(dir: File): File {
        val a = data(20_000, 1); val b = data(70_000, 2)
        val items = listOf(
            StfsItem("disc001", 0xFFFF, true),
            StfsItem("disc002", 0xFFFF, true),
            StfsItem("update.rpf", 0, false, a.size.toLong(), { a.inputStream() }),
            StfsItem("update.rpf", 1, false, a.size.toLong(), { a.inputStream() }),
            StfsItem("extra.bin", 1, false, b.size.toLong(), { b.inputStream() }),
        )
        val out = File(dir, "tu")
        StfsWriter.build(header(), items, out)
        return out
    }

    @Test
    fun recorreYReemplazaEnUnPaquete() {
        val dir = tmpDir()
        val pkg = makePackage(dir)
        val s = ArchiveSource(pkg, "local")
        assertEquals(setOf("disc001", "disc002"), s.list("/").map { it.name }.toSet())
        assertEquals(setOf("update.rpf", "extra.bin"), s.list("/disc002").map { it.name }.toSet())
        assertArrayEquals(data(20_000, 1), s.openRead("/disc001/update.rpf").readBytes())
        val nuevo = data(90_000, 7)
        s.writeFrom("/disc001/update.rpf", nuevo.inputStream(), nuevo.size.toLong(), {}, {})
        assertArrayEquals(nuevo, s.openRead("/disc001/update.rpf").readBytes())
        // la otra copia sigue igual y el paquete es válido
        assertArrayEquals(data(20_000, 1), s.openRead("/disc002/update.rpf").readBytes())
        StfsPackage.open(pkg).use { assertTrue(it.verify().isEmpty()) }
        assertTrue(File(dir, "tu.copia").exists())
        // otro cambio más: la copia del original sigue siendo la primera
        val firstBackup = File(dir, "tu.copia").readBytes()
        s.writeFrom("/disc001/update.rpf", data(10, 1).inputStream(), 10, {}, {})
        assertArrayEquals(firstBackup, File(dir, "tu.copia").readBytes())
        assertFalse(File(dir, "tu.copia2").exists())
    }

    @Test
    fun borraYRenombraEnUnPaquete() {
        val dir = tmpDir()
        val s = ArchiveSource(makePackage(dir), "local")
        s.delete("/disc002")
        assertEquals(setOf("disc001"), s.list("/").map { it.name }.toSet())
        assertEquals(setOf("update.rpf"), s.list("/disc001").map { it.name }.toSet())
        s.rename("/disc001", "discoA")
        assertEquals(setOf("discoA"), s.list("/").map { it.name }.toSet())
        assertArrayEquals(data(20_000, 1), s.openRead("/discoA/update.rpf").readBytes())
        StfsPackage.open(File(dir, "tu")).use { assertTrue(it.verify().isEmpty()) }
    }

    @Test
    fun enUnPaqueteNoSePuedenCrearCarpetasNiArchivosNuevos() {
        val s = ArchiveSource(makePackage(tmpDir()), "local")
        try { s.mkdirs("/nueva"); fail() } catch (e: UserError) { assertNotNull(e.message) }
        try { s.writeFrom("/disc001/nuevo.bin", data(10, 1).inputStream(), 10, {}, {}); fail() } catch (e: UserError) { assertTrue(e.message!!, e.message!!.contains("ya están dentro")) }
        try { s.writeFrom("/update.rpf", data(10, 1).inputStream(), 10, {}, {}); fail() } catch (e: UserError) { assertTrue(e.message!!, e.message!!.contains("raíz del paquete")) }
    }

    @Test
    fun pegarUnaCarpetaNuevaEnUnPaqueteNoRompeNadaYExplicaElMotivo() {
        val dir = tmpDir()
        val s = ArchiveSource(makePackage(dir), "local")
        val carpeta = File(dir, "mi carpeta").apply { mkdirs() }
        File(carpeta, "update.rpf").writeBytes(data(10, 1))
        val local = com.bdfiles.core.LocalSource("local", "Móvil", "/")
        val ops = com.bdfiles.core.FileOperations(report = {}, isCancelled = { false }, verify = false)
        val r = ops.copy(local, listOf(com.bdfiles.core.FileItem(carpeta.name, carpeta.absolutePath, true)), s, "/", false, com.bdfiles.core.Conflict.OVERWRITE)
        assertFalse(r.ok)
        assertTrue(r.errors.toString(), r.errors.single().contains("disc001"))
        StfsPackage.open(File(dir, "tu")).use { assertTrue(it.verify().isEmpty()) }
    }

    @Test
    fun pegarUnaCarpetaQueYaExisteSiFunciona() {
        val dir = tmpDir()
        val s = ArchiveSource(makePackage(dir), "local")
        val raiz = File(dir, "x").apply { mkdirs() }
        val d1 = File(raiz, "disc001").apply { mkdirs() }
        val nuevo = data(5000, 8)
        File(d1, "update.rpf").writeBytes(nuevo)
        val local = com.bdfiles.core.LocalSource("local", "Móvil", "/")
        val ops = com.bdfiles.core.FileOperations(report = {}, isCancelled = { false }, verify = false)
        val r = ops.copy(local, listOf(com.bdfiles.core.FileItem("disc001", d1.absolutePath, true)), s, "/", false, com.bdfiles.core.Conflict.OVERWRITE)
        assertTrue(r.errors.toString(), r.ok)
        assertArrayEquals(nuevo, s.openRead("/disc001/update.rpf").readBytes())
    }

    @Test
    fun noEsUnaCarpetaSiNoExiste() {
        val s = ArchiveSource(makeZip(tmpDir()), "local")
        try { s.list("/nada"); fail() } catch (e: UserError) { assertNotNull(e.message) }
    }

    /** Lo que dejaba la TU de pisapapeles: se metía el pedazo que alcanzó a llegar y «Comprobar» lo daba por sano. */
    private fun corta(size: Long, enElPaso: Int, como: () -> Exception) {
        val pkg = makePackage(tmpDir())
        val antes = pkg.readBytes()
        val nuevo = data(3_000_000, 9)
        var n = 0
        val r = runCatching {
            ArchiveSource(pkg, "local").writePart("/disc001/update.rpf", nuevo.inputStream(), size, 0, {},
                { if (++n >= enElPaso) throw como() }, {})
        }
        assertTrue(r.isFailure)
        assertArrayEquals(antes, pkg.readBytes())
        assertEquals(listOf(pkg.name), pkg.parentFile!!.list()!!.toList())
    }

    @org.junit.Test fun siSeCancelaElPaqueteNoSeToca() = corta(3_000_000, 6) { com.bdfiles.core.CancelledException() }
    @org.junit.Test fun siSeCancelaArmandoloTampoco() = corta(3_000_000, 200) { com.bdfiles.core.CancelledException() }
    @org.junit.Test fun siFallaElPaqueteNoSeToca() = corta(3_000_000, 6) { java.io.IOException("se cortó") }
    @org.junit.Test fun siElArchivoTodaviaSeEstabaExtrayendoTampoco() = corta(5_000_000, 100_000) { java.io.IOException() }

    @org.junit.Test fun escribirSinTerminarTampoco() {
        val pkg = makePackage(tmpDir())
        val antes = pkg.readBytes()
        val out = ArchiveSource(pkg, "local").openWrite("/disc001/update.rpf", 100_000)
        out.write(ByteArray(40_000))
        assertTrue(runCatching { out.close() }.isFailure)
        assertArrayEquals(antes, pkg.readBytes())
    }
}
