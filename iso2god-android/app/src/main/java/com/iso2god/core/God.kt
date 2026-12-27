package com.iso2god.core

import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

/**
 * Formato GOD («Games on Demand») de la Xbox 360: el disco del juego partido en trozos Data0000, Data0001…
 * más un archivo de cabecera (LIVE) que dice qué juego es.
 *
 * Lo que va en los trozos es la partición del juego tal cual (desde el principio de la partición hasta el final del
 * último archivo), en bloques de 4 KB. Cada trozo:
 *
 *  - bloque 0: tabla maestra = SHA-1 de cada tabla de bloque de su grupo (y, al final, el SHA-1 de la tabla maestra
 *    del trozo siguiente; así quedan encadenados)
 *  - luego hasta 203 grupos; cada grupo es una tabla con el SHA-1 de sus 204 bloques, seguida de esos bloques
 *
 * Al pasar de GOD a ISO se quitan las tablas, se comprueba cada SHA-1 y lo que queda es una ISO reconstruida.
 */
object God {
    const val BLOCK = 0x1000
    const val CONTENT_TYPE_GOD = 0x7000

    /** Tamaños de los grupos (los de verdad son fijos; se pueden achicar solo para las pruebas). */
    class Geometry(val blocksPerSubpart: Int = 0xCC, val subpartsPerPart: Int = 0xCB) {
        val blocksPerPart: Long get() = blocksPerSubpart.toLong() * subpartsPerPart
        val subpartBytes: Int get() = blocksPerSubpart * BLOCK
        /** Lo que ocupa en el archivo un grupo: su tabla y sus bloques. */
        val subpartOnDisk: Long get() = (1L + blocksPerSubpart) * BLOCK
    }

    val REAL = Geometry()

    /** Donde se escribe un trozo (hace falta poder escribir en cualquier posición: la tabla maestra va al final). */
    interface PartWriter : Closeable {
        fun write(pos: Long, b: ByteArray, off: Int = 0, len: Int = b.size - off)
    }

    class Result(val partCount: Int, val dataBytes: Long, val partsBytes: Long, val header: ByteArray, val fileName: String)

    private fun sha1(b: ByteArray, off: Int = 0, len: Int = b.size - off): ByteArray =
        MessageDigest.getInstance("SHA-1").apply { update(b, off, len) }.digest()

    /** Hasta dónde llega el juego dentro de la partición (lo que va a la GOD). */
    fun usedSize(vol: Xdvdfs.Volume): Long {
        var end = 33L * Xdvdfs.SECTOR
        end = maxOf(end, vol.rootSector * Xdvdfs.SECTOR + vol.rootSize)
        for (e in vol.entries) end = maxOf(end, e.sector * Xdvdfs.SECTOR + e.size)
        return end
    }

    /** Nombre del archivo de cabecera y de la carpeta .data: el Media ID en hexadecimal (8 letras). */
    fun fileName(xex: Xex.Info): String = "%08X".format(xex.mediaId)

