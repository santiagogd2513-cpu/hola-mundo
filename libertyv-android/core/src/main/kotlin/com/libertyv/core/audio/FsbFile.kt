package com.libertyv.core.audio

import com.libertyv.core.io.DataSource
import java.io.IOException

class FsbException(msg: String) : IOException(msg)

/** Un sonido dentro de un banco FSB4 (FMOD): sus datos van en XMA2 cuando el banco es de Xbox 360. */
class FsbSample(
    val index: Int,
    val name: String,
    val sampleCount: Long,
    val sampleRate: Int,
    val channels: Int,
    val loopStart: Long,
    val loopEnd: Long,
    val mode: Int,
    val dataOffset: Long,
    val dataSize: Int,
) {
    val isXma: Boolean get() = (mode and MODE_XMA) != 0
    val seconds: Double get() = if (sampleRate == 0) 0.0 else sampleCount.toDouble() / sampleRate

    /** Se puede escuchar, exportar y reusar en GTA: XMA y mono. */
    val usable: Boolean get() = isXma && channels == 1 && dataSize >= XmaTools.PACKET

    fun asTrack(source: DataSource) =
        AwcTrack(index, sampleRate, sampleCount, null, source.slice(dataOffset, dataSize.toLong()))

    companion object {
        const val MODE_XMA = 0x01000000
    }
}

/**
 * Banco de sonidos FSB4 de FMOD (el de Forza Motorsport 4 en Xbox 360). Los datos de cada sonido van seguidos,
 * alineados a 32 bytes. Los .fev que los acompañan dicen cómo se mezclan; para sacar el audio no hacen falta.
 */
class FsbFile(private val source: DataSource) {
    val samples: List<FsbSample>

    init {
        if (source.size < HEADER) throw FsbException("El archivo es demasiado pequeño para ser un FSB")
        val h = source.readFully(0, HEADER)
        val magic = String(h, 0, 4, Charsets.ISO_8859_1)
        if (magic != "FSB4") throw FsbException("No es un FSB4 (empieza por “$magic”). Por ahora solo se leen los de Forza Motorsport 4.")
        val count = u32(h, 4).toInt()
        val headerSize = u32(h, 8)
        val dataSize = u32(h, 12)
        if (count < 0 || count > 100_000 || headerSize < 0 || HEADER + headerSize > source.size) {
            throw FsbException("La cabecera del FSB está dañada")
        }
        val table = source.readFully(HEADER.toLong(), headerSize.toInt())
        var p = 0
        var data = HEADER + headerSize
        val out = ArrayList<FsbSample>()
        for (i in 0 until count) {
            if (p + 64 > table.size) throw FsbException("La tabla de sonidos del FSB está incompleta")
            val size = u16(table, p)
            if (size < 64 || p + size > table.size) throw FsbException("Cabecera de sonido ${i + 1} inválida")
            var end = 2
            while (end < 32 && table[p + end].toInt() != 0) end++
            val name = String(table, p + 2, end - 2, Charsets.ISO_8859_1)
            val samples = u32(table, p + 32)
            val bytes = u32(table, p + 36).toInt()
            val l0 = u32(table, p + 40)
            val l1 = u32(table, p + 44)
            val mode = u32(table, p + 48).toInt()
            val rate = u32(table, p + 52).toInt()
            val channels = u16(table, p + 62)
            if (bytes < 0 || data + bytes > HEADER + headerSize + dataSize || data + bytes > source.size) {
                throw FsbException("Los datos del sonido “$name” se salen del archivo")
            }
            out.add(FsbSample(i, name, samples, rate, channels, l0, l1, mode, data, bytes))
            data += (bytes.toLong() + 31) and 31L.inv()
            p += size
        }
        samples = out
    }

    fun readData(s: FsbSample): ByteArray = source.readFully(s.dataOffset, s.dataSize)

    companion object {
        private const val HEADER = 0x30

        private fun u16(b: ByteArray, o: Int) = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)
        private fun u32(b: ByteArray, o: Int): Long = u16(b, o).toLong() or (u16(b, o + 2).toLong() shl 16)
    }
}

object XmaTools {
    const val PACKET = 2048

    /** Cuántos frames de audio hay en un flujo XMA2 (la suma de lo que declara cada paquete). */
    fun frameCount(data: ByteArray): Int {
        var n = 0
        var p = 0
        while (p + PACKET <= data.size) {
            n += (data[p].toInt() and 0xFF) ushr 2
            p += PACKET
        }
        return n
    }
}
