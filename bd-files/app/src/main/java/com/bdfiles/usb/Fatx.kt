package com.bdfiles.usb

import java.io.IOException
import java.io.InputStream

/**
 * Lector del sistema de archivos FATX del disco duro de la Xbox 360 (solo lectura).
 *
 * El disco de una 360 normal no tiene tabla de particiones: cada partición está en un sitio fijo y empieza con la
 * firma "XTAF". La de datos (la que la consola llama Hdd1, con Content, Aurora, los juegos…) empieza en
 * 0x130EB0000 y llega hasta el final del disco. También vale una imagen de una sola partición (XTAF al principio).
 *
 * Todo va en big endian. Cabecera de la partición (0x1000 bytes): firma, número de serie, sectores por clúster y
 * primer clúster de la raíz. Luego la tabla FAT (entradas de 2 bytes si hay menos de 0xFFF0 clústeres, si no de
 * 4), alineada a 0x1000, y luego los clústeres, empezando por el 1.
 *
 * Cada entrada de carpeta mide 64 bytes: largo del nombre (0x00 o 0xFF: fin; 0xE5: borrada), atributos (0x10 =
 * carpeta), nombre de hasta 42 caracteres, primer clúster, tamaño y tres fechas (creación, modificación, acceso).
 */
class FatxDisk(private val device: BlockDevice) {

    class Entry(val name: String, val isDir: Boolean, val firstCluster: Long, val size: Long, val modified: Long)

