package com.bdfiles.core

import java.io.File
import java.io.FileOutputStream

/**
 * La «libreta» de una copia o un mover: se va anotando qué había que pasar, qué ya pasó completo y hasta dónde va el
 * archivo que está a medias. Si Android cierra la app, se apaga el celular o se desconecta la memoria, con esto se
 * puede seguir donde iba en vez de empezar de cero. Se borra sola cuando todo termina bien.
 *
 * Es un archivo de texto al que solo se le agregan líneas (campos separados por tabulador). Una última línea cortada
 * se ignora.
 */
class CopyJournal private constructor(val file: File) {

    /** Lo que se dijo al pedir la copia. */
    class Job(
        val title: String,
        val fromId: String,
        val toId: String,
        val destDir: String,
        val move: Boolean,
        val overwrite: Boolean,
        val items: List<FileItem>,
    )

    /** Hasta dónde se sabe que el archivo está bien escrito, y la huella de lo leído hasta ahí. */
    class Point(val offset: Long, val crc: Long)

    /** Un archivo que se empezó y todavía no ha terminado. */
    class Started(val target: String, val written: String, val size: Long, val modified: Long) {
        val points = ArrayList<Point>()
    }

    lateinit var job: Job
        private set

    /** true si viene de una vez anterior: hay que mirar qué quedó hecho. */
    var resumed = false
        private set

    /** Ruta del original → nombre con el que se puso en el destino (puede ser «GTA (2)»). */
    val targets = HashMap<String, String>()
    private val done = HashMap<String, Long>()
    /** Los que están a medias, por su ruta final. Pueden ser varios: uno falla y se sigue con el siguiente. */
    val halves = LinkedHashMap<String, Started>()
    private var current: Started? = null
    var totalBytes = 0L
        private set

    fun isDone(target: String) = target in done

    /** Bytes que ya pasaron, para enseñarlo. */
    val doneBytes: Long get() = done.values.sum() + halves.values.sumOf { it.points.lastOrNull()?.offset ?: 0L }

    private var out: FileOutputStream? = null

    @Synchronized
    private fun line(vararg fields: Any, sync: Boolean = false) {
        val o = out ?: FileOutputStream(file, true).also { out = it }
        o.write((fields.joinToString("\t") { escape(it.toString()) } + "\n").toByteArray())
        if (sync) runCatching { o.fd.sync() }
    }

    @Synchronized
    fun setTotal(bytes: Long) { totalBytes = bytes; line("B", bytes) }

    @Synchronized
    fun setTarget(itemPath: String, name: String) { targets[itemPath] = name; line("T", itemPath, name) }

    @Synchronized
    fun start(target: String, written: String, size: Long, modified: Long) {
        current = Started(target, written, size, modified).also { halves[target] = it }
        line("P", target, written, size, modified)
    }

    /** Hasta [offset] ya se escribió. */
    @Synchronized
    fun point(offset: Long, crc: Long) {
        current?.points?.add(Point(offset, crc))
        line("S", offset, crc, sync = true)
    }

    /** Este ya quedó guardado en el disco. Puede llegar cuando ya va por la mitad del siguiente. */
    @Synchronized
    fun finished(target: String, size: Long) {
        done[target] = size
        halves.remove(target)
        if (current?.target == target) current = null
        line("D", target, size)
    }

    @Synchronized
    fun close() { runCatching { out?.close() }; out = null }

    fun delete() { close(); file.delete() }

