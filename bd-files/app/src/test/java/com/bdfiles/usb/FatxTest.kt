package com.bdfiles.usb

import com.bdfiles.core.UserError
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import java.util.Calendar

/**
 * Arma particiones FATX a mano (como las deja la consola: big endian, FAT alineada a 0x1000, clúster 1 al
 * principio de los datos) y comprueba que el lector las recorra bien.
 */
class FatxTest {

    /** Escritor mínimo de FATX solo para las pruebas. */
    private class Builder(val raf: RandomAccessFile, val offset: Long, val size: Long, val sectorsPerCluster: Int) {
        val clusterSize = sectorsPerCluster * 512
        val count = size / clusterSize
        val entry = if (count < 0xFFF0) 2 else 4
        val data = offset + 0x1000 + ((count * entry + 0xFFF) and 0xFFFL.inv())
        var nextFree = 2L  // el 1 es la raíz

        init {
            raf.seek(offset)
            raf.write("XTAF".toByteArray())
            raf.writeInt(0x12345678)
            raf.writeInt(sectorsPerCluster)
            raf.writeInt(1)
            setFat(1, end())
        }

        fun end(): Long = if (entry == 2) 0xFFFF else 0xFFFFFFFFL

        fun setFat(c: Long, v: Long) {
            raf.seek(offset + 0x1000 + c * entry)
            if (entry == 2) raf.writeShort(v.toInt()) else raf.writeInt(v.toInt())
        }

        fun at(c: Long) = data + (c - 1) * clusterSize

        /** Reserva una cadena de [n] clústeres; con [gap] deja huecos entre medias para que no sean seguidos. */
        fun chain(n: Int, gap: Boolean = false): List<Long> {
            val out = ArrayList<Long>()
            repeat(n) {
                out += nextFree
                nextFree += if (gap && it % 2 == 0) 3 else 1
            }
            for (i in out.indices) setFat(out[i], if (i == out.size - 1) end() else out[i + 1])
            return out
        }

        fun writeData(clusters: List<Long>, bytes: ByteArray) {
            for ((i, c) in clusters.withIndex()) {
                val from = i * clusterSize
                if (from >= bytes.size) break
                raf.seek(at(c))
                raf.write(bytes, from, minOf(clusterSize, bytes.size - from))
            }
        }

        class Dirent(val name: String, val dir: Boolean, val first: Long, val size: Long, val deleted: Boolean = false)

        fun writeDir(clusters: List<Long>, entries: List<Dirent>) {
            val buf = ByteArray(clusters.size * clusterSize) { 0xFF.toByte() }
            for ((i, e) in entries.withIndex()) {
                val o = i * 64
                buf[o] = if (e.deleted) 0xE5.toByte() else e.name.length.toByte()
                buf[o + 1] = if (e.dir) 0x10 else 0
                val n = e.name.toByteArray(Charsets.ISO_8859_1)
                n.copyInto(buf, o + 2)
                for (k in n.size until 42) buf[o + 2 + k] = 0xFF.toByte()
                put32(buf, o + 0x2C, e.first)
                put32(buf, o + 0x30, if (e.dir) 0 else e.size)
                val stamp = (((2013 - 1980).toLong() shl 25) or (9L shl 21) or (17L shl 16) or (10L shl 11) or (30L shl 5) or 6)
                put32(buf, o + 0x34, stamp); put32(buf, o + 0x38, stamp); put32(buf, o + 0x3C, stamp)
            }
            writeData(clusters, buf)
        }

        fun put32(b: ByteArray, o: Int, v: Long) {
            b[o] = (v shr 24).toByte(); b[o + 1] = (v shr 16).toByte(); b[o + 2] = (v shr 8).toByte(); b[o + 3] = v.toByte()
        }
    }

    private fun temp(): Pair<File, RandomAccessFile> {
        val f = File.createTempFile("fatx", ".img")
        f.deleteOnExit()
        return f to RandomAccessFile(f, "rw")
    }

    private fun pattern(n: Int, seed: Int) = ByteArray(n) { ((it * 31 + seed) xor (it shr 9)).toByte() }