    /**
     * ISO → GOD. [partWriter] da dónde escribir el trozo número i («Data%04d»). Los trozos se hacen del último al
     * primero, porque cada uno lleva el SHA-1 de la tabla maestra del siguiente.
     */
    fun fromIso(
        r: RandomReader, vol: Xdvdfs.Volume, xex: Xex.Info, title: String,
        partWriter: (Int) -> PartWriter,
        progress: (Long, Long) -> Unit, cancelled: () -> Boolean,
        geo: Geometry = REAL,
        icon: ByteArray? = null, singleDisc: Boolean = false,
    ): Result {
        val start = vol.layout.offset
        val dataBytes = usedSize(vol)
        if (start + dataBytes > r.size)
            throw IOException("La ISO está incompleta: faltan ${Units.size(start + dataBytes - r.size)} al final")
        val blocks = (dataBytes + BLOCK - 1) / BLOCK
        val partCount = ((blocks + geo.blocksPerPart - 1) / geo.blocksPerPart).toInt()
        val partBytesData = geo.blocksPerPart * BLOCK
        var nextMaster: ByteArray? = null
        var partsBytes = 0L
        var done = 0L
        val buf = ByteArray(geo.subpartBytes)
        for (p in partCount - 1 downTo 0) {
            val pStart = p * partBytesData
            val pLen = minOf(partBytesData, dataBytes - pStart)
            val master = ByteArray(BLOCK)
            var mCount = 0
            var filePos = 0L
            partWriter(p).use { w ->
                w.write(0, ByteArray(BLOCK)) // sitio de la tabla maestra (se llena al final)
                filePos = BLOCK.toLong()
                var off = 0L
                while (off < pLen) {
                    if (cancelled()) throw IsoJob.Cancelled()
                    val n = minOf(geo.subpartBytes.toLong(), pLen - off).toInt()
                    r.readFully(start + pStart + off, buf, 0, n)
                    val table = ByteArray(BLOCK)
                    var i = 0
                    var b = 0
                    while (b < n) {
                        val len = minOf(BLOCK, n - b)
                        System.arraycopy(sha1(buf, b, len), 0, table, i * 20, 20)
                        i++; b += len
                    }
                    System.arraycopy(sha1(table), 0, master, mCount * 20, 20)
                    mCount++
                    w.write(filePos, table); filePos += BLOCK
                    w.write(filePos, buf, 0, n); filePos += n
                    off += n
                    done += n
                    progress(done, dataBytes)
                }
                nextMaster?.let { System.arraycopy(sha1(it), 0, master, mCount * 20, 20) }
                w.write(0, master)
            }
            nextMaster = master
            partsBytes += filePos
        }
        val name = fileName(xex)
        val header = forDashboard(header(xex, title, blocks, partCount, partsBytes, sha1(nextMaster!!)), icon, singleDisc)
        return Result(partCount, dataBytes, partsBytes, header, name)
    }

    /**
     * Cabecera LIVE de un juego GOD (0xB000 bytes), según el formato STFS/SVOD de la Xbox 360. No va firmada: la
     * consola con RGH/JTAG (Aurora, FSD) no lo pide.
     */
    fun header(xex: Xex.Info, title: String, blocks: Long, partCount: Int, partsBytes: Long, rootHash: ByteArray): ByteArray {
        val h = ByteArray(0xB000)
        "LIVE".toByteArray(Charsets.US_ASCII).copyInto(h, 0)
        // licencia: la primera entrada abierta a todos
        for (i in 0 until 8) h[0x22C + i] = 0xFF.toByte()
        be32(h, 0x340, 0xAD0E)                       // tamaño de la cabecera
        be32(h, 0x344, CONTENT_TYPE_GOD.toLong())    // tipo de contenido: juego GOD
        be32(h, 0x348, 2)                            // versión de los metadatos
        be64(h, 0x34C, partsBytes)                   // tamaño del contenido
        be32(h, 0x354, xex.mediaId)
        be32(h, 0x360, xex.titleId)
        h[0x364] = xex.platform.toByte()
        h[0x365] = xex.executableType.toByte()
        h[0x366] = xex.discNumber.toByte()
        h[0x367] = xex.discCount.toByte()
        // descriptor SVOD (el de los GOD)
        h[0x379] = 0x24
        rootHash.copyInto(h, 0x37D)
        h[0x392] = (blocks shr 16).toByte(); h[0x393] = (blocks shr 8).toByte(); h[0x394] = blocks.toByte()
        be32(h, 0x39D, partCount.toLong())                     // cuántos trozos Data
        be64(h, 0x3A1, (partsBytes / 0x100) * 0x100)           // lo que pesan entre todos
        be32(h, 0x3A9, 1)                                       // tipo de descriptor: SVOD
        val t = title.take(63)
        utf16(h, 0x411, t)   // nombre que se ve
        utf16(h, 0x1691, t)  // nombre del juego
        val digest = sha1(h, 0x344, 0xB000 - 0x344)
        digest.copyInto(h, 0x32C)
        return h
    }

