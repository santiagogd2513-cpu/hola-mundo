package com.bdfiles.covers

import android.database.sqlite.SQLiteDatabase
import com.bdfiles.core.Backups
import com.bdfiles.core.CancelledException
import com.bdfiles.core.FileSource
import com.bdfiles.core.UserError
import com.bdfiles.core.formatSize
import com.bdfiles.core.joinPath
import com.bdfiles.core.parentOf
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

/** Un juego de la lista de Freestyle. [id] es su número en la base de datos: su carpeta de imágenes se llama así. */
class FreestyleGame(val id: Int, val name: String, val path: String, val titleId: String) {
    val folder: String get() = "%08X".format(id)
}

/**
 * Los juegos de Freestyle 3 y sus imágenes, leídos de su carpeta en la consola. La base de datos solo se lee (una copia,
 * en el celular); lo único que se escribe es el «.assets» del juego que se cambia.
 */
class FreestyleLibrary(private val src: FileSource, val root: String, private val isCancelled: () -> Boolean = { false }) {
    private val gameData = "$root/Data/GameData"

    /** Los juegos por nombre. [work] es una carpeta del celular para la copia de la base de datos. */
    fun games(work: File, report: (Long) -> Unit = {}): List<FreestyleGame> {
        val db = findDb(src, root) ?: throw UserError(NOT_FOUND)
        work.mkdirs()
        val file = File(work, "freestyle-content.db")
        val leftovers = listOf(file) + listOf("-journal", "-wal", "-shm").map { File(file.path + it) }
        leftovers.forEach { it.delete() }
        try {
            file.writeBytes(read(db.path, db.size, report))
            return readDb(file)
        } finally {
            leftovers.forEach { it.delete() }
        }
    }

