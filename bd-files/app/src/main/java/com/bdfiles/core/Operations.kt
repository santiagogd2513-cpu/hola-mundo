package com.bdfiles.core

import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicLong
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.CRC32

/** Lo que se está haciendo ahora mismo, para la barra de progreso. */
data class OpProgress(
    /** "Copiando", "Moviendo", "Borrando", "Comprimiendo", "Extrayendo", "Verificando"... */
    val action: String,
    val currentName: String = "",
    val doneBytes: Long = 0,
    val totalBytes: Long = 0,
    val doneFiles: Int = 0,
    val totalFiles: Int = 0,
    val bytesPerSecond: Double = 0.0,
    val elapsedSeconds: Long = 0,
    /** Segundos que faltan, o -1 si todavía no se puede saber. */
    val remainingSeconds: Long = -1,
    /** Entre 0 y 1, o null si no se puede calcular. */
    val fraction: Float? = null,
    val indeterminate: Boolean = false,
)

/** Resultado de una operación, para enseñárselo al usuario al terminar. */
class OpResult(
    val title: String,
    val detail: String,
    val errors: List<String> = emptyList(),
    /** true si algún archivo se quedó sin pasar: se puede volver a intentar solo con lo que falta. */
    val unfinished: Boolean = false,
) {
    val ok: Boolean get() = errors.isEmpty()
}

/** La canceló la persona. [note]: algo que tenga que saber de cómo quedaron las cosas. */
class CancelledException(val note: String = "") : Exception("Operación cancelada")

/** Qué hacer cuando el archivo ya existe en el destino. */
enum class Conflict { ASK, SKIP, OVERWRITE, KEEP_BOTH }

/**
 * Copiar, mover y borrar, con verificación opcional.
 *
 * Al copiar o mover se calcula la huella (CRC32) de lo que se va leyendo y,
 * al terminar cada archivo, se vuelve a leer el destino para comprobar que
 * coincide. En "mover", el original solo se borra si la comprobación sale bien.
 *
 * Mientras se copia, el archivo lleva un nombre provisional ([partialName]): así uno a medias nunca parece bueno.
 * Con la verificación apagada no se vuelve a leer, pero siempre se mira que haya llegado entero, y «mover» jamás borra
 * un original del que no se sepa eso.
 */