    /** Lo más que puede pesar el icono (PNG) dentro de la cabecera. */
    const val MAX_ICON = 0x4000

    /** Tamaño, prioridad e hilo de lectura que traen las cabeceras que el menú de Microsoft sí muestra. */
    private val READ_SETTINGS = byteArrayOf(0x05, 0x05, 0x11)

    /** Por qué no se puede retocar esta cabecera (null = sí se puede). */
    fun whyNotFixable(h: ByteArray): String? {
        val magic = if (h.size >= 4) String(h, 0, 4, Charsets.US_ASCII) else ""
        if (h.size != 0xB000 || magic !in setOf("LIVE", "PIRS", "CON ")) return "La cabecera no es la de un GOD (pesa ${h.size} bytes y tenían que ser ${0xB000})"
        if (Xex.be32(h, 0x344).toInt() != CONTENT_TYPE_GOD || h[0x379].toInt() != 0x24) return "Esa cabecera no es de un juego GOD"
        if (magic != "LIVE" || (4 until 0x104).any { h[it].toInt() != 0 }) return "Este GOD viene firmado de fábrica: no hay que tocarlo"
        if (!sha1(h, 0x344, 0xB000 - 0x344).contentEquals(h.copyOfRange(0x32C, 0x340))) return "La cabecera está dañada (su huella no cuadra)"
        return null
    }

    /**
     * Deja la cabecera como las que muestra el menú de Microsoft en «Mis juegos»: tamaño del contenido en 0, los
     * ajustes de lectura puestos y un icono. [singleDisc] la marca como disco 1 de 1 (para el disco de jugar de un
     * juego que trae otro solo de instalación). Con [icon] en null se queda el icono que tenga. No toca ni el nombre
     * ni la huella de los datos: los trozos Data sirven tal cual.
     */
    fun forDashboard(header: ByteArray, icon: ByteArray?, singleDisc: Boolean): ByteArray {
        whyNotFixable(header)?.let { throw IOException(it) }
        val h = header.copyOf()
        be64(h, 0x34C, 0)
        READ_SETTINGS.copyInto(h, 0x37A)
        if (singleDisc) { h[0x366] = 1; h[0x367] = 1 }
        if (icon != null) {
            if (icon.isEmpty() || icon.size > MAX_ICON) throw IOException("El icono pesa ${icon.size} bytes y caben $MAX_ICON")
            for ((size, pos) in listOf(0x1712 to 0x171A, 0x1716 to 0x571A)) {
                be32(h, size, icon.size.toLong())
                h.fill(0, pos, pos + MAX_ICON)
                icon.copyInto(h, pos)
            }
        }
        sha1(h, 0x344, 0xB000 - 0x344).copyInto(h, 0x32C)
        return h
    }

    fun hasIcon(h: ByteArray): Boolean = h.size >= 0x171A && Xex.be32(h, 0x1712) in 1..MAX_ICON.toLong()

    class GodInfo(val titleIdHex: String, val mediaIdHex: String, val title: String, val partCount: Int, val discNumber: Int, val discCount: Int)

    /** Lee lo básico de una cabecera GOD (para enseñarlo antes de convertir). */
    fun readHeader(h: ByteArray): GodInfo? {
        if (h.size < 0x1691 + 0x80) return null
        val magic = String(h, 0, 4, Charsets.US_ASCII)
        if (magic != "LIVE" && magic != "CON " && magic != "PIRS") return null
        val title = readUtf16(h, 0x411).ifBlank { readUtf16(h, 0x1691) }
        return GodInfo(
            "%08X".format(Xex.be32(h, 0x360)), "%08X".format(Xex.be32(h, 0x354)), title,
            Xex.be32(h, 0x39D).toInt(), h[0x366].toInt() and 0xFF, h[0x367].toInt() and 0xFF,
        )
    }