    private fun readDb(file: File): List<FreestyleGame> {
        val busy = "No pude leer la lista de juegos: Freestyle la estaba cambiando. Espera a que termine de buscar juegos y vuelve a intentar."
        try {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS) {
                // Lo normal de Android ante una base dañada es borrarla; aquí es solo una copia y se avisa.
            }.use { db ->
                db.rawQuery("pragma quick_check", null).use { c -> if (!c.moveToFirst() || c.getString(0) != "ok") throw UserError(busy) }
                val out = ArrayList<FreestyleGame>()
                db.rawQuery("select ContentItemId, ContentItemName, ContentItemPath, ContentItemTitleId from ContentItems", null).use { c ->
                    while (c.moveToNext()) {
                        val path = c.getString(2).orEmpty().replace('\\', '/')
                        val name = c.getString(1).orEmpty().trim().ifEmpty { parentOf(path)?.substringAfterLast('/').orEmpty() }.ifEmpty { "Sin nombre" }
                        out += FreestyleGame(c.getInt(0), name, path, "%08X".format(c.getLong(3).toInt()))
                    }
                }
                val order = java.text.Collator.getInstance(java.util.Locale("es")).apply { strength = java.text.Collator.PRIMARY }
                return out.sortedWith { a, b -> order.compare(a.name, b.name).takeIf { it != 0 } ?: a.id.compareTo(b.id) }
            }
        } catch (e: android.database.SQLException) {
            throw UserError(busy)
        }
    }

    /** El «.assets» del juego tal como está en la consola, o null si todavía no tiene. */
    fun load(game: FreestyleGame, report: (Long) -> Unit = {}): ByteArray? {
        val dir = src.list(gameData).firstOrNull { it.isDir && it.name.equals(game.folder, true) } ?: return null
        val file = src.list(dir.path).firstOrNull { !it.isDir && it.name.equals("${game.folder}.assets", true) } ?: return null
        return if (file.size == 0L) null else read(file.path, file.size, report)
    }

    /**
     * Guarda [data] como el «.assets» del juego y vuelve a leerlo para comprobar que quedó igual. Antes deja en el
     * celular una copia del que tenía ([before]). Devuelve esa copia, o null si no tenía ninguno.
     */
    fun save(game: FreestyleGame, before: ByteArray?, data: ByteArray, work: File, report: (String, Long) -> Unit = { _, _ -> }): File? {
        val copy = before?.let { store(game, it, work) }
        val dirs = src.list(gameData)
        val folder = dirs.firstOrNull { it.isDir && it.name.equals(game.folder, true) }?.path
            ?: joinPath(gameData, game.folder).also { src.mkdirs(it) }
        val old = src.list(folder).firstOrNull { !it.isDir && it.name.equals("${game.folder}.assets", true) }
        val path = old?.path ?: joinPath(folder, "${game.folder}.assets")
        val saved = copy?.let { "\n\nLa de antes está a salvo ${Backups.describe(it)}." }.orEmpty()
        try {
            src.writeFrom(path, ByteArrayInputStream(data), data.size.toLong(), { report("Subiendo", it) }, ::check)
            val back = src.openRead(path).use { readAll(it) { n -> report("Comprobando", n) } }
            if (!back.contentEquals(data)) throw UserError("Lo que quedó en la consola no es igual a lo que mandé.")
        } catch (e: CancelledException) {
            throw CancelledException("La carátula de «${game.name}» quedó a medias en la consola: vuelve a guardarla.$saved")
        } catch (e: Exception) {
            throw UserError("No se pudo guardar la carátula de «${game.name}»: ${e.message}\n\nVuelve a intentarlo.$saved")
        }
        return copy
    }

    private fun check() { if (isCancelled()) throw CancelledException() }

    private fun read(path: String, size: Long, report: (Long) -> Unit): ByteArray {
        if (size > LIMIT) throw UserError("“${path.substringAfterLast('/')}” pesa ${formatSize(size)}: es demasiado para ser lo que busco.")
        val data = src.openRead(path).use { readAll(it, report) }
        if (size > 0 && data.size.toLong() != size) throw UserError("“${path.substringAfterLast('/')}” no llegó completo desde la consola. Vuelve a intentar.")
        return data
    }

    private fun readAll(input: java.io.InputStream, report: (Long) -> Unit): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(128 * 1024)
        while (true) {
            check()
            val n = input.read(buf)
            if (n < 0) return out.toByteArray()
            out.write(buf, 0, n)
            if (out.size() > LIMIT) throw UserError("El archivo es demasiado grande.")
            report(out.size().toLong())
        }
    }

    companion object {
        private const val LIMIT = 96 * 1024 * 1024
        const val NOT_FOUND = "No encontré Freestyle en la consola. Entra a la carpeta donde lo tienes (donde se ve la carpeta «Data») y vuelve a abrir «Carátulas de Freestyle» desde ahí."

        private fun findDb(src: FileSource, root: String) = runCatching { src.list("$root/Data/Databases") }.getOrDefault(emptyList())
            .firstOrNull { !it.isDir && it.name.equals("content.db", true) }

        /** Busca la carpeta de Freestyle: donde se esté ([here]), la última que sirvió y los sitios de siempre. */
        fun findRoot(src: FileSource, here: String, last: String?, check: () -> Unit = {}): String? {
            val tried = HashSet<String>()
            fun works(p: String): Boolean {
                check()
                val clean = p.trimEnd('/')
                return tried.add(clean) && findDb(src, clean) != null
            }
            val looksLike = Regex("free|fsd|f3|dash", RegexOption.IGNORE_CASE)
            generateSequence(here) { parentOf(it) }.filter { it == here || looksLike.containsMatchIn(it.substringAfterLast('/')) }
                .firstOrNull { works(it) }?.let { return it.trimEnd('/') }
            last?.let { if (works(it)) return it.trimEnd('/') }
            fun folders(p: String) = runCatching { src.list(p) }.getOrDefault(emptyList()).filter { it.isDir }
            for (disk in folders("/").filter { Regex("hdd1|usb\\d", RegexOption.IGNORE_CASE).matches(it.name) }.sortedBy { !it.name.startsWith("h", true) }) {
                val top = folders(disk.path)
                val places = top + top.filter { it.name.equals("apps", true) || it.name.equals("aplicaciones", true) || it.name.equals("homebrew", true) }.flatMap { folders(it.path) }
                places.filter { looksLike.containsMatchIn(it.name) }.firstOrNull { works(it.path) }?.let { return it.path }
            }
            return null
        }

        private fun workFile(game: FreestyleGame, work: File): File {
            val name = game.name.replace(Regex("[^\\p{L}\\p{N} ._-]"), "").trim().take(40)
            return File(work, "Carátulas/$name ${game.folder}/${game.folder}.assets")
        }

        /** Guarda lo que tenía el juego en «BD Files/Copias». [work] tiene que estar en la misma memoria. */
        private fun store(game: FreestyleGame, data: ByteArray, work: File): File {
            val f = workFile(game, work)
            try {
                f.parentFile!!.mkdirs()
                f.writeBytes(data)
                return Backups.store(f)?.file ?: throw java.io.IOException()
            } catch (e: Exception) {
                throw UserError("No pude guardar en el celular la copia de la carátula de antes, así que no cambié nada. Mira que haya espacio.")
            } finally {
                f.delete(); f.parentFile?.delete(); f.parentFile?.parentFile?.delete(); work.delete()
            }
        }

        fun copies(game: FreestyleGame, work: File): List<File> = Backups.of(workFile(game, work))
    }
}
