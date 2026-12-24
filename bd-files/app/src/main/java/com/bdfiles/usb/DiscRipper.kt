package com.bdfiles.usb

import com.bdfiles.core.CancelledException
import com.bdfiles.core.OpProgress
import com.bdfiles.core.UserError
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Copia un disco (DVD o CD) de un lector conectado por USB a un archivo .iso, sector por sector.
 *
 * No hace falta entender lo que hay dentro: se copia todo tal cual, así que sirve para juegos de Wii y GameCube
 * (quemados en DVD-R), que Windows no sabe leer como disco de datos. Si el disco es de Wii o GameCube se le pone
 * al archivo el nombre y el código del juego que vienen en su cabecera.
 *
 * Si un tramo no se lee, se reintenta sector por sector; el que siga fallando se deja en ceros y se apunta. Al
 * final se dice cuántos se perdieron (y se guarda la lista en un .txt junto al ISO).
 */
object DiscRipper {

    class Info(val kind: String, val id: String?, val title: String?) {
        /** Nombre del archivo, sin extensión. */
        val fileName: String
            get() {
                val base = when {
                    title != null && id != null -> "$title [$id]"
                    id != null -> id
                    else -> "Disco"
                }
                return base.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001f]"), "_").trim().ifEmpty { "Disco" }
            }

        val description: String
            get() = when {
                title != null -> "Juego de $kind: $title${id?.let { " ($it)" } ?: ""}"
                else -> kind
            }
    }

    class Result(val file: File, val bytes: Long, val badSectors: List<Long>, val info: Info)

    private const val WII_MAGIC = 0x5D1C9EA3L
    private const val GC_MAGIC = 0xC2339F3DL

    /** Lee la cabecera de un juego de Wii o GameCube (los primeros 0x60 bytes del disco). */
    fun identify(header: ByteArray): Info {
        if (header.size < 0x60) return Info("Disco", null, null)
        val wii = FatxDisk.u32(header, 0x18) == WII_MAGIC
        val gc = FatxDisk.u32(header, 0x1C) == GC_MAGIC
        if (!wii && !gc) return Info("Disco", null, null)
        val id = String(header, 0, 6, Charsets.ISO_8859_1).takeIf { s -> s.all { it in '0'..'9' || it in 'A'..'Z' } }
        var end = 0x20
        while (end < 0x60 && header[end].toInt() != 0) end++
        val title = String(header, 0x20, end - 0x20, Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
        return Info(if (wii) "Wii" else "GameCube", id, title)
    }

    fun rip(
        dev: BlockDevice,
        outDir: File,
        report: (OpProgress) -> Unit,
        isCancelled: () -> Boolean,
        clock: () -> Long = System::currentTimeMillis,
    ): Result {
        val ss = dev.sectorSize
        val total = dev.sectorCount
        if (total <= 0) throw UserError("El lector no dice el tamaño del disco. ¿Tiene un disco puesto?")
        val bytes = total * ss

        val first = ByteArray(ss * maxOf(1, (0x60 + ss - 1) / ss))
        readWithRetries(dev, 0, first.size / ss, first)
        val info = identify(first)

        if (!outDir.isDirectory && !outDir.mkdirs()) throw UserError("No se pudo crear la carpeta ${outDir.path}")
        if (outDir.usableSpace in 0 until bytes) {
            throw UserError("No hay espacio: el disco ocupa ${bytes / 1_000_000} MB y quedan ${outDir.usableSpace / 1_000_000} MB libres")
        }
        var file = File(outDir, info.fileName + ".iso")
        var n = 2
        while (file.exists()) file = File(outDir, "${info.fileName} ($n).iso").also { n++ }
        val partial = File(file.path + ".parcial")

        val bad = ArrayList<Long>()
        val chunkSectors = maxOf(1, (64 * 1024) / ss)
        val buf = ByteArray(chunkSectors * ss)
        val one = ByteArray(ss)
        val start = clock()
        var lastReport = 0L
        var lba = 0L
        var badInARow = 0
        try {
            FileOutputStream(partial).use { out ->
                while (lba < total) {
                    if (isCancelled()) throw CancelledException()
                    val count = minOf(chunkSectors.toLong(), total - lba).toInt()
                    if (readWithRetries(dev, lba, count, buf)) {
                        out.write(buf, 0, count * ss)
                        badInARow = 0
                    } else {
                        // El tramo falló: sector por sector, para salvar todo lo que se pueda.
                        for (k in 0 until count) {
                            if (isCancelled()) throw CancelledException()
                            if (readWithRetries(dev, lba + k, 1, one, tries = 3)) {
                                badInARow = 0
                            } else {
                                one.fill(0)
                                bad += lba + k
                                if (++badInARow >= 2048) {
                                    throw UserError("El lector dejó de responder (más de 2048 sectores seguidos sin leer). " +
                                        "Lo copiado hasta ahí queda en «${partial.name}».")
                                }
                            }
                            out.write(one, 0, ss)
                        }
                    }
                    lba += count
                    val now = clock()
                    if (now - lastReport >= 250 || lba >= total) {
                        lastReport = now
                        val done = lba * ss
                        val seconds = (now - start) / 1000.0
                        val speed = if (seconds > 0) done / seconds else 0.0
                        report(OpProgress(
                            action = "Copiando disco",
                            currentName = info.description + if (bad.isNotEmpty()) " · ${bad.size} sectores dañados" else "",
                            doneBytes = done, totalBytes = bytes,
                            bytesPerSecond = speed,
                            elapsedSeconds = seconds.toLong(),
                            remainingSeconds = if (speed > 0) ((bytes - done) / speed).toLong() else -1,
                            fraction = done.toFloat() / bytes,
                        ))
                    }
                }
                out.fd.sync()
            }
        } catch (e: CancelledException) {
            partial.delete()
            throw e
        }
        if (!partial.renameTo(file)) throw IOException("No se pudo renombrar ${partial.name}")
        if (bad.isNotEmpty()) {
            File(outDir, file.nameWithoutExtension + " - sectores dañados.txt").writeText(
                "Sectores que no se pudieron leer (de $ss bytes, quedaron en ceros): ${bad.size}\n" +
                    bad.joinToString("\n") + "\n",
            )
        }
        return Result(file, bytes, bad, info)
    }

    /** Lee [count] sectores; devuelve false si no se pudo tras [tries] intentos. */
    private fun readWithRetries(dev: BlockDevice, lba: Long, count: Int, buf: ByteArray, tries: Int = 2): Boolean {
        repeat(tries) {
            try {
                dev.read(lba, count, buf, 0)
                return true
            } catch (_: IOException) {
            }
        }
        return false
    }
}
