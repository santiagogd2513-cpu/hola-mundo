package com.bdfiles.core

import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * Paquetes de Xbox 360 (STFS: "LIVE", "PIRS" y "CON "). Son los contenedores donde
 * viene el juego instalado, las actualizaciones (TU), los DLC y las partidas.
 *
 * Cómo está hecho, comprobado con una TU real de GTA V:
 *  - Cabecera de 0xB000 bytes (el primer bloque empieza en el siguiente múltiplo de 0x1000
 *    tras el tamaño de cabecera).
 *  - Bloques de datos de 0x1000 bytes. Cada 170 bloques hay una tabla de huellas SHA-1 (nivel 0),
 *    y encima una tabla de nivel 1 con la huella de cada tabla de nivel 0.
 *  - La huella de la tabla superior está en la cabecera, y la huella de la cabecera
 *    (de 0x344 hasta el primer bloque) también.
 *  - Lista de archivos: entradas de 64 bytes en los primeros bloques.
 */
/**
 * Dónde cae cada cosa dentro del paquete, en bloques de 0x1000 desde el primer bloque.
 * Comprobado con una TU real de 348 MB (88 733 bloques de datos):
 *  - Cada 170 bloques de datos hay una tabla de nivel 0, justo antes de ellos.
 *  - La tabla de nivel 1 número 0 va tras el primer grupo (posición 171); las siguientes
 *    van justo antes de la tabla de nivel 0 con la que empieza su tramo.
 *  - Si hay más de un tramo (más de 28 900 bloques) aparece una tabla superior de nivel 2,
 *    justo antes de la de nivel 1 número 1.
 */
internal object StfsLayout {
    const val PER_L0 = 170
    const val PER_L1 = 28900

    /** Posición del bloque de datos [n] contando también las tablas. */
    fun blockPos(n: Int): Long {
        var p = ((n + PER_L0) / PER_L0).toLong() + n
        if (n >= PER_L0) p += (n + PER_L1) / PER_L1
        if (n >= PER_L1) p += 1
        return p
    }

    // Las partidas y los perfiles llevan cada tabla dos veces seguidas: la consola escribe en una y deja la otra como
    // estaba, y un bit de la tabla de arriba (o de la cabecera) dice cuál vale. Comprobado con una partida de GTA V de
    // 69 bloques; de ahí para arriba es el mismo reparto con un hueco de dos por tabla.

    fun blockPosDouble(n: Int): Long {
        var p = n.toLong() + ((n + PER_L0) / PER_L0) * 2L
        if (n >= PER_L0) p += ((n + PER_L1) / PER_L1) * 2L
        if (n >= PER_L1) p += 2
        return p
    }

    fun l0PosDouble(g: Int): Long = blockPosDouble(g * PER_L0) - 2

    fun l1PosDouble(k: Int): Long = if (k == 0) PER_L0 + 2L else l0PosDouble(k * PER_L0) - 2

    /** Tabla de nivel 0 del grupo [g]: justo antes de su primer bloque de datos. */
    fun l0Pos(g: Int): Long = blockPos(g * PER_L0) - 1

    /** Tabla de nivel 1 número [k]. */
    fun l1Pos(k: Int): Long = if (k == 0) 171L else l0Pos(k * PER_L0) - 1

    /** Tabla superior de nivel 2 (solo existe con más de un tramo). */
    fun l2Pos(): Long = l0Pos(PER_L0) - 2

    fun groups(totalBlocks: Int) = (totalBlocks + PER_L0 - 1) / PER_L0

    /** Cuántas tablas de nivel 1 hay. */
    fun l1Count(totalBlocks: Int) = (groups(totalBlocks) + PER_L0 - 1) / PER_L0

    /** Mayor número de bloques que se puede escribir (un solo nivel 2). */
    const val MAX_BLOCKS = PER_L1 * PER_L0
}

class StfsEntry(
    val index: Int,
    val name: String,
    val isDir: Boolean,
    val consecutive: Boolean,
    val allocBlocks: Int,
    val startBlock: Int,
    val parent: Int,
    val size: Long,
    /** Los 64 bytes originales de la entrada (fechas incluidas). */
    val raw: ByteArray,
) {
    /** Ruta completa dentro del paquete, con "/". */
    var path: String = name
        internal set
}