    companion object {
        private const val HEADER = "BDCOPIA1"

        fun create(file: File, job: Job): CopyJournal {
            file.parentFile?.mkdirs()
            file.delete()
            return CopyJournal(file).apply {
                this.job = job
                line(HEADER, job.title, job.fromId, job.toId, job.destDir, job.move, job.overwrite)
                for (i in job.items) line("I", i.path, i.name, i.isDir, i.size, i.lastModified, i.sourceId)
                line("OK")
            }
        }

        /** Abre una libreta que quedó de antes. null si no sirve (cortada antes de empezar, o de otra versión). */
        fun open(file: File): CopyJournal? = runCatching { read(file) }.getOrNull()

        private fun read(file: File): CopyJournal? {
            val text = file.readText()
            val whole = text.substring(0, text.lastIndexOf('\n') + 1)
            // Si la última línea quedó cortada se quita, para que lo que se anote ahora no se pegue a ella.
            if (whole.length != text.length) file.writeText(whole)
            val rows = whole.split('\n').filter { it.isNotEmpty() }.map { r -> r.split('\t').map(::unescape) }
            val h = rows.firstOrNull()?.takeIf { it[0] == HEADER && it.size == 7 } ?: return null
            val j = CopyJournal(file)
            j.resumed = true
            val items = ArrayList<FileItem>()
            var complete = false
            for (r in rows.drop(1)) when (r[0]) {
                "I" -> items.add(
                    FileItem(name = r[2], path = r[1], isDir = r[3].toBoolean(), size = r[4].toLong(),
                        lastModified = r[5].toLong(), sourceId = r[6]),
                )
                "OK" -> complete = true
                "B" -> j.totalBytes = r[1].toLong()
                "T" -> j.targets[r[1]] = r[2]
                "P" -> j.current = Started(r[1], r[2], r[3].toLong(), r[4].toLong()).also { j.halves[r[1]] = it }
                "S" -> j.current?.points?.add(Point(r[1].toLong(), r[2].toLong()))
                "D" -> { j.done[r[1]] = r[2].toLong(); j.halves.remove(r[1]); if (j.current?.target == r[1]) j.current = null }
            }
            if (!complete || items.isEmpty()) return null
            j.job = Job(h[1], h[2], h[3], h[4], h[5].toBoolean(), h[6].toBoolean(), items)
            return j
        }

        private fun escape(s: String) =
            s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r")

        private fun unescape(s: String): String {
            if ('\\' !in s) return s
            val b = StringBuilder()
            var i = 0
            while (i < s.length) {
                val c = s[i++]
                if (c != '\\' || i >= s.length) { b.append(c); continue }
                b.append(when (val e = s[i++]) { 't' -> '\t'; 'n' -> '\n'; 'r' -> '\r'; else -> e })
            }
            return b.toString()
        }
    }
}

/** Final del nombre de un archivo que todavía no está completo. */
const val PARTIAL_SUFFIX = ".bdparte"

/**
 * Nombre provisional mientras se copia: «default.xex.bdparte». La Xbox 360 solo admite 42 letras por nombre, así que
 * uno largo se acorta y se le pone una huella del nombre entero para que no se confunda con otro.
 */
fun partialName(name: String): String {
    if (name.length + PARTIAL_SUFFIX.length <= 42) return name + PARTIAL_SUFFIX
    val crc = java.util.zip.CRC32().apply { update(name.toByteArray()) }.value
    return name.take(42 - PARTIAL_SUFFIX.length - 9) + "~%08x".format(crc) + PARTIAL_SUFFIX
}

/**
 * Junta dos CRC32: el de un trozo y el del que va detrás ([len2] bytes). Así, al seguir una copia a medias se sabe la
 * huella del archivo entero sin volver a leer lo que ya pasó. Es álgebra de polinomios sobre GF(2): avanzar un CRC
 * por n ceros es multiplicarlo por x^(8n).
 */
fun combineCrc(crc1: Long, crc2: Long, len2: Long): Long {
    fun multiply(a: Int, b: Int): Int {
        var x = b
        var r = 0
        var bit = 1 shl 31
        while (bit != 0) {
            if (a and bit != 0) r = r xor x
            x = if (x and 1 != 0) (x ushr 1) xor 0xEDB88320.toInt() else x ushr 1
            bit = bit ushr 1
        }
        return r
    }
    var power = 1 shl 23 // x^8: un byte
    var shift = 1 shl 31 // 1
    var n = len2
    while (n > 0) {
        if (n and 1L != 0L) shift = multiply(shift, power)
        power = multiply(power, power)
        n = n shr 1
    }
    return (multiply(shift, crc1.toInt()) xor crc2.toInt()).toLong() and 0xFFFFFFFFL
}
