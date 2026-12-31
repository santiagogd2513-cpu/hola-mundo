package com.iso2god.ui

import android.app.Application
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iso2god.core.God
import com.iso2god.core.IsoJob
import com.iso2god.core.Launch
import com.iso2god.core.Xex
import com.iso2god.core.XisoWriter
import com.iso2god.core.IsoReport
import com.iso2god.core.RandomReader
import com.iso2god.core.Units
import com.iso2god.core.Xdvdfs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/** Lee la ISO elegida con el selector de Android, en cualquier posición, sin copiarla. */
class UriReader(pfd: ParcelFileDescriptor) : RandomReader, AutoCloseable {
    private val pfd = pfd
    private val ch: FileChannel = FileInputStream(pfd.fileDescriptor).channel
    override val size: Long = ch.size()
    override fun readFully(offset: Long, buf: ByteArray, off: Int, len: Int) {
        val bb = ByteBuffer.wrap(buf, off, len)
        var pos = offset
        while (bb.hasRemaining()) {
            val n = ch.read(bb, pos)
            if (n < 0) throw IOException("Se acabó la ISO antes de tiempo")
            pos += n
        }
    }
    override fun close() { ch.close(); pfd.close() }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    var isoName by mutableStateOf<String?>(null); private set
    var report by mutableStateOf<IsoReport?>(null); private set
    var error by mutableStateOf<String?>(null); private set
    var busy by mutableStateOf(false); private set
    var working by mutableStateOf(false); private set   // extrayendo
    var done by mutableStateOf(0L); private set
    var total by mutableStateOf(0L); private set
    var current by mutableStateOf(""); private set
    var result by mutableStateOf<String?>(null); private set

    private var isoUri: Uri? = null
    @Volatile private var cancel = false

    private fun open(uri: Uri): UriReader {
        val pfd = getApplication<Application>().contentResolver.openFileDescriptor(uri, "r")
            ?: throw IOException("Android no deja abrir ese archivo")
        return UriReader(pfd)
    }

