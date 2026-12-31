package com.bdfiles.usb

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random

enum class FsKind(val title: String) { FAT16("FAT16"), FAT32("FAT32") }

class FormatException(message: String) : Exception(message)

class FormatOptions(
    val fs: FsKind,
    /** Nombre del volumen (FAT: hasta 11 letras, en mayúsculas). */
    val label: String = "",
    /** Tamaño de cluster en bytes; 0 = automático. */
    val clusterBytes: Int = 0,
    /** Borrado total: escribir ceros en toda la memoria antes de formatear. */
    val zeroFill: Boolean = false,
    /** La Xbox 360 y casi todas las consolas solo entienden MBR. */
    val table: TableKind = TableKind.MBR,
)

/**
 * Formateo de una memoria con tabla MBR o GPT y una sola partición FAT16 o FAT32 (alineada a 1 MiB).
 * Pensado para consolas y dispositivos que solo entienden FAT: no usa funciones de Android.
 */
object FatFormatter {
    private const val START_BYTES = 1L shl 20
    private val CHUNK = 1 shl 20

    /** Tamaños de cluster que se pueden elegir para [fs] en un disco de [bytes] (en bytes). */
    fun clusterChoices(fs: FsKind, bytes: Long, sectorSize: Int = 512): List<Int> {
        val out = ArrayList<Int>()
        var c = maxOf(sectorSize, 512)
        while (c <= 65536) {
            if (validClusterCount(fs, bytes, c, sectorSize)) out.add(c)
            c *= 2
        }
        return out
    }

    fun defaultCluster(fs: FsKind, bytes: Long, sectorSize: Int = 512): Int {
        val choices = clusterChoices(fs, bytes, sectorSize)
        if (choices.isEmpty()) throw FormatException("Una memoria de este tamaño no se puede dar formato ${fs.title}")
        val gb = bytes / (1L shl 30)
        val want = when (fs) {
            FsKind.FAT16 -> 0
            FsKind.FAT32 -> when {
                gb <= 8 -> 4096
                gb <= 16 -> 8192
                gb <= 32 -> 16384
                else -> 32768
            }
        }
        return choices.firstOrNull { it >= want && it >= 4096 } ?: choices.last()
    }

    private fun validClusterCount(fs: FsKind, bytes: Long, cluster: Int, sectorSize: Int): Boolean {
        val usable = bytes - START_BYTES
        if (usable <= 0) return false
        val approx = usable / cluster
        return when (fs) {
            FsKind.FAT16 -> approx in 4100..65400
            FsKind.FAT32 -> approx in 65600..(268_000_000L)
        }
    }

