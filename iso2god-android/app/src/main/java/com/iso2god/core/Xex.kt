package com.iso2god.core

/**
 * Encabezado de un ejecutable de Xbox 360 (default.xex). Va sin cifrar al principio del archivo, en big endian:
 * «XEX2», banderas, dónde empieza el programa, dónde está la información de seguridad y una lista de encabezados
 * opcionales (clave, valor). El que interesa es la información de ejecución (clave 0x00040006): Media ID, versión,
 * Title ID y el número de disco.
 *
 * El nombre del juego NO está aquí: va dentro del programa, cifrado y comprimido. Por eso de momento se muestra el
 * Title ID (para la conversión a GOD se podrá escribir el nombre).
 */
object Xex {
    class Info(
        val titleId: Long,
        val mediaId: Long,
        val version: Long,
        val baseVersion: Long,
        val discNumber: Int,
        val discCount: Int,
        val platform: Int = 0,
        val executableType: Int = 0,
    ) {
        val titleIdHex: String get() = "%08X".format(titleId)
        val mediaIdHex: String get() = "%08X".format(mediaId)
        val versionText: String get() = versionString(version)
        val baseVersionText: String get() = versionString(baseVersion)
    }

    class NotXex(msg: String) : Exception(msg)

    const val EXECUTION_INFO = 0x00040006L

    /** [head]: el principio del archivo (con 64 KB alcanza casi siempre; [headerSize] dice cuánto hace falta). */
    fun parse(head: ByteArray): Info {
        if (head.size < 24 || String(head, 0, 4, Charsets.US_ASCII) != "XEX2")
            throw NotXex("No es un ejecutable de Xbox 360 (falta la marca XEX2)")
        val count = be32(head, 0x14)
        if (count > 4096) throw NotXex("El encabezado del XEX está dañado")
        for (i in 0 until count.toInt()) {
            val o = 0x18 + i * 8
            if (o + 8 > head.size) break
            val key = be32(head, o)
            val value = be32(head, o + 4)
            if (key == EXECUTION_INFO) {
                val p = value.toInt()
                if (p < 0 || p + 24 > head.size) throw NotXex("La información del juego queda fuera del encabezado")
                return Info(
                    mediaId = be32(head, p),
                    version = be32(head, p + 4),
                    baseVersion = be32(head, p + 8),
                    titleId = be32(head, p + 12),
                    platform = head[p + 16].toInt() and 0xFF,
                    executableType = head[p + 17].toInt() and 0xFF,
                    discNumber = head[p + 18].toInt() and 0xFF,
                    discCount = head[p + 19].toInt() and 0xFF,
                )
            }
        }
        throw NotXex("El XEX no trae la información del juego (Title ID)")
    }

    /** Cuántos bytes ocupa todo el encabezado (dónde empieza el programa). */
    fun headerSize(head: ByteArray): Long = if (head.size >= 12) be32(head, 8) else 0

    /** Versión de Xbox: 4 bits mayor, 4 menor, 16 compilación, 8 revisión. */
    fun versionString(v: Long): String =
        "${(v shr 28) and 0xF}.${(v shr 24) and 0xF}.${(v shr 8) and 0xFFFF}.${v and 0xFF}"

    fun be32(b: ByteArray, o: Int): Long =
        ((b[o].toLong() and 0xFF) shl 24) or ((b[o + 1].toLong() and 0xFF) shl 16) or
            ((b[o + 2].toLong() and 0xFF) shl 8) or (b[o + 3].toLong() and 0xFF)
}