class FileOperations(
    private val report: (OpProgress) -> Unit,
    private val isCancelled: () -> Boolean,
    private val verify: Boolean = true,
) {
    private var startTime = 0L
    private var totalBytes = 0L
    private var doneBytes = 0L
    /** Lo que ya estaba pasado de antes: cuenta para el avance, pero no para la velocidad. */
    private var skippedBytes = 0L
    private var totalFiles = 0
    private var doneFiles = 0
    /** De lo ya intentado, lo que no pasó: mueve la barra, pero ni es velocidad ni se cuenta como copiado. */
    private var lostBytes = 0L
    private var lostFiles = 0
    private var lastReport = 0L
    private var lastReportBytes = 0L
    private var sizeOnlyChecks = 0
    private val changeOnly = ArrayList<String>()
    private var phaseName = ""
    private var phaseStart = 0L
    private var phaseReport = 0L
    private val errors = ArrayList<String>()
    private var unfinished = false
    private var journal: CopyJournal? = null
    private var settler: Settler? = null

    /** Espera a que el disco guarde, sin dejar de mirar si se canceló: una USB lenta puede tardar minutos. */
    private fun waitDisk(settle: () -> Unit) {
        val job = java.util.concurrent.FutureTask { settle() }
        Thread(job, "guardar-en-disco").apply { isDaemon = true }.start()
        while (true) {
            try { job.get(100, TimeUnit.MILLISECONDS); return }
            catch (_: TimeoutException) { checkCancelled() }
            catch (e: java.util.concurrent.ExecutionException) { throw e.cause ?: e }
        }
    }

    private fun checkCancelled() {
        if (isCancelled()) throw CancelledException()
    }

    private fun emit(action: String, name: String, extraBytes: Long = 0, force: Boolean = false, indeterminate: Boolean = false) {
        val now = System.currentTimeMillis()
        val done = doneBytes + extraBytes
        // Se avisa cada poco tiempo, pero también cada vez que se avanza un buen
        // trozo: así en las copias rápidas tampoco se queda la barra parada.
        if (!force && now - lastReport < 100 && done - lastReportBytes < 64 * 1024) return
        lastReport = now
        lastReportBytes = done
        val elapsedMs = (now - startTime).coerceAtLeast(1)
        val speed = (done - skippedBytes).coerceAtLeast(0) * 1000.0 / elapsedMs
        val remaining = if (speed > 1 && totalBytes > 0 && done <= totalBytes) {
            ((totalBytes - done) / speed).toLong()
        } else -1
        report(
            OpProgress(
                action = action,
                currentName = name,
                doneBytes = done,
                totalBytes = totalBytes,
                doneFiles = doneFiles,
                totalFiles = totalFiles,
                bytesPerSecond = speed,
                elapsedSeconds = elapsedMs / 1000,
                remainingSeconds = remaining,
                fraction = if (indeterminate || totalBytes <= 0) null
                else (done.toFloat() / totalBytes).coerceIn(0f, 1f),
                indeterminate = indeterminate,
            ),
        )
    }

    /**
     * Suma el tamaño y el número de archivos. Va avisando del recuento para que
     * no parezca que la app se ha quedado colgada.
     *
     * En servidores de red no se mide nada: recorrer carpetas por FTP es muy lento
     * y haría esperar un buen rato antes de empezar a copiar.
     */
    private fun measure(source: FileSource, items: List<FileItem>, action: String): Pair<Long, Int> {
        if (source.isRemote) {
            // Lo único que se sabe sin recorrer nada: lo que hay a la vista.
            val known = items.filter { !it.isDir }
            return 0L to known.size
        }
        var bytes = 0L
        var count = 0
        fun walk(item: FileItem) {
            checkCancelled()
            if (item.isDir) {
                report(
                    OpProgress(
                        action = action,
                        currentName = "Calculando tamaño… $count archivos (${formatSize(bytes)})",
                        indeterminate = true,
                    ),
                )
                runCatching { source.list(item.path) }.getOrDefault(emptyList()).forEach { walk(it) }
            } else {
                bytes += item.size
                count++
                if (count % 40 == 0) {
                    report(
                        OpProgress(
                            action = action,
                            currentName = "Calculando tamaño… $count archivos (${formatSize(bytes)})",
                            indeterminate = true,
                        ),
                    )
                }
            }
        }
        items.forEach { walk(it) }
        return bytes to count
    }

    // ------------------------------------------------------------ copiar y mover

    fun copy(
        from: FileSource,
        items: List<FileItem>,
        to: FileSource,
        destDir: String,
        move: Boolean,
        conflict: Conflict = Conflict.KEEP_BOTH,
        /** Para poder seguir si se corta. Si viene de antes ([CopyJournal.resumed]), solo pasa lo que falta. */
        journal: CopyJournal? = null,
    ): OpResult {
        this.journal = journal
        val resumed = journal?.resumed == true
        startTime = System.currentTimeMillis()
        val action = if (move) "Moviendo" else "Copiando"
        emit(action, "Preparando…", force = true, indeterminate = true)
        if (resumed) {
            // Con la memoria o la consola desconectada todo parecería «ya movido»: antes de nada, que estén los dos.
            for (dir in items.mapNotNull { parentOf(it.path) }.distinct()) {
                runCatching { from.list(dir) }.onFailure { throw UserError("Conecta «${from.title}» y vuelve a intentarlo.\n\n${it.message ?: ""}") }
            }
            runCatching { to.list(destDir) }.onFailure { throw UserError("Conecta «${to.title}» y vuelve a intentarlo.\n\n${it.message ?: ""}") }
        }
        // Al seguir una que se cortó, lo que ya se movió no está en el origen: se quita de la lista.
        val left = if (!resumed) items else items.filter { from.stat(it.path) != null || !arrived(it, to, destDir, move) }
        val (bytes, count) = measure(from, left, action)
        totalBytes = bytes
        totalFiles = count
        doneBytes = 0
        doneFiles = 0
        skippedBytes = 0
        lostBytes = 0
        lostFiles = 0

        if (from.isRemote) {
            totalBytes = left.filter { !it.isDir }.sumOf { it.size }
        }
        if (journal != null && !resumed) journal.setTotal(totalBytes)
        val sameSource = from.id == to.id
        val here = namesIn(to, destDir)
        // Al mover, cada archivo se guarda antes de borrar el original; al copiar, por detrás y sin parar.
        val settler = if (to.waitsForDisk && !move) Settler(to, journal) else null
        this.settler = settler
        (to as? ArchiveSource)?.onStep = { p -> report(p.copy(doneFiles = doneFiles, totalFiles = totalFiles)) }
        var saved = ""
        try {
            for (item in left) {
                checkCancelled()
                copyEntry(from, item, to, destDir, here, move, sameSource, conflict, action, top = true)
            }
            emit(action, "", force = true)
            if (settler != null) saved = settler.finish()
        } finally {
            settler?.stop()
            this.settler = null
            (to as? ArchiveSource)?.onStep = null
        }

        emit(action, "", force = true)
        val shown = maxOf(count, doneFiles)  // por red las carpetas no se miden antes: se cuenta lo que pasó
        val passed = doneFiles - lostFiles
        val word = if (shown == 1) "1 archivo" else "$shown archivos"
        val what = when {
            errors.isEmpty() || passed >= shown -> word
            passed == 0 -> "No pasó ninguno de $word"
            passed == 1 -> "Pasó 1 de $word"
            else -> "Pasaron $passed de $word"
        }
        val done = if (move) "Movido" else "Copiado"
        return OpResult(
            title = when {
                !unfinished -> done
                passed == 0 -> if (move) "No se movió nada" else "No se copió nada"
                else -> "$done a medias"
            },
            detail = buildString {
                append(what)
                if (passed > 0) append(" (${formatSize(doneBytes - lostBytes)})")
                when {
                    !verify || passed == 0 -> Unit
                    sizeOnlyChecks > 0 && sizeOnlyChecks == count ->
                        append(", comprobado por tamaño (en red no se vuelve a descargar)")
                    sizeOnlyChecks > 0 -> append(", verificado (parte solo por tamaño)")
                    else -> append(", verificado")
                }
                append('.')
                append(saved)
                to.speedNote().takeIf { it.isNotEmpty() }?.let { append("\n\n").append(it) }
                if (changeOnly.isNotEmpty()) {
                    append("\n\nSolo lo que cambió:\n")
                    append(changeOnly.joinToString("\n") { "• $it" })
                }
            },
            errors = errors.toList(),
            unfinished = unfinished,
        )
    }

    /** true si [item] ya no está en el origen porque la vez anterior se movió completo. */
    private fun arrived(item: FileItem, to: FileSource, destDir: String, move: Boolean): Boolean {
        val name = journal?.targets?.get(item.path) ?: return false
        return move && to.stat(joinPath(destDir, name)) != null
    }

    /** Lo que hay en una carpeta del destino, por nombre. Se pide una vez por carpeta, no por cada archivo. */
    private fun namesIn(to: FileSource, dir: String): HashMap<String, FileItem> {
        val map = HashMap<String, FileItem>()
        runCatching { to.list(dir) }.getOrDefault(emptyList()).forEach { map[it.name] = it }
        return map
    }

    /** Un archivo que se intentó y no pasó: la barra sigue, pero no cuenta para la velocidad ni para el resumen. */
    private fun lost(item: FileItem) {
        doneBytes += item.size
        skippedBytes += item.size
        lostBytes += item.size
        doneFiles++
        lostFiles++
    }

    private fun failed(text: String): Boolean {
        checkCancelled() // no falló: se cortó porque se canceló
        errors.add(text)
        unfinished = true
        return false
    }

    /** Copia un archivo o una carpeta. Devuelve true solo si pasó todo, sin que faltara nada. */
    private fun copyEntry(
        from: FileSource,
        item: FileItem,
        to: FileSource,
        destDir: String,
        existing: HashMap<String, FileItem>,
        move: Boolean,
        sameSource: Boolean,
        conflict: Conflict,
        action: String,
        top: Boolean = false,
    ): Boolean {
        checkCancelled()
        val journal = journal
        val resumed = journal?.resumed == true
        // Al seguir, va al mismo sitio de la otra vez en vez de crear un «GTA (2)».
        val before = if (!resumed) null else if (top) journal?.targets?.get(item.path) else item.name
        val targetName = when {
            before != null -> before
            item.name !in existing -> item.name
            conflict == Conflict.SKIP -> {
                errors.add("${item.name}: ya existía, se omitió")
                return false
            }
            conflict == Conflict.OVERWRITE -> item.name
            else -> uniqueName(existing.keys, item.name)
        }
        val targetPath = joinPath(destDir, targetName)
        if (top && before == null) journal?.setTarget(item.path, targetName)

        // Origen y destino en la misma consola (FTP 360 V2.2): la consola copia sola, sin pasar nada por el wifi.
        if (sameSource && from.isRemote) {
            insideCopy(from, item, targetPath, targetName, existing, move)?.let { return it }
        }

        if (item.isDir) {
            try {
                to.mkdirs(targetPath)
            } catch (e: CancelledException) {
                throw e
            } catch (e: Exception) {
                // No se puede crear la carpeta aquí: se cuenta como fallo y se sigue con lo demás.
                stopIfGone(from, to, item)
                return failed(e.message ?: "No se pudo crear la carpeta “${item.name}”")
            }
            existing[targetName] = FileItem(targetName, targetPath, true, sourceId = to.id)
            emit(action, "Leyendo ${item.name}…", force = true, indeterminate = true)
            val children = runCatching { from.list(item.path) }.getOrElse {
                stopIfGone(from, to, item)
                return failed("${item.path}: no se pudo leer (${it.message})")
            }
            if (from.isRemote) {
                // No se midió antes: el total crece según se va descubriendo.
                totalFiles += children.count { !it.isDir }
                totalBytes += children.filter { !it.isDir }.sumOf { it.size }
            }
            val inside = namesIn(to, targetPath)
            var all = true
            for (c in children) {
                if (!copyEntry(from, c, to, targetPath, inside, move, sameSource, conflict, action)) all = false
            }
            // Borrar una carpeta se lleva todo lo que tenga: solo si pasó entera y ya no queda nada adentro.
            if (move && all) {
                runCatching { if (from.list(item.path).isEmpty()) from.delete(item.path) }
                    .onFailure { errors.add("${item.name}: se movió todo, pero no se pudo borrar la carpeta original vacía") }
            }
            return all
        }

        val there = existing[targetName]
        if (resumed && there != null && !there.isDir &&
            (journal!!.isDone(targetPath) || (conflict != Conflict.OVERWRITE && there.size == item.size &&
                // Pasó entero, pero no se alcanzó a saber si el disco lo guardó: se mira que sea igual.
                (!to.waitsForDisk || targetPath !in journal.halves || sameFile(from, item, to, targetPath, action))))
        ) {
            // Este ya había pasado. El nombre bueno solo se pone al terminar, así que está completo.
            skippedBytes += item.size
            doneBytes += item.size
            doneFiles++
            emit(action, item.name, force = true)
            if (move) {
                if (there.size != item.size) return failed("${item.name}: el de allá no pesa lo mismo, el original sigue en su sitio")
                runCatching { waitDisk { to.settle(targetPath) }; from.delete(item.path) }
                    .onFailure { return failed("${item.name}: copiado, pero no se pudo borrar el original") }
            }
            return true
        }

        // Mover dentro del mismo sitio: si se puede renombrar, es instantáneo.
        if (move && sameSource && from.moveWithin(item.path, targetPath)) {
            existing[targetName] = item.copy(name = targetName, path = targetPath)
            doneBytes += item.size
            doneFiles++
            emit(action, item.name, force = true)
            return true
        }

        // Reemplazar un archivo que ya está en la consola (FTP 360 V2.0): solo los trozos que cambiaron.
        if (there != null && conflict == Conflict.OVERWRITE && !from.isRemote && to.isRemote) {
            var touched = false
            val stats = try {
                to.writeChanges(
                    path = targetPath,
                    size = item.size,
                    open = { from.openRead(item.path) },
                    report = { phase, done, total ->
                        if (phase.startsWith("Enviando") && done > 0) touched = true
                        // Cada paso con sus propios números: «Enviando» muestra lo que cambió (no los 2 GB) y su
                        // velocidad se mide desde que empezó a enviar, no desde que la consola empezó a revisar.
                        val now = System.currentTimeMillis()
                        if (phase != phaseName) { phaseName = phase; phaseStart = now; phaseReport = 0L }
                        if (now - phaseReport >= 100 || done >= total) {
                            phaseReport = now
                            val secs = ((now - phaseStart) / 1000.0).coerceAtLeast(0.1)
                            val speed = done / secs
                            report(
                                OpProgress(
                                    action = phase,
                                    currentName = item.name,
                                    doneBytes = done,
                                    totalBytes = total,
                                    doneFiles = doneFiles,
                                    totalFiles = totalFiles,
                                    bytesPerSecond = speed,
                                    elapsedSeconds = (now - phaseStart) / 1000,
                                    remainingSeconds = if (speed > 1 && total >= done) ((total - done) / speed).toLong() else -1,
                                    fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null,
                                ),
                            )
                        }
                    },
                    checkCancelled = { checkCancelled() },
                )
            } catch (e: Exception) {
                if (e is CancelledException || isCancelled()) throw CancelledException(
                    if (touched) "“${item.name}” quedó a medio cambiar en “${to.title}”. Vuelve a mandarlo antes de usarlo: solo pasa lo que falte." else "",
                )
                // No se borra nada: lo que haya quedado a medias se arregla repitiendo, que solo manda lo que falte.
                stopIfGone(from, to, item)
                failed("${item.name}: ${e.message ?: e.javaClass.simpleName}")
                lost(item)
                return false
            }
            if (stats != null) {
                changeOnly.add("${item.name}: se enviaron ${formatSize(stats.sentBytes)} de ${formatSize(item.size)} " +
                    "(${stats.changedPieces} de ${stats.totalPieces} trozos), comprobado con la consola" +
                    if (stats.remembered) "; la consola no tuvo que leerlo entero" else "")
                if (move) {
                    runCatching { from.delete(item.path) }
                        .onFailure { errors.add("${item.name}: enviado, pero no se pudo borrar el original") }
                }
                journal?.finished(targetPath, item.size)
                doneBytes += item.size
                doneFiles++
                emit(action, item.name, force = true)
                return true
            }
        }

        val skippedBefore = skippedBytes
        val ok = copyFile(from, item, to, destDir, targetName, existing, move, action)
        if (ok) {
            doneBytes += item.size
            doneFiles++
        } else {
            skippedBytes = skippedBefore
            lost(item)
        }
        emit(action, item.name, force = true)
        return ok
    }

    /**
     * Le pide al servidor que copie o mueva [item] él solo. null si no sabe (se sigue como siempre); si no, true solo
     * si pasó todo. El avance de la consola se suma al de la operación entera.
     */
    private fun insideCopy(
        from: FileSource,
        item: FileItem,
        targetPath: String,
        targetName: String,
        existing: HashMap<String, FileItem>,
        move: Boolean,
    ): Boolean? {
        val label = if (move) "Moviendo en la consola" else "Copiando en la consola"
        val baseDone = doneBytes
        val baseFiles = doneFiles
        // Lo que ya se contaba de este (un archivo a la vista) se cambia por lo que diga la consola.
        val baseTotal = totalBytes - if (item.isDir) 0 else item.size
        val baseTotalFiles = totalFiles - if (item.isDir) 0 else 1
        val result = try {
            from.copyInside(
                from = item.path,
                to = targetPath,
                move = move,
                verify = verify,
                onProgress = { p ->
                    totalBytes = baseTotal + p.totalBytes
                    totalFiles = baseTotalFiles + p.totalFiles.toInt()
                    doneBytes = baseDone + p.doneBytes
                    doneFiles = baseFiles + p.doneFiles.toInt()
                    if (p.measuring) emit(label, "Midiendo ${item.name}… ${p.totalFiles} archivos (${formatSize(p.totalBytes)})", force = true, indeterminate = true)
                    else emit(label, p.name.ifEmpty { item.name }, force = true)
                },
                checkCancelled = { checkCancelled() },
            )
        } catch (e: CancelledException) {
            throw e
        } catch (e: Exception) {
            doneBytes = baseDone
            doneFiles = baseFiles
            stopIfGone(from, from, item)
            return failed("${item.name}: ${e.message ?: e.javaClass.simpleName}")
        } ?: return null
        val bytes = if (item.isDir) result.bytes else maxOf(result.bytes, item.size)
        val files = if (item.isDir) result.files.toInt() else 1
        totalBytes = maxOf(totalBytes, baseTotal + bytes)
        totalFiles = maxOf(totalFiles, baseTotalFiles + files)
        doneBytes = baseDone + bytes
        doneFiles = baseFiles + files
        if (!result.verified && verify && !move) sizeOnlyChecks += files
        existing[targetName] = FileItem(targetName, targetPath, item.isDir, if (item.isDir) 0 else bytes, sourceId = from.id)
        if (!item.isDir) journal?.finished(targetPath, bytes)
        if (result.keptOriginals > 0) {
            errors.add("${item.name}: se movió, pero ${result.keptOriginals} originales no se dejaron borrar")
        }
        emit(label, item.name, force = true)
        return true
    }

    /** Pasa un archivo: con nombre provisional, comprobado, y solo entonces con su nombre. Devuelve true si pasó. */
    private fun copyFile(
        from: FileSource,
        item: FileItem,
        to: FileSource,
        destDir: String,
        targetName: String,
        existing: HashMap<String, FileItem>,
        move: Boolean,
        action: String,
    ): Boolean {
        val target = joinPath(destDir, targetName)
        // Lo que se reemplaza se escribe encima, como siempre: puede no haber sitio para tener los dos.
        val usePartial = targetName !in existing && to.allowsPartial(destDir)
        val known = journal?.takeIf { it.resumed }?.halves?.get(target)
        val old = known?.takeIf {
            it.size == item.size && it.modified == item.lastModified
        }
        val writtenName = when {
            !usePartial -> targetName
            known != null -> nameOf(known.written)
            else -> uniqueName(existing.keys, partialName(targetName))
        }
        val written = joinPath(destDir, writtenName)
        var from0 = 0L
        var crc0 = 0L
        if (usePartial && old != null && to.canContinue(written)) {
            // De lo anotado, el último punto que de verdad está en el destino. Por red se deja un margen: lo que
            // la consola recibió justo antes de cortarse pudo no alcanzar a llegar a su disco.
            val margin = if (to.isRemote) 8L shl 20 else 0L
            val have = (to.stat(written)?.size ?: 0L) - margin
            val points = old.points.filter { it.offset <= have }
            val good = if (to.waitsForDisk) lastGoodPoint(to, written, points, item.name) else points.lastOrNull()
            good?.let { from0 = it.offset; crc0 = it.crc }
        }
        journal?.start(target, written, item.size, item.lastModified)
        if (from0 > 0) journal?.point(from0, crc0)

        try {
            val (length, crcSource) = try {
                transfer(from, item, to, written, action, from0, crc0)
            } catch (e: CannotContinue) {
                skippedBytes -= from0
                journal?.start(target, written, item.size, item.lastModified)
                transfer(from, item, to, written, action, 0, 0)
            }
            checkWhole(from, item, to, written, length, move)
            if (verify && verifyCopy(to, written, length, item.name, crcSource) != crcSource) {
                runCatching { to.discard(written) }
                return failed("${item.name}: la copia no coincide con el original, se descartó")
            }
            if (move) waitDisk { to.settle(written) }
            if (usePartial && !to.moveWithin(written, target)) {
                try {
                    to.rename(written, targetName)
                } catch (e: Exception) {
                    return failed("${item.name}: pasó completo, pero quedó con el nombre “$writtenName” (${e.message})")
                }
            }
            existing[targetName] = FileItem(targetName, target, false, length, sourceId = to.id)
            (to as? ArchiveSource)?.lastWarnings?.forEach { errors.add(it) }
            settler?.add(target, item.name, length) ?: journal?.finished(target, length)
            if (move) {
                // El original solo se borra con la comprobación hecha.
                runCatching { from.delete(item.path) }
                    .onFailure { return failed("${item.name}: copiado, pero no se pudo borrar el original") }
            }
            return true
        } catch (e: Exception) {
            if (e is CancelledException || isCancelled()) {
                runCatching { to.discard(written) }
                throw CancelledException()
            }
            // Sin libreta nadie va a seguir este pedazo; con ella se deja, y si el destino sigue ahí, se retoma.
            if (usePartial && (journal == null || !to.canContinue(written))) runCatching { to.delete(written) }
            stopIfGone(from, to, item)
            return failed("${item.name}: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    /**
     * Si lo que falló es que ya no hay memoria o consola, no tiene sentido fallar otra vez con cada archivo que falta:
     * se para aquí, y luego se sigue.
     */
    private fun stopIfGone(from: FileSource, to: FileSource, item: FileItem) {
        checkCancelled()
        val journal = journal ?: return
        // Por red, el primer intento puede tropezar con la conexión que se acaba de romper; el segundo abre otra.
        fun gone(s: FileSource, dir: String) =
            runCatching { s.list(dir) }.isFailure && (!s.isRemote || runCatching { s.list(dir) }.isFailure)
        if (gone(to, journal.job.destDir)) {
            throw UserError("Se perdió la conexión con «${to.title}» en “${item.name}”. Lo que ya pasó está a salvo.")
        }
        if (gone(from, parentOf(item.path) ?: "/")) {
            throw UserError("Se perdió la conexión con «${from.title}» en “${item.name}”. Lo que ya pasó está a salvo.")
        }
    }

    /** Copia un archivo desde [offset] y devuelve cuánto mide entero y la huella CRC32 de lo que se leyó. */
    private fun transfer(
        from: FileSource,
        item: FileItem,
        to: FileSource,
        path: String,
        action: String,
        offset: Long,
        crcBefore: Long,
    ): Pair<Long, Long> {
        val crc = CRC32()
        val counted = from.openReadAt(item.path, offset).use { input ->
            // El flujo va calculando la huella según se lee, así sirve igual
            // cuando el destino escribe por su cuenta (por ejemplo, subiendo por FTP).
            val stream = CrcInputStream(input, crc)
            fun whole() = if (offset == 0L) crc.value else combineCrc(crcBefore, crc.value, stream.count)
            skippedBytes += offset
            to.writePart(
                path = path,
                input = stream,
                size = item.size,
                offset = offset,
                onProgress = { written -> emit(action, item.name, extraBytes = written) },
                checkCancelled = { checkCancelled() },
                onSafe = { at -> if (at == offset + stream.count) journal?.point(at, whole()) },
            )
            stream.count to whole()
        }
        return (offset + counted.first) to counted.second
    }

    /** Al seguir: de lo anotado, el último punto hasta el que lo del destino es de verdad lo que se escribió. */
    private fun lastGoodPoint(to: FileSource, path: String, points: List<CopyJournal.Point>, name: String): CopyJournal.Point? {
        if (points.isEmpty()) return null
        emit("Mirando por dónde iba", name, force = true, indeterminate = true)
        val crc = CRC32()
        var good: CopyJournal.Point? = null
        runCatching {
            to.openRead(path).use { input ->
                val buf = ByteArray(256 * 1024)
                var at = 0L
                for (p in points) {
                    while (at < p.offset) {
                        checkCancelled()
                        val n = input.read(buf, 0, minOf(buf.size.toLong(), p.offset - at).toInt())
                        if (n < 0) return@use
                        crc.update(buf, 0, n)
                        at += n
                    }
                    if (crc.value != p.crc) return@use
                    good = p
                }
            }
        }.onFailure { if (it is CancelledException) throw it }
        return good
    }

    private fun sameFile(from: FileSource, item: FileItem, to: FileSource, path: String, action: String): Boolean {
        emit(action, "Mirando si “${item.name}” quedó bien…", force = true, indeterminate = true)
        checkCancelled()
        return runCatching { from.openRead(item.path).use { a -> to.openRead(path).use { b -> sameStreams(a, b) { checkCancelled() } } } }
            .onFailure { if (it is CancelledException) throw it }.getOrDefault(false)
    }

    /**
     * Va guardando de verdad en el disco los archivos que ya pasaron, mientras se copia el siguiente. Así no hay pausas
     * en medio de la copia, y al final solo se espera lo que falte. Hasta entonces la libreta no los da por hechos.
     */
    private inner class Settler(private val to: FileSource, private val journal: CopyJournal?) {
        private inner class Entry(val path: String, val name: String, val size: Long)

        private val thread = Executors.newSingleThreadExecutor { r -> Thread(r, "guardar-en-disco").apply { isDaemon = true } }
        private val waiting = AtomicLong()
        private val small = ArrayList<Entry>()
        private val broken = Collections.synchronizedList(ArrayList<String>())
        private var count = 0

        fun add(path: String, name: String, size: Long) {
            count++
            val e = Entry(path, name, size)
            if (size < SETTLE_FROM) { small.add(e); return }
            waiting.addAndGet(size)
            thread.execute {
                runCatching { to.settle(path) }
                    .onSuccess { journal?.finished(path, size) }
                    .onFailure { broken.add("$name: el disco no lo terminó de guardar (${it.message ?: it.javaClass.simpleName})") }
                waiting.addAndGet(-size)
            }
        }

        /** Espera lo que falte y dice cómo quedó. Si se cancela aquí, lo copiado se queda: solo se deja de esperar. */
        fun finish(): String {
            if (count == 0) return ""
            val rest = thread.submit { if (broken.isEmpty()) to.settleRest() }
            val start = System.currentTimeMillis()
            while (true) {
                try { rest.get(200, TimeUnit.MILLISECONDS); break } catch (_: TimeoutException) { }
                if (isCancelled()) return "\n\nNo se esperó a que el disco terminara de guardar: no lo desconectes todavía."
                val left = waiting.get()
                report(
                    OpProgress(
                        action = "Guardando en el disco",
                        currentName = "Ya pasó todo. Falta que el disco termine" + if (left > 0) ": ${formatSize(left)}" else "",
                        doneBytes = (totalBytes - left).coerceAtLeast(0),
                        totalBytes = totalBytes,
                        doneFiles = doneFiles,
                        totalFiles = totalFiles,
                        elapsedSeconds = (System.currentTimeMillis() - start) / 1000,
                        fraction = if (left > 0 && totalBytes > 0) ((totalBytes - left).toFloat() / totalBytes).coerceIn(0f, 1f) else null,
                        indeterminate = left <= 0,
                    ),
                )
            }
            if (broken.isNotEmpty()) {
                errors.addAll(broken)
                unfinished = true
                return ""
            }
            for (e in small) journal?.finished(e.path, e.size)
            return "\n\nYa quedó guardado en el disco."
        }

        fun stop() { thread.shutdownNow() }
    }

    /** Aunque la verificación esté apagada: ¿se leyó el original hasta el final, y llegó todo? */
    private fun checkWhole(from: FileSource, item: FileItem, to: FileSource, path: String, length: Long, move: Boolean) {
        if (length != item.size) {
            // El tamaño anunciado puede no ser el de verdad: las capturas de FTP 360 no existen hasta que se piden, y un
            // registro puede crecer mientras se copia. Vale si el origen, preguntado ahora, dice lo mismo que se leyó.
            val now = runCatching { from.stat(item.path) }.getOrNull()?.size
            val unknown = item.size <= 0L && !move
            if (now != length && !unknown && !(from.isRemote && CAPTURE.matches(item.path))) {
                throw UserError("se cortó: el original pesa ${formatSize(item.size)} y solo se leyeron ${formatSize(length)}")
            }
        }
        val arrived = runCatching { to.stat(path) }.getOrNull()?.size
        // Algunas ubicaciones (nubes) dicen 0 hasta mucho después: eso es no saber, no que falte.
        if (arrived == null || (arrived == 0L && length > 0 && !to.canContinue(path))) {
            if (move) throw UserError("no se pudo comprobar que llegó, así que el original sigue en su sitio")
        } else if (arrived != length) {
            throw UserError("llegó incompleto (${formatSize(arrived)} de ${formatSize(length)})")
        }
    }

    /**
     * Vuelve a leer el archivo escrito y devuelve su huella, para compararla
     * con la del original.
     *
     * Si el destino está en la red solo se compara el tamaño: volver a bajar
     * el archivo entero por FTP tardaría lo mismo que la propia copia.
     */
    private fun verifyCopy(to: FileSource, path: String, expectedSize: Long, name: String, sourceCrc: Long): Long {
        emit("Verificando", name, force = true, indeterminate = true)
        val stat = to.stat(path)
        if (stat != null && expectedSize > 0 && stat.size != expectedSize && stat.size > 0) {
            return -1 // tamaño distinto: seguro que no coincide
        }
        if (to.isRemote) {
            // Solo se pudo comprobar el tamaño; se da por bueno si cuadra.
            sizeOnlyChecks++
            return sourceCrc
        }
        val crc = CRC32()
        val buf = ByteArray(256 * 1024)
        to.openRead(path).use { input ->
            while (true) {
                checkCancelled()
                val n = input.read(buf)
                if (n < 0) break
                crc.update(buf, 0, n)
            }
        }
        return crc.value
    }

    // ------------------------------------------------------------ borrar

    fun delete(source: FileSource, items: List<FileItem>): OpResult {
        startTime = System.currentTimeMillis()
        emit("Borrando", "Preparando…", force = true, indeterminate = true)
        val (bytes, count) = measure(source, items, "Borrando")
        totalBytes = bytes
        totalFiles = count
        doneFiles = 0
        doneBytes = 0
        if (source.deleteAll(items.map { it.path }, report, isCancelled)) {
            return OpResult("Borrado", "${items.size} elemento${if (items.size == 1) "" else "s"} ($count archivos, ${formatSize(bytes)}).", errors.toList())
        }
        for (item in items) {
            checkCancelled()
            emit("Borrando", item.name, force = true, indeterminate = true)
            try {
                deleteTree(source, item)
            } catch (e: Exception) {
                if (e is CancelledException || isCancelled()) throw CancelledException()
                errors.add("${item.name}: ${e.message}")
            }
        }
        emit("Borrando", "", force = true)
        return OpResult(
            "Borrado",
            "${items.size} elemento${if (items.size == 1) "" else "s"} ($count archivos, ${formatSize(bytes)}).",
            errors.toList(),
        )
    }

    /** Borra de a poco, para poder parar a mitad de una carpeta con miles de cosas. */
    private fun deleteTree(source: FileSource, item: FileItem) {
        checkCancelled()
        if (item.isDir && !source.isRemote) {
            runCatching { source.list(item.path) }.getOrDefault(emptyList()).forEach { deleteTree(source, it) }
        }
        source.delete(item.path)
        if (!item.isDir) {
            doneFiles++
            doneBytes += item.size
        }
        emit("Borrando", item.name)
    }

    /** Mueve a la papelera en vez de borrar. */
    fun moveToTrash(source: FileSource, items: List<FileItem>, trashDir: String): OpResult {
        source.mkdirs(trashDir)
        val result = copy(source, items, source, trashDir, move = true, conflict = Conflict.KEEP_BOTH)
        return OpResult("En la papelera", result.detail + "\nPuedes recuperarlo desde la papelera.", result.errors)
    }
}

/** Desde este tamaño se espera al disco archivo por archivo; los más pequeños, todos juntos al final. */
private const val SETTLE_FROM = 1L shl 20

/** Las fotos de la pantalla que FTP 360 toma en el momento de bajarlas. */
private val CAPTURE = Regex("/captura(-lineal)?\\.(bmp|jpg)", RegexOption.IGNORE_CASE)

/** Flujo que va calculando la huella CRC32 de todo lo que pasa por él. */
private class CrcInputStream(
    private val inner: InputStream,
    private val crc: CRC32,
) : InputStream() {
    var count = 0L
        private set

    override fun read(): Int {
        val b = inner.read()
        if (b >= 0) { crc.update(b); count++ }
        return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val n = inner.read(b, off, len)
        if (n > 0) { crc.update(b, off, n); count += n }
        return n
    }

    override fun close() = inner.close()
}

/** Copia un flujo a otro avisando del avance. Devuelve los bytes copiados. */
fun InputStream.copyWithProgress(
    out: OutputStream,
    onProgress: (Long) -> Unit,
    checkCancelled: () -> Unit = {},
): Long {
    val buf = ByteArray(256 * 1024)
    var total = 0L
    while (true) {
        checkCancelled()
        val n = read(buf)
        if (n < 0) break
        out.write(buf, 0, n)
        total += n
        onProgress(total)
    }
    out.flush()
    return total
}