    fun format(
        dev: BlockDevice,
        opts: FormatOptions,
        progress: (done: Long, total: Long) -> Unit = { _, _ -> },
        cancelled: () -> Boolean = { false },
    ) {
        val ss = dev.sectorSize
        if (ss != 512 && ss != 1024 && ss != 2048 && ss != 4096) throw FormatException("Tamaño de sector no soportado: $ss")
        val totalBytes = dev.sizeBytes
        val startLba = START_BYTES / ss
        // En GPT el final del disco es para la copia de la tabla
        val tail = PartitionTable.tailSectors(ss)
        val partSectors = dev.sectorCount - startLba - (if (opts.table == TableKind.GPT) tail else 0)
        if (partSectors <= 0) throw FormatException("La memoria es demasiado pequeña")
        if (partSectors > 0xFFFFFFFFL) throw FormatException("${opts.fs.title} llega máximo hasta 2 TB (con sectores de 512 bytes)")
        val cluster = if (opts.clusterBytes > 0) opts.clusterBytes else defaultCluster(opts.fs, totalBytes, ss)
        if (cluster < ss || cluster and (cluster - 1) != 0 || cluster > 65536) throw FormatException("Tamaño de cluster no válido")
        if (!validClusterCount(opts.fs, totalBytes, cluster, ss)) {
            throw FormatException("Con clusters de ${cluster / 1024} KB esta memoria no se puede dar formato ${opts.fs.title}")
        }
        val spc = cluster / ss

        val label = fatLabel(opts.label)
        val volumeId = Random().nextInt()
        val layout = if (opts.fs == FsKind.FAT32) layout32(partSectors, spc, ss) else layout16(partSectors, spc, ss)
        val rootSectors = if (opts.fs == FsKind.FAT32) spc else layout.rootDirSectors
        val metaEnd = startLba + layout.reserved + 2L * layout.fatSectors + rootSectors

        // ---- Borrado: total = ceros en toda la memoria; rápido = solo lo que ocupan las tablas del formato.
        val toErase = if (opts.zeroFill) dev.sectorCount else minOf(dev.sectorCount, metaEnd)
        val zeros = ByteArray(CHUNK)
        val perChunk = CHUNK / ss
        val progressTotal = toErase.coerceAtLeast(1)
        var lba = 0L
        while (lba < toErase) {
            if (cancelled()) throw FormatException("Cancelado. La memoria quedó sin formato: hay que formatearla antes de usarla.")
            val n = minOf(perChunk.toLong(), toErase - lba).toInt()
            dev.write(lba, n, zeros, 0)
            lba += n
            progress(lba, progressTotal)
        }

        // La copia de una GPT vieja vive al final: si se queda, un programa puede creer que la tabla sigue siendo esa.
        if (!opts.zeroFill) dev.write(dev.sectorCount - tail, tail, zeros)

        // ---- Estructuras
        val boot = bootSector(opts.fs, layout, startLba, partSectors, ss, spc, label.ifBlank { "NO NAME    " }, volumeId)

        // Sector de arranque (y copias en FAT32)
        dev.write(startLba, 1, boot)
        if (opts.fs == FsKind.FAT32) {
            val fsinfo = fsInfo(ss, layout.freeClusters)
            dev.write(startLba + 1, 1, fsinfo)
            dev.write(startLba + 6, 1, boot)
            dev.write(startLba + 7, 1, fsinfo)
        }

        // Tablas FAT
        val fat0 = ByteArray(ss)
        val fb = ByteBuffer.wrap(fat0).order(ByteOrder.LITTLE_ENDIAN)
        if (opts.fs == FsKind.FAT32) {
            fb.putInt(0x0FFFFFF8); fb.putInt(0x0FFFFFFF); fb.putInt(0x0FFFFFFF)
        } else {
            fb.putShort(0xFFF8.toShort()); fb.putShort(0xFFFF.toShort())
        }
        for (f in 0 until 2) {
            val fatStart = startLba + layout.reserved + f.toLong() * layout.fatSectors
            dev.write(fatStart, 1, fat0)
        }

        // Directorio raíz con el nombre del volumen
        val rootLba = startLba + layout.reserved + 2L * layout.fatSectors
        dev.write(rootLba, 1, ByteArray(ss).also { entry ->
            if (opts.label.isNotBlank()) {
                for (i in 0 until 11) entry[i] = label[i].code.toByte()
                entry[11] = 0x08
            }
        })
        // El resto de la raíz debe estar a cero (en FAT16 el sitio es fijo).
        if (rootSectors > 1) {
            val z = ByteArray(ss)
            for (i in 1 until rootSectors) dev.write(rootLba + i, 1, z)
        }
        // La tabla va de última: si algo se corta antes, la memoria queda sin formato en vez de a medias.
        if (opts.table == TableKind.GPT) PartitionTable.writeGpt(dev, startLba, partSectors, opts.label.trim().ifEmpty { "BD Files" })
        else PartitionTable.writeMbr(dev, if (opts.fs == FsKind.FAT32) 0x0C else if (partSectors < 65536) 0x04 else 0x0E, startLba, partSectors)
        dev.flush()
        progress(progressTotal, progressTotal)
    }

    private class Layout(val reserved: Int, val fatSectors: Int, val rootDirSectors: Int, val dataClusters: Long, val freeClusters: Long)