    fun pickIso(uri: Uri) {
        isoUri = uri
        report = null; error = null; result = null
        isoName = displayName(uri)
        godTitle = isoName?.substringBeforeLast('.') ?: ""
        icon = null
        busy = true
        viewModelScope.launch {
            try {
                report = withContext(Dispatchers.IO) { open(uri).use { IsoJob.analyze(it) } }
                singleDisc = suggestSingleDisc(report?.xex)
            } catch (e: Xdvdfs.NotXboxIso) {
                error = e.message
            } catch (e: Exception) {
                error = "No pude leer la ISO: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    fun cancelWork() { cancel = true }

    /** Extrae todo dentro de una carpeta nueva, dentro de la carpeta que eligió el usuario. */
    fun extractTo(tree: Uri) {
        val rep = report ?: return
        val iso = isoUri ?: return
        cancel = false; result = null; error = null
        working = true; done = 0; total = rep.volume.totalBytes; current = ""
        viewModelScope.launch {
            try {
                val count = withContext(Dispatchers.IO) {
                    val ctx = getApplication<Application>()
                    val root = DocumentFile.fromTreeUri(ctx, tree) ?: throw IOException("No pude abrir esa carpeta")
                    val title = rep.xex?.titleIdHex
                    val baseName = (if (title != null) "$title " else "") +
                        (isoName?.substringBeforeLast('.') ?: "juego") + " (extraído)"
                    val base = root.createDirectory(baseName) ?: throw IOException("No pude crear la carpeta $baseName")
                    val dirs = HashMap<String, DocumentFile>().apply { put("", base) }
                    fun parentOf(path: String): DocumentFile {
                        val p = path.substringBeforeLast('/', "")
                        return dirs[p] ?: throw IOException("Falta la carpeta $p")
                    }
                    val sink = object : IsoJob.Sink {
                        override fun mkdir(path: String) {
                            val d = parentOf(path).createDirectory(path.substringAfterLast('/'))
                                ?: throw IOException("No pude crear la carpeta $path")
                            dirs[path] = d
                        }
                        override fun create(path: String, size: Long): OutputStream {
                            val f = parentOf(path).createFile("application/octet-stream", path.substringAfterLast('/'))
                                ?: throw IOException("No pude crear $path")
                            val os = ctx.contentResolver.openOutputStream(f.uri, "w")
                                ?: throw IOException("No pude escribir $path")
                            return BufferedOutputStream(os, 1 shl 20)
                        }
                    }
                    var last = 0L
                    open(iso).use { r ->
                        IsoJob.extract(r, rep.volume, sink, { d, t, name ->
                            val now = System.currentTimeMillis()
                            if (now - last > 150 || d == t) {
                                last = now
                                viewModelScope.launch(Dispatchers.Main) { done = d; total = t; current = name }
                            }
                        }, { cancel })
                    }
                }
                result = "Listo: $count archivos (${Units.size(rep.volume.totalBytes)}) extraídos y comprobados."
            } catch (e: IsoJob.Cancelled) {
                result = "Cancelado. Lo que alcanzó a copiarse quedó en la carpeta (incompleto)."
            } catch (e: Exception) {
                error = "Falló la extracción: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                working = false
            }
        }
    }


    // ------------------------------------------------------------------ qué pantalla

    enum class Mode { ISO, FOLDER, GOD, FTP }
    var mode by mutableStateOf(Mode.ISO)

    private fun ctx() = getApplication<Application>()

    /** Corre un trabajo largo con barra de progreso y botón de cancelar. */
    private fun work(totalBytes: Long, block: suspend ((Long, Long, String) -> Unit) -> String) {
        cancel = false; result = null; error = null
        working = true; done = 0; total = totalBytes; current = ""
        viewModelScope.launch {
            try {
                var last = 0L
                val msg = withContext(Dispatchers.IO) {
                    block { d, t, name ->
                        val now = System.currentTimeMillis()
                        if (now - last > 150 || d == t) {
                            last = now
                            viewModelScope.launch(Dispatchers.Main) { done = d; total = t; current = name }
                        }
                    }
                }
                result = msg
            } catch (e: IsoJob.Cancelled) {
                result = "Cancelado. Lo que alcanzó a escribirse quedó a medias: bórralo."
            } catch (e: OutOfMemoryError) {
                error = "No hay memoria suficiente."
            } catch (e: Exception) {
                error = "Falló: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                working = false
            }
        }
    }

    // ------------------------------------------------------------------ ISO → GOD

    var godTitle by mutableStateOf("")

    /** Icono elegido (PNG de 64×64); si no se elige, se hace uno con las iniciales. */
    var icon by mutableStateOf<ByteArray?>(null); private set
    /** Marcar el disco como «1 de 1». */
    var singleDisc by mutableStateOf(false)

    /** GTA V: el disco 1 solo instala y el 2 es el que se juega; con «2 de 2» el menú de Microsoft no lo muestra. */
    private fun suggestSingleDisc(titleId: Long?, disc: Int, count: Int) = titleId == 0x545408A7L && disc == 2 && count == 2
    private fun suggestSingleDisc(x: Xex.Info?) = x != null && suggestSingleDisc(x.titleId, x.discNumber, x.discCount)

    fun pickIcon(uri: Uri) {
        error = null
        viewModelScope.launch {
            try { icon = withContext(Dispatchers.IO) { Icono.fromUri(ctx(), uri) } }
            catch (e: Exception) { error = e.message ?: "No pude leer esa imagen" }
        }
    }

    /** Crea <TitleID>/00007000/<MediaID> y <MediaID>.data/Data0000… dentro de la carpeta elegida. */
    fun isoToGod(tree: Uri) {
        val rep = report ?: return
        val xex = rep.xex ?: run { error = "Sin default.xex no se puede hacer GOD (no se sabe qué juego es)."; return }
        val iso = isoUri ?: return
        val title = godTitle.trim().ifEmpty { isoName?.substringBeforeLast('.') ?: xex.titleIdHex }
        work(God.usedSize(rep.volume)) { prog ->
            open(iso).use { r -> writeGod(tree, r, rep.volume, xex, title, prog) }
        }
    }

    /** Carpeta del juego (XEX extraído) → GOD, sin armar la ISO en el celular: se lee directo de los archivos. */
    fun folderToGod(tree: Uri) {
        val f = folder ?: return
        val xex = f.xex ?: run { error = "Sin ejecutable no se puede hacer GOD (no se sabe qué juego es)."; return }
        val title = godTitle.trim().ifEmpty { f.name }
        work(f.plan.imageBytes) { prog ->
            XisoWriter.VirtualIso(f.plan).use { r ->
                val vol = Xdvdfs.open(r)
                writeGod(tree, r, vol, xex, title, prog)
            }
        }
    }

    private fun writeGod(
        tree: Uri, r: RandomReader, vol: Xdvdfs.Volume, xex: Xex.Info, title: String,
        prog: (Long, Long, String) -> Unit,
    ): String {
        val c = ctx()
        val root = DocumentFile.fromTreeUri(c, tree) ?: throw IOException("No pude abrir esa carpeta")
        fun dir(parent: DocumentFile, name: String): DocumentFile =
            parent.findFile(name)?.takeIf { it.isDirectory } ?: parent.createDirectory(name)
                ?: throw IOException("No pude crear la carpeta $name")
        val type = dir(dir(root, xex.titleIdHex), "%08X".format(God.CONTENT_TYPE_GOD))
        val name = God.fileName(xex)
        if (type.findFile(name) != null || type.findFile("$name.data") != null)
            throw IOException("Ya hay un GOD de este disco en ${xex.titleIdHex}/00007000. Bórralo o elige otra carpeta.")
        val data = type.createDirectory("$name.data") ?: throw IOException("No pude crear $name.data")
        val res = God.fromIso(r, vol, xex, title, { i ->
            val partName = "Data%04d".format(i)
            val f = data.createFile("application/octet-stream", partName) ?: throw IOException("No pude crear $partName")
            val pfd = c.contentResolver.openFileDescriptor(f.uri, "rw") ?: throw IOException("No pude escribir $partName")
            object : God.PartWriter {
                val ch = FileOutputStream(pfd.fileDescriptor).channel
                override fun write(pos: Long, b: ByteArray, off: Int, len: Int) {
                    val bb = ByteBuffer.wrap(b, off, len)
                    var p = pos
                    while (bb.hasRemaining()) p += ch.write(bb, p)
                }
                override fun close() { ch.force(true); ch.close(); pfd.close() }
            }
        }, { d, t -> prog(d, t, "Haciendo los trozos Data (del último al primero)") }, { cancel },
            icon = icon ?: Icono.fromTitle(title), singleDisc = singleDisc)
        val hf = type.createFile("application/octet-stream", name) ?: throw IOException("No pude crear la cabecera $name")
        (c.contentResolver.openOutputStream(hf.uri, "w") ?: throw IOException("No pude escribir la cabecera")).use { it.write(res.header) }
        return "Listo: GOD de «$title» en ${xex.titleIdHex}/00007000/$name (${res.partCount} trozo${if (res.partCount == 1) "" else "s"}, " +
            "${Units.size(res.partsBytes)}). Copia la carpeta ${xex.titleIdHex} entera a Content/0000000000000000/ del disco de la consola."
    }

    // ------------------------------------------------------------------ carpeta → ISO

    /** [choices] trae más de uno solo si hay varios ejecutables para escoger; [chosen] es el que se va a usar. */
    class FolderInfo(val name: String, val plan: XisoWriter.Plan, val xex: Xex.Info?, val warning: String?,
        val choices: List<Launch.Choice> = emptyList(), val chosen: Launch.Choice? = null)
    var folder by mutableStateOf<FolderInfo?>(null); private set

    fun pickFolder(tree: Uri) {
        folder = null; error = null; result = null
        busy = true
        viewModelScope.launch {
            try {
                folder = withContext(Dispatchers.IO) {
                    val c = ctx()
                    val rootId = Saf.rootId(tree)
                    var count = 0
                    fun build(id: String, name: String, depth: Int): XisoWriter.Node {
                        if (depth > 32) throw IOException("Demasiadas carpetas una dentro de otra")
                        val kids = Saf.children(c, tree, id).map { item ->
                            if (++count > 200_000) throw IOException("Demasiados archivos")
                            if (item.isDir) build(item.docId, item.name, depth + 1)
                            else XisoWriter.Node(item.name, false, item.size, open = {
                                c.contentResolver.openInputStream(item.uri) ?: throw IOException("No pude leer ${item.name}")
                            }, openRandom = {
                                UriReader(c.contentResolver.openFileDescriptor(item.uri, "r") ?: throw IOException("No pude leer ${item.name}"))
                            })
                        }
                        return XisoWriter.Node(name, true, children = kids)
                    }
                    val name = Saf.name(c, tree, rootId) ?: "juego"
                    val root = build(rootId, name, 0)
                    val found = Launch.find(root)
                    // con varios y ninguno claro, primero se escoge; la imagen se arma cuando ya se sabe cuál es
                    if (found.choices.size > 1 && found.best == null) FolderInfo(name, XisoWriter.plan(XisoWriter.Node(name, true)), null,
                        "Hay ${found.choices.size} ejecutables aquí. Toca el que quieres convertir.", found.choices)
                    else if (found.best != null) infoOf(name, found.choices, found.best)
                    else FolderInfo(name, XisoWriter.plan(root), null,
                        found.problem ?: "No hay ningún ejecutable (.xex) en esta carpeta ni en las de adentro.")
                }
                folder?.let(::folderReady)
            } catch (e: Exception) {
                error = "No pude preparar la carpeta: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    private fun infoOf(name: String, choices: List<Launch.Choice>, c: Launch.Choice) =
        FolderInfo(name, XisoWriter.plan(c.root()), c.info, null, choices, c)

    /** El nombre que se propone: el de la carpeta elegida, o el de la carpeta de adentro si había varios juegos. */
    private fun folderReady(f: FolderInfo) {
        val sub = f.chosen?.takeIf { f.choices.size > 1 }?.let { c ->
            c.folderPath.substringAfterLast('/').ifEmpty { c.path.substringBeforeLast('.') }
        }
        godTitle = (sub ?: f.name).take(63); icon = null; singleDisc = suggestSingleDisc(f.xex)
    }

    fun chooseLaunch(c: Launch.Choice) {
        val f = folder ?: return
        if (f.chosen === c || busy || working) return
        error = null; result = null; busy = true
        viewModelScope.launch {
            try {
                folder = withContext(Dispatchers.IO) { infoOf(f.name, f.choices, c) }
                folder?.let(::folderReady)
            } catch (e: Exception) {
                error = "No pude preparar la carpeta: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    fun suggestedIsoName(): String {
        val f = folder ?: return "juego.iso"
        return (f.xex?.let { "${it.titleIdHex} " } ?: "") + (if (f.choices.size > 1) godTitle.ifBlank { f.name } else f.name) + ".iso"
    }

    fun folderToIso(out: Uri) {
        val f = folder ?: return
        work(f.plan.imageBytes) { prog ->
            val c = ctx()
            (c.contentResolver.openOutputStream(out, "w") ?: throw IOException("No pude escribir la ISO")).use { os ->
                BufferedOutputStream(os, 1 shl 20).use { XisoWriter.write(f.plan, it, prog, { cancel }) }
            }
            prog(f.plan.imageBytes, f.plan.imageBytes, "Comprobando la ISO…")
            verifyIso(out, f.plan.fileCount, f.plan.dataBytes)
        }
    }

    /** Vuelve a abrir la ISO que se acaba de escribir y mira que estén todos los archivos. */
    private fun verifyIso(out: Uri, files: Int?, bytes: Long?): String {
        val rep = open(out).use { IsoJob.analyze(it) }
        if (files != null && rep.volume.files.size != files)
            throw IOException("La ISO quedó con ${rep.volume.files.size} archivos y tenían que ser $files")
        if (bytes != null && rep.volume.totalBytes != bytes)
            throw IOException("La ISO quedó con ${Units.size(rep.volume.totalBytes)} y tenía que tener ${Units.size(bytes)}")
        val id = rep.xex?.let { " · Title ID ${it.titleIdHex}" + if (it.discCount > 1) " · disco ${it.discNumber} de ${it.discCount}" else "" } ?: ""
        return "Listo y comprobado: ${rep.volume.files.size} archivos, ISO de ${Units.size(rep.fileSize)}$id."
    }

    // ------------------------------------------------------------------ GOD → ISO

    class GodCandidate(val label: String, val parts: List<Saf.Item>, val info: God.GodInfo?, val warning: String?,
        val header: Saf.Item? = null, val headerBytes: ByteArray? = null)
    var gods by mutableStateOf<List<GodCandidate>>(emptyList()); private set
    var god by mutableStateOf<GodCandidate?>(null); private set

    fun chooseGod(g: GodCandidate?) {
        god = g; icon = null; result = null; error = null
        singleDisc = g?.info?.let { suggestSingleDisc(it.titleIdHex.toLong(16), it.discNumber, it.discCount) } ?: false
    }

    // La cabecera de antes se guarda dentro de la app, no al lado del juego: un archivo de más en 00007000 estorba.
    private fun backupFile(g: GodCandidate) = g.info?.let { File(File(ctx().filesDir, "cabeceras"), "${it.titleIdHex}-${it.mediaIdHex}") }
    fun hasBackup(g: GodCandidate) = backupFile(g)?.isFile == true

    /** Arregla la cabecera de un GOD ya hecho para que salga en el menú de Microsoft. Los trozos Data no se tocan. */
    fun fixHeader() {
        val g = god ?: return
        val item = g.header ?: return
        val single = singleDisc
        val chosen = icon
        work(1) {
            val old = readAll(item.uri)
            val new = God.forDashboard(old, chosen ?: if (God.hasIcon(old)) null else Icono.fromTitle(g.info?.title ?: ""), single)
            val b = backupFile(g) ?: throw IOException("No pude leer la cabecera")
            if (!b.isFile) { // solo la primera: la original
                b.parentFile?.mkdirs()
                val tmp = File(b.path + ".tmp")
                tmp.writeBytes(old)
                if (!tmp.renameTo(b)) throw IOException("No pude guardar la copia de la cabecera; no toqué nada")
            }
            replaceHeader(item.uri, old, new)
            refresh(g, item, new)
            "Listo: cabecera de «${g.label}» arreglada y comprobada. Copia a la consola solo el archivo ${item.name} " +
                "(${Units.size(new.size.toLong())}) encima del que está; la carpeta .data no hace falta."
        }
    }

    fun undoHeader() {
        val g = god ?: return
        val item = g.header ?: return
        work(1) {
            val b = backupFile(g)?.takeIf { it.isFile } ?: throw IOException("No hay copia guardada")
            val original = b.readBytes()
            replaceHeader(item.uri, readAll(item.uri), original)
            b.delete()
            refresh(g, item, original)
            "Listo: volvió la cabecera de antes."
        }
    }

    private fun labelOf(i: God.GodInfo) = i.title.ifBlank { "Juego ${i.titleIdHex}" } +
        if (i.discCount > 1) " (disco ${i.discNumber} de ${i.discCount})" else ""

    /** Solo la cabecera (el archivo de 44 KB), sin los trozos: para arreglarla y volverla a mandar a la consola. */
    fun pickHeader(uri: Uri) {
        gods = emptyList(); chooseGod(null)
        busy = true
        viewModelScope.launch {
            try {
                val g = withContext(Dispatchers.IO) {
                    val name = displayName(uri) ?: "cabecera"
                    val b = ByteArray(0xB000 + 1) // uno de más: así se nota si el archivo es otro más grande
                    var got = 0
                    (ctx().contentResolver.openInputStream(uri) ?: throw IOException("Android no deja abrir ese archivo")).use { inp ->
                        while (got < b.size) { val n = inp.read(b, got, b.size - got); if (n < 0) break; got += n }
                    }
                    val h = b.copyOf(got)
                    val info = God.readHeader(h).takeIf { got == 0xB000 }
                        ?: throw IOException("Ese archivo no es la cabecera de un GOD: es el de 44 KB que está al lado de la carpeta .data")
                    GodCandidate(labelOf(info), emptyList(), info, null, Saf.Item(uri, "", name, false, got.toLong()), h)
                }
                gods = listOf(g); chooseGod(g)
            } catch (e: Exception) {
                error = e.message ?: "No pude leer ese archivo"
            } finally {
                busy = false
            }
        }
    }

    private suspend fun refresh(g: GodCandidate, item: Saf.Item, h: ByteArray) = withContext(Dispatchers.Main) {
        val info = God.readHeader(h)
        val n = GodCandidate(info?.let(::labelOf) ?: g.label, g.parts, info, g.warning, item, h)
        gods = gods.map { if (it === g) n else it }
        god = n
    }

    private fun readAll(uri: Uri): ByteArray =
        (ctx().contentResolver.openInputStream(uri) ?: throw IOException("No pude leer la cabecera")).use { it.readBytes() }

    /** Escribe y vuelve a leer; si no quedó igual, devuelve la que estaba. */
    private fun replaceHeader(uri: Uri, old: ByteArray, new: ByteArray) {
        fun put(b: ByteArray) =
            (ctx().contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Android no deja escribir en esa carpeta")).use { it.write(b) }
        try {
            put(new)
            if (!readAll(uri).contentEquals(new)) throw IOException("la cabecera no quedó bien escrita")
        } catch (e: Exception) {
            try { put(old) } catch (_: Exception) {}
            throw IOException("No pude cambiar la cabecera (${e.message}); dejé la que estaba")
        }
    }

    /** Busca juegos GOD dentro de la carpeta elegida (puede ser la del juego, la 00007000 o la .data). */
    fun pickGodFolder(tree: Uri) {
        gods = emptyList(); chooseGod(null)
        busy = true
        viewModelScope.launch {
            try {
                val found = withContext(Dispatchers.IO) {
                    val c = ctx()
                    val out = ArrayList<GodCandidate>()
                    fun scan(id: String, name: String, siblings: List<Saf.Item>?, depth: Int) {
                        val kids = Saf.children(c, tree, id)
                        val parts = kids.filter { !it.isDir && Regex("Data\\d{4}").matches(it.name) }.sortedBy { it.name }
                        if (parts.isNotEmpty()) {
                            val base = name.removeSuffix(".data")
                            val headerItem = siblings?.firstOrNull { !it.isDir && it.name.equals(base, true) }
                            val bytes = headerItem?.let { h ->
                                try {
                                    c.contentResolver.openInputStream(h.uri)?.use { inp ->
                                        val b = ByteArray(0xB000); var got = 0
                                        while (got < b.size) { val n = inp.read(b, got, b.size - got); if (n < 0) break; got += n }
                                        b.copyOf(got)
                                    }
                                } catch (e: Exception) { null }
                            }
                            val info = bytes?.let { God.readHeader(it) }
                            var warn: String? = null
                            parts.forEachIndexed { i, p -> if (p.name != "Data%04d".format(i) && warn == null) warn = "Falta el trozo Data%04d".format(i) }
                            if (warn == null && info != null && info.partCount > 0 && info.partCount != parts.size)
                                warn = "Hay ${parts.size} trozos Data y la cabecera dice ${info.partCount}: faltan archivos"
                            if (info == null && warn == null) warn = "No encontré la cabecera ($base) al lado de la carpeta .data: se convierte igual, pero sin nombre."
                            val label = info?.let(::labelOf) ?: base
                            out.add(GodCandidate(label, parts, info, warn, headerItem, bytes))
                            return
                        }
                        if (depth >= 4) return
                        for (k in kids) if (k.isDir) scan(k.docId, k.name, kids, depth + 1)
                    }
                    val rootId = Saf.rootId(tree)
                    scan(rootId, Saf.name(c, tree, rootId) ?: "", null, 0)
                    out
                }
                gods = found
                if (found.size == 1) chooseGod(found[0])
                if (found.isEmpty()) error = "No encontré ningún juego GOD (carpetas .data con Data0000) en esa carpeta."
            } catch (e: Exception) {
                error = "No pude leer la carpeta: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    fun suggestedGodIsoName(): String {
        val g = god ?: return "juego.iso"
        val id = g.info?.titleIdHex?.let { "$it " } ?: ""
        return (id + g.label).replace(Regex("[\\\\/:*?\"<>|]"), "_") + ".iso"
    }

    fun godToIso(out: Uri) {
        val g = god ?: return
        if (g.warning?.startsWith("Falta") == true || g.warning?.startsWith("Hay ") == true) { error = g.warning; return }
        val approx = g.parts.sumOf { it.size } * 204 / 205
        work(approx) { prog ->
            val c = ctx()
            (c.contentResolver.openOutputStream(out, "w") ?: throw IOException("No pude escribir la ISO")).use { os ->
                BufferedOutputStream(os, 1 shl 20).use { bos ->
                    God.toIso(g.parts.size, { i ->
                        c.contentResolver.openInputStream(g.parts[i].uri) ?: throw IOException("No pude leer ${g.parts[i].name}")
                    }, bos, approx, { d, t -> prog(d, maxOf(d, t), "Juntando trozos y comprobando cada bloque") }, { cancel })
                }
            }
            prog(approx, approx, "Comprobando la ISO…")
            verifyIso(out, null, null)
        }
    }

    private fun displayName(uri: Uri): String? = try {
        getApplication<Application>().contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (e: Exception) { null }
}
