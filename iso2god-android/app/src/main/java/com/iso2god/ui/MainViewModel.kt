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
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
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
        busy = true
        viewModelScope.launch {
            try {
                report = withContext(Dispatchers.IO) { open(uri).use { IsoJob.analyze(it) } }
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

    enum class Mode { ISO, FOLDER, GOD }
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
        val xex = f.xex ?: run { error = "Sin default.xex no se puede hacer GOD (no se sabe qué juego es)."; return }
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
        }, { d, t -> prog(d, t, "Haciendo los trozos Data (del último al primero)") }, { cancel })
        val hf = type.createFile("application/octet-stream", name) ?: throw IOException("No pude crear la cabecera $name")
        (c.contentResolver.openOutputStream(hf.uri, "w") ?: throw IOException("No pude escribir la cabecera")).use { it.write(res.header) }
        return "Listo: GOD de «$title» en ${xex.titleIdHex}/00007000/$name (${res.partCount} trozo${if (res.partCount == 1) "" else "s"}, " +
            "${Units.size(res.partsBytes)}). Copia la carpeta ${xex.titleIdHex} entera a Content/0000000000000000/ del disco de la consola."
    }

    // ------------------------------------------------------------------ carpeta → ISO

    class FolderInfo(val name: String, val plan: XisoWriter.Plan, val xex: Xex.Info?, val warning: String?)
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
                    val plan = XisoWriter.plan(root)
                    val xexNode = root.children.firstOrNull { !it.isDir && it.name.equals("default.xex", true) }
                    var xex: Xex.Info? = null
                    var warn: String? = null
                    if (xexNode == null) warn = "No hay default.xex en esta carpeta. Elige la carpeta del juego (la que tiene el default.xex adentro)."
                    else try { xex = readXex(xexNode.open!!, xexNode.size) } catch (e: Exception) { warn = "No pude leer el default.xex: ${e.message}" }
                    FolderInfo(name, plan, xex, warn)
                }
                folder?.let { godTitle = it.name }
            } catch (e: Exception) {
                error = "No pude preparar la carpeta: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    private fun readXex(open: () -> InputStream, size: Long): Xex.Info {
        val want = minOf(size, 4L * 1024 * 1024).toInt()
        val head = ByteArray(want)
        open().use { inp ->
            var got = 0
            while (got < want) { val n = inp.read(head, got, want - got); if (n < 0) break; got += n }
        }
        return Xex.parse(head)
    }

    fun suggestedIsoName(): String {
        val f = folder ?: return "juego.iso"
        return (f.xex?.let { "${it.titleIdHex} " } ?: "") + f.name + ".iso"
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

    class GodCandidate(val label: String, val parts: List<Saf.Item>, val info: God.GodInfo?, val warning: String?)
    var gods by mutableStateOf<List<GodCandidate>>(emptyList()); private set
    var god by mutableStateOf<GodCandidate?>(null)

    /** Busca juegos GOD dentro de la carpeta elegida (puede ser la del juego, la 00007000 o la .data). */
    fun pickGodFolder(tree: Uri) {
        gods = emptyList(); god = null; error = null; result = null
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
                            val info = headerItem?.let { h ->
                                try {
                                    c.contentResolver.openInputStream(h.uri)?.use { inp ->
                                        val b = ByteArray(0xB000); var got = 0
                                        while (got < b.size) { val n = inp.read(b, got, b.size - got); if (n < 0) break; got += n }
                                        God.readHeader(b.copyOf(got))
                                    }
                                } catch (e: Exception) { null }
                            }
                            var warn: String? = null
                            parts.forEachIndexed { i, p -> if (p.name != "Data%04d".format(i) && warn == null) warn = "Falta el trozo Data%04d".format(i) }
                            if (warn == null && info != null && info.partCount > 0 && info.partCount != parts.size)
                                warn = "Hay ${parts.size} trozos Data y la cabecera dice ${info.partCount}: faltan archivos"
                            if (info == null && warn == null) warn = "No encontré la cabecera ($base) al lado de la carpeta .data: se convierte igual, pero sin nombre."
                            val label = info?.let { (it.title.ifBlank { "Juego ${it.titleIdHex}" }) + if (it.discCount > 1) " (disco ${it.discNumber} de ${it.discCount})" else "" } ?: base
                            out.add(GodCandidate(label, parts, info, warn))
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
                if (found.size == 1) god = found[0]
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