    private fun layout32(partSectors: Long, spc: Int, ss: Int): Layout {
        val reserved = 32
        var fat = 1L
        // Iteración: cada FAT necesita 4 bytes por cluster.
        while (true) {
            val data = partSectors - reserved - 2 * fat
            val clusters = data / spc
            val needed = ((clusters + 2) * 4 + ss - 1) / ss
            if (needed <= fat) {
                // un cluster para la raíz
                return Layout(reserved, fat.toInt(), 0, clusters, clusters - 1)
            }
            fat = needed
        }
    }

    private fun layout16(partSectors: Long, spc: Int, ss: Int): Layout {
        val reserved = 1
        val rootEntries = 512
        val rootSectors = (rootEntries * 32 + ss - 1) / ss
        var fat = 1L
        while (true) {
            val data = partSectors - reserved - 2 * fat - rootSectors
            val clusters = data / spc
            val needed = ((clusters + 2) * 2 + ss - 1) / ss
            if (needed <= fat) return Layout(reserved, fat.toInt(), rootSectors, clusters, clusters)
            fat = needed
        }
    }

    private fun bootSector(fs: FsKind, l: Layout, startLba: Long, partSectors: Long, ss: Int, spc: Int, label: String, volumeId: Int): ByteArray {
        val b = ByteArray(ss)
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        b[0] = 0xEB.toByte(); b[1] = 0x58.toByte(); b[2] = 0x90.toByte()
        "BDFILES ".toByteArray(Charsets.ISO_8859_1).copyInto(b, 3)
        bb.position(11)
        bb.putShort(ss.toShort())
        bb.put(spc.toByte())
        bb.putShort(l.reserved.toShort())
        bb.put(2) // dos FAT
        bb.putShort((if (fs == FsKind.FAT16) 512 else 0).toShort())
        val small = partSectors < 65536
        bb.putShort((if (fs == FsKind.FAT16 && small) partSectors.toInt() else 0).toShort())
        bb.put(0xF8.toByte())
        bb.putShort((if (fs == FsKind.FAT16) l.fatSectors else 0).toShort())
        bb.putShort(63) // sectores por pista
        bb.putShort(255) // cabezas
        bb.putInt(startLba.toInt())
        bb.putInt(if (fs == FsKind.FAT16 && small) 0 else partSectors.toInt())
        if (fs == FsKind.FAT32) {
            bb.putInt(l.fatSectors)
            bb.putShort(0) // flags
            bb.putShort(0) // versión
            bb.putInt(2) // cluster de la raíz
            bb.putShort(1) // FSInfo
            bb.putShort(6) // copia del arranque
            bb.position(bb.position() + 12)
            bb.put(0x80.toByte()); bb.put(0); bb.put(0x29)
            bb.putInt(volumeId)
            label.toByteArray(Charsets.ISO_8859_1).copyInto(b, bb.position()); bb.position(bb.position() + 11)
            "FAT32   ".toByteArray(Charsets.ISO_8859_1).copyInto(b, bb.position())
        } else {
            b[0] = 0xEB.toByte(); b[1] = 0x3C.toByte(); b[2] = 0x90.toByte()
            bb.put(0x80.toByte()); bb.put(0); bb.put(0x29)
            bb.putInt(volumeId)
            label.toByteArray(Charsets.ISO_8859_1).copyInto(b, bb.position()); bb.position(bb.position() + 11)
            "FAT16   ".toByteArray(Charsets.ISO_8859_1).copyInto(b, bb.position())
        }
        b[ss - 2] = 0x55; b[ss - 1] = 0xAA.toByte()
        return b
    }

    private fun fsInfo(ss: Int, free: Long): ByteArray {
        val b = ByteArray(ss)
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        bb.putInt(0x41615252)
        bb.position(484); bb.putInt(0x61417272)
        bb.putInt(free.toInt()); bb.putInt(3)
        bb.position(508); bb.putInt(0xAA550000.toInt())
        return b
    }

    private fun fatLabel(s: String): String {
        val clean = s.uppercase().filter { it.code in 0x20..0x7E && it !in "\"*+,./:;<=>?[\\]|" }.take(11)
        return clean.padEnd(11, ' ')
    }
}
