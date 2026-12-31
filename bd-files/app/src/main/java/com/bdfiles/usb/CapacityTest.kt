package com.bdfiles.usb

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Dónde se escriben los archivos de la prueba (una carpeta de la memoria). */
interface TestStore {
    /** Espacio libre que dice la memoria. */
    fun freeBytes(): Long
    fun create(name: String): OutputStream
    fun open(name: String): InputStream
    fun delete(name: String)
}

class CapacityResult(
    /** true si todo lo escrito se leyó igual. */
    val ok: Boolean,
    /** Bytes que se escribieron y comprobaron. */
    val testedBytes: Long,
    /** Capacidad real estimada si hubo fallos (en bytes), o -1. */
    val estimatedRealBytes: Long,
    val message: String,
)

/**
 * Prueba de capacidad real, al estilo H2testw: se llenan archivos con datos que dependen de su posición y luego
 * se leen y comparan. Una memoria falsa (que dice 128 GB y tiene 8) repite o pierde datos al pasar de su tamaño real.
 * No toca nada de lo que ya hay en la memoria: solo usa espacio libre y lo borra al terminar.
 */
object CapacityTest {
    const val BLOCK = 1 shl 20
    private const val FILE_BLOCKS = 128 // 128 MiB por archivo
    private const val PREFIX = "bd_prueba_"

    /** Rellena [buf] con datos pseudoaleatorios que dependen solo del número de bloque. */
    fun pattern(block: Long, buf: ByteArray) {
        var s = block * -7046029254386353131L + 0x2545F4914F6CDD1DL
        var i = 0
        while (i + 8 <= buf.size) {
            s += -7046029254386353131L
            var z = s
            z = (z xor (z ushr 30)) * -4658895280553007687L
            z = (z xor (z ushr 27)) * -7723592293110705685L
            z = z xor (z ushr 31)
            for (k in 0 until 8) buf[i + k] = (z ushr (8 * k)).toByte()
            i += 8
        }
    }

    private fun name(i: Int) = "$PREFIX%05d.bin".format(i)

    private fun blockOk(store: TestStore, file: Int, blockInFile: Int, globalBlock: Long, expect: ByteArray, got: ByteArray): Boolean {
        store.open(name(file)).use { input ->
            var skipped = 0L
            val want = blockInFile.toLong() * BLOCK
            while (skipped < want) {
                val n = input.skip(want - skipped)
                if (n <= 0) return false
                skipped += n
            }
            var read = 0
            while (read < BLOCK) {
                val n = input.read(got, read, BLOCK - read)
                if (n < 0) return false
                read += n
            }
        }
        pattern(globalBlock, expect)
        return expect.contentEquals(got)
    }

