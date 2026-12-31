package com.bdfiles.covers

import com.bdfiles.core.UserError
import java.nio.ByteBuffer

/**
 * El archivo «.assets» de Freestyle 3, donde guarda las imágenes de cada juego.
 *
 * Los números van del byte grande al pequeño. Cabecera de 504 bytes: «FSDA», versión (1), un cero, qué imágenes hay (un
 * bit por clase), cuántas, y cuántas capturas; luego una tabla de 10 imágenes (clase, dónde empieza, tamaño y tamaño) y
 * otra de 20 capturas (dónde empieza, tamaño, tamaño y un cero). Cada imagen es una DDS corriente. El tamaño apuntado es
 * el que tendría sin comprimir, y ese es el hueco que se le guarda en el archivo.
 */
object Fsda {
    const val HEADER = 504
    private const val TABLE = 24
    private const val SHOTS = 184
    private const val MAX = 10

    class Entry(val index: Int, val type: Int, val offset: Int, val size: Int)

    private fun entries(d: ByteArray): List<Entry> {
        val b = ByteBuffer.wrap(d)
        val n = b.getInt(16)
        if (n !in 0..MAX) throw broken()
        return (0 until n).map { i -> Entry(i, b.getInt(TABLE + i * 16), b.getInt(TABLE + i * 16 + 4), b.getInt(TABLE + i * 16 + 8)) }
    }

    private fun broken() = UserError("El archivo de imágenes de este juego está dañado o es de otra versión de Freestyle. No toqué nada.")

    private fun check(d: ByteArray) {
        if (d.size < HEADER || String(d, 0, 4, Charsets.ISO_8859_1) != "FSDA" || ByteBuffer.wrap(d).getInt(4) != 1) throw broken()
    }

    /** Las imágenes que se dejan leer, por su clase. */
    fun pictures(d: ByteArray, types: Collection<Int>): Map<Int, Picture> {
        check(d)
        return entries(d).filter { it.type in types && it.size > 0 }
            .mapNotNull { e -> Dds.decode(d, e.offset)?.let { e.type to it } }.toMap()
    }

    /**
     * Pone las imágenes nuevas. [old] es el archivo que ya tiene el juego, o null si no tiene: todo lo que no se cambia
     * queda idéntico, byte por byte, y en el mismo sitio.
     */
    fun put(old: ByteArray?, new: Map<Int, Picture>): ByteArray {
        var d = old?.copyOf() ?: ByteArray(HEADER).also {
            "FSDA".toByteArray(Charsets.US_ASCII).copyInto(it)
            ByteBuffer.wrap(it).putInt(4, 1)
        }
        check(d)
        for ((type, picture) in new.entries.sortedBy { it.key }) {
            val dds = Dds.encode(picture)
            val now = entries(d)
            val mine = now.firstOrNull { it.type == type }
            if (mine != null && dds.size <= room(d, now, mine)) {
                d.fill(0, mine.offset, mine.offset + room(d, now, mine))
                dds.copyInto(d, mine.offset)
            } else {
                // No tenía de esta clase, o no cabe donde estaba: va al final, con el hueco que Freestyle espera.
                val slot = picture.width * picture.height * 4 + Dds.HEADER
                val at = d.size
                d = d.copyOf(at + slot)
                dds.copyInto(d, at)
                val i = mine?.index ?: now.size
                if (i >= MAX) throw broken()
                ByteBuffer.wrap(d).putInt(TABLE + i * 16, type).putInt(TABLE + i * 16 + 4, at)
                    .putInt(TABLE + i * 16 + 8, slot).putInt(TABLE + i * 16 + 12, slot)
                if (mine == null) ByteBuffer.wrap(d).putInt(16, now.size + 1)
            }
            val b = ByteBuffer.wrap(d)
            b.putInt(12, b.getInt(12) or type)
        }
        return d
    }

    /** Los bytes que de verdad tiene libres: hasta donde diga su tamaño, sin pisar lo que venga después ni salirse. */
    private fun room(d: ByteArray, all: List<Entry>, e: Entry): Int {
        if (e.offset < HEADER || e.size <= 0 || e.offset > d.size) return 0
        val b = ByteBuffer.wrap(d)
        val shots = (0 until 20).filter { b.getInt(SHOTS + it * 16 + 4) > 0 }.map { b.getInt(SHOTS + it * 16) }
        val next = (all.filter { it.index != e.index && it.size > 0 }.map { it.offset } + shots).filter { it >= e.offset }.minOrNull() ?: d.size
        return minOf(e.size.toLong(), next.toLong() - e.offset, d.size.toLong() - e.offset).toInt()
    }
}
