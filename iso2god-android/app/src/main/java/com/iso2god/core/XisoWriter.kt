package com.iso2god.core

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Arma una ISO de Xbox «reconstruida» (XISO) con una carpeta de juego: el mismo formato que leen los emuladores,
 * FSD y Aurora. Va todo seguido, de principio a fin, así que se puede escribir sin volver atrás:
 *
 *  - sectores 0 a 31: ceros
 *  - sector 32: el descriptor (MICROSOFT*XBOX*MEDIA, sector y tamaño de la carpeta raíz)
 *  - luego las tablas de las carpetas
 *  - luego los archivos, cada uno empezando en su propio sector
 *
 * Cada tabla es un árbol binario de búsqueda (ordenado por nombre sin distinguir mayúsculas), con cada entrada
 * alineada a 4 bytes y sin partirse entre dos sectores; lo que sobra se rellena con 0xFF.
 */
object XisoWriter {
    private const val SECTOR = 2048
    private val MAGIC = "MICROSOFT*XBOX*MEDIA".toByteArray(Charsets.US_ASCII)

    /** Un archivo o carpeta de la carpeta de origen. [open] solo hace falta en los archivos. */
    class Node(
        val name: String,
        val isDir: Boolean,
        val size: Long = 0,
        val children: List<Node> = emptyList(),
        val open: (() -> InputStream)? = null,
    )

    class Dir(val node: Node, val path: String) {
        var sector = 0L
        var table = ByteArray(0)
        val entries = ArrayList<Pair<Node, Any>>() // (hijo, Dir o FileSlot)
    }

    class FileSlot(val node: Node, val path: String) { var sector = 0L }

    class Plan internal constructor(
        internal val dirs: List<Dir>,
        internal val files: List<FileSlot>,
        val totalSectors: Long,
        val fileCount: Int,
        val dataBytes: Long,
        internal val rootSector: Long,
        internal val rootSize: Long,
    ) {
        val imageBytes: Long get() = totalSectors * SECTOR
    }

    /** Orden de la Xbox: letra por letra en mayúsculas; si una es el principio de la otra, va antes la corta. */
    fun compareNames(a: String, b: String): Int {
        val n = minOf(a.length, b.length)
        for (i in 0 until n) {
            val ca = a[i].uppercaseChar()
            val cb = b[i].uppercaseChar()
            if (ca != cb) return ca.code - cb.code
        }
        return a.length - b.length
    }

    /** Revisa los nombres, reparte los sectores y arma las tablas de las carpetas. */
    fun plan(root: Node): Plan {
        val dirs = ArrayList<Dir>()
        val files = ArrayList<FileSlot>()
        // carpetas en orden de anchura: la raíz primero
        val queue = ArrayDeque<Dir>()
        val rootDir = Dir(root, "")
        queue.addLast(rootDir)
        while (queue.isNotEmpty()) {
            val d = queue.removeFirst()
            dirs.add(d)
            val kids = d.node.children.sortedWith { x, y -> compareNames(x.name, y.name) }
            for (i in 1 until kids.size) {
                if (compareNames(kids[i - 1].name, kids[i].name) == 0)
                    throw IOException("Hay dos archivos con el mismo nombre (sin contar mayúsculas): ${d.path}${kids[i].name}")
            }
            for (k in kids) {
                checkName(d.path + k.name, k.name)
                if (k.isDir) {
                    val sub = Dir(k, d.path + k.name + "/")
                    d.entries.add(k to sub)
                    queue.addLast(sub)
                } else {
                    if (k.size < 0 || k.size > 0xFFFFFFFFL)
                        throw IOException("${d.path}${k.name} pesa más de 4 GB: el formato de Xbox no lo permite")
                    val f = FileSlot(k, d.path + k.name)
                    d.entries.add(k to f)
                    files.add(f)
                }
            }
        }
        // sectores: descriptor en el 32, tablas desde el 33, después los archivos
        var next = 33L
        for (d in dirs) {
            val size = tableLayoutSize(d)
            d.sector = next
            next += (size + SECTOR - 1) / SECTOR
        }
        var data = 0L
        for (f in files) {
            if (f.node.size == 0L) { f.sector = 0; continue }
            f.sector = next
            next += (f.node.size + SECTOR - 1) / SECTOR
            data += f.node.size
        }
        for (d in dirs) d.table = buildTable(d)
        return Plan(dirs, files, next, files.size, data, rootDir.sector, rootDir.table.size.toLong())
    }

    private fun checkName(path: String, name: String) {
        if (name.isEmpty() || name.length > 255) throw IOException("Nombre no válido: $path")
        if (name.any { it.code < 0x20 || it.code > 0x7E || it == '/' || it == '\\' })
            throw IOException("El nombre «$path» tiene letras que el formato de Xbox no acepta (tildes, ñ, emojis…). Cámbialo y vuelve a probar.")
    }

    private fun entrySize(name: String) = (14 + name.length + 3) and 3.inv()