class StfsPackage private constructor(
    val file: File,
    private val raf: RandomAccessFile,
    val header: ByteArray,
) : Closeable {

    val magic: String = String(header, 0, 4, Charsets.ISO_8859_1)
    val headerSize: Int = be32(header, 0x340)
    /** Dónde empieza el primer bloque, en bytes desde el principio del archivo. */
    val dataStart: Long = ((headerSize + 0xFFF) and 0xFFF.inv()).toLong()
    val contentType: Int = be32(header, 0x344)
    val mediaId: Int = be32(header, 0x354)
    val titleId: Int = be32(header, 0x360)
    val displayName: String = utf16(header, 0x411, 0x80)
    val titleName: String = utf16(header, 0x1691, 0x80)
    val blockSeparation: Int = header[0x37B].toInt() and 0xFF
    val fileTableBlocks: Int = le(header, 0x37C, 2)
    val fileTableFirst: Int = le(header, 0x37E, 3)
    val topHash: ByteArray = header.copyOfRange(0x381, 0x395)
    val totalBlocks: Int = be32(header, 0x395)

    /** 0 = tablas de un bloque (los LIVE y PIRS); 1 = tablas dobles (partidas de consola). */
    private val shift: Int = if (blockSeparation and 1 == 1) 0 else 1

    /** true en las partidas y los perfiles, que la consola puede modificar. */
    val doubleTables: Boolean get() = shift != 0

    /** De qué perfil es: el dueño que la consola mira al cargar una partida. */
    val profileId: String = header.copyOfRange(0x371, 0x379).joinToString("") { "%02X".format(it.toInt() and 0xFF) }

    private val l0Cache = HashMap<Int, ByteArray>()

    val entries: List<StfsEntry>

    init {
        if (doubleTables && totalBlocks > StfsLayout.PER_L1) {
            throw UserError("Este paquete es de los que la consola puede modificar y es demasiado grande para BD Files.")
        }
        entries = readFileTable()
    }

    // ------------------------------------------------------------ posiciones

    internal fun blockPos(n: Int): Long = if (doubleTables) StfsLayout.blockPosDouble(n) else StfsLayout.blockPos(n)

    /** La copia de la tabla superior que vale (solo con tablas dobles). */
    private val rootCopy: Int get() = (blockSeparation shr 1) and 1

    /** Posición de la tabla de nivel 0 del grupo [g]; con tablas dobles, la de la copia que vale. */
    internal fun l0Pos(g: Int): Long {
        if (!doubleTables) return StfsLayout.l0Pos(g)
        val copy = if (StfsLayout.groups(totalBlocks) == 1) rootCopy
        else (readAt(topPos(), BLOCK)[g * 24 + 20].toInt() shr 6) and 1
        return StfsLayout.l0PosDouble(g) + copy
    }

    /** Posición de la tabla de arriba del todo, con hasta 28 900 bloques (todas las partidas). */
    internal fun topPos(): Long = when {
        !doubleTables -> if (StfsLayout.groups(totalBlocks) == 1) 0L else StfsLayout.l1Pos(0)
        StfsLayout.groups(totalBlocks) == 1 -> rootCopy.toLong()
        else -> StfsLayout.l1PosDouble(0) + rootCopy
    }

    private fun readAt(pos: Long, len: Int): ByteArray {
        val b = ByteArray(len)
        raf.seek(dataStart + pos * BLOCK)
        raf.readFully(b)
        return b
    }

    internal fun readBlock(n: Int): ByteArray = readAt(blockPos(n), BLOCK)

    private fun l0Table(g: Int): ByteArray = l0Cache.getOrPut(g) { readAt(l0Pos(g), BLOCK) }

    /** Siguiente bloque de la cadena, o -1 si es el último. */
    internal fun nextBlock(n: Int): Int {
        val t = l0Table(n / 170)
        val o = (n % 170) * 24 + 21
        val next = ((t[o].toInt() and 0xFF) shl 16) or ((t[o + 1].toInt() and 0xFF) shl 8) or (t[o + 2].toInt() and 0xFF)
        return if (next == 0xFFFFFF) -1 else next
    }

    // ------------------------------------------------------------ lista de archivos

    private fun readFileTable(): List<StfsEntry> {
        if (totalBlocks <= 0) throw UserError("El paquete no tiene datos")
        val out = ArrayList<StfsEntry>()
        var n = fileTableFirst
        var done = false
        for (i in 0 until fileTableBlocks) {
            if (n < 0 || n >= totalBlocks) throw UserError("La lista de archivos del paquete está dañada")
            val block = readBlock(n)
            for (k in 0 until 64) {
                val e = block.copyOfRange(k * 64, (k + 1) * 64)
                val flags = e[0x28].toInt() and 0xFF
                val nameLen = flags and 0x3F
                if (nameLen == 0) { done = true; break }
                val name = String(e, 0, nameLen, Charsets.ISO_8859_1)
                out.add(
                    StfsEntry(
                        index = out.size,
                        name = name,
                        isDir = flags and 0x80 != 0,
                        consecutive = flags and 0x40 != 0,
                        allocBlocks = le(e, 0x29, 3),
                        startBlock = le(e, 0x2F, 3),
                        parent = ((e[0x32].toInt() and 0xFF) shl 8) or (e[0x33].toInt() and 0xFF),
                        size = be32(e, 0x34).toLong() and 0xFFFFFFFFL,
                        raw = e,
                    ),
                )
            }
            if (done) break
            n = nextBlock(n)
        }
        for (e in out) {
            val parts = ArrayList<String>()
            var cur: StfsEntry? = e
            var guard = 0
            while (cur != null && guard++ < 64) {
                parts.add(cur.name)
                cur = if (cur.parent in out.indices && cur.parent != cur.index) out[cur.parent] else null
            }
            e.path = parts.reversed().joinToString("/")
        }
        return out
    }

    // ------------------------------------------------------------ leer un archivo de dentro

    /** Los bloques de un archivo, en orden. */
    internal fun blocksOf(e: StfsEntry): Sequence<Int> = sequence {
        if (e.isDir || e.allocBlocks == 0) return@sequence
        if (e.consecutive) {
            for (i in 0 until e.allocBlocks) yield(e.startBlock + i)
        } else {
            var n = e.startBlock
            var count = 0
            while (n >= 0 && count < e.allocBlocks) {
                yield(n)
                n = nextBlock(n)
                count++
            }
        }
    }

    /** Lee el contenido del archivo [e] como un flujo. */
    fun openRead(e: StfsEntry): InputStream {
        if (e.isDir) throw UserError("“${e.name}” es una carpeta")
        val it = blocksOf(e).iterator()
        return object : InputStream() {
            private var remaining = e.size
            private var buf = ByteArray(0)
            private var pos = 0
            private fun fill(): Boolean {
                if (remaining <= 0 || !it.hasNext()) return false
                val n = it.next()
                if (n < 0 || n >= totalBlocks) throw UserError("Hay un bloque fuera de rango en “${e.name}”")
                buf = readBlock(n)
                pos = 0
                return true
            }
            override fun read(): Int {
                if (pos >= buf.size && !fill()) return -1
                if (remaining <= 0) return -1
                remaining--
                return buf[pos++].toInt() and 0xFF
            }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (len == 0) return 0
                if (remaining <= 0) return -1
                if (pos >= buf.size && !fill()) return -1
                val n = minOf(len.toLong(), (buf.size - pos).toLong(), remaining).toInt()
                System.arraycopy(buf, pos, b, off, n)
                pos += n
                remaining -= n
                return n
            }
        }
    }

    // ------------------------------------------------------------ comprobar

    /**
     * Comprueba las huellas de todo el paquete. Devuelve los fallos (vacío = sano).
     * Cada bloque de datos se compara con la huella que guarda su tabla.
     */
    fun verify(report: (done: Int, total: Int) -> Unit = { _, _ -> }, isCancelled: () -> Boolean = { false }): List<String> {
        val errors = ArrayList<String>()
        val sha = MessageDigest.getInstance("SHA-1")
        if (!sha.digest(header.copyOfRange(0x344, dataStart.toInt())).contentEquals(header.copyOfRange(0x32C, 0x340))) {
            errors.add("La huella de la cabecera no coincide")
        }
        var bad = 0
        for (n in 0 until totalBlocks) {
            if (isCancelled()) throw CancelledException()
            val t = l0Table(n / 170)
            val expect = t.copyOfRange((n % 170) * 24, (n % 170) * 24 + 20)
            // En una partida quedan bloques libres, con lo que hubiera antes: no tienen huella que comparar.
            if (doubleTables && t[(n % 170) * 24 + 20].toInt() and 0x80 == 0) continue
            if (!sha.digest(readBlock(n)).contentEquals(expect)) {
                bad++
                if (bad <= 20) errors.add("El bloque $n está dañado (su huella no coincide)")
            }
            if (n % 256 == 0) report(n, totalBlocks)
        }
        if (bad > 20) errors.add("…y ${bad - 20} bloques más dañados")
        val groups = StfsLayout.groups(totalBlocks)
        val l1Count = StfsLayout.l1Count(totalBlocks)
        val topTable: ByteArray
        if (groups == 1) {
            topTable = readAt(topPos(), BLOCK)
        } else {
            val l1s = (0 until l1Count).map { k -> readAt(if (doubleTables) topPos() else StfsLayout.l1Pos(k), BLOCK) }
            for (k in 0 until l1Count) {
                for (g in k * 170 until minOf(groups, (k + 1) * 170)) {
                    val j = g - k * 170
                    if (!sha.digest(l0Table(g)).contentEquals(l1s[k].copyOfRange(j * 24, j * 24 + 20))) {
                        errors.add("La tabla de huellas $g no coincide con la de nivel superior")
                    }
                }
            }
            if (l1Count == 1) {
                topTable = l1s[0]
            } else {
                val l2 = readAt(StfsLayout.l2Pos(), BLOCK)
                for (k in 0 until l1Count) {
                    if (!sha.digest(l1s[k]).contentEquals(l2.copyOfRange(k * 24, k * 24 + 20))) {
                        errors.add("La tabla de nivel 1 número $k no coincide con la superior")
                    }
                }
                topTable = l2
            }
        }
        if (!sha.digest(topTable).contentEquals(topHash)) errors.add("La huella de la tabla superior no coincide con la cabecera")
        return errors
    }

    /**
     * Archivos de adentro que ya vienen dañados. Al volver a montar el paquete se calculan huellas nuevas, así que un
     * daño de antes quedaría tapado y [verify] lo daría por sano para siempre: hay que mirarlo antes.
     */
    fun damagedEntries(report: (done: Int, total: Int) -> Unit = { _, _ -> }, isCancelled: () -> Boolean = { false }): List<StfsEntry> {
        val sha = MessageDigest.getInstance("SHA-1")
        var seen = 0
        return entries.filter { e ->
            !e.isDir && runCatching {
                val blocks = blocksOf(e).toList()
                blocks.size < (e.size + BLOCK - 1) / BLOCK || blocks.count { n ->
                    if (isCancelled()) throw CancelledException()
                    if (seen++ % 256 == 0) report(seen, totalBlocks)
                    val t = l0Table(n / 170)
                    !sha.digest(readBlock(n)).contentEquals(t.copyOfRange((n % 170) * 24, (n % 170) * 24 + 20))
                } > 0
            }.getOrElse { if (it is CancelledException) throw it else true }
        }
    }

    /** true si se puede volver a escribir este paquete (hasta unos 19 GB). */
    val canRewrite: Boolean get() = !doubleTables && totalBlocks <= StfsLayout.MAX_BLOCKS

    /**
     * El paquete entero con el archivo [e] cambiado por [content], que tiene que medir lo mismo, y si se da [owner],
     * a nombre de otro perfil (16 letras y números). No mueve ningún bloque: escribe encima y rehace las huellas.
     * La firma de la consola se deja la que había; solo la consola puede hacer una nueva.
     */
    internal fun patched(e: StfsEntry, content: ByteArray, owner: String? = null): ByteArray {
        if (content.size.toLong() != e.size) throw UserError("Lo nuevo no mide lo mismo que lo de antes")
        val out = file.readBytes()
        val sha = MessageDigest.getInstance("SHA-1")
        fun at(pos: Long) = (dataStart + pos * BLOCK).toInt()
        fun hashOf(pos: Long): ByteArray { sha.update(out, at(pos), BLOCK); return sha.digest() }
        val touched = sortedSetOf<Int>()
        blocksOf(e).toList().forEachIndexed { i, n ->
            val from = i * BLOCK
            content.copyInto(out, at(blockPos(n)), from, minOf(from + BLOCK, content.size))
            hashOf(blockPos(n)).copyInto(out, at(l0Pos(n / 170)) + (n % 170) * 24)
            touched.add(n / 170)
        }
        if (StfsLayout.groups(totalBlocks) > 1) for (g in touched) hashOf(l0Pos(g)).copyInto(out, at(topPos()) + g * 24)
        hashOf(topPos()).copyInto(out, 0x381)
        owner?.let { id -> for (i in 0 until 8) out[0x371 + i] = id.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        sha.update(out, 0x344, dataStart.toInt() - 0x344)
        sha.digest().copyInto(out, 0x32C)
        return out
    }

    override fun close() {
        runCatching { raf.close() }
    }

    companion object {
        const val BLOCK = 0x1000

        fun isStfs(file: File): Boolean = runCatching {
            if (file.length() < 0xB000) return false
            file.inputStream().use { s ->
                val m = ByteArray(4)
                if (s.read(m) != 4) return false
                val t = String(m, Charsets.ISO_8859_1)
                t == "LIVE" || t == "PIRS" || t == "CON "
            }
        }.getOrDefault(false)

        /** true si es un paquete y el archivo está entero (los cortados o a medias no se abren). */
        fun isCompletePackage(file: File): Boolean = runCatching {
            if (!isStfs(file)) return false
            file.inputStream().use { s ->
                val h = ByteArray(0x354)
                if (s.read(h) < 0x354) return false
                val start = (be32(h, 0x340) + 0xFFF) and 0xFFF.inv()
                var content = 0L
                for (i in 0 until 8) content = (content shl 8) or (h[0x34C + i].toLong() and 0xFF)
                file.length() >= start + content
            }
        }.getOrDefault(false)

        fun open(file: File): StfsPackage {
            val raf = RandomAccessFile(file, "r")
            try {
                val first = ByteArray(0x400)
                raf.readFully(first)
                val magic = String(first, 0, 4, Charsets.ISO_8859_1)
                if (magic != "LIVE" && magic != "PIRS" && magic != "CON ") {
                    throw UserError("Esto no es un paquete de Xbox 360")
                }
                val hs = be32(first, 0x340)
                val start = (hs + 0xFFF) and 0xFFF.inv()
                if (hs < 0x400 || start > 0x40000) throw UserError("La cabecera del paquete no es válida")
                val header = ByteArray(start)
                raf.seek(0)
                raf.readFully(header)
                return StfsPackage(file, raf, header)
            } catch (e: Exception) {
                runCatching { raf.close() }
                throw if (e is UserError) e else UserError("No se pudo leer el paquete: ${e.message ?: e.javaClass.simpleName}")
            }
        }

        internal fun be32(b: ByteArray, o: Int): Int =
            ((b[o].toInt() and 0xFF) shl 24) or ((b[o + 1].toInt() and 0xFF) shl 16) or
                ((b[o + 2].toInt() and 0xFF) shl 8) or (b[o + 3].toInt() and 0xFF)

        internal fun le(b: ByteArray, o: Int, n: Int): Int {
            var v = 0
            for (i in n - 1 downTo 0) v = (v shl 8) or (b[o + i].toInt() and 0xFF)
            return v
        }

        private fun utf16(b: ByteArray, o: Int, len: Int): String =
            String(b, o, len, Charsets.UTF_16BE).trimEnd('\u0000').trim()

        /** Nombre legible del tipo de contenido. */
        fun contentTypeName(t: Int): String = when (t) {
            0x00000001 -> "Partida guardada"
            0x00000002 -> "Contenido descargable (DLC)"
            0x00000003 -> "Contenido de editor"
            0x00001000 -> "Perfil"
            0x00004000 -> "Juego instalado"
            0x00005000 -> "Juego de Xbox original"
            0x00007000 -> "Juego bajo demanda"
            0x00090000 -> "Juego instalado"
            0x000B0000 -> "Actualización del juego (TU)"
            0x000C0000 -> "Contenido de Xbox Live Arcade"
            else -> "Tipo %08X".format(t)
        }
    }
}

