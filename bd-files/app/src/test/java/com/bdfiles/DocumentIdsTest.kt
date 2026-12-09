package com.bdfiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DocumentIdsTest {
    @Test
    fun identificadores() {
        assertEquals("primary" to "", DocumentIds.split("primary:"))
        assertEquals("primary:Music", DocumentIds.child("primary:", "Music"))
        assertEquals("primary:Music/Radio", DocumentIds.child("primary:Music", "Radio"))
        assertEquals("primary:Music", DocumentIds.parent("primary:Music/Radio"))
        assertEquals("primary:", DocumentIds.parent("primary:Music"))
        assertNull(DocumentIds.parent("primary:"))
        assertNull(DocumentIds.split("sin-raiz"))
    }

    @Test
    fun hijos() {
        assertTrue(DocumentIds.isChild("primary:", "primary:Download/a.mp3"))
        assertTrue(DocumentIds.isChild("primary:Music", "primary:Music/Radio/x.mp3"))
        assertFalse(DocumentIds.isChild("primary:Music", "primary:Musica/x.mp3"))
        assertFalse(DocumentIds.isChild("primary:Music", "primary:Music/../Android/x"))
        assertFalse(DocumentIds.isChild("primary:", "1234-ABCD:x"))
    }

    @Test
    fun noSeSaleDeLaRaiz() {
        val base = Files.createTempDirectory("bd").toFile()
        File(base, "Music").mkdir()
        assertEquals(File(base, "Music"), DocumentIds.resolve(base, "Music"))
        assertEquals(base, DocumentIds.resolve(base, ""))
        assertNull(DocumentIds.resolve(base, "../etc"))
        assertNull(DocumentIds.resolve(base, "Music/../../etc"))
        assertEquals("Music/a.mp3", DocumentIds.relative(base, File(base, "Music/a.mp3")))
        assertNull(DocumentIds.relative(File(base, "Music"), File(base, "Musica/a.mp3")))
        base.deleteRecursively()
    }

    @Test
    fun nombres() {
        assertEquals("a_b.mp3", DocumentIds.safeName("a/b.mp3"))
        assertEquals("sin nombre", DocumentIds.safeName(".."))
        val dir = Files.createTempDirectory("bd").toFile()
        File(dir, "copia.zip").createNewFile()
        assertEquals("copia (1).zip", DocumentIds.uniqueChild(dir, "copia.zip", false).name)
        assertEquals("audio/mpeg", DocumentIds.mimeFor("Cancion.MP3") { if (it == "mp3") "audio/mpeg" else null })
        assertEquals("application/octet-stream", DocumentIds.mimeFor("sin_extension") { null })
        dir.deleteRecursively()
    }
}
