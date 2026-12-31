package com.iso2god.core

import java.io.IOException
import java.io.OutputStream

/** Lo que se sabe de una ISO después de abrirla. */
class IsoReport(
    val volume: Xdvdfs.Volume,
    val xex: Xex.Info?,
    val xexProblem: String?,
    val fileSize: Long,
) {
    val warnings: List<String>
        get() = buildList {
            val end = volume.files.maxOfOrNull { volume.offsetOf(it) + it.size } ?: 0L
            if (end > fileSize) add("La ISO está incompleta: faltan ${Units.size(end - fileSize)} al final")
            if (xexProblem != null) add(xexProblem)
        }
}

object IsoJob {

    /** Abre la ISO, lee las carpetas y el default.xex. */
    fun analyze(r: RandomReader): IsoReport {
        val vol = Xdvdfs.open(r)
        val xexEntry = vol.find("default.xex")
        var info: Xex.Info? = null
        var problem: String? = null
        if (xexEntry == null || xexEntry.isDir) {
            problem = "No hay default.xex en la raíz: puede que no sea un juego (o que sea un disco de extras)"
        } else {
            try {
                val first = ByteArray(minOf(xexEntry.size, 64 * 1024L).toInt())
                r.readFully(vol.offsetOf(xexEntry), first)
                val need = Xex.headerSize(first)
                val head = if (need > first.size && need <= minOf(xexEntry.size, 4L * 1024 * 1024)) {
                    ByteArray(need.toInt()).also { r.readFully(vol.offsetOf(xexEntry), it) }
                } else first
                info = Xex.parse(head)
            } catch (e: Exception) {
                problem = "No pude leer el default.xex: ${e.message}"
            }
        }
        return IsoReport(vol, info, problem, r.size)
    }

    /** Dónde se escriben los archivos extraídos (en la app: una carpeta elegida con el selector de Android). */
    interface Sink {
        fun mkdir(path: String)
        fun create(path: String, size: Long): OutputStream
    }

    class Cancelled : Exception("Cancelado")

    /**
     * Extrae todo. [progress] recibe (bytes hechos, bytes totales, archivo actual); si [cancelled] da true se para.
     * Cada archivo se comprueba al final: tiene que haberse escrito exactamente su tamaño.
     */
    fun extract(
        r: RandomReader, vol: Xdvdfs.Volume, sink: Sink,
        progress: (Long, Long, String) -> Unit, cancelled: () -> Boolean,
    ): Int {
        val total = vol.totalBytes
        var done = 0L
        val buf = ByteArray(1 shl 20)
        for (e in vol.entries) if (e.isDir) sink.mkdir(e.path)
        var count = 0
        for (e in vol.files) {
            if (cancelled()) throw Cancelled()
            progress(done, total, e.path)
            val start = vol.offsetOf(e)
            if (start + e.size > r.size) throw IOException("${e.path} queda fuera de la ISO: está incompleta")
            var written = 0L
            sink.create(e.path, e.size).use { out ->
                while (written < e.size) {
                    if (cancelled()) throw Cancelled()
                    val n = minOf(buf.size.toLong(), e.size - written).toInt()
                    r.readFully(start + written, buf, 0, n)
                    out.write(buf, 0, n)
                    written += n
                    done += n
                    progress(done, total, e.path)
                }
            }
            if (written != e.size) throw IOException("${e.path}: se escribieron $written de ${e.size} bytes")
            count++
        }
        progress(total, total, "")
        return count
    }
}

object Units {
    fun size(b: Long): String = when {
        b >= 1L shl 30 -> "%.2f GB".format(b / 1073741824.0)
        b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0)
        b >= 1L shl 10 -> "%.0f KB".format(b / 1024.0)
        else -> "$b bytes"
    }
}