/** Un archivo o carpeta para escribir en un paquete nuevo. */
class StfsItem(
    val name: String,
    /** Índice (en la lista) de la carpeta que lo contiene, o 0xFFFF si está en la raíz. */
    val parent: Int,
    val isDir: Boolean,
    val size: Long = 0,
    /** Contenido nuevo; el último bloque se rellena con ceros. */
    val open: (() -> InputStream)? = null,
    /** O bien: copiar los bloques tal cual de este archivo de otro paquete. */
    val copyOf: Pair<StfsPackage, StfsEntry>? = null,
    /** Entrada original, para conservar las fechas. */
    val template: ByteArray? = null,
)

object StfsWriter {
    private const val BLOCK = StfsPackage.BLOCK

    /**
     * Volver a montar [src] cambiando algunos archivos por otros (clave: índice de la entrada),
     * quitando entradas ([drop], con todo lo que cuelgue de ellas) o cambiando nombres ([rename]).
     */
    fun rebuild(
        src: StfsPackage,
        replacements: Map<Int, File>,
        out: File,
        report: (OpProgress) -> Unit = {},
        isCancelled: () -> Boolean = { false },
        drop: Set<Int> = emptySet(),
        rename: Map<Int, String> = emptyMap(),
    ): OpResult {
        val all = src.entries
        val dropped = HashSet<Int>(drop)
        // Lo que cuelga de una carpeta borrada también se va.
        var changed = true
        while (changed) {
            changed = false
            for (e in all) if (e.index !in dropped && e.parent in dropped) { dropped.add(e.index); changed = true }
        }
        val newIndex = HashMap<Int, Int>()
        for (e in all) if (e.index !in dropped) newIndex[e.index] = newIndex.size
        val items = all.filter { it.index !in dropped }.map { e ->
            val rep = replacements[e.index]
            val parent = newIndex[e.parent] ?: 0xFFFF
            val name = rename[e.index] ?: e.name
            when {
                e.isDir -> StfsItem(name, parent, true, template = e.raw)
                rep != null -> StfsItem(name, parent, false, rep.length(), { rep.inputStream().buffered() }, template = e.raw)
                else -> StfsItem(name, parent, false, e.size, copyOf = src to e, template = e.raw)
            }
        }
        val seen = HashSet<Pair<Int, String>>()
        for (it in items) {
            if (it.name.isBlank() || it.name.length > 40 || it.name.any { c -> c == '/' || c.code !in 32..126 }) {
                throw UserError("El nombre “${it.name}” no vale en un paquete de Xbox 360 (máximo 40 letras, sin tildes ni barras).")
            }
            if (!seen.add(it.parent to it.name.lowercase())) throw UserError("Ya existe “${it.name}” en esa carpeta")
        }
        return build(src.header, items, out, report, isCancelled)
    }

