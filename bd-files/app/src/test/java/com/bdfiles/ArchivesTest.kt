package com.bdfiles

import com.bdfiles.core.Archives
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class ArchivesTest {
    private fun makeZip(dir: File): File {
        val z = File(dir, "prueba.zip")
        ZipOutputStream(z.outputStream()).use { out ->
            fun add(name: String, text: String) {
                out.putNextEntry(ZipEntry(name)); out.write(text.toByteArray()); out.closeEntry()
            }
            add("a.txt", "hola")
            add("carpeta/b.txt", "adios")
            add("carpeta/sub/c.txt", "tres")
            add("otra/d.txt", "cuatro")
        }
        return z
    }

    private fun names(z: File) = Archives.listEntries(z).filter { !it.isDir }.map { it.path }.sorted()

    @Test
    fun copyFileToFolder() {
        val dir = createTempDir()
        val z = makeZip(dir)
        val r = Archives.copyWithinZip(z, setOf("a.txt"), "otra", false, {}, { false })
        assertTrue(r.errors.toString(), r.ok)
        assertEquals(listOf("a.txt", "carpeta/b.txt", "carpeta/sub/c.txt", "otra/a.txt", "otra/d.txt"), names(z))
    }

    @Test
    fun moveFolderToRoot() {
        val dir = createTempDir()
        val z = makeZip(dir)
        val r = Archives.copyWithinZip(z, setOf("carpeta/sub"), "", true, {}, { false })
        assertTrue(r.errors.toString(), r.ok)
        assertEquals(listOf("a.txt", "carpeta/b.txt", "otra/d.txt", "sub/c.txt"), names(z))
    }

    @Test
    fun collisionKeepsOriginal() {
        val dir = createTempDir()
        val z = makeZip(dir)
        Archives.copyWithinZip(z, setOf("a.txt"), "otra", false, {}, { false })
        val r = Archives.copyWithinZip(z, setOf("a.txt"), "otra", true, {}, { false })
        assertFalse(r.ok)
        assertTrue("a.txt" in names(z)) // no se pierde al fallar el movimiento
    }

    @Test
    fun cannotMoveIntoItself() {
        val dir = createTempDir()
        val z = makeZip(dir)
        val e = runCatching {
            Archives.copyWithinZip(z, setOf("carpeta"), "carpeta/sub", true, {}, { false })
        }.exceptionOrNull()
        assertTrue(e != null)
    }

    @Test
    fun testGoodAndCorruptZip() {
        val dir = createTempDir()
        val z = makeZip(dir)
        assertTrue(Archives.test(z, {}, { false }).ok)
        // Se estropea un byte del contenido de a.txt (sin tocar la estructura).
        val bytes = z.readBytes()
        // Cabecera local: 30 bytes + nombre ("a.txt" = 5); los datos empiezan en 35.
        bytes[36] = (bytes[36].toInt() xor 0x5A).toByte()
        z.writeBytes(bytes)
        val r = Archives.test(z, {}, { false })
        assertFalse(r.ok)
        assertTrue(r.errors.any { it.startsWith("a.txt") })
    }

    @Test
    fun extractMarkedFolder() {
        val dir = createTempDir()
        val z = makeZip(dir)
        val out = File(dir, "out")
        Archives.extract(z, out, setOf("carpeta"), {}, { false })
        assertTrue(File(out, "carpeta/sub/c.txt").exists())
        assertFalse(File(out, "a.txt").exists())
    }
}