    /** Orden en que se escriben las entradas: el del medio primero (así el árbol queda equilibrado). */
    private fun preorder(n: Int): List<Int> {
        val out = ArrayList<Int>(n)
        fun go(lo: Int, hi: Int) {
            if (lo > hi) return
            val mid = (lo + hi) / 2
            out.add(mid); go(lo, mid - 1); go(mid + 1, hi)
        }
        go(0, n - 1)
        return out
    }

    private fun offsets(d: Dir): Pair<IntArray, Int> {
        val order = preorder(d.entries.size)
        val off = IntArray(d.entries.size)
        var pos = 0
        for (i in order) {
            val sz = entrySize(d.entries[i].first.name)
            if (pos % SECTOR + sz > SECTOR) pos = (pos / SECTOR + 1) * SECTOR
            off[i] = pos
            pos += sz
        }
        return off to pos
    }

    private fun tableLayoutSize(d: Dir): Int {
        if (d.entries.isEmpty()) return SECTOR
        val end = offsets(d).second
        return ((end + SECTOR - 1) / SECTOR) * SECTOR
    }

    private fun buildTable(d: Dir): ByteArray {
        val t = ByteArray(tableLayoutSize(d)) { 0xFF.toByte() }
        if (d.entries.isEmpty()) return t
        val (off, _) = offsets(d)
        if (off.max() / 4 > 0xFFFF) throw IOException("La carpeta «${d.path}» tiene demasiados archivos para el formato de Xbox")
        fun child(lo: Int, hi: Int): Int = if (lo > hi) 0 else off[(lo + hi) / 2] / 4
        fun fill(lo: Int, hi: Int) {
            if (lo > hi) return
            val i = (lo + hi) / 2
            val o = off[i]
            val (node, slot) = d.entries[i]
            put16(t, o, child(lo, i - 1))
            put16(t, o + 2, child(i + 1, hi))
            when (slot) {
                is Dir -> { put32(t, o + 4, slot.sector); put32(t, o + 8, tableLayoutSize(slot).toLong()) }
                is FileSlot -> { put32(t, o + 4, slot.sector); put32(t, o + 8, node.size) }
            }
            t[o + 12] = (if (node.isDir) 0x10 else 0x20).toByte()
            t[o + 13] = node.name.length.toByte()
            for (k in node.name.indices) t[o + 14 + k] = node.name[k].code.toByte()
            val sz = entrySize(node.name)
            for (k in 14 + node.name.length until sz) t[o + k] = 0xFF.toByte()
            fill(lo, i - 1); fill(i + 1, hi)
        }
        fill(0, d.entries.size - 1)
        return t
    }

    /**
     * Escribe la ISO completa en [out], de corrido. [progress] recibe (bytes hechos, total, archivo actual).
     * Cada archivo tiene que dar exactamente el tamaño que se anunció; si no, se para con error.
     */
    fun write(plan: Plan, out: OutputStream, progress: (Long, Long, String) -> Unit, cancelled: () -> Boolean) {
        val total = plan.imageBytes
        var pos = 0L
        val zero = ByteArray(SECTOR)
        fun padTo(target: Long) {
            while (pos < target) {
                val n = minOf(zero.size.toLong(), target - pos).toInt()
                out.write(zero, 0, n); pos += n
            }
        }
        padTo(32L * SECTOR)
        val desc = ByteArray(SECTOR)
        System.arraycopy(MAGIC, 0, desc, 0, MAGIC.size)
        put32(desc, 20, plan.rootSector)
        put32(desc, 24, plan.rootSize)
        System.arraycopy(MAGIC, 0, desc, 0x7EC, MAGIC.size)
        out.write(desc); pos += SECTOR
        for (d in plan.dirs) {
            if (pos != d.sector * SECTOR) throw IllegalStateException("tabla fuera de sitio")
            out.write(d.table); pos += d.table.size
        }
        val buf = ByteArray(1 shl 20)
        for (f in plan.files) {
            if (f.node.size == 0L) continue
            if (cancelled()) throw IsoJob.Cancelled()
            if (pos != f.sector * SECTOR) throw IllegalStateException("archivo fuera de sitio")
            progress(pos, total, f.path)
            var left = f.node.size
            val open = f.node.open ?: throw IOException("No se puede leer ${f.path}")
            open().use { inp ->
                while (left > 0) {
                    if (cancelled()) throw IsoJob.Cancelled()
                    val n = inp.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                    if (n < 0) throw IOException("${f.path} es más corto de lo que decía (¿cambió mientras tanto?)")
                    out.write(buf, 0, n)
                    left -= n; pos += n
                    progress(pos, total, f.path)
                }
                if (inp.read() >= 0) throw IOException("${f.path} es más largo de lo que decía (¿cambió mientras tanto?)")
            }
            padTo(((pos + SECTOR - 1) / SECTOR) * SECTOR)
        }
        padTo(total)
        out.flush()
        progress(total, total, "")
    }

    private fun put16(b: ByteArray, o: Int, v: Int) { b[o] = v.toByte(); b[o + 1] = (v shr 8).toByte() }
    private fun put32(b: ByteArray, o: Int, v: Long) {
        b[o] = v.toByte(); b[o + 1] = (v shr 8).toByte(); b[o + 2] = (v shr 16).toByte(); b[o + 3] = (v shr 24).toByte()
    }
}