    /**
     * @param limitBytes cuánto probar como máximo (0 = todo el espacio libre).
     */
    fun run(
        store: TestStore,
        limitBytes: Long,
        progress: (phase: String, done: Long, total: Long) -> Unit = { _, _, _ -> },
        cancelled: () -> Boolean = { false },
    ): CapacityResult {
        val free = store.freeBytes()
        if (free < 64L * BLOCK) return CapacityResult(false, 0, -1, "Hay muy poco espacio libre para probar. Libera espacio o prueba otra memoria.")
        val usable = free - 16L * BLOCK
        val target = (if (limitBytes > 0) minOf(limitBytes, usable) else usable) / BLOCK * BLOCK
        val totalBlocks = target / BLOCK
        val buf = ByteArray(BLOCK)
        val expect = ByteArray(BLOCK)
        val got = ByteArray(BLOCK)
        var filesWritten = 0
        var blocksWritten = 0L
        var suspectAt = -1L // bloques escritos cuando se vio el primer fallo en una comprobación rápida
        var nextCheck = 1
        var writeFailed = false

        fun cleanup() { for (i in 0 until filesWritten + 1) runCatching { store.delete(name(i)) } }

        try {
            // ---- Escritura
            writing@ while (blocksWritten < totalBlocks) {
                if (cancelled()) { cleanup(); return CapacityResult(false, blocksWritten * BLOCK, -1, "Prueba cancelada.") }
                val inFile = minOf(FILE_BLOCKS.toLong(), totalBlocks - blocksWritten).toInt()
                var done = 0
                try {
                    store.create(name(filesWritten)).use { out ->
                        for (b in 0 until inFile) {
                            pattern(blocksWritten + b, buf)
                            out.write(buf, 0, BLOCK)
                            done = b + 1
                            progress("Escribiendo", (blocksWritten + b + 1) * BLOCK, target)
                            if (cancelled()) { cleanup(); return CapacityResult(false, (blocksWritten + b) * BLOCK, -1, "Prueba cancelada.") }
                        }
                    }
                } catch (e: IOException) {
                    // El archivo a medias cuenta: lo que sí se escribió se comprueba después.
                    writeFailed = true
                    if (done > 0) { blocksWritten += done; filesWritten++ }
                    break@writing
                }
                blocksWritten += inFile
                filesWritten++
                // Comprobación rápida escalonada: si el primer bloque ya cambió, la memoria repite datos.
                if (filesWritten >= nextCheck) {
                    nextCheck *= 2
                    if (!blockOk(store, 0, 0, 0, expect, got)) { suspectAt = blocksWritten; break@writing }
                }
            }

            // ---- Lectura y comparación de todo lo escrito
            var firstBad = -1L
            var checked = 0L
            val total = blocksWritten
            var fileIdx = 0
            var base = 0L
            verify@ while (fileIdx < filesWritten + (if (writeFailed) 0 else 0) && base < total) {
                val inFile = minOf(FILE_BLOCKS.toLong(), total - base).toInt()
                try {
                    store.open(name(fileIdx)).use { input ->
                        for (b in 0 until inFile) {
                            if (cancelled()) throw CancelledException()
                            var read = 0
                            while (read < BLOCK) {
                                val n = input.read(got, read, BLOCK - read)
                                if (n < 0) break
                                read += n
                            }
                            pattern(base + b, expect)
                            if (read < BLOCK || !expect.contentEquals(got)) {
                                if (firstBad < 0) firstBad = base + b
                            }
                            checked++
                            progress("Comprobando", checked * BLOCK, total * BLOCK)
                        }
                    }
                } catch (e: IOException) {
                    if (firstBad < 0) firstBad = base
                }
                if (firstBad >= 0) break@verify
                base += inFile
                fileIdx++
            }
            cleanup()

            val tested = blocksWritten * BLOCK
            return when {
                firstBad < 0 && suspectAt < 0 && !writeFailed ->
                    CapacityResult(true, tested, -1, "Todo coincide: se escribieron y leyeron bien ${fmt(tested)}.")
                firstBad < 0 && writeFailed ->
                    CapacityResult(false, tested, tested, "Se llenó después de ${fmt(tested)}, aunque decía tener ${fmt(free)} libres. Lo escrito sí se leyó bien: la capacidad real parece ser unos ${fmt(tested)}.")
                else -> {
                    // Si el bloque 0 cambió, la memoria da la vuelta: el tamaño real es lo escrito hasta darse cuenta
                    // (como máximo, el doble de eso). Si falló otro bloque, ahí termina su capacidad real.
                    val est = if (firstBad > 0) firstBad * BLOCK else if (suspectAt > 0) suspectAt * BLOCK / 2 else tested
                    CapacityResult(false, tested, est, "FALSA: empieza a fallar cerca de ${fmt(est)}. Esta memoria no tiene la capacidad que dice.")
                }
            }
        } catch (e: CancelledException) {
            cleanup()
            return CapacityResult(false, blocksWritten * BLOCK, -1, "Prueba cancelada.")
        }
    }

    private class CancelledException : Exception()

    fun fmt(bytes: Long): String = when {
        bytes >= 1L shl 30 -> "%.1f GB".format(bytes / (1L shl 30).toDouble())
        else -> "%.0f MB".format(bytes / (1L shl 20).toDouble())
    }
}