    inner class Partition(val name: String, val label: String, val offset: Long, val size: Long) {
        val clusterSize: Int
        val rootCluster: Long
        private val entrySize: Int
        private val clusterCount: Long
        private val fatOffset: Long = offset + 0x1000
        val dataOffset: Long

        init {
            val h = ByteArray(16)
            readBytes(offset, h, 0, 16)
            if (!isMagic(h)) throw IOException("No hay una partición FATX en $label")
            val sectors = u32(h, 8)
            if (sectors <= 0 || sectors > 1024 || sectors and (sectors - 1) != 0L) throw IOException("Cabecera FATX dañada en $label")
            clusterSize = (sectors * 512).toInt()
            rootCluster = u32(h, 12)
            // Hay dos formas de contar los clústeres según la herramienta que formateó; se queda la que deja la raíz
            // legible (la primera es la de la consola).
            val candidates = listOf(size / clusterSize, (size - 0x1000) / clusterSize)
            var chosen: Triple<Int, Long, Long>? = null
            var best = -1
            for (count in candidates) {
                val es = if (count < 0xFFF0) 2 else 4
                val fat = (count * es + 0xFFF) and 0xFFFL.inv()
                val data = fatOffset + fat
                val score = rootScore(data)
                if (score > best) {
                    best = score
                    chosen = Triple(es, count, data)
                }
            }
            val (es, count, data) = chosen!!
            entrySize = es
            clusterCount = count
            dataOffset = data
        }

        private fun rootScore(data: Long): Int {
            if (rootCluster < 1) return 0
            val buf = ByteArray(minOf(clusterSize, 4096))
            val at = data + (rootCluster - 1) * clusterSize
            if (at + buf.size > offset + size) return 0
            return try {
                readBytes(at, buf, 0, buf.size)
                var good = 1
                for (i in 0 until buf.size / 64) {
                    val len = buf[i * 64].toInt() and 0xFF
                    if (len == 0x00 || len == 0xFF) return good
                    if (len == 0xE5) continue
                    if (len > 42) return 0
                    for (k in 0 until len) {
                        val c = buf[i * 64 + 2 + k].toInt() and 0xFF
                        if (c < 0x20 || c == 0x2F || c == 0x5C) return 0
                    }
                    good += 2
                }
                good
            } catch (_: IOException) {
                0
            }
        }

        private fun clusterAt(c: Long): Long = dataOffset + (c - 1) * clusterSize

        private fun valid(c: Long) = c in 1..clusterCount

        /** El clúster que sigue a [c], o -1 si es el último. */
        fun next(c: Long): Long {
            val b = ByteArray(entrySize)
            readBytes(fatOffset + c * entrySize, b, 0, entrySize)
            val n = if (entrySize == 2) u16(b, 0) else u32(b, 0)
            val end = if (entrySize == 2) n >= 0xFFF0 else n >= 0xFFFFFFF0L
            return if (end || !valid(n)) -1 else n
        }

        /** La cadena de clústeres desde [first], agrupada en tramos seguidos (primer clúster, cuántos). */
        fun runs(first: Long, limitClusters: Long = clusterCount): List<Pair<Long, Int>> {
            val out = ArrayList<Pair<Long, Int>>()
            if (!valid(first)) return out
            var c = first
            var start = c
            var len = 1
            var total = 1L
            while (total < limitClusters) {
                val n = next(c)
                if (n < 0) break
                total++
                if (n == c + 1 && len < 4096) len++ else {
                    out += start to len
                    start = n
                    len = 1
                }
                c = n
            }
            out += start to len
            return out
        }

        fun list(dirCluster: Long): List<Entry> {
            val out = ArrayList<Entry>()
            val buf = ByteArray(clusterSize)
            for ((start, count) in runs(dirCluster)) {
                for (k in 0 until count) {
                    readBytes(clusterAt(start + k), buf, 0, clusterSize)
                    for (i in 0 until clusterSize / 64) {
                        val o = i * 64
                        val len = buf[o].toInt() and 0xFF
                        if (len == 0x00 || len == 0xFF) return out
                        if (len == 0xE5 || len > 42) continue
                        val name = String(buf, o + 2, len, Charsets.ISO_8859_1)
                        if (name == "." || name == "..") continue
                        val attr = buf[o + 1].toInt() and 0xFF
                        out += Entry(
                            name = name,
                            isDir = attr and 0x10 != 0,
                            firstCluster = u32(buf, o + 0x2C),
                            size = u32(buf, o + 0x30),
                            modified = fatxTime(u32(buf, o + 0x38)),
                        )
                    }
                }
            }
            return out
        }

        /** Busca una ruta ("Content/0000000000000000") desde la raíz de la partición. */
        fun find(parts: List<String>): Entry? {
            var dir = rootCluster
            var found: Entry? = null
            for ((i, part) in parts.withIndex()) {
                found = list(dir).firstOrNull { it.name.equals(part, ignoreCase = true) } ?: return null
                if (i < parts.size - 1) {
                    if (!found.isDir) return null
                    dir = found.firstCluster
                }
            }
            return found
        }

        fun openRead(e: Entry): InputStream = FileStream(e)

        private inner class FileStream(e: Entry) : InputStream() {
            private val chunks = runs(e.firstCluster, (e.size + clusterSize - 1) / clusterSize)
            private var remaining = e.size
            private var run = 0
            private var inRun = 0L  // bytes ya leídos del tramo actual

            override fun read(): Int {
                val one = ByteArray(1)
                return if (read(one, 0, 1) < 0) -1 else one[0].toInt() and 0xFF
            }

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (len == 0) return 0
                if (remaining <= 0 || run >= chunks.size) return -1
                val (start, count) = chunks[run]
                val runBytes = count.toLong() * clusterSize
                val n = minOf(len.toLong(), runBytes - inRun, remaining).toInt()
                readBytes(clusterAt(start) + inRun, b, off, n)
                inRun += n
                remaining -= n
                if (inRun >= runBytes) {
                    run++
                    inRun = 0
                }
                return n
            }

            override fun available(): Int = minOf(remaining, Int.MAX_VALUE.toLong()).toInt()
        }
    }

    /** Las particiones FATX que se encuentran (se buscan al pedirlas por primera vez). */
    val partitions: List<Partition> by lazy { findPartitions() }

    private fun findPartitions(): List<Partition> {
        val total = device.sizeBytes
        val out = ArrayList<Partition>()
        if (hasMagic(0)) {
            out += Partition("FATX", "la imagen", 0, total)
            return out
        }
        for ((name, label, offset, size) in RETAIL) {
            val length = if (size < 0) total - offset else size
            if (offset + 0x2000 > total || length <= 0x2000 || !hasMagic(offset)) continue
            runCatching { out += Partition(name, label, offset, length) }
        }
        return out
    }

    private fun hasMagic(offset: Long): Boolean = try {
        val h = ByteArray(4)
        readBytes(offset, h, 0, 4)
        isMagic(h)
    } catch (_: IOException) {
        false
    }

    // ------------------------------------------------------------ lectura por bytes con caché de bloques

    private val blockBytes = 64 * 1024
    private val cache = object : LinkedHashMap<Long, ByteArray>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, ByteArray>?) = size > 32
    }

    /** Lee [len] bytes desde la posición [pos] del disco. Las lecturas grandes van directas al disco. */
    @Synchronized
    fun readBytes(pos: Long, dst: ByteArray, off: Int, len: Int) {
        if (pos < 0 || pos + len > device.sizeBytes) throw IOException("Lectura fuera del disco")
        val ss = device.sectorSize
        var p = pos
        var o = off
        var left = len
        while (left > 0) {
            // Tramo alineado a sectores y grande: directo, sin pasar por la caché.
            if (p % ss == 0L && left >= blockBytes) {
                val sectors = (left / ss).coerceAtMost((1 shl 20) / ss)
                val n = sectors * ss
                device.read(p / ss, sectors, dst, o)
                p += n; o += n; left -= n
                continue
            }
            val block = p / blockBytes
            val data = cache[block] ?: run {
                val start = block * blockBytes
                val bytes = minOf(blockBytes.toLong(), device.sizeBytes - start).toInt()
                val b = ByteArray(blockBytes)
                device.read(start / ss, (bytes + ss - 1) / ss, b, 0)
                cache[block] = b
                b
            }
            val inBlock = (p - block * blockBytes).toInt()
            val n = minOf(left, blockBytes - inBlock)
            System.arraycopy(data, inBlock, dst, o, n)
            p += n; o += n; left -= n
        }
    }

    companion object {
        /** Particiones de un disco de 360 normal: nombre, descripción, inicio y tamaño (-1: hasta el final). */
        private data class Slot(val name: String, val label: String, val offset: Long, val size: Long)

        private val RETAIL = listOf(
            Slot("Hdd1", "Datos (Hdd1)", 0x130EB0000L, -1),
            Slot("Cache0", "Caché del sistema", 0x80000L, 0x80000000L),
            Slot("Cache1", "Caché de juegos", 0x80080000L, 0xA0E30000L),
            Slot("SysExt", "Extensiones del sistema", 0x10C080000L, 0xCE30000L),
            Slot("SysExt2", "Extensiones del sistema 2", 0x118EB0000L, 0x8000000L),
            Slot("Compatibilidad", "Compatibilidad Xbox clásica", 0x120EB0000L, 0x10000000L),
        )

        private fun isMagic(h: ByteArray) = h[0] == 'X'.code.toByte() && h[1] == 'T'.code.toByte() &&
            h[2] == 'A'.code.toByte() && h[3] == 'F'.code.toByte()

        fun u16(b: ByteArray, o: Int): Long = ((b[o].toLong() and 0xFF) shl 8) or (b[o + 1].toLong() and 0xFF)

        fun u32(b: ByteArray, o: Int): Long = ((b[o].toLong() and 0xFF) shl 24) or ((b[o + 1].toLong() and 0xFF) shl 16) or
            ((b[o + 2].toLong() and 0xFF) shl 8) or (b[o + 3].toLong() and 0xFF)

        /** Fecha FATX (año desde 1980:7, mes:4, día:5, hora:5, minuto:6, segundos/2:5) a milisegundos; 0 si no vale. */
        fun fatxTime(v: Long): Long {
            if (v == 0L || v == 0xFFFFFFFFL) return 0
            val year = 1980 + ((v shr 25) and 0x7F).toInt()
            val month = ((v shr 21) and 0xF).toInt()
            val day = ((v shr 16) and 0x1F).toInt()
            val hour = ((v shr 11) and 0x1F).toInt()
            val minute = ((v shr 5) and 0x3F).toInt()
            val second = ((v and 0x1F) * 2).toInt()
            if (month !in 1..12 || day !in 1..31 || hour > 23 || minute > 59 || second > 59) return 0
            val c = java.util.Calendar.getInstance()
            c.clear()
            c.set(year, month - 1, day, hour, minute, second)
            return c.timeInMillis
        }
    }
}