    /**
     * Escribe un paquete completo. Reparte los bloques de forma consecutiva y recalcula
     * todas las huellas (bloques, tablas, tabla superior y cabecera).
     * La firma de Microsoft de la cabecera no se puede volver a generar: se deja la que había.
     */
    fun build(
        headerTemplate: ByteArray,
        items: List<StfsItem>,
        out: File,
        report: (OpProgress) -> Unit = {},
        isCancelled: () -> Boolean = { false },
    ): OpResult {
        val headerSize = StfsPackage.be32(headerTemplate, 0x340)
        val dataStart = (headerSize + 0xFFF) and 0xFFF.inv()
        require(headerTemplate.size >= dataStart) { "Cabecera incompleta" }
        if ((headerTemplate[0x37B].toInt() and 1) != 1) {
            throw UserError("Este tipo de paquete todavía no se puede volver a escribir.")
        }

        // Reparto de bloques: primero la lista de archivos, luego cada archivo seguido.
        val ftBlocks = maxOf(1, (items.size + 63) / 64)
        val alloc = IntArray(items.size)
        val start = IntArray(items.size)
        var next = ftBlocks
        for ((i, it) in items.withIndex()) {
            if (it.isDir) continue
            alloc[i] = ((it.size + BLOCK - 1) / BLOCK).toInt()
            start[i] = if (alloc[i] == 0) 0 else next
            next += alloc[i]
        }
        val total = next
        if (total > StfsLayout.MAX_BLOCKS) throw UserError("El paquete es demasiado grande (más de 19 GB)")
        val groups = StfsLayout.groups(total)
        val l1Count = StfsLayout.l1Count(total)
        fun blockPos(n: Int): Long = StfsLayout.blockPos(n)
        fun l0Pos(g: Int): Long = StfsLayout.l0Pos(g)

        val sha = MessageDigest.getInstance("SHA-1")
        val hashes = ByteArray(total * 20)
        val nextOf = IntArray(total) { 0xFFFFFF }
        val tmp = File(out.parentFile, out.name + ".tmp")
        val totalBytes = total.toLong() * BLOCK
        val startTime = System.currentTimeMillis()
        var written = 0
        var lastReport = 0L

        fun progress(name: String) {
            val now = System.currentTimeMillis()
            if (now - lastReport < 100 && written < total) return
            lastReport = now
            val elapsed = ((now - startTime) / 1000).coerceAtLeast(1)
            val done = written.toLong() * BLOCK
            val speed = done.toDouble() / elapsed
            report(
                OpProgress(
                    action = "Montando el paquete",
                    currentName = name,
                    doneBytes = done,
                    totalBytes = totalBytes,
                    bytesPerSecond = speed,
                    elapsedSeconds = elapsed,
                    remainingSeconds = if (speed > 1) ((totalBytes - done) / speed).toLong() else -1,
                    fraction = (done.toFloat() / totalBytes).coerceIn(0f, 1f),
                ),
            )
        }

        try {
            RandomAccessFile(tmp, "rw").use { raf ->
                raf.setLength(0)
                raf.write(headerTemplate, 0, dataStart)

                fun putBlock(n: Int, data: ByteArray) {
                    raf.seek(dataStart + blockPos(n) * BLOCK)
                    raf.write(data)
                    System.arraycopy(sha.digest(data), 0, hashes, n * 20, 20)
                    written++
                }

                // Lista de archivos
                val ft = ByteArray(ftBlocks * BLOCK)
                for ((i, it) in items.withIndex()) {
                    val e = ByteArray(64)
                    it.template?.copyInto(e, 0, 0, 64)
                    e.fill(0, 0, 0x28)
                    val nameBytes = it.name.toByteArray(Charsets.ISO_8859_1)
                    require(nameBytes.size in 1..40) { "Nombre no válido: ${it.name}" }
                    nameBytes.copyInto(e, 0)
                    e[0x28] = (nameBytes.size or 0x40 or (if (it.isDir) 0x80 else 0)).toByte()
                    putLe(e, 0x29, 3, alloc[i])
                    putLe(e, 0x2C, 3, alloc[i])
                    putLe(e, 0x2F, 3, start[i])
                    e[0x32] = (it.parent shr 8).toByte(); e[0x33] = it.parent.toByte()
                    val size = if (it.isDir) 0L else it.size
                    e[0x34] = (size shr 24).toByte(); e[0x35] = (size shr 16).toByte()
                    e[0x36] = (size shr 8).toByte(); e[0x37] = size.toByte()
                    e.copyInto(ft, i * 64)
                }
                for (b in 0 until ftBlocks) {
                    putBlock(b, ft.copyOfRange(b * BLOCK, (b + 1) * BLOCK))
                    nextOf[b] = if (b == ftBlocks - 1) 0xFFFFFF else b + 1
                }

                // Datos de cada archivo
                val buf = ByteArray(BLOCK)
                for ((i, it) in items.withIndex()) {
                    if (it.isDir || alloc[i] == 0) continue
                    var n = start[i]
                    val copy = it.copyOf
                    if (copy != null) {
                        val (pkg, entry) = copy
                        for (srcBlock in pkg.blocksOf(entry)) {
                            if (isCancelled()) throw CancelledException()
                            putBlock(n, pkg.readBlock(srcBlock))
                            nextOf[n] = if (n == start[i] + alloc[i] - 1) 0xFFFFFF else n + 1
                            n++
                            progress(it.name)
                        }
                    } else {
                        (it.open ?: throw IllegalStateException("Sin contenido: ${it.name}")).invoke().use { input ->
                            for (k in 0 until alloc[i]) {
                                if (isCancelled()) throw CancelledException()
                                buf.fill(0)
                                var got = 0
                                while (got < BLOCK) {
                                    val r = input.read(buf, got, BLOCK - got)
                                    if (r < 0) break
                                    got += r
                                }
                                putBlock(n, buf.copyOf())
                                nextOf[n] = if (k == alloc[i] - 1) 0xFFFFFF else n + 1
                                n++
                                progress(it.name)
                            }
                        }
                    }
                    if (n != start[i] + alloc[i]) {
                        throw UserError("“${it.name}” no tiene los bloques que dice tener, el paquete de origen está dañado")
                    }
                }

                // Tablas de huellas de nivel 0
                val l0 = ArrayList<ByteArray>()
                for (g in 0 until groups) {
                    val t = ByteArray(BLOCK)
                    for (i in 0 until 170) {
                        val n = g * 170 + i
                        if (n >= total) break
                        System.arraycopy(hashes, n * 20, t, i * 24, 20)
                        t[i * 24 + 20] = 0x80.toByte()
                        val nx = nextOf[n]
                        t[i * 24 + 21] = (nx shr 16).toByte(); t[i * 24 + 22] = (nx shr 8).toByte(); t[i * 24 + 23] = nx.toByte()
                    }
                    l0.add(t)
                }
                val top: ByteArray
                if (groups == 1) {
                    putBe32(l0[0], 4080, total)
                    top = l0[0]
                } else {
                    val l1s = ArrayList<ByteArray>()
                    for (k in 0 until l1Count) {
                        val t = ByteArray(BLOCK)
                        val first = k * 170
                        for (g in first until minOf(groups, first + 170)) {
                            System.arraycopy(sha.digest(l0[g]), 0, t, (g - first) * 24, 20)
                        }
                        // La cola dice cuántos bloques de datos cubre esta tabla.
                        putBe32(t, 4080, minOf(StfsLayout.PER_L1, total - k * StfsLayout.PER_L1))
                        l1s.add(t)
                        raf.seek(dataStart + StfsLayout.l1Pos(k) * BLOCK)
                        raf.write(t)
                    }
                    if (l1Count == 1) {
                        top = l1s[0]
                    } else {
                        val l2 = ByteArray(BLOCK)
                        for (k in 0 until l1Count) System.arraycopy(sha.digest(l1s[k]), 0, l2, k * 24, 20)
                        putBe32(l2, 4080, total)
                        raf.seek(dataStart + StfsLayout.l2Pos() * BLOCK)
                        raf.write(l2)
                        top = l2
                    }
                }
                for (g in 0 until groups) {
                    raf.seek(dataStart + l0Pos(g) * BLOCK)
                    raf.write(l0[g])
                }

                // Cabecera
                val h = headerTemplate.copyOf(dataStart)
                h[0x37C] = ftBlocks.toByte(); h[0x37D] = (ftBlocks shr 8).toByte()
                putLe(h, 0x37E, 3, 0)
                sha.digest(top).copyInto(h, 0x381)
                putBe32(h, 0x395, total)
                putBe32(h, 0x399, 0)
                val fileLength = dataStart + (blockPos(total - 1) + 1) * BLOCK
                val content = fileLength - dataStart
                for (k in 0 until 8) h[0x34C + k] = (content shr (56 - 8 * k)).toByte()
                sha.digest(h.copyOfRange(0x344, dataStart)).copyInto(h, 0x32C)
                raf.seek(0)
                raf.write(h)
                raf.setLength(fileLength)
            }
            if (out.exists() && !out.delete()) throw UserError("No se pudo sustituir el archivo anterior")
            if (!tmp.renameTo(out)) throw UserError("No se pudo guardar el paquete nuevo")
        } catch (e: Throwable) {
            tmp.delete()
            throw e
        }
        return OpResult("Paquete montado", "${items.count { !it.isDir }} archivos en “${out.name}” ($total bloques).")
    }

