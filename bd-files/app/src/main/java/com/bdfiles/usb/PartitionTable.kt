package com.bdfiles.usb

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import java.util.zip.CRC32

/** Cómo se anotan las particiones al principio de la memoria. */
enum class TableKind(val title: String) { MBR("MBR"), GPT("GPT") }

/** Tablas de particiones MBR y GPT con una sola partición, y lectura de la que ya tenga la memoria. */
object PartitionTable {
    private const val ENTRIES = 128
    private const val ENTRY_BYTES = 128

    /** «Datos básicos» EBD0A0A2-B9E5-4433-87C0-68B6B72699C7, como va escrito en el disco: lo que usan Windows y Android para FAT. */
    private val BASIC_DATA = hex("A2A0D0EBE5B9334487C068B6B72699C7")
    private val EFI_SYSTEM = hex("28732AC11FF8D211BA4B00A0C93EC93B")

    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    /** Sectores que ocupa la copia de la GPT al final del disco (la lista y su encabezado). */
    fun tailSectors(ss: Int): Int = ENTRIES * ENTRY_BYTES / ss + 1

    /** [type]: el código de la partición. */
    fun writeMbr(dev: BlockDevice, type: Int, start: Long, sectors: Long) {
        dev.write(0, 1, mbrSector(dev.sectorSize, type, start, sectors))
    }

    private fun mbrSector(ss: Int, type: Int, start: Long, sectors: Long): ByteArray {
        val b = ByteArray(ss)
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        bb.position(446)
        bb.put(0)
        if (type == 0xEE) bb.put(byteArrayOf(0x00, 0x02, 0x00)) else bb.put(byteArrayOf(0xFE.toByte(), 0xFF.toByte(), 0xFF.toByte()))
        bb.put(type.toByte())
        bb.put(byteArrayOf(0xFE.toByte(), 0xFF.toByte(), 0xFF.toByte()))
        bb.putInt(start.toInt()); bb.putInt(minOf(sectors, 0xFFFFFFFFL).toInt())
        b[510] = 0x55; b[511] = 0xAA.toByte()
        return b
    }

    fun writeGpt(dev: BlockDevice, start: Long, sectors: Long, name: String, random: Random = Random()) {
        val ss = dev.sectorSize
        val last = dev.sectorCount - 1
        val listSectors = ENTRIES * ENTRY_BYTES / ss
        val list = ByteArray(listSectors * ss)
        BASIC_DATA.copyInto(list, 0)
        guid(random).copyInto(list, 16)
        ByteBuffer.wrap(list).order(ByteOrder.LITTLE_ENDIAN).putLong(32, start).putLong(40, start + sectors - 1)
        name.take(36).toByteArray(Charsets.UTF_16LE).copyInto(list, 56)
        val listCrc = crc(list, list.size)
        val disk = guid(random)

        fun header(here: Long, other: Long, listAt: Long): ByteArray {
            val h = ByteArray(ss)
            val bb = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN)
            bb.put("EFI PART".toByteArray(Charsets.US_ASCII))
            bb.putInt(0x00010000); bb.putInt(92); bb.putInt(0); bb.putInt(0)
            bb.putLong(here); bb.putLong(other)
            bb.putLong(2L + listSectors); bb.putLong(last - listSectors - 1)
            bb.put(disk)
            bb.putLong(listAt); bb.putInt(ENTRIES); bb.putInt(ENTRY_BYTES); bb.putInt(listCrc)
            bb.putInt(16, crc(h, 92))
            return h
        }
        // Primero la copia del final: si algo se corta, el principio sigue vacío y no miente.
        dev.write(last - listSectors, listSectors, list)
        dev.write(last, 1, header(last, 1, last - listSectors))
        dev.write(2, listSectors, list)
        dev.write(1, 1, header(1, last, 2))
        dev.write(0, 1, mbrSector(ss, 0xEE, 1, last))
    }

    private fun guid(r: Random) = ByteArray(16).also {
        r.nextBytes(it)
        it[7] = ((it[7].toInt() and 0x0F) or 0x40).toByte()
        it[8] = ((it[8].toInt() and 0x3F) or 0x80).toByte()
    }

    private fun crc(b: ByteArray, n: Int): Int = CRC32().also { it.update(b, 0, n) }.value.toInt()

    class Part(val kind: String, val start: Long, val sectors: Long)

    /** [table] nula: la memoria no tiene tabla (el formato empieza en el primer sector, o está vacía). */
    class Info(val table: TableKind?, val parts: List<Part>)

    fun read(dev: BlockDevice): Info {
        val ss = dev.sectorSize
        val b = ByteArray(ss)
        dev.read(0, 1, b)
        if (b[510] != 0x55.toByte() || b[511] != 0xAA.toByte()) return Info(null, emptyList())
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        val rows = (0 until 4).map { i ->
            val at = 446 + 16 * i
            Part(mbrKind(b[at + 4].toInt() and 0xFF), bb.getInt(at + 8).toLong() and 0xFFFFFFFFL, bb.getInt(at + 12).toLong() and 0xFFFFFFFFL) to b[at + 4].toInt()
        }
        if (rows.any { it.second and 0xFF == 0xEE }) readGpt(dev)?.let { return Info(TableKind.GPT, it) }
        val ok = (0 until 4).all { (b[446 + 16 * it].toInt() and 0x7F) == 0 }      // en un sector de arranque ahí hay código
        val used = rows.filter { it.second != 0 && it.first.sectors > 0 }.map { it.first }
        // Un sector de arranque sin tabla también termina en 55 AA
        val boot = (b[0] == 0xEB.toByte() || b[0] == 0xE9.toByte()) && bb.getShort(11).toInt() and 0xFFFF in setOf(0, 512, 1024, 2048, 4096)
        if (!ok || (boot && (used.isEmpty() || used.any { it.start >= dev.sectorCount }))) return Info(null, emptyList())
        return Info(TableKind.MBR, used)
    }

    private fun readGpt(dev: BlockDevice): List<Part>? {
        val ss = dev.sectorSize
        val h = ByteArray(ss)
        dev.read(1, 1, h)
        if (String(h, 0, 8, Charsets.US_ASCII) != "EFI PART") return null
        val hb = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN)
        val at = hb.getLong(72); val n = hb.getInt(80); val size = hb.getInt(84)
        if (n !in 1..1024 || size !in 128..4096 || at !in 2 until dev.sectorCount) return null
        val sectors = (n.toLong() * size + ss - 1) / ss
        if (at + sectors > dev.sectorCount) return null
        val l = ByteArray((sectors * ss).toInt())
        dev.read(at, sectors.toInt(), l)
        val lb = ByteBuffer.wrap(l).order(ByteOrder.LITTLE_ENDIAN)
        return (0 until n).mapNotNull { i ->
            val o = i * size
            val type = l.copyOfRange(o, o + 16)
            if (type.all { it == 0.toByte() }) return@mapNotNull null
            val from = lb.getLong(o + 32)
            val kind = when { type.contentEquals(BASIC_DATA) -> "datos"; type.contentEquals(EFI_SYSTEM) -> "arranque EFI"; else -> "otro tipo" }
            Part(kind, from, lb.getLong(o + 40) - from + 1)
        }
    }

    private fun mbrKind(t: Int) = when (t) {
        0x01 -> "FAT12"; 0x04, 0x06, 0x0E -> "FAT16"; 0x0B, 0x0C -> "FAT32"; 0x07 -> "NTFS o exFAT"; 0x83 -> "Linux"
        0x05, 0x0F -> "extendida"; 0xEE -> "GPT"; else -> "tipo %02X".format(t)
    }
}
