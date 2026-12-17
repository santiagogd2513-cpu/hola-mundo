package com.bdfiles

import com.bdfiles.core.FolderSize
import com.bdfiles.core.LocalSource
import com.bdfiles.core.formatBytes
import com.bdfiles.core.formatSize
import com.bdfiles.core.formatSizeExact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SizesTest {
    @Test
    fun tamanosPrecisosSinRedondearHaciaArriba() {
        assertEquals("0 B", formatSize(0))
        assertEquals("1023 B", formatSize(1023))
        assertEquals("1.00 KB", formatSize(1024))
        assertEquals("1.50 KB", formatSize(1536))
        assertEquals("1023.99 KB", formatSize(1024L * 1024 - 1))  // antes salía «1024.0 KB»
        assertEquals("1.42 MB", formatSize(1_499_136))
        assertEquals("4.000 GB", formatSize(4L shl 30))
        assertEquals("3.999 GB", formatSize((4L shl 30) - 1))
        assertEquals("2.000 TB", formatSize(2L shl 40))
        assertEquals("—", formatSize(-1))
    }

    @Test
    fun bytesExactos() {
        assertEquals("1 byte", formatBytes(1))
        assertEquals("999 bytes", formatBytes(999))
        assertEquals("1 499 136 bytes", formatBytes(1_499_136))
        assertEquals("1.42 MB (1 499 136 bytes)", formatSizeExact(1_499_136))
        assertEquals("512 bytes", formatSizeExact(512))
    }

    @Test
    fun carpetaSumadaEntera() {
        val tmp = File.createTempFile("bdsizes", "").let { it.delete(); it.mkdirs(); it }
        try {
            File(tmp, "a.bin").writeBytes(ByteArray(1000))
            File(tmp, "sub/b.bin").apply { parentFile!!.mkdirs() }.writeBytes(ByteArray(2345))
            File(tmp, "sub/mas/c.bin").apply { parentFile!!.mkdirs() }.writeBytes(ByteArray(7))
            File(tmp, "vacia").mkdirs()
            val source = LocalSource("local", "Prueba", tmp.absolutePath)
            val t = FolderSize.measure(source, tmp.absolutePath)
            assertTrue(t.done)
            assertEquals(3352L, t.bytes)
            assertEquals(3L, t.files)
            assertEquals(3L, t.folders)
            assertEquals(0, t.unreadable)
            val cancelled = FolderSize.measure(source, tmp.absolutePath, isActive = { false })
            assertFalse(cancelled.done)
        } finally {
            tmp.deleteRecursively()
        }
    }
}
