package com.bdfiles.usb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

class FatFormatterTest {
    private fun image(bytes: Long): Pair<File, RandomAccessFile> {
        val f = File.createTempFile("fmt", ".img")
        f.deleteOnExit()
        val raf = RandomAccessFile(f, "rw")
        raf.setLength(bytes)
        return f to raf
    }

    /** Dumps de prueba para revisar con fsck desde fuera, si existe BD_FMT_OUT. */
    @Test
    fun formatsAndLeavesImages() {
        val out = System.getenv("BD_FMT_OUT") ?: return
        File(out).mkdirs()
        val cases = listOf(
            Triple("fat16_64m", 64L shl 20, FormatOptions(FsKind.FAT16, "PRUEBA")),
            Triple("fat16_1g", 1L shl 30, FormatOptions(FsKind.FAT16, "UNO", clusterBytes = 32768)),
            Triple("fat32_300m", 300L shl 20, FormatOptions(FsKind.FAT32, "Pepito Perez", clusterBytes = 1024, zeroFill = true)),
            Triple("fat32_4g", 4L shl 30, FormatOptions(FsKind.FAT32, "XBOX")),
            Triple("fat32_64g", 64L shl 30, FormatOptions(FsKind.FAT32, "GRANDE")),
        )
        for ((name, size, opts) in cases) {
            val f = File(out, "$name.img")
            RandomAccessFile(f, "rw").use { raf ->
                raf.setLength(size)
                FatFormatter.format(FileBlockDevice(raf), opts)
            }
        }
    }

    @Test
    fun clusterChoicesAreReasonable() {
        assertTrue(FatFormatter.clusterChoices(FsKind.FAT32, 128L shl 30).contains(32768))
        assertEquals(32768, FatFormatter.defaultCluster(FsKind.FAT32, 128L shl 30))
        assertEquals(4096, FatFormatter.defaultCluster(FsKind.FAT32, 4L shl 30))
        assertTrue(FatFormatter.clusterChoices(FsKind.FAT16, 2L shl 30).isNotEmpty())
    }

    @Test
    fun rejectsImpossibleCombinations() {
        val (_, raf) = image(8L shl 20)
        try {
            FatFormatter.format(FileBlockDevice(raf), FormatOptions(FsKind.FAT32))
            throw AssertionError("debía fallar")
        } catch (_: FormatException) {}
        raf.close()
    }
}