    /** Una partición con Content/0000…/juego/archivo grande partido, una carpeta vacía y una entrada borrada. */
    private fun fill(b: Builder): Map<String, ByteArray> {
        val big = pattern(b.clusterSize * 7 + 123, 1)     // 8 clústeres, no seguidos
        val small = "Hola desde la 360".toByteArray()
        val bigC = b.chain(8, gap = true)
        b.writeData(bigC, big)
        val smallC = b.chain(1)
        b.writeData(smallC, small)
        val game = b.chain(1); val ids = b.chain(1); val content = b.chain(1); val empty = b.chain(1)
        b.writeDir(game, listOf(Builder.Dirent("default.xex", false, bigC[0], big.size.toLong())))
        b.writeDir(ids, listOf(Builder.Dirent("545408A7", true, game[0], 0)))
        b.writeDir(content, listOf(Builder.Dirent("0000000000000000", true, ids[0], 0)))
        b.writeDir(empty, emptyList())
        // La raíz ocupa 2 clústeres si son de 512 bytes (más de 8 entradas): se prueba la cadena de carpetas.
        val rootEntries = ArrayList<Builder.Dirent>()
        rootEntries += Builder.Dirent("Content", true, content[0], 0)
        rootEntries += Builder.Dirent("borrado.txt", false, smallC[0], 5, deleted = true)
        repeat(9) { rootEntries += Builder.Dirent("relleno$it.bin", false, 0, 0) }
        rootEntries += Builder.Dirent("Vacia", true, empty[0], 0)
        rootEntries += Builder.Dirent("leeme.txt", false, smallC[0], small.size.toLong())
        val rootExtra = if (rootEntries.size * 64 > b.clusterSize) b.chain(1) else emptyList()
        if (rootExtra.isNotEmpty()) b.setFat(1, rootExtra[0])
        b.writeDir(listOf(1L) + rootExtra, rootEntries)
        return mapOf("big" to big, "small" to small)
    }

    private fun check(source: FatxSource, root: String, files: Map<String, ByteArray>) {
        val top = source.list(root).map { it.name }
        assertTrue("Content" in top && "Vacia" in top && "leeme.txt" in top)
        assertFalse("borrado.txt" in top)
        assertEquals(12, top.size)
        assertEquals(listOf("default.xex"), source.list("$root/Content/0000000000000000/545408A7").map { it.name })
        assertTrue(source.list("$root/Vacia").isEmpty())
        val xex = source.stat("$root/content/0000000000000000/545408a7/DEFAULT.XEX")!!
        assertEquals(files["big"]!!.size.toLong(), xex.size)
        val c = Calendar.getInstance().apply { timeInMillis = xex.lastModified }
        assertEquals(2013, c.get(Calendar.YEAR)); assertEquals(8, c.get(Calendar.MONTH)); assertEquals(17, c.get(Calendar.DAY_OF_MONTH))
        assertArrayEquals(files["big"], source.openRead(xex.path).readBytes())
        assertArrayEquals(files["small"], source.openRead("$root/leeme.txt").readBytes())
        assertNull(source.stat("$root/noexiste.txt"))
        try {
            source.delete("$root/leeme.txt"); fail("no debe dejar borrar")
        } catch (_: UserError) {}
    }

    @Test
    fun readsSinglePartitionImageFat16() {
        val (_, raf) = temp()
        raf.use {
            raf.setLength(8L shl 20)
            val files = fill(Builder(raf, 0, raf.length(), 1))
            val s = FatxSource(FileBlockDevice(raf), "prueba")
            assertEquals(listOf("FATX"), s.list("/").map { it.name })
            check(s, "/FATX", files)
        }
    }

    @Test
    fun readsSinglePartitionImageFat32() {
        val (_, raf) = temp()
        raf.use {
            raf.setLength(64L shl 20)  // 131072 clústeres de 512: FAT de 4 bytes
            val files = fill(Builder(raf, 0, raf.length(), 1))
            check(FatxSource(FileBlockDevice(raf), "prueba"), "/FATX", files)
        }
    }

    /** Disco entero como el de la consola: Hdd1 en 0x130EB0000 con clústeres de 16 KB, y la caché de sistema. */
    @Test
    fun readsRetailHardDiskLayout() {
        val (_, raf) = temp()
        raf.use {
            raf.setLength(0x130EB0000L + (6L shl 30))  // archivo disperso: no ocupa eso en disco
            val files = fill(Builder(raf, 0x130EB0000L, raf.length() - 0x130EB0000L, 32))
            val cache = Builder(raf, 0x80000L, 0x80000000L, 32)
            cache.writeDir(listOf(1L), listOf(Builder.Dirent("nada", true, 0, 0)))
            // Con sectores de 4096 como dan algunos adaptadores.
            for (sector in listOf(512, 4096)) {
                val s = FatxSource(FileBlockDevice(raf, sector), "disco")
                assertEquals(listOf("Hdd1", "Cache0"), s.list("/").map { it.name })
                check(s, "/Hdd1", files)
                assertEquals(listOf("nada"), s.list("/Cache0").map { it.name })
            }
        }
    }

    @Test
    fun rejectsDiskWithoutFatx() {
        val (_, raf) = temp()
        raf.use {
            raf.setLength(4L shl 20)
            try {
                FatxSource(FileBlockDevice(raf), "nada"); fail("debe rechazarlo")
            } catch (e: UserError) {
                assertTrue(e.message!!.contains("FATX"))
            }
        }
    }
}
