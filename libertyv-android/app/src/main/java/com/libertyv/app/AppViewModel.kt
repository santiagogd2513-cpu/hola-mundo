package com.libertyv.app

import android.app.Application
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.libertyv.app.audio.AudioFileDecoder
import com.libertyv.app.audio.NativeAudio
import com.libertyv.core.ConsolePlatform
import com.libertyv.core.audio.AwcBuilder
import com.libertyv.core.audio.AwcDecoding
import com.libertyv.core.audio.AwcFile
import com.libertyv.core.audio.FsbFile
import com.libertyv.core.audio.FsbSample
import com.libertyv.core.audio.XmaStream
import com.libertyv.core.audio.XmaTools
import com.libertyv.core.audio.AwcRewriter
import com.libertyv.core.audio.AwcSong
import com.libertyv.core.audio.PcmShorts
import com.libertyv.core.audio.AwcTrack
import com.libertyv.core.audio.PcmTools
import com.libertyv.core.audio.XmaEncoder
import com.libertyv.core.audio.WavWriter
import com.libertyv.core.io.DataSource
import com.libertyv.core.io.FileSource
import com.libertyv.core.io.copyCount
import com.libertyv.core.rpf.ExportProgress
import com.libertyv.core.rpf.ResourceExportMode
import com.libertyv.core.rpf.Rpf7Archive
import com.libertyv.core.rpf.Rpf7Writer
import com.libertyv.core.rpf.RpfDirectory
import com.libertyv.core.rpf.RpfEntry
import com.libertyv.core.rpf.RpfException
import com.libertyv.core.rpf.RpfExporter
import com.libertyv.core.rpf.RpfFileEntry
import com.libertyv.core.rpf.RpfRegularFile
import com.libertyv.core.rpf.RpfResource
import com.libertyv.core.rpf.SaveProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.coroutines.coroutineContext

/** Un RPF abierto (puede ser un RPF dentro de otro). */
class OpenArchive(
    val archive: Rpf7Archive,
    val title: String,
    private val tempFile: File?,
    /** Documento de Android del que viene (solo el RPF principal). null = no hay dónde "Guardar". */
    val uri: Uri?,
    /** Si es un RPF dentro de otro: la entrada del padre que hay que actualizar al aplicar cambios. */
    val parentEntry: RpfFileEntry?,
) {
    val isNested: Boolean get() = parentEntry != null

    fun close() {
        runCatching { archive.close() }
        tempFile?.delete()
    }
}

data class BusyState(val title: String, val detail: String = "", val progress: Float? = null)

/** Reemplazo de audio en marcha: la pista, el archivo elegido y su nombre. */
class AwcReplaceRequest(val track: AwcTrack, val uri: Uri, val name: String)

/** Un banco de sonidos de Forza abierto. */
class ForzaState(val name: String, val fsb: FsbFile, val source: DataSource, val tempFile: File)

/** Sonidos de un FSB entre los que elegir para reemplazar una pista. */
class FsbChoice(val track: AwcTrack, val name: String, val fsb: FsbFile, val source: DataSource, val tempFile: File)

class AwcState(
    val entry: RpfFileEntry?, val name: String, val awc: AwcFile, val platform: ConsolePlatform, val source: DataSource, val tempFile: File,
    /** AWC suelto abierto para cambiarlo o recién creado: se guarda con «Guardar AWC…», sin RPF. */
    val editing: Boolean = false,
    /** Tiene cambios que todavía no se han guardado en un archivo. */
    val dirty: Boolean = false,
    /** Nombres de las pistas, si se saben (dentro del AWC solo está su hash). */
    val names: Map<Int, String> = emptyMap(),
) {
    val canReplace: Boolean get() = entry != null || editing
}

/** Un archivo elegido para importar. */
class ImportItem(
    /** Ruta relativa con "/" (incluye la carpeta elegida si se importó una carpeta). */
    val relPath: String,
    val file: File,
    val isResource: Boolean,
    val exists: Boolean,
    /** Motivo por el que no se puede importar (null = se puede). */
    val problem: String?,
    include: Boolean,
    compress: Boolean,
) {
    var include by mutableStateOf(include)
    var compress by mutableStateOf(compress)
}

class ImportPlan(val dir: RpfDirectory, val items: List<ImportItem>, val folderName: String?) {
    /** Para carpetas: si se crea la carpeta elegida o solo se importa su contenido. */
    var includeFolder by mutableStateOf(true)

    fun targetPath(item: ImportItem): String =
        if (folderName != null && !includeFolder) item.relPath.substringAfter('/') else item.relPath
}

class ConfirmRequest(val title: String, val text: String, val confirmLabel: String, val onConfirm: () -> Unit)