    /**
     * GOD → ISO: junta los trozos en orden, les quita las tablas y comprueba cada SHA-1 (si algo no cuadra, para:
     * el trozo está dañado). Devuelve cuántos bytes salieron. Al final rellena con ceros hasta completar el sector.
     */
    fun toIso(
        partCount: Int, openPart: (Int) -> InputStream, out: OutputStream,
        totalHint: Long, progress: (Long, Long) -> Unit, cancelled: () -> Boolean,
        geo: Geometry = REAL,
    ): Long {
        var written = 0L
        var prevChain: ByteArray? = null // lo que dice el trozo anterior que tiene que dar la tabla maestra de este
        val buf = ByteArray(geo.subpartBytes)
        val table = ByteArray(BLOCK)
        val master = ByteArray(BLOCK)
        for (p in 0 until partCount) {
            val label = "Data%04d".format(p)
            openPart(p).use { inp ->
                if (readUpTo(inp, master, 0, BLOCK) != BLOCK) throw IOException("$label está vacío o cortado")
                prevChain?.let { if (!sha1(master).contentEquals(it)) throw IOException("$label no corresponde al trozo anterior (¿es de otro juego o está dañado?)") }
                var k = 0
                var ended = false
                while (!ended) {
                    if (cancelled()) throw IsoJob.Cancelled()
                    val got = readUpTo(inp, table, 0, BLOCK)
                    if (got == 0) break
                    if (got != BLOCK) throw IOException("$label está cortado")
                    if (k >= geo.subpartsPerPart) throw IOException("$label es más grande de lo normal")
                    if (!sha1(table).contentEquals(master.copyOfRange(k * 20, k * 20 + 20)))
                        throw IOException("$label: la tabla del grupo ${k + 1} no cuadra (archivo dañado)")
                    val n = readUpTo(inp, buf, 0, buf.size)
                    if (n == 0) throw IOException("$label está cortado")
                    var b = 0; var i = 0
                    while (b < n) {
                        val len = minOf(BLOCK, n - b)
                        if (!sha1(buf, b, len).contentEquals(table.copyOfRange(i * 20, i * 20 + 20)))
                            throw IOException("$label: el bloque ${k * geo.blocksPerSubpart + i} está dañado")
                        b += len; i++
                    }
                    out.write(buf, 0, n)
                    written += n
                    progress(written, totalHint)
                    k++
                    if (n < buf.size) ended = true
                }
                if (ended && inp.read() >= 0) throw IOException("$label tiene datos de más al final")
                if (p < partCount - 1) {
                    if (k != geo.subpartsPerPart) throw IOException("$label está incompleto")
                    prevChain = master.copyOfRange(k * 20, k * 20 + 20)
                }
            }
        }
        val pad = ((written + Xdvdfs.SECTOR - 1) / Xdvdfs.SECTOR) * Xdvdfs.SECTOR - written
        if (pad > 0) out.write(ByteArray(pad.toInt()))
        out.flush()
        return written + pad
    }

    private fun readUpTo(inp: InputStream, b: ByteArray, off: Int, len: Int): Int {
        var got = 0
        while (got < len) {
            val n = inp.read(b, off + got, len - got)
            if (n < 0) break
            got += n
        }
        return got
    }

    private fun be32(b: ByteArray, o: Int, v: Long) {
        b[o] = (v shr 24).toByte(); b[o + 1] = (v shr 16).toByte(); b[o + 2] = (v shr 8).toByte(); b[o + 3] = v.toByte()
    }
    private fun be64(b: ByteArray, o: Int, v: Long) { be32(b, o, v ushr 32); be32(b, o + 4, v and 0xFFFFFFFFL) }
    private fun utf16(b: ByteArray, o: Int, s: String) {
        var p = o
        for (c in s) { b[p] = (c.code shr 8).toByte(); b[p + 1] = c.code.toByte(); p += 2 }
    }
    private fun readUtf16(b: ByteArray, o: Int): String {
        val sb = StringBuilder()
        var p = o
        while (p + 1 < b.size && sb.length < 64) {
            val c = ((b[p].toInt() and 0xFF) shl 8) or (b[p + 1].toInt() and 0xFF)
            if (c == 0) break
            sb.append(c.toChar()); p += 2
        }
        return sb.toString()
    }
}
