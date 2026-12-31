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
            Triple("gpt_fat32_4g", 4L shl 30, FormatOptions(FsKind.FAT32, "Ñandú 1", table = TableKind.GPT)),
            Triple("gpt_fat16_1g", 1L shl 30, FormatOptions(FsKind.FAT16, "", table = TableKind.GPT)),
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

    /** Pasar de una tabla a la otra no deja restos de la primera, y lo que dice la app es lo que hay. */
    @Test
    fun cambiaDeTabla() {
        for (ss in intArrayOf(512, 4096)) {
            val (f, raf) = image(1L shl 30)
            val d = FileBlockDevice(raf, ss)
            assertEquals(null, PartitionTable.read(d).table)
            val start = (1L shl 20) / ss
            FatFormatter.format(d, FormatOptions(FsKind.FAT32, table = TableKind.GPT))
            PartitionTable.read(d).let { t ->
                assertEquals(TableKind.GPT, t.table)
                assertEquals(start, t.parts.single().start)
                assertEquals(d.sectorCount - start - PartitionTable.tailSectors(ss), t.parts.single().sectors)
            }
            FatFormatter.format(d, FormatOptions(FsKind.FAT32))
            PartitionTable.read(d).let { t ->
                assertEquals(TableKind.MBR, t.table)
                assertEquals("FAT32", t.parts.single().kind)
                assertEquals(d.sectorCount - start, t.parts.single().sectors)
            }
            val b = ByteArray(ss)
            for (at in listOf(1L, d.sectorCount - 1)) { d.read(at, 1, b); assertTrue(b.all { it == 0.toByte() }) }
            // Una memoria sin tabla: el formato empieza en el primer sector
            d.read(start, 1, b); d.write(0, 1, b)
            assertEquals(null, PartitionTable.read(d).table)
            raf.close(); f.delete()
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