class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext
    private val keyStore = KeyStore(ctx)
    private val settings = Settings(ctx)
    private val importDir get() = File(ctx.cacheDir, "import").apply { mkdirs() }

    var keys by mutableStateOf(keyStore.loadAll())
    /** Clave de GTA IV (Xbox 360), si se cargó. */
    var gta4Key by mutableStateOf(keyStore.loadGta4())
        private set
    var resourceMode by mutableStateOf(settings.resourceMode)
        private set

    val stack = mutableStateListOf<OpenArchive>()
    var currentDir by mutableStateOf<RpfDirectory?>(null)
        private set
    var search by mutableStateOf("")
    var selected by mutableStateOf<RpfFileEntry?>(null)
    var message by mutableStateOf<String?>(null)
    var textPreview by mutableStateOf<Pair<String, String>?>(null)

    /** Texturas de un .xtd abierto para verlas. */
    var textures by mutableStateOf<Pair<String, com.libertyv.core.texture.XtdFile>?>(null)

    /** Una pieza de un modelo (en un diccionario .xdd cada pieza es un dibujable: cabeza, pelo, ropa…). */
    class ModelPiece(val label: String, val model: com.libertyv.core.model.DrawableModel)

    /** Modelo 3D abierto para verlo. Las texturas se decodifican solo cuando hacen falta. */
    class ModelView(
        val name: String,
        val pieces: List<ModelPiece>,
        val xtd: com.libertyv.core.texture.XtdFile?,
        val xtdName: String?,
        /** Piezas que se muestran al abrir. */
        val defaultSelected: Set<Int>,
    ) {
        private val cache = HashMap<String, com.libertyv.core.model.MeshRenderer.Tex?>()

        fun combined(selected: Set<Int>): com.libertyv.core.model.DrawableModel =
            com.libertyv.core.model.XdrReader.combine(selected.sorted().map { pieces[it].model })

        fun texturesFor(model: com.libertyv.core.model.DrawableModel): Map<Int, com.libertyv.core.model.MeshRenderer.Tex> {
            val x = xtd ?: return emptyMap()
            val byName = x.textures.associateBy { it.name.lowercase() }
            val out = HashMap<Int, com.libertyv.core.model.MeshRenderer.Tex>()
            for ((i, n) in model.shaderTextures.withIndex()) {
                val key = n ?: continue
                val t = cache.getOrPut(key) {
                    byName[key]?.let { tx ->
                        com.libertyv.core.texture.XtdReader.decode(x, tx)?.let { px -> com.libertyv.core.model.MeshRenderer.Tex(px, tx.width, tx.height) }
                    }
                } ?: continue
                out[i] = t
            }
            return out
        }
    }

    var model3d by mutableStateOf<ModelView?>(null)

    /** Abre un .xdr (dibujable), .xdd (diccionario: cada pieza se puede mostrar u ocultar) o .xft (fragmento). */
    fun openModel(entry: RpfFileEntry) {
        val a = current?.archive ?: return
        if (entry !is RpfResource) return
        val dir = entry.parent
        runTask("Leyendo el modelo ${entry.name}") {
            val bytes = a.openContent(entry).use { it.readBytes() }
            val pieces = try {
                when (entry.extension) {
                    "xdd" -> com.libertyv.core.model.XdrReader.parseDictionary(bytes, 0, entry.systemFlag, entry.graphicsFlag)
                        .mapIndexed { i, (_, m) ->
                            val label = m.shaderTextures.firstOrNull { it != null } ?: "pieza ${i + 1}"
                            ModelPiece(label, m)
                        }
                    "xft" -> listOf(ModelPiece(entry.name, com.libertyv.core.model.XdrReader.parseFragment(bytes, 0, entry.systemFlag, entry.graphicsFlag)))
                    else -> listOf(ModelPiece(entry.name, com.libertyv.core.model.XdrReader.parse(bytes, 0, entry.systemFlag, entry.graphicsFlag)))
                }
            } catch (e: Throwable) {
                throw UserMessage("No se pudo leer el modelo: ${e.message}")
            }
            // Por defecto, una pieza de cada tipo (si hay varios peinados, solo uno).
            val seen = HashSet<String>()
            val defaults = HashSet<Int>()
            pieces.forEachIndexed { i, p ->
                val l = p.label
                val kind = if ("_diff" in l) l.substringBefore("_diff") else null
                if (kind == null || seen.add(kind)) defaults.add(i)
            }
            // Texturas: el .xtd de la misma carpeta con el mismo nombre (o sin "_hi").
            val base = entry.name.substringBeforeLast('.')
            val candidates = listOf(base, base.removeSuffix("_hi"), base.removeSuffix("_lod"))
            val tex = candidates.firstNotNullOfOrNull { c ->
                dir?.children?.firstOrNull { it is RpfResource && it.name.equals("$c.xtd", true) } as? RpfResource
            }
            val xtd = tex?.let {
                val tb = a.openContent(it).use { s -> s.readBytes() }
                runCatching { com.libertyv.core.texture.XtdReader.parse(tb, 0, it.systemFlag, it.graphicsFlag) }.getOrNull()
            }
            withContext(Dispatchers.Main) { model3d = ModelView(entry.name, pieces, xtd, tex?.name, defaults) }
        }
    }

    private var texturesEntry: RpfFileEntry? = null
    var textureVersion by mutableIntStateOf(0)
    /** Textura elegida para exportar o reemplazar (mientras se abre el selector). */
    var texturePending: com.libertyv.core.texture.XtdTexture? = null

    fun exportTexturePng(uri: Uri?) {
        val t = texturePending ?: return
        val f = textures?.second ?: return
        texturePending = null
        if (uri == null) return
        runTask("Guardando ${t.name}.png") {
            val px = com.libertyv.core.texture.XtdReader.decode(f, t) ?: throw UserMessage("Este formato aún no se puede ver")
            val bmp = android.graphics.Bitmap.createBitmap(px, t.width, t.height, android.graphics.Bitmap.Config.ARGB_8888)
            ctx.contentResolver.openOutputStream(uri, "wt")?.use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                ?: throw IOException("No se pudo escribir")
            withContext(Dispatchers.Main) { message = "Guardado ${t.name}.png (${t.width}×${t.height})." }
        }
    }

    /** Guarda todas las texturas legibles del .xtd abierto como PNG en una carpeta. */
    fun exportAllTextures(treeUri: Uri?) {
        val f = textures?.second ?: return
        if (treeUri == null) return
        runTask("Guardando texturas") {
            val target = DocumentTreeTarget(ctx, treeUri)
            var n = 0
            for (t in f.textures) {
                val px = com.libertyv.core.texture.XtdReader.decode(f, t) ?: continue
                val bmp = android.graphics.Bitmap.createBitmap(px, t.width, t.height, android.graphics.Bitmap.Config.ARGB_8888)
                BufferedOutputStream(target.create(t.name + ".png")).use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                n++
            }
            withContext(Dispatchers.Main) { message = "Guardadas $n texturas como PNG." }
        }
    }

    /** Sustituye el nivel principal de una textura por una imagen del móvil (se ajusta al tamaño de la textura). */
    fun replaceTexture(uri: Uri?) {
        val t = texturePending ?: return
        val f = textures?.second ?: return
        val entry = texturesEntry ?: return
        val a = current?.archive ?: return
        val dir = entry.parent ?: return
        texturePending = null
        if (uri == null) return
        runTask("Reemplazando la textura ${t.name}") {
            val src = ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                ?: throw UserMessage("No se pudo leer esa imagen")
            val scaled = if (src.width == t.width && src.height == t.height) src
            else android.graphics.Bitmap.createScaledBitmap(src, t.width, t.height, true)
            val px = IntArray(t.width * t.height)
            scaled.getPixels(px, 0, t.width, 0, 0, t.width, t.height)
            try {
                com.libertyv.core.texture.XtdWriter.replace(f, t, px)
            } catch (e: IllegalArgumentException) {
                throw UserMessage(e.message ?: "No se pudo escribir la textura")
            }
            val out = File(ctx.cacheDir, "tex_" + System.nanoTime() + ".rsc7")
            out.writeBytes(com.libertyv.core.texture.XtdWriter.toRsc7(f))
            withContext(Dispatchers.Main) {
                try {
                    a.putFile(dir, entry.name, FileSource(out), null)
                    texturesEntry = dir.get(entry.name) as? RpfFileEntry
                    changed()
                    textureVersion++
                    message = "Textura “${t.name}” reemplazada" +
                        (if (src.width != t.width || src.height != t.height) " (imagen ajustada de ${src.width}×${src.height} a ${t.width}×${t.height})" else "") +
                        ". Los mipmaps no se regeneran. Recuerda guardar el RPF."
                } catch (e: Exception) {
                    out.delete()
                    message = e.message
                }
            }
        }
    }

    fun openTextures(entry: RpfFileEntry) {
        val a = current?.archive ?: return
        if (entry !is RpfResource) return
        runTask("Leyendo texturas de ${entry.name}") {
            val bytes = a.openContent(entry).use { it.readBytes() }
            val file = try {
                com.libertyv.core.texture.XtdReader.parse(bytes, 0, entry.systemFlag, entry.graphicsFlag)
            } catch (e: Throwable) {
                throw UserMessage("No se pudieron leer las texturas: ${e.message}")
            }
            withContext(Dispatchers.Main) { texturesEntry = entry; textureVersion = 0; textures = entry.name to file }
        }
    }
    var awcState by mutableStateOf<AwcState?>(null)
        private set
    var playingTrack by mutableStateOf<Int?>(null)
        private set

    // Edición
    /** Sube cada vez que cambia el contenido del RPF, para que la interfaz se redibuje. */
    var treeVersion by mutableIntStateOf(0)
        private set
    val marked = mutableStateListOf<RpfEntry>()
    var importPlan by mutableStateOf<ImportPlan?>(null)
    var confirm by mutableStateOf<ConfirmRequest?>(null)
    var renaming by mutableStateOf<RpfEntry?>(null)
    var creatingFolder by mutableStateOf(false)

    /** Lo que se exportará cuando el usuario elija destino en el selector de Android. */
    var pendingExport: RpfEntry? = null

    /** Selección que se copiará al móvil cuando el usuario elija carpeta. */
    var pendingExportMany: List<RpfEntry>? = null

    /** Archivo a reemplazar cuando el usuario elija el nuevo. */
    var pendingReplace: RpfFileEntry? = null

    private val _busy = MutableStateFlow<BusyState?>(null)
    val busy: StateFlow<BusyState?> = _busy
    private var job: Job? = null
    private var player: MediaPlayer? = null

    val current: OpenArchive? get() = stack.lastOrNull()

    val isModified: Boolean get() {
        @Suppress("UNUSED_VARIABLE") val v = treeVersion // lectura para que Compose observe cambios
        return current?.archive?.isModified == true
    }

    private fun anyModified() = stack.any { it.archive.isModified }

    fun chooseResourceMode(m: ResourceExportMode) {
        resourceMode = m
        settings.resourceMode = m
    }

    // ---------- tareas en segundo plano ----------

    private fun runTask(title: String, block: suspend CoroutineScope.() -> Unit) {
        if (job?.isActive == true) return
        _busy.value = BusyState(title)
        job = viewModelScope.launch(Dispatchers.IO) {
            try {
                block()
            } catch (e: CancellationException) {
                withContext(Dispatchers.Main + NonCancellable) { message = "Operación cancelada." }
            } catch (e: OutOfMemoryError) {
                withContext(Dispatchers.Main) { message = "No hay memoria suficiente para esta operación." }
            } catch (e: Exception) {
                val text = when (e) {
                    is UserMessage, is RpfException -> e.message
                    else -> e.message ?: e.javaClass.simpleName
                }
                withContext(Dispatchers.Main) { message = text }
            } finally {
                _busy.value = null
            }
        }
    }

    fun cancelTask() {
        job?.cancel()
    }

    private var lastUpdate = 0L

    private fun progress(title: String, detail: String, fraction: Float?) {
        val now = System.currentTimeMillis()
        if (now - lastUpdate < 80 && fraction != null && fraction < 1f) return
        lastUpdate = now
        _busy.value = BusyState(title, detail, fraction)
    }

    private fun changed() {
        treeVersion++
    }

    /** Pide confirmación si hay cambios sin guardar; si no, ejecuta [action] directamente. */
    private fun guardUnsaved(onlyCurrent: Boolean, action: () -> Unit) {
        val dirty = if (onlyCurrent) current?.archive?.isModified == true else anyModified()
        if (!dirty) return action()
        confirm = ConfirmRequest(
            "Cambios sin guardar",
            "Hay cambios que no has guardado y se perderán.",
            "Descartar cambios",
            action,
        )
    }

    // ---------- claves ----------

    fun loadKey(uri: Uri) = runTask("Cargando clave") {
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("No se pudo leer el archivo")
        if (keyStore.isGta4Key(bytes)) {
            keyStore.saveGta4(bytes)
            withContext(Dispatchers.Main) {
                gta4Key = keyStore.loadGta4()
                message = "Clave de GTA IV cargada correctamente."
            }
            return@runTask
        }
        val p = keyStore.save(bytes)
        withContext(Dispatchers.Main) {
            keys = keyStore.loadAll()
            message = "Clave de ${p.displayName} cargada correctamente."
        }
    }

    fun deleteGta4Key() {
        keyStore.deleteGta4()
        gta4Key = null
    }

    fun deleteKey(p: ConsolePlatform) {
        keyStore.delete(p)
        keys = keyStore.loadAll()
    }

    // ---------- abrir RPF ----------

    fun openRpf(uri: Uri) = guardUnsaved(onlyCurrent = false) {
        runTask("Abriendo RPF") {
            val name = ctx.contentResolver.displayName(uri)
            val src = ctx.contentResolver.openDataSource(uri)
            try {
                val archive = openArchive(src, name)
                withContext(Dispatchers.Main) {
                    closeAllNow()
                    push(OpenArchive(archive, name, null, uri, null))
                }
            } catch (e: Throwable) {
                src.close()
                throw e
            }
        }
    }

    private fun openArchive(src: DataSource, name: String): Rpf7Archive {
        if (Rpf7Archive.isRpf2(src)) {
            val k = gta4Key ?: throw UserMessage(
                "“$name” es un RPF de GTA IV y falta su clave. Carga ${com.libertyv.core.Gta4Key.FILE_NAME} en la pantalla principal.",
            )
            return Rpf7Archive.openRpf2(src, k, name)
        }
        val platform = Rpf7Archive.detectPlatform(src)
            ?: throw UserMessage("“$name” no es un archivo RPF7 de PS3 o Xbox 360.")
        val key = keys[platform]
            ?: throw UserMessage(
                "“$name” es de ${platform.displayName} y falta su clave. " +
                    "Carga ${platform.keyFileName} en la pantalla principal.",
            )
        return Rpf7Archive.open(src, platform, key, name)
    }

    private fun push(a: OpenArchive) {
        stack.add(a)
        currentDir = a.archive.root
        search = ""
        marked.clear()
        changed()
    }

    fun openNestedRpf(entry: RpfFileEntry) {
        val parent = current ?: return
        runTask("Abriendo ${entry.name}") { openNestedNow(parent, entry) }
    }

    private suspend fun openNestedNow(parent: OpenArchive, entry: RpfFileEntry) {
        val slice = parent.archive.plainSlice(entry)
        if (slice != null) {
            val a = openArchive(slice, entry.name)
            withContext(Dispatchers.Main) { push(OpenArchive(a, entry.name, null, null, entry)) }
        } else {
            val tmp = File.createTempFile("nested", ".rpf", ctx.cacheDir)
            try {
                extractTo(parent.archive, entry, tmp, "Extrayendo ${entry.name}")
                val a = openArchive(fileDataSource(tmp), entry.name)
                withContext(Dispatchers.Main) { push(OpenArchive(a, entry.name, tmp, null, entry)) }
            } catch (e: Throwable) {
                tmp.delete()
                throw e
            }
        }
    }

    // ---------- buscador universal (también dentro de los RPF anidados) ----------

    /** Resultados de la última búsqueda universal (null = no se ha buscado). */
    var deepHits by mutableStateOf<List<com.libertyv.core.rpf.DeepHit>?>(null)
    var deepInfo by mutableStateOf("")
    /** Si la lupa busca también dentro de los RPF que hay dentro. */
    var deepSearch by mutableStateOf(true)

    fun runDeepSearch(query: String) {
        val a = current ?: return
        val q = query.trim()
        if (q.length < 2) { message = "Escribe al menos 2 letras para buscar en todos los RPF."; return }
        runTask("Buscando “$q”") {
            val found = ArrayList<com.libertyv.core.rpf.DeepHit>()
            val scope = coroutineContext
            val st = com.libertyv.core.rpf.NestedSearch.search(
                a.archive, q, { src, name -> openArchive(src, name) },
                onArchive = { name -> progress("Buscando “$q”", "${found.size} encontrados · mirando $name", null) },
                onHit = { found.add(it) },
                cancelled = { !scope.isActive },
            )
            val info = buildString {
                append("${st.hits} resultados en ${st.archives} RPF")
                if (st.truncated) append(" (se paró en ${st.hits}: afina la búsqueda)")
                if (st.skipped > 0) append(" · ${st.skipped} RPF comprimidos o muy profundos no se miraron")
            }
            withContext(Dispatchers.Main) { deepHits = found.sortedBy { it.displayPath.lowercase() }; deepInfo = info }
        }
    }

    fun clearDeepSearch() { deepHits = null; deepInfo = "" }

    /** Abre los RPF necesarios y deja seleccionado el archivo encontrado. */
    fun openDeepHit(hit: com.libertyv.core.rpf.DeepHit) {
        val base = current ?: return
        runTask("Abriendo ${hit.name}") { followHit(base, hit) }
    }

    /** Desde [base], abre los RPF anidados de [hit] y deja el archivo seleccionado. */
    private suspend fun followHit(base: OpenArchive, hit: com.libertyv.core.rpf.DeepHit) {
        var cur = base
        for (path in hit.chain) {
            val e = cur.archive.root.resolve(path) as? RpfFileEntry ?: throw UserMessage("Ya no existe “$path”")
            openNestedNow(cur, e)
            cur = withContext(Dispatchers.Main) { current!! }
        }
        withContext(Dispatchers.Main) {
            val target = cur.archive.root.resolve(hit.entryPath)
            if (target == null) { message = "No se encontró “${hit.entryPath}”"; return@withContext }
            deepHits = null
            groupHits = null
            search = ""
            if (target is RpfDirectory) enter(target) else {
                target.parent?.let { enter(it) }
                selected = target as? RpfFileEntry
            }
            if (hit.chain.isNotEmpty()) message = "Abierto dentro de ${hit.chain.size} RPF. Usa atrás para volver."
        }
    }

    // ---------- varios RPF juntos (por ejemplo, las 4 partes de los discos) ----------

    class GroupMember(val uri: Uri, val name: String, val archive: Rpf7Archive, val size: Long)

    /** RPF abiertos juntos para buscar en todos a la vez (null = no hay grupo). */
    var rpfGroup by mutableStateOf<List<GroupMember>?>(null)
    var groupHits by mutableStateOf<List<Pair<Int, com.libertyv.core.rpf.DeepHit>>?>(null)
    var groupInfo by mutableStateOf("")

    fun openGroup(uris: List<Uri>) {
        if (uris.isEmpty()) return
        runTask("Abriendo ${uris.size} RPF") {
            val members = ArrayList<GroupMember>()
            try {
                for ((i, uri) in uris.withIndex()) {
                    val name = ctx.contentResolver.displayName(uri)
                    progress("Abriendo ${uris.size} RPF", "${i + 1} de ${uris.size}: $name", i.toFloat() / uris.size)
                    val src = ctx.contentResolver.openDataSource(uri)
                    try {
                        members.add(GroupMember(uri, name, openArchive(src, name), src.size))
                    } catch (e: Throwable) {
                        src.close()
                        throw UserMessage("“$name”: ${e.message}")
                    }
                }
            } catch (e: Throwable) {
                members.forEach { runCatching { it.archive.close() } }
                throw e
            }
            withContext(Dispatchers.Main) {
                closeGroupNow()
                rpfGroup = members.sortedBy { naturalKey(it.name) }
                groupHits = null
                groupInfo = ""
            }
        }
    }

    private fun closeGroupNow() {
        rpfGroup?.forEach { runCatching { it.archive.close() } }
        rpfGroup = null
        groupHits = null
    }

    fun closeGroup() = guardUnsaved(onlyCurrent = false) { closeAllNow(); closeGroupNow() }

    fun searchGroup(query: String) {
        val g = rpfGroup ?: return
        val q = query.trim()
        if (q.length < 2) { message = "Escribe al menos 2 letras para buscar."; return }
        runTask("Buscando “$q”") {
            val scope = coroutineContext
            val found = ArrayList<Pair<Int, com.libertyv.core.rpf.DeepHit>>()
            var archives = 0; var skipped = 0; var truncated = false
            for ((i, m) in g.withIndex()) {
                val st = com.libertyv.core.rpf.NestedSearch.search(
                    m.archive, q, { src, name -> openArchive(src, name) },
                    limit = 2000 - found.size,
                    onArchive = { name -> progress("Buscando “$q”", "${found.size} encontrados · ${m.name} › $name", i.toFloat() / g.size) },
                    onHit = { found.add(i to it) },
                    cancelled = { !scope.isActive },
                )
                archives += st.archives; skipped += st.skipped
                if (st.truncated || found.size >= 2000) { truncated = true; break }
            }
            val info = "${found.size} resultados en $archives RPF" + (if (truncated) " (se paró en 2000: afina la búsqueda)" else "") +
                (if (skipped > 0) " · $skipped RPF comprimidos o muy profundos no se miraron" else "")
            withContext(Dispatchers.Main) {
                groupHits = found.sortedBy { (g[it.first].name + " › " + it.second.displayPath).lowercase() }
                groupInfo = info
            }
        }
    }

    /** Abre un RPF del grupo para navegarlo (con atrás se vuelve al grupo). */
    fun openGroupMember(i: Int, hit: com.libertyv.core.rpf.DeepHit? = null) {
        val m = rpfGroup?.getOrNull(i) ?: return
        guardUnsaved(onlyCurrent = false) {
            runTask("Abriendo ${m.name}") {
                val src = ctx.contentResolver.openDataSource(m.uri)
                val archive = try { openArchive(src, m.name) } catch (e: Throwable) { src.close(); throw e }
                val base = withContext(Dispatchers.Main) {
                    closeAllNow()
                    push(OpenArchive(archive, m.name, null, m.uri, null))
                    current!!
                }
                if (hit != null) followHit(base, hit)
            }
        }
    }

    private suspend fun extractTo(archive: Rpf7Archive, entry: RpfFileEntry, file: File, title: String) {
        val scope = coroutineContext
        BufferedOutputStream(file.outputStream(), 256 * 1024).use { out ->
            archive.openContent(entry).use { input ->
                input.copyCount(out) { n ->
                    scope.ensureActive()
                    progress(title, formatSize(n), if (entry.size > 0) n.toFloat() / entry.size else null)
                }
            }
        }
    }

    // ---------- navegación ----------

    fun enter(dir: RpfDirectory) {
        currentDir = dir
        search = ""
        marked.clear()
    }

    /** Vuelve atrás (carpeta padre, quitar búsqueda/selección o cerrar el RPF actual). */
    fun back() {
        val dir = currentDir ?: return
        if (marked.isNotEmpty()) {
            marked.clear()
            return
        }
        if (search.isNotEmpty()) {
            search = ""
            return
        }
        val parent = dir.parent
        if (parent != null) {
            currentDir = parent
            return
        }
        guardUnsaved(onlyCurrent = true) { popArchive() }
    }

    private fun popArchive() {
        val top = stack.removeLastOrNull() ?: return
        top.close()
        val now = current
        currentDir = if (now != null && top.parentEntry != null) top.parentEntry.parent ?: now.archive.root else now?.archive?.root
        marked.clear()
        if (stack.isEmpty()) cleanImports()
        changed()
    }

    fun closeAll() = guardUnsaved(onlyCurrent = false) { closeAllNow() }

    private fun closeAllNow() {
        stopAudio()
        while (stack.isNotEmpty()) stack.removeAt(stack.lastIndex).close()
        currentDir = null
        search = ""
        marked.clear()
        cleanImports()
    }

    private fun cleanImports() {
        importDir.listFiles()?.forEach { it.delete() }
    }

    // ---------- exportar ----------

    private fun exporter(a: Rpf7Archive) = RpfExporter(a, resourceMode)

    /** true si el archivo se exporta en varios archivos (y por tanto necesita una carpeta). */
    fun needsFolder(entry: RpfFileEntry): Boolean {
        val a = current?.archive ?: return false
        return exporter(a).outputNames(entry).size > 1
    }

    fun suggestedName(entry: RpfFileEntry): String {
        val a = current?.archive ?: return entry.name
        return exporter(a).outputNames(entry).first()
    }

    fun exportFileTo(entry: RpfFileEntry, uri: Uri) {
        val a = current?.archive ?: return
        runTask("Exportando ${entry.name}") {
            val scope = coroutineContext
            val out = ctx.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No se pudo escribir")
            BufferedOutputStream(out, 256 * 1024).use { o ->
                exporter(a).write(entry, o) { n ->
                    scope.ensureActive()
                    progress("Exportando ${entry.name}", formatSize(n), if (entry.size > 0) n.toFloat() / entry.size else null)
                }
            }
            withContext(Dispatchers.Main) { message = "“${entry.name}” exportado." }
        }
    }

    fun exportToFolder(entry: RpfEntry, treeUri: Uri) {
        val a = current?.archive ?: return
        runTask("Exportando") {
            val scope = coroutineContext
            val target = DocumentTreeTarget(ctx, treeUri)
            when (entry) {
                is RpfFileEntry -> {
                    exporter(a).exportTo(entry, target) { n ->
                        scope.ensureActive()
                        progress("Exportando ${entry.name}", formatSize(n), if (entry.size > 0) n.toFloat() / entry.size else null)
                    }
                    withContext(Dispatchers.Main) { message = "“${entry.name}” exportado." }
                }
                is RpfDirectory -> {
                    val errors = exporter(a).exportDirectory(entry, target) { p: ExportProgress ->
                        scope.ensureActive()
                        progress(
                            "Exportando ${minOf(p.doneFiles + 1, p.totalFiles)} de ${p.totalFiles}",
                            p.currentName,
                            if (p.totalBytes > 0) p.doneBytes.toFloat() / p.totalBytes else null,
                        )
                    }
                    val n = entry.allFiles().size
                    withContext(Dispatchers.Main) {
                        message = if (errors.isEmpty()) {
                            "Exportados $n archivos."
                        } else {
                            "Exportados ${n - errors.size} de $n archivos. Fallaron:\n" +
                                errors.take(15).joinToString("\n") { "• ${it.first}: ${it.second}" } +
                                if (errors.size > 15) "\n…y ${errors.size - 15} más" else ""
                        }
                    }
                }
            }
        }
    }

    /** Copia varios archivos y carpetas seleccionados a una carpeta del móvil (manteniendo la estructura). */
    fun exportManyToFolder(entries: List<RpfEntry>, treeUri: Uri) {
        val a = current?.archive ?: return
        if (entries.isEmpty()) return
        runTask("Copiando al móvil") {
            val scope = coroutineContext
            val target = DocumentTreeTarget(ctx, treeUri)
            val ex = exporter(a)
            val allFiles = entries.flatMap { if (it is RpfDirectory) it.allFiles() else listOf(it as RpfFileEntry) }
            val totalBytes = allFiles.sumOf { it.size }
            val totalFiles = allFiles.size
            var doneBytes = 0L
            var doneFiles = 0
            val errors = ArrayList<Pair<String, String>>()
            for (e in entries) {
                when (e) {
                    is RpfDirectory -> {
                        val baseBytes = doneBytes
                        val baseFiles = doneFiles
                        errors += ex.exportDirectory(e, target) { p: ExportProgress ->
                            scope.ensureActive()
                            progress(
                                "Copiando ${minOf(baseFiles + p.doneFiles + 1, totalFiles)} de $totalFiles",
                                p.currentName,
                                if (totalBytes > 0) (baseBytes + p.doneBytes).toFloat() / totalBytes else null,
                            )
                        }
                        doneBytes = baseBytes + e.allFiles().sumOf { it.size }
                        doneFiles = baseFiles + e.allFiles().size
                    }
                    is RpfFileEntry -> {
                        val base = doneBytes
                        try {
                            ex.exportTo(e, target) { n ->
                                scope.ensureActive()
                                progress(
                                    "Copiando ${minOf(doneFiles + 1, totalFiles)} de $totalFiles",
                                    e.name,
                                    if (totalBytes > 0) (base + n).toFloat() / totalBytes else null,
                                )
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (x: Exception) {
                            errors.add(e.path to (x.message ?: x.javaClass.simpleName))
                        }
                        doneBytes = base + e.size
                        doneFiles++
                    }
                }
            }
            withContext(Dispatchers.Main) {
                marked.clear()
                message = if (errors.isEmpty()) {
                    "Copiados $totalFiles archivo${if (totalFiles == 1) "" else "s"} al móvil."
                } else {
                    "Copiados ${totalFiles - errors.size} de $totalFiles archivos. Fallaron:\n" +
                        errors.take(15).joinToString("\n") { "• ${it.first}: ${it.second}" }
                }
            }
        }
    }

    // ---------- edición: importar ----------

    private suspend fun copyToCache(uri: Uri, name: String, scope: kotlin.coroutines.CoroutineContext): File {
        val f = File.createTempFile("imp", "_" + name.filter { it.isLetterOrDigit() || it in "._-" }.take(40), importDir)
        val input = ctx.contentResolver.openInputStream(uri) ?: throw IOException("No se pudo leer $name")
        input.use { i -> BufferedOutputStream(f.outputStream(), 256 * 1024).use { o -> i.copyCount(o) { scope.ensureActive() } } }
        return f
    }

    private fun planItem(a: Rpf7Archive, dir: RpfDirectory, relPath: String, file: File): ImportItem {
        val src = FileSource(file)
        val isRes = RpfResource.parseRsc7(src, a.platform) != null
        val name = relPath.substringAfterLast('/')
        val existing = dir.resolve(relPath)
        var problem: String? = when {
            name.any { it.code < 32 || it.code > 126 } -> "El nombre tiene tildes o símbolos no permitidos"
            existing is RpfDirectory -> "Ya existe una carpeta con ese nombre"
            existing is RpfResource && !isRes -> "Es un recurso: hace falta el archivo en formato RSC7"
            else -> null
        }
        // Una carpeta intermedia con el nombre de un archivo existente.
        var d: RpfEntry? = dir
        for (part in relPath.split('/').dropLast(1)) {
            d = (d as? RpfDirectory)?.get(part) ?: break
            if (d !is RpfDirectory) problem = "“$part” ya existe como archivo"
        }
        val compress = (existing as? RpfRegularFile)?.isCompressed ?: RpfRegularFile.shouldCompress(name, file.length())
        return ImportItem(relPath, file, isRes, existing != null, problem, include = problem == null, compress = compress)
    }

    fun importFiles(uris: List<Uri>) {
        val open = current ?: return
        val dir = currentDir ?: return
        if (uris.isEmpty()) return
        runTask("Preparando archivos") {
            val scope = coroutineContext
            val items = uris.mapIndexed { i, uri ->
                val name = ctx.contentResolver.displayName(uri)
                progress("Preparando archivos", name, i.toFloat() / uris.size)
                planItem(open.archive, dir, name, copyToCache(uri, name, scope))
            }
            withContext(Dispatchers.Main) { importPlan = ImportPlan(dir, items, null) }
        }
    }

    /**
     * Importa una carpeta del teléfono. Con [contentsOnly] no se crea la carpeta elegida: lo que tiene dentro
     * (subcarpetas y archivos) se mezcla con la carpeta actual del RPF; las subcarpetas que ya existen se reutilizan.
     */
    fun importFolder(treeUri: Uri, contentsOnly: Boolean = false) {
        val open = current ?: return
        val dir = currentDir ?: return
        runTask("Preparando carpeta") {
            val scope = coroutineContext
            val root = DocumentFile.fromTreeUri(ctx, treeUri) ?: throw IOException("Carpeta no válida")
            val rootName = root.name ?: "carpeta"
            val found = ArrayList<Pair<String, DocumentFile>>()
            fun walk(d: DocumentFile, prefix: String) {
                for (f in d.listFiles()) {
                    scope.ensureActive()
                    val n = f.name ?: continue
                    val rel = if (prefix.isEmpty()) n else "$prefix/$n"
                    if (f.isDirectory) walk(f, rel) else found.add(rel to f)
                }
            }
            walk(root, if (contentsOnly) "" else rootName)
            if (found.isEmpty()) throw UserMessage("La carpeta “$rootName” está vacía.")
            val items = found.mapIndexed { i, (rel, doc) ->
                progress("Preparando carpeta", rel, i.toFloat() / found.size)
                planItem(open.archive, dir, rel, copyToCache(doc.uri, doc.name ?: "f", scope))
            }
            withContext(Dispatchers.Main) { importPlan = ImportPlan(dir, items, if (contentsOnly) null else rootName) }
        }
    }

    fun cancelImport() {
        importPlan?.items?.forEach { it.file.delete() }
        importPlan = null
    }

    fun applyImport() {
        val plan = importPlan ?: return
        val a = current?.archive ?: return
        importPlan = null
        val errors = ArrayList<String>()
        var done = 0
        for (item in plan.items) {
            if (!item.include || item.problem != null) {
                item.file.delete()
                continue
            }
            val path = plan.targetPath(item)
            try {
                val folder = a.ensureFolders(plan.dir, path.substringBeforeLast('/', ""))
                a.putFile(folder, path.substringAfterLast('/'), FileSource(item.file), item.compress)
                done++
            } catch (e: Exception) {
                errors.add("• $path: ${e.message}")
            }
        }
        changed()
        message = buildString {
            append(if (done == 1) "1 archivo importado." else "$done archivos importados.")
            append(" Recuerda guardar el RPF.")
            if (errors.isNotEmpty()) append("\n\nNo se pudieron importar:\n").append(errors.take(15).joinToString("\n"))
        }
    }

    /** Reemplaza el contenido de un archivo por el que elija el usuario. */
    fun replaceFile(entry: RpfFileEntry, uri: Uri) {
        val a = current?.archive ?: return
        val dir = entry.parent ?: return
        runTask("Reemplazando ${entry.name}") {
            val scope = coroutineContext
            val f = copyToCache(uri, entry.name, scope)
            withContext(Dispatchers.Main) {
                try {
                    val compress = (entry as? RpfRegularFile)?.isCompressed
                    a.putFile(dir, entry.name, FileSource(f), compress)
                    changed()
                    message = "“${entry.name}” reemplazado. Recuerda guardar el RPF."
                } catch (e: Exception) {
                    f.delete()
                    message = e.message
                }
            }
        }
    }

    // ---------- edición: carpetas, renombrar, borrar ----------

    fun toggleMark(e: RpfEntry) {
        if (marked.any { it === e }) marked.removeAll { it === e } else marked.add(e)
    }

    fun createFolder(name: String) {
        val a = current?.archive ?: return
        val dir = currentDir ?: return
        creatingFolder = false
        try {
            a.createFolder(dir, name.trim())
            changed()
        } catch (e: Exception) {
            message = e.message
        }
    }

    fun rename(entry: RpfEntry, newName: String) {
        val a = current?.archive ?: return
        renaming = null
        try {
            a.rename(entry, newName.trim())
            marked.clear()
            changed()
        } catch (e: Exception) {
            message = e.message
        }
    }

    fun askDelete(entries: List<RpfEntry>) {
        if (entries.isEmpty()) return
        val files = entries.sumOf { if (it is RpfDirectory) it.allFiles().size else 1 }
        val what = if (entries.size == 1) "“${entries[0].name}”" else "${entries.size} elementos"
        confirm = ConfirmRequest(
            "Borrar",
            "¿Borrar $what ($files archivo${if (files == 1) "" else "s"})? Se aplicará al guardar el RPF.",
            "Borrar",
        ) { deleteNow(entries) }
    }

    private fun deleteNow(entries: List<RpfEntry>) {
        val a = current?.archive ?: return
        entries.forEach { e -> runCatching { a.delete(e) } }
        val dir = currentDir
        if (dir != null && entries.any { it is RpfDirectory && (it === dir || it.isAncestorOf(dir)) }) {
            currentDir = a.root
        }
        marked.clear()
        selected = null
        changed()
    }

    // ---------- guardar ----------

    private fun saveFile(name: String) = File(ctx.cacheDir, name)

    private suspend fun writeVerified(a: Rpf7Archive, file: File, title: String) {
        val scope = coroutineContext
        val key = keys[a.platform] ?: throw UserMessage("Falta la clave de ${a.platform.displayName}")
        RandomAccessFile(file, "rw").use { raf ->
            Rpf7Writer.write(a, raf.channel) { p: SaveProgress ->
                scope.ensureActive()
                progress(title, p.currentName, if (p.totalBytes > 0) p.doneBytes.toFloat() / p.totalBytes else null)
            }
        }
        progress("Comprobando el RPF guardado", "", null)
        val problems = Rpf7Writer.verify(a, FileSource(file), key) { p ->
            scope.ensureActive()
            progress("Comprobando el RPF guardado", p.currentName, if (p.totalBytes > 0) p.doneBytes.toFloat() / p.totalBytes else null)
        }
        if (problems.isNotEmpty()) {
            file.delete()
            throw UserMessage("No se guardó porque la comprobación falló:\n" + problems.take(10).joinToString("\n"))
        }
    }

    /** Copia [a] tal cual a [file] y lo guarda encima sin mover nada; luego lo comprueba. */
    private suspend fun writeStableCopy(a: Rpf7Archive, file: File, title: String) {
        val scope = coroutineContext
        val key = keys[a.platform] ?: throw UserMessage("Falta la clave de ${a.platform.displayName}")
        val total = a.source.size
        BufferedOutputStream(file.outputStream(), 1 shl 20).use { o ->
            a.source.openStream().use { i ->
                i.copyCount(o) { n ->
                    scope.ensureActive()
                    progress(title, "Copiando ${formatSize(n)}", if (total > 0) n.toFloat() / total else null)
                }
            }
        }
        RandomAccessFile(file, "rw").use { raf ->
            Rpf7Writer.writeStable(a, raf.channel) { p: SaveProgress ->
                scope.ensureActive()
                progress(title, p.currentName, if (p.totalBytes > 0) p.doneBytes.toFloat() / p.totalBytes else null)
            }
        }
        progress("Comprobando el RPF guardado", "", null)
        val problems = Rpf7Writer.verify(a, FileSource(file), key) { p ->
            scope.ensureActive()
            progress("Comprobando el RPF guardado", p.currentName, if (p.totalBytes > 0) p.doneBytes.toFloat() / p.totalBytes else null)
        }
        if (problems.isNotEmpty()) {
            file.delete()
            throw UserMessage("No se guardó porque la comprobación falló:\n" + problems.take(10).joinToString("\n"))
        }
    }

    private suspend fun copyFileToUri(file: File, uri: Uri, title: String) {
        val scope = coroutineContext
        val total = file.length()
        val out = ctx.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No se pudo abrir el destino")
        BufferedOutputStream(out, 1 shl 20).use { o ->
            file.inputStream().use { i ->
                i.copyCount(o) { n ->
                    scope.ensureActive()
                    progress(title, formatSize(n), if (total > 0) n.toFloat() / total else null)
                }
            }
        }
    }

    /** "Guardar": encima del archivo original (o en el RPF padre si es un RPF anidado). */
    fun save() {
        val open = current ?: return
        when {
            open.isNested -> applyToParent()
            open.uri == null -> message = "Este RPF no tiene archivo de origen. Usa «Guardar como»."
            else -> {
                val plan = open.archive.inPlacePlan()
                val fast = plan.changes
                val big = open.archive.source.size > 300L * 1024 * 1024
                when {
                    fast != null -> saveInPlace(open, fast)
                    big -> confirm = ConfirmRequest(
                        "Guardar reescribe todo el RPF",
                        "Este RPF pesa ${formatSize(open.archive.source.size)}. No se puede guardar solo lo cambiado porque: ${plan.reason}.\n\n" +
                            "Guardar normal reescribe el archivo entero: tarda y necesita unos ${formatSize(open.archive.source.size * 2)} libres. ¿Seguir?",
                        "Guardar entero",
                    ) { saveTo(open.uri, overwriteOriginal = true) }
                    else -> saveTo(open.uri, overwriteOriginal = true)
                }
            }
        }
    }

    /**
     * «Guardar sin mover nada» (opción del menú, ya no es lo normal): rápido con pocos cambios en RPF grandes;
     * con muchos cambios es más lento que el guardado normal.
     */
    fun saveWithoutMoving() {
        val open = current ?: return
        when {
            open.isNested -> applyToParent(stable = true)
            open.uri == null -> message = "Este RPF no tiene archivo de origen. Usa «Guardar como»."
            else -> saveStable(open)
        }
    }

    /** Escribe solo los AWC cambiados encima de su hueco, sin tocar nada más del RPF (sirve para RPF de GB). */
    private fun saveInPlace(open: OpenArchive, changes: List<Rpf7Archive.InPlaceChange>) {
        val uri = open.uri ?: return
        runTask("Guardando en el sitio") {
            val scope = coroutineContext
            val pfd = try {
                ctx.contentResolver.openFileDescriptor(uri, "rw")
            } catch (e: Exception) { null }
            if (pfd == null) {
                withContext(Dispatchers.Main) {
                    message = "Android no deja escribir directamente en este archivo. Usa «Guardar como…» o «Guardar» desde un RPF abierto con permiso de escritura."
                }
                return@runTask
            }
            pfd.use {
                java.io.FileOutputStream(it.fileDescriptor).channel.let { ch ->
                    Rpf7Writer.writeInPlace(changes, ch) { p: SaveProgress ->
                        scope.ensureActive()
                        progress("Guardando en el sitio", p.currentName, if (p.totalBytes > 0) p.doneBytes.toFloat() / p.totalBytes else null)
                    }
                }
            }
            // Se vuelve a leer lo escrito para estar seguros
            progress("Comprobando lo escrito", "", null)
            val check = ctx.contentResolver.openDataSource(uri)
            try {
                for (c in changes) {
                    val n = c.original.storedSize.toInt()
                    val got = check.readFully(c.original.offset, n)
                    val want = ByteArray(n)
                    c.data.readFully(0, c.data.size.toInt()).copyInto(want)
                    if (!got.contentEquals(want)) throw UserMessage("La comprobación falló en “${c.original.name}”: lo escrito no coincide.")
                }
            } finally {
                check.close()
            }
            val name = open.title
            withContext(Dispatchers.Main + NonCancellable) {
                stack.clear()
                open.close()
                currentDir = null
            }
            val src = ctx.contentResolver.openDataSource(uri)
            val reopened = try { openArchive(src, name) } catch (e: Throwable) { src.close(); throw e }
            withContext(Dispatchers.Main + NonCancellable) {
                cleanImports()
                push(OpenArchive(reopened, name, null, uri, null))
                message = "“$name” guardado en el sitio: se escribieron ${changes.size} AWC (${formatSize(changes.sumOf { it.original.storedSize })}) " +
                    "y el resto del archivo no se tocó. Comprobado."
            }
        }
    }

    /**
     * Guardar sin mover nada (RPF grandes): lo que no cambió se queda donde estaba; lo cambiado va en su hueco si cabe
     * o al final. Es rápido (no reescribe GB) y el archivo cambia en pocos sitios, así que BD Files manda a la consola
     * solo esos trozos.
     */
    private fun saveStable(open: OpenArchive) {
        val uri = open.uri ?: return
        runTask("Guardando sin mover nada") {
            val scope = coroutineContext
            val a = open.archive
            val key = keys[a.platform] ?: throw UserMessage("Falta la clave de ${a.platform.displayName}")
            val pfd = try {
                ctx.contentResolver.openFileDescriptor(uri, "rw")
            } catch (e: Exception) { null }
            if (pfd == null) {
                withContext(Dispatchers.Main) {
                    message = "Android no deja escribir directamente en este archivo. Usa «Guardar como…» o abre el RPF desde una carpeta con permiso de escritura."
                }
                return@runTask
            }
            val report = pfd.use {
                java.io.FileOutputStream(it.fileDescriptor).channel.let { ch ->
                    Rpf7Writer.writeStable(a, ch) { p: SaveProgress ->
                        scope.ensureActive()
                        progress("Guardando sin mover nada", p.currentName, if (p.totalBytes > 0) p.doneBytes.toFloat() / p.totalBytes else null)
                    }
                }
            }
            progress("Comprobando el RPF guardado", "", null)
            val check = ctx.contentResolver.openDataSource(uri)
            val problems = try {
                Rpf7Writer.verify(a, check, key) { p ->
                    progress("Comprobando el RPF guardado", p.currentName, if (p.totalBytes > 0) p.doneBytes.toFloat() / p.totalBytes else null)
                }
            } finally {
                check.close()
            }
            if (problems.isNotEmpty()) {
                throw UserMessage(
                    "La comprobación falló después de guardar:\n" + problems.take(10).joinToString("\n") +
                        "\n\nNo uses este RPF: vuelve a sacarlo de la copia del paquete.",
                )
            }
            val name = open.title
            withContext(Dispatchers.Main + NonCancellable) {
                stack.clear()
                open.close()
                currentDir = null
            }
            val src = ctx.contentResolver.openDataSource(uri)
            val reopened = try { openArchive(src, name) } catch (e: Throwable) { src.close(); throw e }
            withContext(Dispatchers.Main + NonCancellable) {
                cleanImports()
                push(OpenArchive(reopened, name, null, uri, null))
                message = "“$name” guardado sin mover nada: ${report.writtenFiles} archivo(s), ${formatSize(report.writtenBytes)} " +
                    "(${report.inPlace} en su sitio, ${report.atEnd} al final). Lo demás quedó igual, byte a byte. Comprobado."
            }
        }
    }

    fun saveAs(uri: Uri) = saveTo(uri, overwriteOriginal = false)

    private fun saveTo(uri: Uri, overwriteOriginal: Boolean) {
        val open = current ?: return
        if (open.isNested || stack.size != 1) return
        runTask("Guardando") {
            val a = open.archive
            val temp = saveFile("guardando.rpf")
            writeVerified(a, temp, "Guardando ${open.title}")
            val name = if (overwriteOriginal) open.title else ctx.contentResolver.displayName(uri)
            withContext(Dispatchers.Main + NonCancellable) {
                stack.clear()
                open.close() // libera el original antes de escribir encima
                currentDir = null
            }
            try {
                withContext(NonCancellable) { copyFileToUri(temp, uri, "Escribiendo $name") }
            } catch (e: Exception) {
                // No se pudo escribir: se abre la copia guardada para no perder nada.
                val kept = saveFile("recuperado_${System.currentTimeMillis()}.rpf")
                temp.renameTo(kept)
                val a2 = openArchive(fileDataSource(kept), name)
                withContext(Dispatchers.Main + NonCancellable) {
                    push(OpenArchive(a2, name, kept, null, null))
                    message = "No se pudo escribir en “$name”: ${e.message}\n\n" +
                        "Los cambios están a salvo en una copia temporal. Usa «Guardar como» para elegir otro sitio."
                }
                return@runTask
            }
            temp.delete()
            val src = ctx.contentResolver.openDataSource(uri)
            val reopened = try {
                openArchive(src, name)
            } catch (e: Throwable) {
                src.close()
                throw e
            }
            withContext(Dispatchers.Main + NonCancellable) {
                cleanImports()
                push(OpenArchive(reopened, name, null, uri, null))
                message = "“$name” guardado correctamente."
            }
        }
    }

    /** Guarda un RPF anidado y lo mete en su RPF padre (que queda con cambios pendientes). */
    fun applyToParent(stable: Boolean = false) {
        val open = current ?: return
        val entry = open.parentEntry ?: return
        val parentOpen = stack.getOrNull(stack.size - 2) ?: return
        val dir = entry.parent ?: return
        runTask("Aplicando cambios") {
            val out = File.createTempFile("nested_out", ".rpf", importDir)
            try {
                if (stable) {
                    // «Sin mover nada» (pedido desde el menú): copia exacta y guardado sin mover nada, para que el
                    // RPF de fuera y el paquete de la consola cambien poquito.
                    writeStableCopy(open.archive, out, "Guardando ${open.title}")
                } else {
                    writeVerified(open.archive, out, "Guardando ${open.title}")
                }
            } catch (e: Throwable) {
                out.delete()
                throw e
            }
            withContext(Dispatchers.Main + NonCancellable) {
                parentOpen.archive.putFile(dir, entry.name, FileSource(out), compress = false)
                stack.removeAt(stack.lastIndex).close()
                currentDir = dir
                marked.clear()
                changed()
                message = "Cambios aplicados a “${entry.name}” dentro de “${parentOpen.title}”. " +
                    "Guarda ese RPF para conservarlos."
            }
        }
    }

    // ---------- ver contenido ----------

    fun preview(entry: RpfFileEntry) {
        val a = current?.archive ?: return
        runTask("Leyendo ${entry.name}") {
            val limit = 256 * 1024
            val bytes = a.openContent(entry).use { input ->
                val buf = ByteArray(minOf(entry.size, limit.toLong()).toInt())
                var n = 0
                while (n < buf.size) {
                    val r = input.read(buf, n, buf.size - n)
                    if (r < 0) break
                    n += r
                }
                buf.copyOf(n)
            }
            val text = if (looksLikeText(bytes)) {
                String(bytes, Charsets.UTF_8) + if (entry.size > limit) "\n\n[… vista previa limitada a 256 KB]" else ""
            } else {
                hexDump(bytes, 4096) + if (bytes.size > 4096) "\n[… solo los primeros 4 KB]" else ""
            }
            withContext(Dispatchers.Main) { textPreview = entry.name to text }
        }
    }

    // ---------- audio AWC ----------

    fun openAwc(entry: RpfFileEntry) {
        val a = current?.archive ?: return
        runTask("Abriendo audio ${entry.name}") {
            val tmp = File(ctx.cacheDir, "audio.awc")
            withContext(Dispatchers.Main) { closeAwc() }
            extractTo(a, entry, tmp, "Leyendo ${entry.name}")
            val src = fileDataSource(tmp)
            try {
                val awc = AwcFile(src, a.platform)
                withContext(Dispatchers.Main) { awcState = AwcState(entry, entry.name, awc, a.platform, src, tmp) }
            } catch (e: Throwable) {
                src.close()
                throw UserMessage("No se pudo leer el AWC: ${e.message}")
            }
        }
    }

    // ---------- reemplazar el audio de una pista ----------

    var awcPendingTrack: AwcTrack? = null
    var awcReplaceRequest by mutableStateOf<AwcReplaceRequest?>(null)

    /** Pista para la que se está eligiendo de dónde sale el audio nuevo (archivo del móvil o sonido de Forza). */
    var awcSourceAsk by mutableStateOf<AwcTrack?>(null)

    /** Sonidos de un FSB de Forza entre los que elegir para la pista. */
    var fsbChoice by mutableStateOf<FsbChoice?>(null)

    /** Comprueba que se puede reemplazar y pregunta de dónde sale el audio. */
    fun askReplaceSource(track: AwcTrack) {
        val st = awcState ?: return
        if (st.awc.isMultiChannel) { message = "Las canciones se cambian con los botones de la canción."; return }
        if (st.platform != ConsolePlatform.XBOX360) {
            message = "El reemplazo de audio solo está hecho para Xbox 360 (XMA)."
            return
        }
        awcSourceAsk = track
    }

    fun audioPickedForTrack(uri: Uri?) {
        val song = awcPendingSong
        awcPendingSong = null
        if (song != null) { if (uri != null) replaceSong(song, uri); return }
        val t = awcPendingTrack
        awcPendingTrack = null
        if (uri == null || t == null) return
        awcReplaceRequest = AwcReplaceRequest(t, uri, ctx.contentResolver.displayName(uri))
    }

    fun cancelAwcReplace() {
        awcReplaceRequest = null
    }

    /** Se eligió un .fsb de Forza para sacar de ahí el sonido de la pista. */
    fun fsbPickedForTrack(uri: Uri?) {
        val t = awcPendingTrack
        awcPendingTrack = null
        if (uri == null || t == null) return
        runTask("Leyendo el banco de sonidos") {
            val name = ctx.contentResolver.displayName(uri)
            val tmp = File(ctx.cacheDir, "choice.fsb")
            ctx.contentResolver.openInputStream(uri)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                ?: throw UserMessage("No se pudo leer el archivo")
            val src = fileDataSource(tmp)
            val fsb = try { FsbFile(src) } catch (e: Exception) { src.close(); throw UserMessage(e.message ?: "No se pudo leer el FSB") }
            if (fsb.samples.none { it.usable }) {
                src.close()
                throw UserMessage("“$name” no tiene sonidos que se puedan usar (hacen falta sonidos XMA mono).")
            }
            withContext(Dispatchers.Main) { fsbChoice = FsbChoice(t, name, fsb, src, tmp) }
        }
    }

    fun cancelFsbChoice() {
        fsbChoice?.let { runCatching { it.source.close() }; it.tempFile.delete() }
        fsbChoice = null
    }

    /** Codifica el audio elegido a XMA2, lo mete en la pista y actualiza el AWC dentro del RPF. */
    fun applyAwcReplace(kbps: Int, rate: Int) {
        val req = awcReplaceRequest ?: return
        awcReplaceRequest = null
        runTask("Reemplazando audio") {
            val scope = coroutineContext
            progress("Leyendo audio", req.name, null)
            val pcm = AudioFileDecoder.decode(ctx, req.uri) { scope.ensureActive() }
            if (pcm.samples.isEmpty()) throw UserMessage("El archivo no tiene audio.")
            val xma = encodeWithProgress(pcm.samples, pcm.sampleRate, rate, kbps, scope, slotBudget(req.track), loops(req.track))
            finishReplace(req.track, xma, "$rate Hz · %.0f kbps".format(xma.kbps))
        }
    }

    /** Pone el sonido elegido de un FSB: tal cual (sin recodificar) o recodificado. */
    fun applyFsbReplace(sample: FsbSample, direct: Boolean, kbps: Int, rate: Int) {
        val choice = fsbChoice ?: return
        fsbChoice = null
        runTask("Reemplazando audio") {
            val scope = coroutineContext
            val xma = if (direct) {
                progress("Copiando el sonido", sample.name, null)
                val data = choice.fsb.readData(sample)
                XmaStream(data, XmaTools.frameCount(data), sample.sampleRate, data.size * 8 / maxOf(sample.seconds, 0.001) / 1000)
            } else {
                progress("Decodificando", sample.name, null)
                val shorts = ArrayList<ShortArray>()
                var total = 0
                AwcDecoding.decodeTrack(sample.asTrack(choice.source), ConsolePlatform.XBOX360, NativeAudio.factory, { s, o, l ->
                    shorts.add(s.copyOfRange(o, o + l)); total += l
                }) { scope.ensureActive() }
                val pcm = DoubleArray(total)
                var k = 0
                for (a in shorts) for (v in a) pcm[k++] = v / 32768.0
                encodeWithProgress(pcm, sample.sampleRate, rate, kbps, scope, slotBudget(choice.track), loops(choice.track))
            }
            try {
                finishReplace(choice.track, xma, if (direct) "sin recodificar" else "$rate Hz · %.0f kbps".format(xma.kbps))
            } finally {
                runCatching { choice.source.close() }
                choice.tempFile.delete()
            }
        }
    }

    /** Que el audio nuevo quepa en el hueco del original: así el RPF se guarda en el sitio, sin reescribirlo entero. */
    var fitInSlot by mutableStateOf(true)

    /** Bytes de audio de la pista que se reemplaza (el presupuesto si hay que caber en su hueco), o null si no se pide. */
    private fun slotBudget(track: AwcTrack): Int? {
        if (!fitInSlot) return null
        val st = awcState ?: return null
        if (st.editing) return null // fuera de un RPF no hay hueco que respetar
        return runCatching { AwcRewriter(st.tempFile.readBytes()).trackDataSize(track.id) }.getOrNull()
    }

    /** true si el juego repite esa pista sin parar: su audio se codifica como bucle, para que empalme bien. */
    private fun loops(track: AwcTrack): Boolean = awcState?.let { st -> runCatching { AwcRewriter(st.tempFile.readBytes()).isLoop(track.id) }.getOrNull() } ?: false

    private suspend fun encodeWithProgress(samplesIn: DoubleArray, from: Int, rate: Int, kbps: Int, scope: kotlin.coroutines.CoroutineContext, maxBytes: Int? = null, loop: Boolean = false): XmaStream {
        progress("Ajustando la frecuencia", "$from Hz → $rate Hz", null)
        val samples = PcmTools.resample(samplesIn, from, rate)
        if (maxBytes != null) {
            return XmaEncoder.encodeToFit(samples, rate, maxBytes, loop) { c ->
                scope.ensureActive()
                progress("Codificando a XMA", "Ajustando para que quepa en el hueco original (paso ${c / 3 + 1})", null)
            }
        }
        return XmaEncoder.encodeForBitrate(samples, rate, kbps, loop) { c ->
            scope.ensureActive()
            progress("Codificando a XMA", "Ajustando el peso a $kbps kbps (paso ${c / 3 + 1})", null)
        }
    }

    // ---------- crear AWC (modo seguro: mismas pistas que el AWC abierto) ----------

    class AwcCreatePart(val uri: Uri, val name: String)

    /** Plan del AWC nuevo: [parts] en el orden en que irán a las pistas del AWC abierto (null = la pista no cambia). */
    class AwcCreatePlan(val tracks: List<AwcTrack>, val parts: List<AwcCreatePart?>, val extra: List<AwcCreatePart>)

    var awcCreate by mutableStateOf<AwcCreatePlan?>(null)

    /** Orden «natural»: parte2 antes que parte10. */
    private fun naturalKey(s: String): String = Regex("\\d+").replace(s.lowercase()) { it.value.padStart(8, '0') }

    fun startAwcCreate(uris: List<Uri>) {
        val st = awcState ?: return
        if (uris.isEmpty()) return
        if (st.awc.isMultiChannel) { message = "Este AWC es una canción: usa «Cambiar la canción entera»."; return }
        val parts = uris.map { AwcCreatePart(it, ctx.contentResolver.displayName(it)) }.sortedBy { naturalKey(it.name) }
        val tracks = st.awc.tracks
        awcCreate = AwcCreatePlan(tracks, List(tracks.size) { parts.getOrNull(it) }, parts.drop(tracks.size))
    }

    fun cancelAwcCreate() { awcCreate = null }

    /** Crea el AWC con el orden confirmado y lo mete en el RPF en lugar del original. */
    fun buildAwcCreate(order: List<AwcCreatePart?>) {
        val plan = awcCreate ?: return
        awcCreate = null
        val st = awcState ?: return
        runTask("Creando el AWC") {
            val scope = coroutineContext
            val rw = AwcRewriter(st.tempFile.readBytes())
            var changed = 0
            for ((i, part) in order.withIndex()) {
                if (part == null) continue
                val t = plan.tracks[i]
                progress("Pista ${i + 1} de ${order.size}", part.name, i.toFloat() / order.size)
                val xma = if (part.name.endsWith(".xma", true)) {
                    val bytes = ctx.contentResolver.openInputStream(part.uri)?.use { it.readBytes() } ?: throw UserMessage("No se pudo leer ${part.name}")
                    try { com.libertyv.core.audio.XmaRiff.read(bytes) } catch (e: IllegalArgumentException) { throw UserMessage("${part.name}: ${e.message}") }
                } else {
                    // Otro audio (WAV, MP3, OGG…): se convierte a XMA con la frecuencia que tenía la pista.
                    val pcm = AudioFileDecoder.decode(ctx, part.uri) { scope.ensureActive() }
                    if (pcm.samples.isEmpty()) throw UserMessage("${part.name} no tiene audio")
                    // Misma frecuencia exacta que la pista original (el juego usa valores raros como 24015 Hz).
                    val rate = t.sampleRate.coerceIn(8000, 48000)
                    XmaEncoder.encodeForBitrate(PcmTools.resample(pcm.samples, pcm.sampleRate, rate), rate, 64, rw.isLoop(t.id)) { scope.ensureActive() }
                }
                rw.replaceTrack(t.id, xma)
                changed++
            }
            if (changed == 0) throw UserMessage("No elegiste ningún audio para las pistas.")
            val bytes = rw.build()
            // Comprobación: el AWC nuevo se vuelve a leer y debe tener las mismas pistas.
            val check = AwcFile(com.libertyv.core.io.ByteArraySource(bytes), st.platform)
            if (check.tracks.size != plan.tracks.size) throw UserMessage("El AWC creado no se pudo comprobar (salen ${check.tracks.size} pistas en vez de ${plan.tracks.size}).")
            if (st.editing) {
                showEdited(bytes, st)
                withContext(Dispatchers.Main) { message = "$changed de ${plan.tracks.size} pistas con tu audio. Falta «Guardar AWC…»." }
                return@runTask
            }
            val entry = st.entry ?: throw UserMessage("Este AWC está fuera de un RPF: ábrelo con «Editar AWC ya existente».")
            val a = current?.archive ?: throw UserMessage("El RPF se cerró antes de terminar")
            val dir = entry.parent ?: throw UserMessage("No se encuentra la carpeta del AWC")
            val out = File.createTempFile("awc_new", ".awc", importDir)
            out.writeBytes(bytes)
            withContext(Dispatchers.Main) {
                try {
                    a.putFile(dir, entry.name, FileSource(out), (entry as? RpfRegularFile)?.isCompressed)
                    closeAwc()
                    changed()
                    message = "AWC creado: $changed de ${plan.tracks.size} pistas con tu audio, en el orden que confirmaste. " +
                        "Las mismas pistas e ids que el original (modo seguro). Recuerda guardar el RPF y haz copia antes de probar en la consola."
                } catch (e: Exception) {
                    out.delete()
                    message = e.message
                }
            }
        }
    }

    /** Mete el audio ya en XMA dentro de la pista. */
    private suspend fun finishReplace(track: AwcTrack, xma: XmaStream, detail: String) {
        val st = awcState ?: throw UserMessage("El AWC se cerró antes de terminar")
        val rw = AwcRewriter(st.tempFile.readBytes())
        rw.replaceTrack(track.id, xma)
        commitAwc(st, rw.build(), "Pista ${st.names[track.id] ?: track.id} reemplazada: %.1f s, %s.".format(xma.playSamples.toDouble() / xma.sampleRate, detail))
    }

    /** Pone el AWC cambiado en su sitio: dentro del RPF, o en la edición abierta si es un AWC suelto. */
    private suspend fun commitAwc(st: AwcState, bytes: ByteArray, done: String) {
        val check = try { AwcFile(com.libertyv.core.io.ByteArraySource(bytes), st.platform) } catch (e: Exception) {
            throw UserMessage("El AWC nuevo no se pudo comprobar: ${e.message}. No se cambió nada.")
        }
        if (check.tracks.map { it.id }.toSet() != st.awc.tracks.map { it.id }.toSet()) throw UserMessage("El AWC nuevo no tiene las mismas pistas. No se cambió nada.")
        if (st.editing) {
            showEdited(bytes, st)
            withContext(Dispatchers.Main) { message = "$done\n\nPuedes escucharla y seguir cambiando. Cuando acabes, toca «Guardar AWC…»." }
            return
        }
        val a = current?.archive ?: throw UserMessage("El RPF se cerró antes de terminar")
        val entry = st.entry ?: throw UserMessage("Este AWC está fuera de un RPF: ábrelo con «Editar AWC ya existente».")
        val dir = entry.parent ?: throw UserMessage("No se encuentra la carpeta del AWC")
        val out = File.createTempFile("awc_new", ".awc", importDir)
        out.writeBytes(bytes)
        withContext(Dispatchers.Main) {
            try {
                val compress = (entry as? RpfRegularFile)?.isCompressed
                a.putFile(dir, entry.name, FileSource(out), compress)
                closeAwc()
                changed()
                val plan = a.inPlacePlan()
                val fast = if (plan.changes != null) "Cabe en el hueco original: al guardar solo se escribirá ese AWC (rápido, el resto del RPF no se toca).\n\n"
                else "No se podrá guardar en el sitio (${plan.reason}); al guardar se reescribirá el RPF entero.\n\n"
                message = "$done Recuerda guardar el RPF.\n\n" + fast + "Aviso: el audio se comprobó con el decodificador de FFmpeg, " +
                    "pero no con una consola real. Guarda siempre una copia antes de probarlo."
            } catch (e: Exception) {
                out.delete()
                message = e.message
            }
        }
    }

    // ---------- editar un AWC suelto o crearlo desde cero (sin RPF) ----------

    /** Deja [bytes] abierto en la ventana de edición, en lugar de [from] (o como AWC nuevo con [name]). */
    private suspend fun showEdited(bytes: ByteArray, from: AwcState?, name: String = from!!.name, names: Map<Int, String> = from?.names ?: emptyMap()) {
        val tmp = File.createTempFile("awc_edit", ".awc", ctx.cacheDir)
        val src = try {
            tmp.writeBytes(bytes)
            fileDataSource(tmp)
        } catch (e: Exception) { tmp.delete(); throw e }
        val awc = try { AwcFile(src, ConsolePlatform.XBOX360) } catch (e: Exception) {
            src.close(); tmp.delete()
            throw UserMessage("El AWC nuevo no se pudo comprobar: ${e.message}")
        }
        withContext(Dispatchers.Main) {
            closeAwc()
            awcState = AwcState(null, name, awc, ConsolePlatform.XBOX360, src, tmp, editing = true, dirty = true, names = names)
        }
    }

    /** Guarda el AWC que se está editando en el archivo elegido. */
    fun saveAwc(uri: Uri?) {
        val st = awcState ?: return
        if (uri == null) return
        runTask("Guardando el AWC") {
            val size = st.tempFile.length()
            val out = runCatching { ctx.contentResolver.openOutputStream(uri, "wt") }.getOrNull() ?: ctx.contentResolver.openOutputStream(uri)
            out?.use { o -> st.tempFile.inputStream().use { it.copyTo(o) } } ?: throw UserMessage("No se pudo escribir el archivo")
            // Se lee de vuelta: si no quedó igual, mejor saberlo ahora que en la consola.
            val same = ctx.contentResolver.openInputStream(uri)?.use { i -> sameContent(i.buffered(), st.tempFile.inputStream().buffered()) } ?: false
            if (!same) throw UserMessage("El archivo guardado no quedó igual (¿falta espacio?). Vuelve a guardarlo en otro sitio.")
            withContext(Dispatchers.Main) {
                if (awcState === st) {
                    awcState = AwcState(st.entry, st.name, st.awc, st.platform, st.source, st.tempFile, st.editing, dirty = false, names = st.names)
                }
                message = "AWC guardado (${formatSize(size)}) y comprobado.\n\nPara usarlo en el juego, reemplaza con él el AWC original dentro de su RPF."
            }
        }
    }

    private fun sameContent(a: java.io.InputStream, b: java.io.InputStream): Boolean = a.use { b.use {
        while (true) { val x = a.read(); if (x != b.read()) return false; if (x < 0) return true }
        @Suppress("UNREACHABLE_CODE") false
    } }

    /** Cierra la ventana del AWC; si hay cambios sin guardar, pregunta antes. */
    fun requestCloseAwc() {
        val st = awcState ?: return
        if (!st.dirty) { closeAwc(); return }
        confirm = ConfirmRequest("Cerrar sin guardar", "«${st.name}» tiene cambios sin guardar. Si lo cierras se pierden.", "Cerrar sin guardar") { closeAwc() }
    }

    /** Canción para la que se está eligiendo el audio: el canal, o -1 si es la canción entera. */
    var awcPendingSong: Int? = null

    /** Comprueba que la canción se puede cambiar y deja apuntado qué canal ([track] null = entera). */
    fun prepareSong(track: AwcTrack?): Boolean {
        val st = awcState ?: return false
        if (st.platform != ConsolePlatform.XBOX360) {
            message = "El reemplazo de audio solo está hecho para Xbox 360 (XMA)."
            return false
        }
        awcPendingSong = if (track == null) -1 else st.awc.tracks.indexOf(track)
        return true
    }

    private val codecThreads get() = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)

    /** Los canales de [pcm] para la canción: el suyo si lo hay; si el archivo es mono, el mismo para todos. */
    private fun songChannel(pcm: PcmShorts, k: Int, channels: Int, rate: Int, check: () -> Unit): AwcSong.Audio {
        val which = when {
            pcm.channels == 1 -> 0
            channels == 1 -> null                     // canción mono: la mezcla
            pcm.channels == 2 -> k % 2
            else -> k.takeIf { pcm.channels == channels } // 5.1 y similares: la mezcla en todos
        }
        return AwcSong.Audio(PcmTools.channel(pcm, which, rate, check))
    }

    private fun replaceSong(channel: Int, uri: Uri) {
        val st = awcState ?: return
        runTask("Cambiando la canción") {
            val scope = coroutineContext
            val check = { scope.ensureActive() }
            val t = try { AwcSong.Template(st.tempFile.readBytes()) } catch (e: IllegalArgumentException) { throw UserMessage(e.message ?: "No se pudo leer la canción") }
            val n = t.channelIds.size
            progress("Leyendo audio", ctx.contentResolver.displayName(uri), null)
            val pcm = AudioFileDecoder.decodeChannels(ctx, uri, check)
            if (pcm.frames == 0) throw UserMessage("El archivo no tiene audio.")
            progress("Ajustando la frecuencia", "${pcm.sampleRate} Hz → ${t.rate} Hz", null)
            val audio = List(n) { k ->
                if (channel < 0 || channel == k) songChannel(pcm, k, n, t.rate, check)
                else {
                    val track = st.awc.tracks.first { it.id == t.channelIds[k] }
                    val old = ShortArray(track.sampleCount.toInt())
                    var p = 0
                    AwcDecoding.decodeTrack(track, st.platform, NativeAudio.factory, { s, o, l -> s.copyInto(old, p, o, o + l); p += l }, check)
                    AwcSong.Audio(old)
                }
            }
            // Si solo cambia un canal, la canción dura lo mismo que antes.
            val length = if (channel < 0) audio.maxOf { it.size } else t.samples
            val res = AwcSong.rebuild(t, audio, length, threads = codecThreads) { b, all ->
                scope.ensureActive()
                progress("Armando la canción", "Bloque ${b + 1} de $all", b.toFloat() / all)
            }
            val what = if (channel < 0) "Canción cambiada" else "Canal ${channel + 1} cambiado"
            commitAwc(st, res.bytes, "$what: ${minutes(length.toDouble() / t.rate)}, ${formatSize(res.bytes.size.toLong())}.")
        }
    }

    private fun minutes(seconds: Double): String = "%d:%02d".format(seconds.toInt() / 60, seconds.toInt() % 60)

    /** Pregunta «¿canción o efectos?» abierta. */
    var awcNewAsk by mutableStateOf(false)

    class NewSong(val uri: Uri, val fileName: String)
    var newSong by mutableStateOf<NewSong?>(null)

    fun songPickedForNew(uri: Uri?) {
        if (uri != null) newSong = NewSong(uri, ctx.contentResolver.displayName(uri))
    }

    /** Nombre como los del juego: minúsculas, sin tildes y con guiones bajos. */
    fun gameName(file: String): String = java.text.Normalizer.normalize(file.substringBeforeLast('.').lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "audio" }

    fun createSong(nameIn: String) {
        val req = newSong ?: return
        newSong = null
        val name = nameIn.trim().lowercase().removeSuffix(".awc")
        runTask("Creando la canción") {
            val scope = coroutineContext
            val check = { scope.ensureActive() }
            progress("Leyendo audio", req.fileName, null)
            val pcm = AudioFileDecoder.decodeChannels(ctx, req.uri, check)
            if (pcm.frames == 0) throw UserMessage("El archivo no tiene audio.")
            progress("Ajustando la frecuencia", "${pcm.sampleRate} Hz → ${AwcSong.DEFAULT_RATE} Hz", null)
            val left = songChannel(pcm, 0, 2, AwcSong.DEFAULT_RATE, check)
            val right = songChannel(pcm, 1, 2, AwcSong.DEFAULT_RATE, check)
            val res = AwcSong.create(name, left, right, threads = codecThreads) { b, all ->
                scope.ensureActive()
                progress("Armando la canción", "Bloque ${b + 1} de $all", b.toFloat() / all)
            }
            val names = listOf("_left", "_right").associate { com.libertyv.core.audio.AwcStreamWriter.idOf(name + it) to name + it }
            showEdited(res.bytes, null, "$name.awc", names)
            withContext(Dispatchers.Main) {
                message = "Canción creada: ${minutes(res.samples.toDouble() / AwcSong.DEFAULT_RATE)}, ${formatSize(res.bytes.size.toLong())}.\n\n" +
                    "Escúchala si quieres y toca «Guardar AWC…»."
            }
        }
    }

    /** Una pista del AWC nuevo: el audio, su nombre en el juego y si se repite sin parar. */
    class NewTrack(val uri: Uri, val fileName: String, name: String) {
        var name by mutableStateOf(name)
        var loop by mutableStateOf(false)
    }

    /** Pistas del AWC de efectos que se está preparando; null = no se está creando ninguno. */
    var newTracks by mutableStateOf<List<NewTrack>?>(null)

    fun tracksPickedForNew(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val add = uris.map { u -> ctx.contentResolver.displayName(u).let { NewTrack(u, it, gameName(it)) } }.sortedBy { naturalKey(it.fileName) }
        newTracks = (newTracks ?: emptyList()) + add
    }

    fun createLoose(fileIn: String, rate: Int, kbps: Int) {
        val list = newTracks ?: return
        val ids = list.map { AwcBuilder.parseId(it.name) }
        val bad = ids.indexOf(null)
        if (bad >= 0) { message = "La pista ${bad + 1} (${list[bad].fileName}) no tiene un nombre válido."; return }
        val twin = ids.indices.firstOrNull { ids.indexOf(ids[it]) != it }
        if (twin != null) { message = "Hay dos pistas llamadas «${list[twin].name}». Cada una necesita un nombre distinto."; return }
        val file = fileIn.trim().lowercase().removeSuffix(".awc") + ".awc"
        runTask("Creando el AWC") {
            val scope = coroutineContext
            val tracks = list.mapIndexed { i, t ->
                progress("Pista ${i + 1} de ${list.size}", t.fileName, i.toFloat() / list.size)
                val xma = if (t.fileName.endsWith(".xma", true)) {
                    val bytes = ctx.contentResolver.openInputStream(t.uri)?.use { it.readBytes() } ?: throw UserMessage("No se pudo leer ${t.fileName}")
                    try { com.libertyv.core.audio.XmaRiff.read(bytes) } catch (e: IllegalArgumentException) { throw UserMessage("${t.fileName}: ${e.message}") }
                } else {
                    val pcm = AudioFileDecoder.decodeChannels(ctx, t.uri) { scope.ensureActive() }
                    if (pcm.frames == 0) throw UserMessage("${t.fileName} no tiene audio.")
                    val x = PcmTools.channel(pcm, null, rate) { scope.ensureActive() }
                    try {
                        XmaEncoder.encodeForBitrate(DoubleArray(x.size) { x[it].toDouble() }, rate, kbps, t.loop) { scope.ensureActive() }
                    } catch (e: IllegalArgumentException) { throw UserMessage("${t.fileName}: ${e.message}") }
                }
                AwcBuilder.Track(ids[i]!!, xma, t.loop)
            }
            val bytes = try { AwcBuilder.build(tracks) } catch (e: IllegalArgumentException) { throw UserMessage(e.message ?: "No se pudo crear el AWC") }
            showEdited(bytes, null, file, list.indices.associate { ids[it]!! to list[it].name.trim() })
            withContext(Dispatchers.Main) {
                newTracks = null
                message = "AWC creado con ${tracks.size} pista(s), ${formatSize(bytes.size.toLong())}.\n\nEscúchalas si quieres y toca «Guardar AWC…»."
            }
        }
    }

    // ---------- lista del contenido ----------

    var pendingListing: RpfDirectory? = null

    /** Escribe un .txt con la ruta, el tipo y el tamaño de todo lo que hay en la carpeta (pesa unos KB aunque el RPF pese GB). */
    fun writeListing(uri: Uri?) {
        val dir = pendingListing
        pendingListing = null
        if (uri == null || dir == null) return
        val title = current?.title ?: "RPF"
        runTask("Exportando la lista") {
            val files = dir.allFiles()
            val sb = StringBuilder()
            sb.append("# Lista de contenido de ").append(title).append(" · ").append(dir.path.ifEmpty { "/" }).append('\n')
            sb.append("# ").append(files.size).append(" archivos · ").append(formatSize(files.sumOf { it.size })).append('\n')
            sb.append("# ruta\ttamaño en bytes\ttipo\n")
            for (f in files) {
                val kind = when (f) {
                    is RpfResource -> "recurso"
                    else -> "archivo"
                }
                sb.append(f.path).append('\t').append(f.size).append('\t').append(kind).append('\n')
            }
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(sb.toString().toByteArray()) }
                ?: throw UserMessage("No se pudo escribir el archivo")
            withContext(Dispatchers.Main) {
                message = "Lista guardada: ${files.size} archivos. Mándamela: pesa unos KB aunque el RPF pese GB."
            }
        }
    }

    // ---------- convertir fuera del RPF ----------

    class ConvertRequest(val uri: Uri, val name: String)

    var convertAsk by mutableStateOf<ConvertRequest?>(null)
    private var convertPending: Triple<ConvertRequest, Int, Int>? = null

    fun audioPickedForConvert(uri: Uri?) {
        if (uri != null) convertAsk = ConvertRequest(uri, ctx.contentResolver.displayName(uri))
    }

    fun cancelConvert() { convertAsk = null }

    /** El usuario eligió peso y frecuencia: falta que elija dónde guardar el .xma. */
    fun confirmConvert(kbps: Int, rate: Int): String? {
        val r = convertAsk ?: return null
        convertAsk = null
        convertPending = Triple(r, kbps, rate)
        return r.name.substringBeforeLast('.') + ".xma"
    }

    fun convertAudioToXma(out: Uri?) {
        val (req, kbps, rate) = convertPending ?: return
        convertPending = null
        if (out == null) return
        runTask("Convirtiendo audio") {
            val scope = coroutineContext
            progress("Leyendo audio", req.name, null)
            val pcm = AudioFileDecoder.decode(ctx, req.uri) { scope.ensureActive() }
            if (pcm.samples.isEmpty()) throw UserMessage("El archivo no tiene audio.")
            val xma = encodeWithProgress(pcm.samples, pcm.sampleRate, rate, kbps, scope)
            val bytes = com.libertyv.core.audio.XmaRiff.wrap(xma)
            ctx.contentResolver.openOutputStream(out)?.use { it.write(bytes) } ?: throw UserMessage("No se pudo escribir el archivo")
            withContext(Dispatchers.Main) {
                message = "Listo: %.1f s, %d Hz, %.0f kbps (%s).\n\nEs un XMA2 mono dentro de un archivo .xma, el formato de audio de la Xbox 360.".format(
                    xma.frames * 512.0 / rate, rate, xma.kbps, formatSize(bytes.size.toLong()),
                )
            }
        }
    }

    /** Abre un .awc suelto (fuera de un RPF) para escucharlo y exportarlo a WAV. */
    fun openAwcFile(uri: Uri?, editing: Boolean = false) {
        if (uri == null) return
        runTask("Abriendo audio") {
            val name = ctx.contentResolver.displayName(uri)
            val tmp = File(ctx.cacheDir, "audio.awc")
            withContext(Dispatchers.Main) { closeAwc() }
            ctx.contentResolver.openInputStream(uri)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                ?: throw UserMessage("No se pudo leer el archivo")
            val head = ByteArray(4)
            tmp.inputStream().use { it.read(head) }
            val platform = if (String(head, Charsets.ISO_8859_1) == "TADA") ConsolePlatform.XBOX360 else ConsolePlatform.PS3
            if (editing && platform != ConsolePlatform.XBOX360) throw UserMessage("Ese AWC no es de Xbox 360: solo se puede escuchar, con «AWC suelto → WAV».")
            val src = fileDataSource(tmp)
            try {
                val awc = AwcFile(src, platform)
                withContext(Dispatchers.Main) { awcState = AwcState(null, name, awc, platform, src, tmp, editing = editing) }
            } catch (e: Throwable) {
                src.close()
                throw UserMessage("No se pudo leer el AWC: ${e.message}")
            }
        }
    }

    // ---------- sonidos de Forza (.fsb) ----------

    var forza by mutableStateOf<ForzaState?>(null)
    var playingFsb by mutableStateOf<Int?>(null)

    fun openFsb(uri: Uri?) {
        if (uri == null) return
        runTask("Leyendo el banco de sonidos") {
            val name = ctx.contentResolver.displayName(uri)
            val tmp = File(ctx.cacheDir, "forza.fsb")
            withContext(Dispatchers.Main) { closeForza() }
            ctx.contentResolver.openInputStream(uri)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                ?: throw UserMessage("No se pudo leer el archivo")
            val src = fileDataSource(tmp)
            val fsb = try { FsbFile(src) } catch (e: Exception) { src.close(); throw UserMessage(e.message ?: "No se pudo leer el FSB") }
            withContext(Dispatchers.Main) { forza = ForzaState(name, fsb, src, tmp) }
        }
    }

    fun closeForza() {
        stopAudio()
        forza?.let { runCatching { it.source.close() }; it.tempFile.delete() }
        forza = null
    }

    private fun fsbSampleToWav(st: ForzaState, s: FsbSample, out: java.io.OutputStream, title: String) {
        val total = s.sampleCount * 2
        var written = 0L
        val counting = object : java.io.FilterOutputStream(out) {
            override fun write(b: ByteArray, off: Int, len: Int) {
                out.write(b, off, len)
                written += len
                progress(title, s.name, if (total > 0) written.toFloat() / total else null)
            }
        }
        WavWriter.writeTrack(s.asTrack(st.source), ConsolePlatform.XBOX360, NativeAudio.factory, counting)
        counting.flush()
    }

    fun playFsb(s: FsbSample) {
        val st = forza ?: return
        stopAudio()
        runTask("Decodificando audio") {
            val wav = File(ctx.cacheDir, "play.wav")
            BufferedOutputStream(wav.outputStream(), 256 * 1024).use { fsbSampleToWav(st, s, it, "Decodificando audio") }
            withContext(Dispatchers.Main) {
                val mp = MediaPlayer()
                mp.setDataSource(wav.absolutePath)
                mp.isLooping = s.loopEnd > s.loopStart && s.loopStart == 0L // los bucles de Forza se oyen en bucle
                mp.setOnCompletionListener { stopAudio() }
                mp.prepare()
                mp.start()
                player = mp
                playingFsb = s.index
            }
        }
    }

    fun exportFsbToFolder(treeUri: Uri) {
        val st = forza ?: return
        runTask("Exportando WAV") {
            val target = DocumentTreeTarget(ctx, treeUri)
            val ok = st.fsb.samples.filter { it.usable }
            for (s in ok) {
                val name = "${s.name}.wav"
                BufferedOutputStream(target.create(name), 256 * 1024).use { fsbSampleToWav(st, s, it, "Exportando $name") }
            }
            withContext(Dispatchers.Main) { message = "Exportados ${ok.size} sonidos WAV." }
        }
    }

    fun closeAwc() {
        stopAudio()
        awcState?.let {
            runCatching { it.source.close() }
            it.tempFile.delete()
        }
        awcState = null
    }

    private suspend fun decodeToWav(st: AwcState, track: AwcTrack, out: java.io.OutputStream, title: String) {
        val scope = coroutineContext
        var written = 0L
        val total = track.sampleCount * 2
        val counting = object : java.io.FilterOutputStream(out) {
            override fun write(b: ByteArray, off: Int, len: Int) {
                out.write(b, off, len)
                written += len
                progress(title, "Pista ${track.id}", if (total > 0) written.toFloat() / total else null)
            }
        }
        WavWriter.writeTrack(track, st.platform, NativeAudio.factory, counting) { scope.ensureActive() }
        counting.flush()
    }

    fun playTrack(track: AwcTrack) {
        val st = awcState ?: return
        stopAudio()
        runTask("Decodificando audio") {
            val wav = File(ctx.cacheDir, "play.wav")
            BufferedOutputStream(wav.outputStream(), 256 * 1024).use { decodeToWav(st, track, it, "Decodificando audio") }
            withContext(Dispatchers.Main) {
                val mp = MediaPlayer()
                mp.setDataSource(wav.absolutePath)
                mp.setOnCompletionListener { stopAudio() }
                mp.prepare()
                mp.start()
                player = mp
                playingTrack = track.id
            }
        }
    }

    fun stopAudio() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
        playingTrack = null
        playingFsb = null
    }

    fun exportAwcToFolder(treeUri: Uri) {
        val st = awcState ?: return
        runTask("Exportando WAV") {
            val target = DocumentTreeTarget(ctx, treeUri)
            for (t in st.awc.tracks) {
                val name = "${st.name}.${t.id}.wav"
                BufferedOutputStream(target.create(name), 256 * 1024).use { decodeToWav(st, t, it, "Exportando $name") }
            }
            withContext(Dispatchers.Main) { message = "Exportadas ${st.awc.tracks.size} pistas WAV." }
        }
    }

    override fun onCleared() {
        closeForza()
        closeAwc()
        closeAllNow()
        super.onCleared()
    }
}

fun formatSize(bytes: Long): String = when {
    bytes < 0 -> "—"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
    else -> "%.2f GB".format(bytes / (1024.0 * 1024 * 1024))
}

private fun looksLikeText(b: ByteArray): Boolean {
    if (b.isEmpty()) return true
    val sample = b.size.coerceAtMost(4096)
    var bad = 0
    for (i in 0 until sample) {
        val c = b[i].toInt() and 0xFF
        if (c == 0) return false
        if (c < 9 || (c in 14..31)) bad++
    }
    return bad * 20 < sample
}

private fun hexDump(b: ByteArray, max: Int): String {
    val sb = StringBuilder()
    val n = minOf(b.size, max)
    var i = 0
    while (i < n) {
        sb.append("%08X  ".format(i))
        for (j in 0 until 16) {
            if (i + j < n) sb.append("%02X ".format(b[i + j])) else sb.append("   ")
        }
        sb.append(' ')
        for (j in 0 until 16) {
            if (i + j >= n) break
            val c = b[i + j].toInt() and 0xFF
            sb.append(if (c in 32..126) c.toChar() else '.')
        }
        sb.append('\n')
        i += 16
    }
    return sb.toString()
}
