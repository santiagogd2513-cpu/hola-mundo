package com.libertyv.core.audio

/**
 * Crea desde cero un AWC de Xbox 360 con pistas sueltas (efectos, voces, bocinas…).
 *
 * Mismo reparto que los AWC sueltos del juego (snacks.awc, los de vehículos): flags 0xFF01, tabla con el primer trozo
 * de cada pista, pistas ordenadas por id, primero los datos pequeños (formato, búsqueda y picos) y al final los audios,
 * cada uno en múltiplo de 2048.
 */
object AwcBuilder {
    /** Volumen que llevan casi todos los efectos del juego (centésimas de decibelio). */
    const val DEFAULT_HEADROOM = -191

    class Track(val id: Int, val xma: XmaStream, val loop: Boolean = false)

    /**
     * El id de una pista: un nombre se convierte con el hash del juego; un número (decimal o 0x…) se usa tal cual,
     * que es como los enseña LibertyV. Devuelve null si no vale.
     */
    fun parseId(text: String): Int? {
        val t = text.trim()
        if (t.isEmpty()) return null
        val n = when {
            t.startsWith("0x", true) -> t.drop(2).toLongOrNull(16) ?: return null
            t.all { it in '0'..'9' } -> t.toLongOrNull() ?: return null
            else -> return AwcStreamWriter.idOf(t).takeIf { it != 0 }
        }
        return if (n in 1..0x1FFFFFFFL) n.toInt() else null
    }

    fun build(tracks: List<Track>, headroom: Int = DEFAULT_HEADROOM): ByteArray {
        require(tracks.isNotEmpty()) { "No hay ninguna pista" }
        require(tracks.size <= 4096) { "Demasiadas pistas" }
        require(tracks.all { it.id in 1..0x1FFFFFFF }) { "Hay una pista sin id válido" }
        require(tracks.distinctBy { it.id }.size == tracks.size) { "Hay dos pistas con el mismo nombre o id" }

        class Part(val tag: Int, val data: ByteArray) { var off = 0 }
        val sorted = tracks.sortedBy { it.id }
        val parts = sorted.map { t ->
            require(t.xma.data.isNotEmpty() && t.xma.data.size % AwcRewriter.PACKET == 0) { "Audio vacío o cortado" }
            val m = TrackMeta(t.xma, t.loop)
            buildList {
                if (m.morePeaks.isNotEmpty()) add(Part(AwcRewriter.TAG_PEAKS, m.morePeaks))
                add(Part(AwcRewriter.TAG_DATA, t.xma.data))
                add(Part(AwcRewriter.TAG_SEEK, m.seek))
                add(Part(AwcRewriter.TAG_FORMAT, m.format(headroom)))
            }
        }
        val tableEnd = 16 + 6 * sorted.size + 8 * parts.sumOf { it.size }
        var pos = tableEnd
        for (l in parts) for (tag in listOf(AwcRewriter.TAG_FORMAT, AwcRewriter.TAG_SEEK, AwcRewriter.TAG_PEAKS)) {
            l.firstOrNull { it.tag == tag }?.let { it.off = pos; pos += it.data.size }
        }
        for (l in parts) {
            pos += (AwcRewriter.PACKET - pos % AwcRewriter.PACKET) % AwcRewriter.PACKET
            l.first { it.tag == AwcRewriter.TAG_DATA }.let { it.off = pos; pos += it.data.size }
        }
        val out = ByteArray(pos)
        "TADA".toByteArray(Charsets.ISO_8859_1).copyInto(out)
        Be.putU32(out, 4, 0xFF010001.toInt())
        Be.putU32(out, 8, sorted.size)
        Be.putU32(out, 12, tableEnd)
        var p = 16
        var acc = 0
        for (l in parts) { Be.putU16(out, p, acc); p += 2; acc += l.size }
        for ((t, l) in sorted.zip(parts)) { Be.putU32(out, p, (l.size shl 29) or t.id); p += 4 }
        for (l in parts) for (c in l) {
            Be.putChunk(out, p, c.tag, c.data.size, c.off); p += 8
            c.data.copyInto(out, c.off)
        }
        return out
    }
}
