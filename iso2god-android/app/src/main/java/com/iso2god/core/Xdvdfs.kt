package com.iso2god.core

import java.io.IOException

/** Lo mínimo para leer la ISO: leer bytes en cualquier posición (así no hace falta cargarla entera). */
interface RandomReader {
    val size: Long
    /** Lee exactamente [len] bytes desde [offset]; si se acaba el archivo, lanza IOException. */
    fun readFully(offset: Long, buf: ByteArray, off: Int = 0, len: Int = buf.size - off)
}

class ByteArrayReader(private val data: ByteArray) : RandomReader {
    override val size: Long get() = data.size.toLong()
    override fun readFully(offset: Long, buf: ByteArray, off: Int, len: Int) {
        if (offset < 0 || offset + len > data.size) throw IOException("Lectura fuera del archivo")
        System.arraycopy(data, offset.toInt(), buf, off, len)
    }
}

/**
 * Sistema de archivos de los discos de Xbox y Xbox 360 (XDVDFS, el de las «XISO»).
 *
 * El juego va en una partición: en el disco completo empieza en un sitio fijo según el tipo de disco (XGD1, XGD2,
 * XGD3) y en una ISO «reconstruida» empieza al principio. En el sector 32 de la partición está el descriptor, con la
 * palabra MICROSOFT*XBOX*MEDIA al principio y al final, y el sector y tamaño de la carpeta raíz.
 *
 * Cada carpeta es una tabla de entradas ordenadas en un árbol binario: cada entrada trae los saltos (en grupos de 4
 * bytes) a su hijo izquierdo y derecho, el sector y tamaño del archivo, los atributos (0x10 = carpeta) y el nombre.
 * Todo en little endian. Los sectores son de 2048 bytes.
 */
object Xdvdfs {
    const val SECTOR = 2048L
    private val MAGIC = "MICROSOFT*XBOX*MEDIA".toByteArray(Charsets.US_ASCII)

    enum class Layout(val offset: Long, val label: String) {
        REBUILT(0L, "ISO reconstruida (XISO, solo el juego)"),
        XGD3(0x2080000L, "Disco completo XGD3 (juegos de 2011 en adelante)"),
        XGD2(0xFD90000L, "Disco completo XGD2"),
        XGD1(0x18300000L, "Disco de la Xbox clásica (XGD1)"),
    }

    class Entry(
        val path: String,        // con «/», sin «/» al principio
        val isDir: Boolean,
        val sector: Long,
        val size: Long,
    ) {
        val name: String get() = path.substringAfterLast('/')
    }

    class Volume(val layout: Layout, val rootSector: Long, val rootSize: Long, val entries: List<Entry>) {
        val files: List<Entry> get() = entries.filter { !it.isDir }
        val totalBytes: Long get() = files.sumOf { it.size }
        fun find(path: String): Entry? = entries.firstOrNull { it.path.equals(path, ignoreCase = true) }
        fun offsetOf(e: Entry): Long = layout.offset + e.sector * SECTOR
    }

    class NotXboxIso(msg: String) : Exception(msg)

    /** Busca la partición del juego y lee todo el árbol de carpetas. */
    fun open(r: RandomReader): Volume {
        for (layout in Layout.entries) {
            val at = layout.offset + 32 * SECTOR
            if (at + SECTOR > r.size) continue
            val d = ByteArray(SECTOR.toInt())
            r.readFully(at, d)
            if (!startsWith(d, 0) || !startsWith(d, 0x7EC)) continue
            val rootSector = u32(d, 20)
            val rootSize = u32(d, 24)
            val entries = ArrayList<Entry>()
            readDir(r, layout.offset, rootSector, rootSize, "", entries, 0, HashSet())
            return Volume(layout, rootSector, rootSize, entries)
        }
        throw NotXboxIso("No es una ISO de Xbox: no encontré la marca MICROSOFT*XBOX*MEDIA en ningún sitio conocido")
    }

    private fun readDir(
        r: RandomReader, base: Long, sector: Long, size: Long, prefix: String,
        out: MutableList<Entry>, depth: Int, seen: MutableSet<Long>,
    ) {
        if (size == 0L) return
        if (depth > 64) throw IOException("Demasiadas carpetas una dentro de otra (¿ISO dañada?)")
        if (!seen.add(sector)) throw IOException("Una carpeta se repite (¿ISO dañada?)")
        if (size > 64L * 1024 * 1024) throw IOException("Carpeta demasiado grande (¿ISO dañada?)")
        val at = base + sector * SECTOR
        if (at + size > r.size) throw IOException("Una carpeta queda fuera del archivo: la ISO está incompleta")
        val t = ByteArray(size.toInt())
        r.readFully(at, t)
        val here = ArrayList<Entry>()
        val subdirs = ArrayList<Entry>()
        // recorrido del árbol con una pila (sin recursión: los árboles grandes no revientan la pila)
        val stack = ArrayDeque<Int>()
        val visited = HashSet<Int>()
        stack.addLast(0)
        while (stack.isNotEmpty()) {
            val o = stack.removeLast()
            if (o < 0 || o + 14 > t.size || !visited.add(o)) continue
            val left = u16(t, o)
            val right = u16(t, o + 2)
            if (left == 0xFFFF && right == 0xFFFF) continue  // relleno
            val fs = u32(t, o + 4)
            val fl = u32(t, o + 8)
            val attr = t[o + 12].toInt() and 0xFF
            val nl = t[o + 13].toInt() and 0xFF
            if (nl == 0 || o + 14 + nl > t.size) throw IOException("Nombre roto en una carpeta (¿ISO dañada?)")
            val name = String(t, o + 14, nl, Charsets.ISO_8859_1)
            if (name.contains('/') || name.contains('\\') || name == "." || name == "..")
                throw IOException("Nombre de archivo no válido en la ISO: $name")
            val e = Entry(prefix + name, attr and 0x10 != 0, fs, fl)
            here.add(e)
            if (e.isDir) subdirs.add(e)
            if (left != 0 && left != 0xFFFF) stack.addLast(left * 4)
            if (right != 0 && right != 0xFFFF) stack.addLast(right * 4)
        }
        here.sortBy { it.path.lowercase() }
        out.addAll(here)
        for (s in subdirs.sortedBy { it.path.lowercase() })
            readDir(r, base, s.sector, s.size, s.path + "/", out, depth + 1, seen)
    }

    private fun startsWith(d: ByteArray, at: Int): Boolean {
        for (i in MAGIC.indices) if (d[at + i] != MAGIC[i]) return false
        return true
    }

    fun u16(b: ByteArray, o: Int): Int = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)
    fun u32(b: ByteArray, o: Int): Long =
        ((b[o].toLong() and 0xFF) or ((b[o + 1].toLong() and 0xFF) shl 8) or
            ((b[o + 2].toLong() and 0xFF) shl 16) or ((b[o + 3].toLong() and 0xFF) shl 24))
}
