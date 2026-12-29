package com.bdfiles.core

import java.io.File
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * La partida de GTA V del modo historia, la que va dentro del paquete SGTA5….
 *
 * Cómo está hecha, comprobado con una partida de Xbox 360 al 100 %:
 *  - Cifrada entera con AES de 256 bits, bloque por bloque. La llave es de los ejecutables del juego y no viene en la
 *    app: se lee de un archivo de 32 bytes que pone el usuario (ver [findKey]).
 *  - Por dentro, trozos con cuatro letras y su tamaño en big endian (contando esas ocho): PSIN, PMAP, PSCH, PSIG y CHKS.
 *  - CHKS trae cuánto mide todo hasta su final y una suma de todo eso, hecha con esos dos números en cero.
 *  - Las estadísticas son parejas de huella del nombre y valor, ordenadas por huella.
 */
class GtaSave private constructor(private val data: ByteArray, private val key: ByteArray, private val sumAt: Int) {
    private val length = StfsPackage.be32(data, sumAt + 8)

    fun money(who: Int): Long = get(statAt(who, MONEY)).toLong() and 0xFFFFFFFFL

    fun setMoney(who: Int, value: Long) {
        // Si no cambia no se toca: puede venir con más de lo que deja poner la app.
        if (value == money(who)) return
        if (value !in 0..MAX_MONEY) throw UserError("El dinero va de 0 a $MAX_MONEY")
        put(statAt(who, MONEY), value.toInt())
    }

    /** Nombre y cuánto lleva cada habilidad, de 0 a 100. */
    fun skills(who: Int): List<Pair<String, Int>> = SKILLS.map { (stat, name) -> name to get(statAt(who, stat)) }

    fun maxSkills(who: Int) = SKILLS.forEach { (stat, _) -> put(statAt(who, stat), 100) }

    /** La partida cerrada otra vez, con su suma al día. */
    fun toBytes(): ByteArray {
        write(sumAt + 12, checksum(data, sumAt, length))
        return crypt(Cipher.ENCRYPT_MODE, data, key)
    }

    /** Valor de la pareja que empieza en [at]. */
    private fun get(at: Int) = StfsPackage.be32(data, at + 4)

    private fun put(at: Int, v: Int) = write(at + 4, v)

    private fun write(o: Int, v: Int) { for (i in 0 until 4) data[o + i] = (v ushr (24 - i * 8)).toByte() }

    private fun statAt(who: Int, stat: String): Int {
        val want = hash("SP${who}_$stat")
        // La huella sola podría salir por casualidad en otro lado: en la lista, las vecinas van en orden.
        val hits = (8..sumAt - 12 step 4).filter { o ->
            StfsPackage.be32(data, o) == want &&
                Integer.compareUnsigned(StfsPackage.be32(data, o - 8), want) < 0 &&
                Integer.compareUnsigned(StfsPackage.be32(data, o + 8), want) > 0
        }
        return hits.singleOrNull() ?: throw UserError("Esta partida no tiene los datos donde se esperaba, así que no se toca.")
    }

    companion object {
        val PEOPLE = listOf("Michael", "Franklin", "Trevor")
        const val MAX_MONEY = 2_147_483_647L
        const val TITLE_ID = 0x545408A7
        private const val MONEY = "TOTAL_CASH"
        private val SKILLS = listOf(
            "SPECIAL_ABILITY_UNLOCKED" to "Especial",
            "STAMINA" to "Resistencia",
            "SHOOTING_ABILITY" to "Disparo",
            "STRENGTH" to "Fuerza",
            "STEALTH_ABILITY" to "Sigilo",
            "FLYING_ABILITY" to "Vuelo",
            "WHEELIE_ABILITY" to "Conducción",
            "LUNG_CAPACITY" to "Pulmones",
        )

        fun isSave(pkg: StfsPackage) =
            pkg.contentType == 1 && pkg.titleId == TITLE_ID && pkg.entries.any { !it.isDir && it.name.startsWith("SGTA5") }

        fun entryOf(pkg: StfsPackage): StfsEntry =
            pkg.entries.firstOrNull { !it.isDir && it.name.startsWith("SGTA5") }
                ?: throw UserError("Este paquete no trae una partida de GTA V")

        fun open(encrypted: ByteArray, key: ByteArray): GtaSave {
            if (!keyFits(encrypted, key)) throw UserError("Esa llave no abre esta partida")
            val d = crypt(Cipher.DECRYPT_MODE, encrypted, key)
            var o = 0
            while (o + 20 <= d.size) {
                if (String(d, o, 4, Charsets.ISO_8859_1) == "CHKS") {
                    val length = StfsPackage.be32(d, o + 8)
                    if (length != o + 20 || checksum(d, o, length) != StfsPackage.be32(d, o + 12)) break
                    return GtaSave(d, key, o)
                }
                val n = StfsPackage.be32(d, o + 4)
                if (n < 8 || n > d.size - o) break
                o += n
            }
            throw UserError("La partida está dañada o es de una versión que BD Files no conoce, así que no se toca.")
        }

        /** Con el primer bloque basta para saber si la llave es la buena. */
        fun keyFits(encrypted: ByteArray, key: ByteArray): Boolean =
            key.size == 32 && encrypted.size >= 32 && encrypted.size % 16 == 0 &&
                String(crypt(Cipher.DECRYPT_MODE, encrypted.copyOf(16), key), 0, 4, Charsets.ISO_8859_1) == "PSIN"

        /** Busca en [folders] un archivo de 32 bytes que abra la partida, se llame como se llame. */
        fun findKey(encrypted: ByteArray, folders: List<File>): ByteArray? =
            folders.asSequence().distinct().flatMap { it.listFiles().orEmpty().asSequence() }
                .filter { it.isFile && it.length() == 32L }
                .mapNotNull { runCatching { it.readBytes() }.getOrNull() }
                .firstOrNull { keyFits(encrypted, it) }

        private fun crypt(mode: Int, d: ByteArray, key: ByteArray): ByteArray =
            Cipher.getInstance("AES/ECB/NoPadding").run { init(mode, SecretKeySpec(key, "AES")); doFinal(d) }

        internal fun hash(name: String): Int {
            var h = 0
            for (c in name.lowercase()) { h += c.code; h += h shl 10; h = h xor (h ushr 6) }
            h += h shl 3; h = h xor (h ushr 11); return h + (h shl 15)
        }

        /** La suma del juego: la misma cuenta de los nombres con otro comienzo, y con los bytes con signo. */
        internal fun checksum(d: ByteArray, sumAt: Int, length: Int): Int {
            var h = 0x3FAC7125
            for (i in 0 until length) {
                if (i !in sumAt + 8 until sumAt + 16) h += d[i].toInt()
                h += h shl 10; h = h xor (h ushr 6)
            }
            h += h shl 3; h = h xor (h ushr 11); return h + (h shl 15)
        }
    }
}