    private fun putLe(b: ByteArray, o: Int, n: Int, v: Int) {
        for (i in 0 until n) b[o + i] = (v shr (8 * i)).toByte()
    }

    private fun putBe32(b: ByteArray, o: Int, v: Int) {
        b[o] = (v shr 24).toByte(); b[o + 1] = (v shr 16).toByte(); b[o + 2] = (v shr 8).toByte(); b[o + 3] = v.toByte()
    }
}

/** Operaciones de alto nivel sobre paquetes, para la pantalla. */
object StfsOps {

    /** Saca [only] (rutas) o todo si es null a [destDir]. */
    fun extract(
        file: File,
        destDir: File,
        only: Set<String>? = null,
        report: (OpProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): OpResult {
        StfsPackage.open(file).use { pkg ->
            val wanted = pkg.entries.filter { e ->
                !e.isDir && (only == null || only.any { e.path == it || e.path.startsWith("$it/") })
            }
            val total = wanted.sumOf { it.size }.coerceAtLeast(1)
            var done = 0L
            val start = System.currentTimeMillis()
            val errors = ArrayList<String>()
            var count = 0
            val canonicalDest = destDir.apply { mkdirs() }.canonicalPath
            val buf = ByteArray(256 * 1024)
            for (e in wanted) {
                if (isCancelled()) throw CancelledException()
                val target = File(destDir, e.path)
                if (!target.canonicalPath.startsWith(canonicalDest)) {
                    errors.add("${e.path}: ruta no permitida, se omitió")
                    continue
                }
                target.parentFile?.mkdirs()
                try {
                    pkg.openRead(e).use { input ->
                        target.outputStream().buffered(256 * 1024).use { out ->
                            while (true) {
                                if (isCancelled()) throw CancelledException()
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                done += n
                                val elapsed = ((System.currentTimeMillis() - start) / 1000).coerceAtLeast(1)
                                val speed = done.toDouble() / elapsed
                                report(
                                    OpProgress(
                                        action = "Extrayendo",
                                        currentName = e.name,
                                        doneBytes = done,
                                        totalBytes = total,
                                        doneFiles = count,
                                        totalFiles = wanted.size,
                                        bytesPerSecond = speed,
                                        elapsedSeconds = elapsed,
                                        remainingSeconds = if (speed > 1) ((total - done) / speed).toLong() else -1,
                                        fraction = (done.toFloat() / total).coerceIn(0f, 1f),
                                    ),
                                )
                            }
                        }
                    }
                    count++
                } catch (c: CancelledException) {
                    target.delete()
                    throw c
                } catch (ex: Exception) {
                    target.delete()
                    errors.add("${e.path}: ${ex.message ?: "no se pudo extraer"}")
                }
            }
            return OpResult("Extraído", "$count archivo${if (count == 1) "" else "s"} en “${destDir.name}”.", errors)
        }
    }

    fun test(file: File, report: (OpProgress) -> Unit, isCancelled: () -> Boolean): OpResult {
        StfsPackage.open(file).use { pkg ->
            val start = System.currentTimeMillis()
            val errors = pkg.verify(
                report = { done, total ->
                    val elapsed = ((System.currentTimeMillis() - start) / 1000).coerceAtLeast(1)
                    report(
                        OpProgress(
                            action = "Comprobando",
                            currentName = file.name,
                            doneBytes = done.toLong() * StfsPackage.BLOCK,
                            totalBytes = total.toLong() * StfsPackage.BLOCK,
                            elapsedSeconds = elapsed,
                            fraction = (done.toFloat() / total).coerceIn(0f, 1f),
                        ),
                    )
                },
                isCancelled = isCancelled,
            )
            val note = ""
            return if (errors.isEmpty()) {
                OpResult("Paquete en buen estado", "${pkg.totalBlocks} bloques comprobados, todas las huellas coinciden.$note")
            } else {
                OpResult("Se encontraron problemas", "El paquete tiene huellas que no coinciden:", errors)
            }
        }
    }

    /**
     * Monta un paquete nuevo a partir de [file] (con [change]), lo comprueba y solo entonces
     * lo pone en lugar del original. El original se guarda en la carpeta de copias (ver [Backups]).
     * Fuera de las memorias del celular se queda al lado como «.copia»; con [backupOnce], solo la primera vez.
     */
    private fun swapIn(
        file: File,
        backupOnce: Boolean,
        report: (OpProgress) -> Unit = {},
        isCancelled: () -> Boolean = { false },
        replaced: Map<String, File> = emptyMap(),
        inPlace: Boolean = false,
        change: (StfsPackage, File) -> OpResult,
    ): Pair<OpResult, File?> {
        val newFile = File(file.parentFile, file.name + ".nuevo")
        fun step(action: String): (Int, Int) -> Unit = { done, total ->
            report(OpProgress(action = action, currentName = file.name, doneBytes = done.toLong() * StfsPackage.BLOCK,
                totalBytes = total.toLong() * StfsPackage.BLOCK, fraction = (done.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)))
        }
        val damaged: List<String>
        val notes = listOf(newFile, File(file.parentFile, newFile.name + ".tmp")).map { Leftovers.begin(it) }
        val result = try {
            val r = StfsPackage.open(file).use { pkg ->
                if (!pkg.canRewrite && !inPlace) throw UserError(
                    if (pkg.doubleTables) "En una partida o un perfil BD Files todavía no cambia archivos sueltos. Las de GTA V se cambian con «Editar partida»."
                    else "Este paquete es demasiado grande para volver a escribirlo (más de 19 GB).",
                )
                damaged = pkg.damagedEntries(step("Revisando el paquete de antes"), isCancelled).map { it.path }.filter { it !in replaced }
                change(pkg, newFile)
            }
            StfsPackage.open(newFile).use { pkg ->
                pkg.verify(step("Comprobando el paquete nuevo"), isCancelled).firstOrNull()
                    ?.let { throw UserError("El paquete nuevo salió mal y se descartó: $it") }
                // Las huellas solo dicen que lo guardado no se dañó, no que sea lo que se quería meter: se lee y se compara.
                for ((path, content) in replaced) {
                    val e = pkg.entries.firstOrNull { it.path == path && !it.isDir }
                    val same = e != null && e.size == content.length() &&
                        pkg.openRead(e).use { a -> content.inputStream().use { b -> sameStreams(a, b) { if (isCancelled()) throw CancelledException() } } }
                    if (!same) throw UserError("“${path.substringAfterLast('/')}” no quedó igual dentro del paquete, así que se descartó. El paquete sigue como estaba.")
                }
            }
            // Que quede en la memoria de verdad antes de quitar el de antes.
            java.io.RandomAccessFile(newFile, "rw").use { runCatching { it.fd.sync() } }
            if (isCancelled()) throw CancelledException()
            r
        } catch (e: Throwable) {
            newFile.delete()
            throw e
        } finally {
            notes.forEach { Leftovers.end(it) }
        }
        val out = if (damaged.isEmpty()) result else OpResult(
            result.title, result.detail,
            result.errors + ("OJO: el paquete que usaste de base ya venía dañado en ${damaged.joinToString { "“$it”" }}. Lo tuyo quedó " +
                "bien metido, pero con ese daño la consola puede dar pantalla negra. Repítelo sobre una copia de la TU original."),
        )
        Backups.last = null
        val stored = Backups.store(file)
        if (stored != null) {
            if (!newFile.renameTo(file) && !(!stored.moved && file.delete() && newFile.renameTo(file))) {
                if (stored.moved) stored.file.renameTo(file)
                throw UserError("No se pudo poner el paquete nuevo en su sitio. El original sigue como estaba.")
            }
            return out to stored.file
        }
        val existingBackup = File(file.parentFile, file.name + ".copia")
        if (backupOnce && existingBackup.exists()) {
            if (!file.delete() || !newFile.renameTo(file)) {
                newFile.delete()
                throw UserError("No se pudo guardar el paquete nuevo")
            }
            return out to existingBackup
        }
        val backup = uniqueSibling(file, ".copia")
        if (!file.renameTo(backup)) {
            newFile.delete()
            throw UserError("No se pudo guardar la copia del original")
        }
        if (!newFile.renameTo(file)) {
            backup.renameTo(file)
            throw UserError("No se pudo poner el paquete nuevo en su sitio. El original sigue como estaba.")
        }
        return out to backup
    }

    /**
     * Cambia el archivo [entryPath] del paquete por [replacement].
     * El paquete original se queda guardado como copia por si algo sale mal.
     */
    fun replace(
        file: File,
        entryPath: String,
        replacement: File,
        report: (OpProgress) -> Unit,
        isCancelled: () -> Boolean,
        backupOnce: Boolean = false,
    ): OpResult {
        val clean = entryPath.trim('/')
        val (result, backup) = swapIn(file, backupOnce, report, isCancelled, mapOf(clean to replacement)) { pkg, newFile ->
            val target = pkg.entries.firstOrNull { it.path == clean && !it.isDir }
                ?: throw UserError("En un paquete solo se pueden reemplazar archivos que ya existen. No está “$clean”.")
            StfsWriter.rebuild(pkg, mapOf(target.index to replacement), newFile, report, isCancelled)
        }
        return OpResult(
            "Archivo reemplazado",
            "“${clean.substringAfterLast('/')}” se cambió dentro de “${file.name}”.\n" +
                "Lo de adentro se comparó con tu archivo y es idéntico (${formatSize(replacement.length())}).\n" +
                "El paquete anterior quedó guardado ${backup?.let { Backups.describe(it) }}.",
            result.errors,
        )
    }

    /**
     * Guarda una partida de GTA V cambiada. Antes de tocar la de verdad, la nueva se abre y se lee entera, y la de
     * antes queda en la carpeta de copias.
     */
    fun saveGame(file: File, key: ByteArray, money: List<Long>, maxSkills: List<Boolean>, owner: String?): OpResult {
        val (_, backup) = swapIn(file, backupOnce = false, inPlace = true) { pkg, newFile ->
            val e = GtaSave.entryOf(pkg)
            val save = GtaSave.open(pkg.openRead(e).use { it.readBytes() }, key)
            for (who in 0 until GtaSave.PEOPLE.size) {
                save.setMoney(who, money[who])
                if (maxSkills[who]) save.maxSkills(who)
            }
            newFile.writeBytes(pkg.patched(e, save.toBytes(), owner))
            StfsPackage.open(newFile).use { after ->
                val back = GtaSave.open(after.openRead(GtaSave.entryOf(after)).use { it.readBytes() }, key)
                val same = GtaSave.PEOPLE.indices.all { back.money(it) == money[it] && (!maxSkills[it] || back.skills(it).all { s -> s.second == 100 }) }
                if (!same || (owner != null && after.profileId != owner)) throw UserError("La partida nueva no quedó bien y se descartó. La tuya sigue como estaba.")
            }
            OpResult("Partida guardada", "")
        }
        return OpResult("Partida guardada", "La de antes quedó guardada ${backup?.let { Backups.describe(it) }}.")
    }

    /** Vuelve a poner la copia [copy] en lugar de [file]. La que hay ahora también se guarda. */
    fun restore(file: File, copy: File): OpResult {
        val (_, backup) = swapIn(file, backupOnce = false, inPlace = true) { _, newFile ->
            copy.copyTo(newFile, overwrite = true)
            OpResult("Listo", "")
        }
        return OpResult("Partida devuelta", "La que había quedó guardada ${backup?.let { Backups.describe(it) }}.")
    }

    /** Quita un archivo o carpeta del paquete. */
    fun delete(file: File, entryPath: String, report: (OpProgress) -> Unit = {}, isCancelled: () -> Boolean = { false }, backupOnce: Boolean = true) {
        val clean = entryPath.trim('/')
        swapIn(file, backupOnce, report, isCancelled) { pkg, newFile ->
            val target = pkg.entries.firstOrNull { it.path == clean } ?: throw UserError("No está “$clean” dentro del paquete")
            StfsWriter.rebuild(pkg, emptyMap(), newFile, report, isCancelled, drop = setOf(target.index))
        }
    }

    /** Cambia el nombre de un archivo o carpeta del paquete. */
    fun rename(file: File, entryPath: String, newName: String, report: (OpProgress) -> Unit = {}, isCancelled: () -> Boolean = { false }, backupOnce: Boolean = true) {
        val clean = entryPath.trim('/')
        swapIn(file, backupOnce, report, isCancelled) { pkg, newFile ->
            val target = pkg.entries.firstOrNull { it.path == clean } ?: throw UserError("No está “$clean” dentro del paquete")
            StfsWriter.rebuild(pkg, emptyMap(), newFile, report, isCancelled, rename = mapOf(target.index to newName))
        }
    }

    private fun uniqueSibling(file: File, suffix: String): File {
        var f = File(file.parentFile, file.name + suffix)
        var i = 2
        while (f.exists()) f = File(file.parentFile, "${file.name}$suffix$i").also { i++ }
        return f
    }
}
