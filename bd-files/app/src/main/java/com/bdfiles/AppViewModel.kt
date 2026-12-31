package com.bdfiles

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bdfiles.covers.CoverSlot
import com.bdfiles.covers.FreestyleGame
import com.bdfiles.covers.FreestyleLibrary
import com.bdfiles.covers.Fsda
import com.bdfiles.covers.Picture
import com.bdfiles.covers.PictureFile
import com.bdfiles.core.AndroidDataSafSource
import com.bdfiles.core.Archives
import com.bdfiles.core.CancelledException
import com.bdfiles.core.Conflict
import com.bdfiles.core.CopyJournal
import com.bdfiles.core.FileItem
import com.bdfiles.core.FileOperations
import com.bdfiles.core.AppInfos
import com.bdfiles.core.ArchiveSource
import com.bdfiles.core.FileSorting
import com.bdfiles.core.FallbackSource
import com.bdfiles.core.FileSource
import com.bdfiles.core.copyWithProgress
import com.bdfiles.core.LocalSource
import com.bdfiles.core.OpProgress
import com.bdfiles.core.OpResult
import com.bdfiles.core.ShizukuBridge
import com.bdfiles.core.SafSource
import com.bdfiles.core.ShizukuSource
import com.bdfiles.core.GtaSave
import com.bdfiles.core.StfsOps
import com.bdfiles.core.StfsPackage
import com.bdfiles.core.StorageVolumes
import com.bdfiles.core.UserError
import com.bdfiles.core.joinPath
import com.bdfiles.core.nameOf
import com.bdfiles.core.parentOf
import com.bdfiles.core.formatSize
import com.bdfiles.core.uniqueName
import com.bdfiles.data.Prefs
import com.bdfiles.data.Shortcut
import com.bdfiles.net.FtpServerConfig
import com.bdfiles.net.FtpSource
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

/** Una pestaña abierta. */
class Tab(sourceId: String, path: String, title: String, atHome: Boolean = true) {
    var sourceId by mutableStateOf(sourceId)
    var path by mutableStateOf(path)
    var title by mutableStateOf(title)
    /** true si esta pestaña está en la pantalla de inicio en vez de en una carpeta. */
    var atHome by mutableStateOf(atHome)
    var items = mutableStateListOf<FileItem>()
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    /** Posición de la lista al volver de una subcarpeta. */
    val scrollMemory = HashMap<String, Int>()
}

/** Lo que se ha copiado o cortado. [label] es lo que sale en la lista de tareas. */
class Clipboard(val sourceId: String, val items: List<FileItem>, val isMove: Boolean, val label: String = "") {
    /** true mientras se está pegando (un «mover» no se puede pegar dos veces a la vez). */
    var running by mutableStateOf(false)
}

enum class TaskState { QUEUED, RUNNING, DONE, FAILED, CANCELLED }

/** Una tarea (copiar, mover, borrar, extraer…). Puede ir en primer plano, con su ventana, o en segundo plano. */
class BgTask(val id: Int, val title: String) {
    val progress = MutableStateFlow<OpProgress?>(null)
    var state by mutableStateOf(TaskState.QUEUED)
    /** Cómo terminó: «Terminada», «Cancelada» o el error. */
    var outcome by mutableStateOf("")
    /** true si terminó, pero algún archivo no pasó. */
    var failedParts by mutableStateOf(false)
    /** true desde que se mandó a segundo plano. */
    var background by mutableStateOf(false)
    /** Se le dio a cancelar: la ventana lo dice mientras termina de parar. */
    var cancelled by mutableStateOf(false)
    var job: Job? = null
    val active: Boolean get() = state == TaskState.QUEUED || state == TaskState.RUNNING
}

/** Pantallas aparte del explorador. */
enum class Screen { HOME, BROWSER, SHORTCUTS, CLOUD, SETTINGS, APP_PERMISSIONS, FOLDER_ACCESS, USB_TOOLS, COVERS }

class ConfirmRequest(
    val title: String,
    val text: String,
    val confirmLabel: String,
    val danger: Boolean = false,
    val cancelLabel: String = "Cancelar",
    val onConfirm: () -> Unit,
)

/** Datos del diálogo de borrado: cancelar / papelera / borrar definitivamente. */
class DeleteRequest(val items: List<FileItem>, val canUseTrash: Boolean)

class NameRequest(
    val title: String,
    val initial: String,
    val confirmLabel: String,
    val hint: String = "",
    val onConfirm: (String) -> Unit,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext
    val prefs = Prefs(ctx)

    // ---------------------------------------------------------- orígenes

    // Los orígenes, las tareas y sus turnos son de la app entera, no de esta pantalla: así una copia sigue aunque la
    // cierres, y al volver a abrirla la encuentras en marcha. Ver TaskHub.
    private val sources get() = TaskHub.sources

    val internalRoot: String = Environment.getExternalStorageDirectory().absolutePath

    var volumes by mutableStateOf(emptyList<StorageVolumes.Volume>())
        private set

    /** Volumen que está esperando a que el usuario conceda el permiso. */
    var pendingVolume: StorageVolumes.Volume? = null

    fun source(id: String): FileSource = sources.getOrPut(id) {
        when {
            id == "local" -> FallbackSource(
                LocalSource("local", "Almacenamiento interno", internalRoot),
            ) { shizukuHelper() ?: androidDataSaf }
            id == "shizuku" -> ShizukuSource()
            id.startsWith("vol:") -> {
                val path = id.removePrefix("vol:")
                val v = volumes.firstOrNull { it.path == path }
                FallbackSource(LocalSource(id, v?.title ?: nameOf(path), path)) { shizukuHelper() ?: androidDataSaf }
            }
            id.startsWith("saf:") -> {
                val uri = Uri.parse(id.removePrefix("saf:"))
                val vol = volumes.firstOrNull { prefs.grantedVolumes[it.key] == uri.toString() }
                SafSource(ctx, uri, vol?.title ?: StorageVolumes.titleFromUri(uri), id)
            }
            id.startsWith("ftp:") -> {
                val name = id.removePrefix("ftp:")
                val cfg = prefs.servers.firstOrNull { it.name == name }
                    ?: throw UserError("No está guardado el servidor “$name”")
                FtpSource(cfg, java.io.File(ctx.filesDir, "sumas_consola"))
            }
            id == com.bdfiles.usb.FatxSource.ID ->
                throw UserError("Vuelve a abrir el disco de la Xbox 360 desde «Memorias USB»")
            id.startsWith("arc:") -> {
                val file = File(id.removePrefix("arc:"))
                if (!file.isFile) throw UserError("Ya no existe “${file.name}”")
                ArchiveSource(file, arcOrigins[id] ?: "local")
            }
            else -> LocalSource("local", "Almacenamiento interno", internalRoot)
        }
    }

    /** De qué origen es cada comprimido abierto como carpeta (para volver y para extraer al lado). */
    private val arcOrigins = HashMap<String, String>()

    /** Abre un comprimido o paquete como si fuera una carpeta. */
    fun openArchiveFolder(item: FileItem) {
        val file = File(item.path)
        val id = ArchiveSource.idFor(file)
        arcOrigins[id] = item.sourceId
        sources.remove(id)?.let { runCatching { it.close() } }
        navigate("/", id)
    }

    private fun isLocalFile(item: FileItem) =
        !item.isDir && (item.sourceId == "local" || item.sourceId.startsWith("vol:"))

    /** Comprimido conocido (zip, rar, 7z, tar…): se abre directamente como carpeta. */
    private fun isArchiveFile(item: FileItem) = isLocalFile(item) && Archives.isArchive(item.name)

    /** Paquete de Xbox 360 entero (juego instalado, TU, DLC…): antes de abrirlo sale un menú. */
    private fun isPackageFile(item: FileItem) =
        isLocalFile(item) && !Archives.isArchive(item.name) && item.size >= 0xB000 &&
            item.extension in setOf("", "bin", "stfs", "pirs", "live", "con") &&
            StfsPackage.isCompletePackage(File(item.path))

    /** Saca lo seleccionado de dentro del comprimido a la carpeta donde está el comprimido. */
    fun extractSelection() {
        val tab = activeTab ?: return
        val arc = source(tab.sourceId) as? ArchiveSource ?: return
        extractItemsTo(selected.toList(), arc, arc.originSourceId, parentOf(arc.archiveFile.absolutePath) ?: "/")
    }

    // ---------------------------------------------------------- elegir carpeta (a pantalla completa)

    /**
     * Se está eligiendo una carpeta: el explorador es el de siempre, entero, con la barra de «Guardar aquí» abajo.
     * [onPick] devuelve false si no se pudo y hay que seguir eligiendo.
     */
    class FolderPick(
        val title: String,
        val confirmLabel: String = "Guardar aquí",
        val onCancel: () -> Unit = {},
        /** Solo cuando otra app pide una carpeta: también vale la que dé el selector de Android. */
        val onAndroidTree: ((Uri) -> Unit)? = null,
        val onPick: (sourceId: String, path: String) -> Boolean,
    )

    var folderPick by mutableStateOf<FolderPick?>(null)
        private set

    /** Cambia cada vez que se empieza a elegir: así la lista empieza arriba y la de antes guarda su posición. */
    var folderPickCount by mutableIntStateOf(0)
        private set

    /** Dónde estaba todo antes de ponerse a elegir. Las pestañas son las mismas de antes, sin tocar. */
    private class BeforePick(
        val tabs: List<Tab>, val index: Int, val screen: Screen, val selected: List<FileItem>,
        val searching: Boolean, val query: String, val results: List<FileItem>,
    )
    private var beforePick: BeforePick? = null

    fun startFolderPick(pick: FolderPick) {
        if (beforePick == null) {
            beforePick = BeforePick(
                tabs.toList(), activeTabIndex, screen, selected.toList(), searching, searchQuery, searchResults.toList(),
            )
            // Se pasea por copias de las pestañas: al terminar vuelven las de verdad como estaban.
            val copies = tabs.map { Tab(it.sourceId, it.path, it.title, it.atHome) }
            tabs.clear()
            tabs.addAll(copies)
            activeTab?.atHome = true
            selected.clear()
            clearSearch()
            screen = Screen.HOME
            folderPickCount++
        }
        folderPick = pick
    }

    /** Vuelve a donde se estaba, con lo que había marcado. */
    private fun endFolderPick() {
        val b = beforePick ?: return
        beforePick = null
        folderPick = null
        clearSearch()
        tabs.clear()
        tabs.addAll(b.tabs)
        activeTabIndex = b.index.coerceIn(0, tabs.lastIndex)
        selected.clear()
        selected.addAll(b.selected)
        searching = b.searching
        searchQuery = b.query
        searchResults.addAll(b.results)
        screen = b.screen
    }

    fun cancelFolderPick() {
        val pick = folderPick ?: return
        endFolderPick()
        pick.onCancel()
    }

    /** Por qué no se puede guardar en lo que se está viendo, o null si sí se puede. */
    fun folderPickProblem(): String? {
        val tab = activeTab
        return when {
            !hasAllFilesAccess() -> "Falta el permiso «Acceso a todos los archivos» de BD Files"
            screen != Screen.BROWSER || tab == null || tab.atHome -> "Entra en la carpeta que quieras"
            tab.sourceId != "local" && !tab.sourceId.startsWith("vol:") -> "Aquí no se puede: elige una carpeta del móvil o de una memoria"
            tab.error != null -> "Esta carpeta no se puede abrir"
            else -> null
        }
    }

    fun acceptFolderPick() {
        val pick = folderPick ?: return
        val tab = activeTab ?: return
        if (folderPickProblem() != null) return
        val before = beforePick
        val sid = tab.sourceId
        val dest = tab.path
        val copies = tabs.toList()
        val index = activeTabIndex
        endFolderPick()
        if (pick.onPick(sid, dest)) return
        // No se pudo: se sigue eligiendo en la misma carpeta.
        beforePick = before
        folderPick = pick
        tabs.clear()
        tabs.addAll(copies)
        activeTabIndex = index
        selected.clear()
        clearSearch()
        screen = Screen.BROWSER
    }

    fun askExtractDestination(title: String, onPick: (sourceId: String, path: String) -> Unit) {
        startFolderPick(FolderPick(title) { sid, path -> onPick(sid, path); true })
    }

    /** Dentro de un comprimido: elegir carpeta y sacar lo seleccionado allí. */
    fun extractSelectionToChosen() {
        val tab = activeTab ?: return
        val arc = source(tab.sourceId) as? ArchiveSource ?: return
        val items = selected.toList()
        if (items.isEmpty()) return
        askExtractDestination("Extraer ${items.size} elemento${if (items.size == 1) "" else "s"} en…") { sid, dest ->
            extractItemsTo(items, arc, sid, dest)
        }
    }

    /** Dentro de un comprimido o paquete: elegir carpeta y sacar todo el contenido allí. */
    fun extractAllToChosen() {
        val tab = activeTab ?: return
        val arc = source(tab.sourceId) as? ArchiveSource ?: return
        askExtractDestination("Extraer todo “${arc.archiveFile.name}” en…") { sid, dest ->
            runTask("Extraer todo “${arc.archiveFile.name}”", lockOn = listOf(tab.sourceId, sid)) {
                val items = arc.list(arc.rootPath)
                val r = operations().copy(
                    from = arc, items = items, to = source(sid), destDir = dest, move = false, conflict = Conflict.KEEP_BOTH,
                )
                withContext(Dispatchers.Main + NonCancellable) {
                    clearSelection()
                    result = OpResult("Extraído", "Todo el contenido se sacó a “${nameOf(dest)}”.", r.errors)
                }
            }
        }
    }

    private fun extractItemsTo(items: List<FileItem>, arc: ArchiveSource, destSourceId: String, dest: String) {
        if (items.isEmpty()) return
        runTask("Extraer de “${arc.archiveFile.name}”", lockOn = listOf(activeTab?.sourceId, destSourceId)) {
            val r = operations().copy(
                from = arc,
                items = items,
                to = source(destSourceId),
                destDir = dest,
                move = false,
                conflict = Conflict.KEEP_BOTH,
            )
            withContext(Dispatchers.Main + NonCancellable) {
                clearSelection()
                result = OpResult(
                    "Extraído",
                    "Lo seleccionado se sacó a la carpeta “${nameOf(dest)}”.",
                    r.errors,
                )
            }
        }
    }

    /** Desde la hoja del comprimido o paquete: elegir carpeta y extraer todo o solo lo marcado. */
    fun extractSheetToChosen(item: FileItem, only: Set<String>?) {
        askExtractDestination(if (only == null) "Extraer todo en…" else "Extraer lo marcado en…") { _, dest ->
            val folder = File(dest)
            val stfs = archiveIsStfs
            closeArchive()
            runTask("Extraer “${item.name}”") {
                val r = if (stfs) {
                    StfsOps.extract(File(item.path), folder, only, report = { setProgress(it) }, isCancelled = { cancelRequested })
                } else {
                    Archives.extract(File(item.path), folder, only, report = { setProgress(it) }, isCancelled = { cancelRequested })
                }
                withContext(Dispatchers.Main + NonCancellable) { result = r; reload() }
            }
        }
    }

    // ---------------------------------------------------------- estado general

    var screen by mutableStateOf(Screen.HOME)
    val tabs = mutableStateListOf<Tab>()
    var activeTabIndex by mutableIntStateOf(0)
        private set

    val activeTab: Tab? get() = tabs.getOrNull(activeTabIndex)

    val selected = mutableStateListOf<FileItem>()
    var clipboard by mutableStateOf<Clipboard?>(null)
    var searchQuery by mutableStateOf("")
    var searching by mutableStateOf(false)
    var searchResults = mutableStateListOf<FileItem>()
    var searchRunning by mutableStateOf(false)
        private set

    var message by mutableStateOf<String?>(null)
    var confirm by mutableStateOf<ConfirmRequest?>(null)
    var deleteRequest by mutableStateOf<DeleteRequest?>(null)
    var nameRequest by mutableStateOf<NameRequest?>(null)
    var infoItem by mutableStateOf<FileItem?>(null)
    var viewer by mutableStateOf<com.bdfiles.ui.ViewerState?>(null)
    var itemMenu by mutableStateOf<FileItem?>(null)
    /** Comprimido sobre el que se ha tocado: enseña el menú (ver, extraer, comprobar). */
    var archiveMenu by mutableStateOf<FileItem?>(null)

    // ---------------------------------------------------------- modo "elegir archivo" para otras apps

    /** true cuando otra app nos ha pedido un archivo (selector de archivos). */
    var pickMode by mutableStateOf(false)
    var pickHandler: ((File) -> Unit)? = null
    /** La app que pide permite varios archivos (EXTRA_ALLOW_MULTIPLE): sale el botón azul «Aceptar». */
    var pickMultiple by mutableStateOf(false)
    var pickManyHandler: ((List<File>) -> Unit)? = null
    var pickCancel: (() -> Unit)? = null

    /** Paquete de Xbox 360 sobre el que se ha tocado: y lo que se sabe de él. */
    var stfsMenu by mutableStateOf<FileItem?>(null)
    var stfsInfo by mutableStateOf<StfsInfo?>(null)
    /** true si la lista de «Ver» es de un paquete de Xbox 360 y no de un comprimido. */
    var archiveIsStfs by mutableStateOf(false)

    class StfsInfo(val game: String, val title: String, val type: String, val blocks: Int, val canRewrite: Boolean, val files: Int, val isGtaSave: Boolean = false, val isConsoleOwned: Boolean = false)

    /** Una partida de GTA V abierta para editarla, tal como está en el archivo. */
    class SaveEditor(
        val item: FileItem,
        val key: ByteArray,
        val title: String,
        val owner: String,
        /** El perfil que se propone: el de la carpeta donde está la partida o el último que se usó. */
        val suggestedOwner: String?,
        val money: List<Long>,
        val skills: List<List<Pair<String, Int>>>,
        val copies: List<Pair<File, String>>,
    )

    var saveEditor by mutableStateOf<SaveEditor?>(null)

    /** Archivo pesado sobre el que se ha tocado: enseña ver, dividir, etc. */
    var bigFileMenu by mutableStateOf<FileItem?>(null)
    var archiveToBrowse by mutableStateOf<FileItem?>(null)
    var archiveEntries by mutableStateOf<List<com.bdfiles.core.ArchiveEntry>?>(null)
    var archiveError by mutableStateOf<String?>(null)
    var result by mutableStateOf<OpResult?>(null)

    /** Refresco de la interfaz cuando cambian favoritos o anclados. */
    var uiRevision by mutableIntStateOf(0)
        private set


    var shizukuReady by mutableStateOf(false)
        private set

    init {
        volumes = runCatching { StorageVolumes.list(ctx) }.getOrDefault(emptyList())
        restoreTabs()
        refreshShizuku()
        joinHub()
    }

    /** Lo que hay que hacer para abrir un almacenamiento. */
    sealed class VolumeAction {
        class Open(val sourceId: String, val path: String) : VolumeAction()
        class AskPermission(val volume: StorageVolumes.Volume) : VolumeAction()
    }

    fun refreshVolumes() {
        volumes = runCatching { StorageVolumes.list(ctx) }.getOrDefault(emptyList())
        bump()
    }

    /** Dice si un almacenamiento se puede abrir ya o hay que pedir permiso antes. */
    fun volumeAction(v: StorageVolumes.Volume): VolumeAction {
        // Lo primero, la ruta normal: es más rápida y es lo que funciona en la
        // mayoría de móviles cuando la app tiene permiso de todos los archivos.
        val path = v.path
        if (path != null) {
            val sourceId = if (path == internalRoot) "local" else "vol:$path"
            return VolumeAction.Open(sourceId, path)
        }
        // Si no hay ruta, se usa el acceso que haya dado el usuario.
        val granted = prefs.grantedVolumes[v.key]
        if (granted != null && hasUriPermission(granted)) {
            return VolumeAction.Open("saf:$granted", "/")
        }
        return VolumeAction.AskPermission(v)
    }

    fun openVolume(v: StorageVolumes.Volume, onNeedPermission: (StorageVolumes.Volume) -> Unit) {
        when (val a = volumeAction(v)) {
            is VolumeAction.Open -> navigate(a.path, a.sourceId)
            is VolumeAction.AskPermission -> onNeedPermission(a.volume)
        }
    }

    private fun hasUriPermission(uri: String): Boolean =
        ctx.contentResolver.persistedUriPermissions.any {
            it.uri.toString() == uri && it.isReadPermission
        }

    /** Guarda el acceso que acaba de conceder el usuario y entra en el almacenamiento. */
    fun onVolumeAccessGranted(uri: Uri, volumeKey: String?) {
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }.onFailure {
            message = "Android no dejó guardar el permiso: ${it.message}"
            return
        }
        val key = volumeKey ?: StorageVolumes.titleFromUri(uri)
        prefs.grantVolume(key, uri.toString())
        refreshVolumes()
        sources.remove("saf:$uri")?.let { runCatching { it.close() } }
        navigate("/", "saf:$uri")
        message = "Acceso concedido. Ya puedes entrar y copiar archivos."
    }

    fun forgetVolume(key: String) {
        val uri = prefs.grantedVolumes[key]
        prefs.forgetVolume(key)
        if (uri != null) sources.remove("saf:$uri")?.let { runCatching { it.close() } }
        refreshVolumes()
    }

    /** Pasa a la pestaña anterior o siguiente, dando la vuelta al llegar al final. */
    fun nextTab() {
        if (tabs.size <= 1) return
        selectTab((activeTabIndex + 1) % tabs.size)
    }

    fun prevTab() {
        if (tabs.size <= 1) return
        selectTab((activeTabIndex - 1 + tabs.size) % tabs.size)
    }

    fun refreshShizuku() {
        val was = shizukuReady
        shizukuReady = ShizukuBridge.isReady
        if (was != shizukuReady) {
            // Al encender o apagar Shizuku cambia a qué se puede entrar.
            sharedShizuku = if (shizukuReady) ShizukuSource() else null
            bump()
        }
    }

    /** El acceso por Shizuku, solo si está listo. */
    private var sharedShizuku: ShizukuSource? = null

    /** Entrada a Android/data y Android/obb con permisos de carpeta, para cuando Shizuku no está activo (null si no hay permisos). */
    private val androidDataSafSource by lazy { AndroidDataSafSource(ctx, internalRoot) }
    private val androidDataSaf: FileSource? get() = androidDataSafSource.takeIf { it.hasAnyGrant() }

    private fun shizukuHelper(): ShizukuSource? {
        if (!ShizukuBridge.isReady) return null
        return sharedShizuku ?: ShizukuSource().also { sharedShizuku = it }
    }

    /** Comprueba Shizuku y devuelve un informe para enseñárselo al usuario. */
    fun shizukuSelfTest(onDone: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val text = runCatching { ShizukuSource().selfTest() }
                .getOrElse { "No se pudo comprobar: ${it.message}" }
            withContext(Dispatchers.Main) { onDone(text) }
        }
    }

    private fun bump() {
        uiRevision++
    }

    // ---------------------------------------------------------- pestañas

    private fun restoreTabs() {
        val saved = prefs.openTabs
        val count = if (prefs.tabsEnabled) prefs.maxTabs else 1
        for (k in 0 until count) {
            val (sid, path) = saved.getOrNull(k) ?: ("local" to internalRoot)
            val ok = sid == "local" || sid.startsWith("vol:") || sid == "shizuku"
            tabs.add(
                if (ok) Tab(sid, path, nameOf(path)) else Tab("local", internalRoot, "Inicio"),
            )
        }
        activeTabIndex = 0
        reload()
    }

    private fun saveTabs() {
        if (beforePick != null) return  // eligiendo carpeta: lo que se pasea no se recuerda
        // Los comprimidos abiertos como carpeta se guardan como la carpeta donde están.
        prefs.openTabs = tabs.map {
            if (it.sourceId.startsWith("arc:")) {
                val file = File(it.sourceId.removePrefix("arc:"))
                (arcOrigins[it.sourceId] ?: "local") to (file.parent ?: "/")
            } else {
                it.sourceId to it.path
            }
        }
    }

    /** Ajusta cuántas pestañas hay, sin perder las que ya estaban. */
    fun applyTabCount(count: Int) {
        val n = count.coerceIn(1, Prefs.MAX_TABS_LIMIT)
        while (tabs.size > n) tabs.removeAt(tabs.lastIndex)
        while (tabs.size < n) tabs.add(Tab("local", internalRoot, "Inicio"))
        if (activeTabIndex >= tabs.size) activeTabIndex = tabs.lastIndex
        prefs.maxTabs = n
        saveTabs()
        bump()
    }

    /** Texto que se enseña en la pestaña: dónde está. */
    fun tabLabel(tab: Tab): String = when {
        tab.atHome -> "Inicio"
        tab.path.trimEnd('/') == runCatching { source(tab.sourceId).rootPath }.getOrNull()?.trimEnd('/') ->
            runCatching { source(tab.sourceId).title }.getOrDefault("Carpeta")
        else -> nameOf(tab.path)
    }

    fun selectTab(index: Int) {
        if (index !in tabs.indices) return
        activeTabIndex = index
        selected.clear()
        clearSearch()
        val tab = tabs[index]
        screen = if (tab.atHome) Screen.HOME else Screen.BROWSER
        if (!tab.atHome) reload()
    }

    /** Abre algo en la primera pestaña que esté en el inicio, o en la siguiente. */
    fun newTab(sourceId: String = "local", path: String = internalRoot) {
        val free = tabs.indexOfFirst { it.atHome && it !== activeTab }
        val index = when {
            free >= 0 -> free
            tabs.size < prefs.maxTabs -> {
                tabs.add(Tab("local", internalRoot, "Inicio"))
                prefs.maxTabs = tabs.size
                tabs.lastIndex
            }
            else -> {
                message = "Ya tienes las ${tabs.size} pestañas ocupadas. " +
                    "Puedes subir el número en Ajustes → Interfaz y estilo."
                return
            }
        }
        val tab = tabs[index]
        tab.sourceId = sourceId
        tab.path = path
        tab.atHome = false
        activeTabIndex = index
        selected.clear()
        screen = Screen.BROWSER
        saveTabs()
        reload()
    }

    /** Devuelve una pestaña al inicio (no la quita: las pestañas son fijas). */
    fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        val tab = tabs[index]
        tab.atHome = true
        tab.sourceId = "local"
        tab.path = internalRoot
        if (index == activeTabIndex) screen = Screen.HOME
        selected.clear()
        saveTabs()
        bump()
    }

    // ---------------------------------------------------------- navegación

    fun reload() {
        val tab = activeTab ?: return
        // La consola o el disco que está usando una tarea en segundo plano no se puede leer a la vez.
        if (busyInBackground(tab.sourceId)) {
            tab.loading = false
            tab.items.clear()
            tab.error = "«${source(tab.sourceId).title}» está ocupado con una tarea en segundo plano. " +
                "Cuando termine, toca «Reintentar». Puedes verla en la lista de tareas (la hoja con el lápiz, arriba)."
            return
        }
        tab.loading = true
        tab.error = null
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                runCatching {
                    source(tab.sourceId).list(tab.path).also {
                        // Nombres de las apps, para ordenar por ellos.
                        AppInfos.preload(getApplication(), it)
                    }
                }
            }
            tab.loading = false
            list.onSuccess { items ->
                tab.items.clear()
                tab.items.addAll(visible(items))
                tab.title = if (tab.path == "/") source(tab.sourceId).title else nameOf(tab.path)
                askStrayBackups(items)
            }.onFailure { e ->
                tab.items.clear()
                tab.error = e.message ?: e.javaClass.simpleName
            }
            saveTabs()
        }
    }

    /** Copias viejas por las que ya se preguntó (una vez cada vez que se abre la app). */
    private val straysAsked = HashSet<String>()

    /** Si al lado de un paquete de Xbox 360 hay una copia «.copia», la consola puede cargar esa: ofrece llevársela. */
    private fun askStrayBackups(items: List<FileItem>) {
        if (folderPick != null) return
        val candidates = items.filter { isLocalFile(it) && ".copia" in it.name && it.path !in straysAsked }
        if (candidates.isEmpty()) return
        viewModelScope.launch {
            val strays = withContext(Dispatchers.IO) {
                com.bdfiles.core.Backups.strays(items.filter { isLocalFile(it) }.map { File(it.path) }).filter { it.path !in straysAsked }
            }
            if (strays.isEmpty() || confirm != null) return@launch
            straysAsked.addAll(strays.map { it.path })
            confirm = ConfirmRequest(
                title = "Hay una copia al lado del paquete",
                text = strays.joinToString("\n") { "• ${it.name}" } + "\n\nLa consola no mira cómo termina el nombre y puede " +
                    "cargar esta copia en vez del paquete bueno. ¿La llevo a “${com.bdfiles.core.Backups.FOLDER}”? No se borra nada.",
                confirmLabel = "Mover",
                onConfirm = {
                    runTask("Mover copias de paquetes") {
                        val failed = strays.filter { com.bdfiles.core.Backups.moveStray(it) == null }
                        withContext(Dispatchers.Main + NonCancellable) {
                            message = if (failed.isEmpty()) "Listo: la copia quedó en “${com.bdfiles.core.Backups.FOLDER}”."
                            else "No se pudo mover ${failed.joinToString { it.name }}. Muévela a mano a otra carpeta."
                        }
                    }
                },
            )
        }
    }

    /** Las carpetas de apps se ordenan por el nombre de la app, no por el del paquete. */
    private fun appAwareName(item: FileItem): String =
        if (item.isDir) AppInfos.cachedLabel(item.name) ?: item.name else item.name

    private fun visible(items: List<FileItem>): List<FileItem> {
        val filtered = if (prefs.showHidden) items else items.filterNot { it.isHidden }
        return FileSorting.sort(filtered, prefs.sortBy, prefs.sortDescending, prefs.foldersFirst, prefs.pinned, ::appAwareName)
    }

    /** Vuelve a ordenar lo que ya está cargado (al cambiar un ajuste). */
    fun resort() {
        val tab = activeTab ?: return
        val current = tab.items.toList()
        tab.items.clear()
        tab.items.addAll(FileSorting.sort(current, prefs.sortBy, prefs.sortDescending, prefs.foldersFirst, prefs.pinned, ::appAwareName))
        bump()
    }

    fun navigate(path: String, sourceId: String = activeTab?.sourceId ?: "local") {
        val tab = activeTab ?: return
        tab.sourceId = sourceId
        tab.path = path
        tab.atHome = false
        selected.clear()
        clearSearch()
        screen = Screen.BROWSER
        reload()
    }

    /**
     * Vuelve atrás: quita la selección, cierra la búsqueda, sube una carpeta
     * y, si ya estamos en la raíz, va a la pantalla de inicio.
     * Devuelve false solo si no quedaba nada que hacer.
     */
    fun goUp(): Boolean {
        val tab = activeTab ?: return false
        if (selected.isNotEmpty()) {
            selected.clear()
            return true
        }
        if (searching) {
            clearSearch()
            return true
        }
        val here = source(tab.sourceId)
        if (here is ArchiveSource && tab.path == "/") {
            // Se sale del comprimido a la carpeta donde está.
            navigate(parentOf(here.archiveFile.absolutePath) ?: "/", here.originSourceId)
            return true
        }
        val root = here.rootPath
        if (tab.path.trimEnd('/') == root.trimEnd('/')) {
            tab.atHome = true
            screen = Screen.HOME
            return true
        }
        val parent = parentOf(tab.path) ?: run {
            tab.atHome = true
            screen = Screen.HOME
            return true
        }
        tab.path = parent
        reload()
        return true
    }

    /**
     * Qué pasa al tocar algo: entrar en la carpeta, abrir el comprimido o,
     * si es un archivo, abrirlo con la app que toque. Cuando no hay ninguna app
     * capaz (un .rpf, una partida guardada...), se enseña en el visor en vez de
     * soltar una lista de aplicaciones que no sirven.
     */
    fun open(item: FileItem) {
        if (pickMode && !item.isDir) {
            pickFile(item)
            return
        }
        if (folderPick != null && !item.isDir) return  // solo se eligen carpetas
        if (item.isDir) {
            navigate(item.path, item.sourceId)
            return
        }
        if (item.sourceId.startsWith("arc:")) {
            // Dentro de un comprimido: se mira por dentro (para sacarlo, el botón de extraer).
            viewFile(item)
            return
        }
        if (openMedia(item)) return
        if (openTextEditor(item, sniff = false)) return
        if (isArchiveFile(item)) {
            // Primero el menú: ver (como carpeta), extraer, comprobar, dividir… y instalar si es un APK.
            archiveMenu = item
            return
        }
        if (isPackageFile(item)) {
            // Primero el menú: ver, extraer, comprobar o dividir.
            openStfsMenu(item)
            return
        }
        if (item.size > BIG_FILE_BYTES) {
            bigFileMenu = item
            return
        }
        if (!canBeOpenedByAnotherApp(item)) {
            if (openTextEditor(item, sniff = true)) return
            viewFile(item)
            return
        }
        openExternally(item)
    }

    /** Archivo que se está editando en el editor de texto y código. */
    var editing by mutableStateOf<FileItem?>(null)

    /** Texto y código: se editan en el propio gestor. Con [sniff], también los de extensión desconocida que parezcan texto. */
    private fun openTextEditor(item: FileItem, sniff: Boolean): Boolean {
        if (!isLocalFile(item)) return false
        val known = item.extension.lowercase() in com.bdfiles.core.Languages.textExtensions
        if (!known && !sniff) return false
        if (item.size > com.bdfiles.core.TextFiles.MAX_EDIT_BYTES) return false
        if (!known) {
            val looksText = runCatching {
                File(item.path).inputStream().use { i ->
                    val b = ByteArray(4096)
                    val n = i.read(b)
                    n <= 0 || com.bdfiles.core.TextFiles.looksText(b, n)
                }
            }.getOrDefault(false)
            if (!looksText) return false
        }
        editing = item
        return true
    }

    /** Imágenes, vídeos y audios: se abren en el reproductor del propio gestor, con un solo toque. */
    var media by mutableStateOf<com.bdfiles.ui.MediaState?>(null)

    private fun openMedia(item: FileItem): Boolean {
        val kind = com.bdfiles.media.MediaTypes.kindOf(item.extension) ?: return false
        if (!isLocalFile(item)) return false
        val siblings = activeTab?.items?.filter {
            !it.isDir && it.sourceId == item.sourceId && com.bdfiles.media.MediaTypes.kindOf(it.extension) == kind
        }.orEmpty()
        val list = if (siblings.any { it.path == item.path }) siblings else listOf(item)
        media = com.bdfiles.ui.MediaState(list, list.indexOfFirst { it.path == item.path }.coerceAtLeast(0), kind)
        return true
    }

    /** A partir de este peso, al tocar un archivo sale un menú en vez de abrirlo directamente. */
    private val BIG_FILE_BYTES = 25L * 1024 * 1024

    /** Devuelve el archivo elegido a la app que lo pidió. */
    private fun pickFile(item: FileItem) {
        val local = item.sourceId == "local" || item.sourceId.startsWith("vol:")
        val f = File(item.path)
        if (!local || !f.isFile) {
            message = "Ese archivo no está en el móvil, así que no se puede mandar a la otra app. Cópialo primero al móvil."
            return
        }
        pickHandler?.invoke(f)
    }

    /** Botón azul «Aceptar»: devuelve todos los archivos marcados a la app que los pidió. */
    fun pickSelected() {
        val items = selected.toList()
        if (items.isEmpty()) return
        val files = items.filter { !it.isDir }.map { File(it.path) }
        val notLocal = items.any { !it.isDir && !(it.sourceId == "local" || it.sourceId.startsWith("vol:")) }
        when {
            notLocal -> message = "Hay archivos que no están en el móvil, así que no se pueden mandar. Cópialos primero al móvil."
            files.isEmpty() -> message = "Marcaste solo carpetas. Marca archivos."
            files.any { !it.isFile } -> message = "No se encontró alguno de los archivos marcados."
            !pickMultiple && files.size > 1 -> message = "Esa app solo recibe un archivo. Deja marcado solo uno."
            files.size == 1 && !pickMultiple -> pickHandler?.invoke(files[0])
            else -> pickManyHandler?.invoke(files)
        }
    }

    // ---------------------------------------------------------- abrir desde otras apps

    /** Una app nos ha pedido abrir una carpeta o un comprimido. */
    fun handleIncoming(intent: Intent) {
        cancelFolderPick()
        when (intent.action) {
            "android.intent.action.VIEW_DOWNLOADS" -> {
                val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath
                navigate(dl, sourceIdForPath(dl))
            }
            Intent.ACTION_VIEW, "android.provider.action.BROWSE" -> intent.data?.let { openFromUri(it) }
        }
    }

    private fun pathFromUri(uri: Uri): String? = when {
        uri.scheme == "file" -> uri.path
        uri.scheme == "content" && uri.authority == "com.android.externalstorage.documents" -> {
            val id = runCatching { android.provider.DocumentsContract.getDocumentId(uri) }.getOrNull()
                ?: runCatching { android.provider.DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
            if (id == null) null else {
                val vol = id.substringBefore(':')
                val rel = id.substringAfter(':', "")
                val base = if (vol == "primary") internalRoot else "/storage/$vol"
                if (rel.isEmpty()) base else "$base/$rel"
            }
        }
        else -> null
    }

    private fun sourceIdForPath(path: String): String {
        val vol = volumes.firstOrNull { v -> v.path != null && v.path != internalRoot && path.startsWith(v.path) }
        return if (vol != null) "vol:${vol.path}" else "local"
    }

    private fun openFromUri(uri: Uri) {
        val path = pathFromUri(uri)
        if (path != null) {
            val f = File(path)
            when {
                f.isDirectory -> navigate(path, sourceIdForPath(path))
                f.isFile -> open(FileItem(f.name, path, false, f.length(), f.lastModified(), sourceId = sourceIdForPath(path)))
                else -> message = "No se encontró “$path”."
            }
            return
        }
        // Viene de otra app (Descargas, Drive…): se copia a la caché, pero solo si es un comprimido.
        val name = ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: uri.lastPathSegment ?: "archivo"
        if (!Archives.isArchive(name)) {
            message = "BD Files abre carpetas y comprimidos que le mandan otras apps. “$name” no es ninguno de los dos."
            return
        }
        runTask("Copiar “$name”") {
            setProgress(OpProgress("Copiando", name, indeterminate = true))
            val dir = File(ctx.cacheDir, "entrantes").apply { mkdirs() }
            val target = File(dir, name)
            try {
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { out ->
                        input.copyWithProgress(out, { setProgress(OpProgress("Copiando", name, doneBytes = it, indeterminate = true)) }) {
                            if (cancelRequested) throw CancelledException()
                        }
                    }
                } ?: throw UserError("No se pudo leer el archivo que mandó la otra app")
            } catch (e: Exception) {
                target.delete()
                throw e
            }
            withContext(Dispatchers.Main + NonCancellable) {
                openArchiveFolder(FileItem(target.name, target.absolutePath, false, target.length(), target.lastModified(), sourceId = "local"))
            }
        }
    }

    // ---------------------------------------------------------- carpetas con permiso (acceso por SAF)

    class GrantedFolder(val uri: Uri, val title: String, val detail: String, val canWrite: Boolean)

    fun grantedFolders(): List<GrantedFolder> =
        ctx.contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .map { p ->
                val doc = runCatching { android.provider.DocumentsContract.getTreeDocumentId(p.uri) }.getOrNull()
                val path = doc?.substringAfter(':', "").orEmpty()
                GrantedFolder(
                    uri = p.uri,
                    title = StorageVolumes.titleFromUri(p.uri) + if (path.isNotEmpty()) " › ${path.replace("/", " › ")}" else "",
                    detail = if (p.isWritePermission) "Puede leer y escribir" else "Solo puede leer",
                    canWrite = p.isWritePermission,
                )
            }

    private val grantFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    /** Quita el permiso sobre una carpeta. */
    fun releaseGrant(uri: Uri) {
        runCatching { ctx.contentResolver.releasePersistableUriPermission(uri, grantFlags) }
        prefs.grantedVolumes.filterValues { it == uri.toString() }.keys.forEach { prefs.forgetVolume(it) }
        sources.remove("saf:$uri")?.let { runCatching { it.close() } }
        refreshVolumes()
        bump()
        message = "Permiso quitado."
    }

    /** Cambia la carpeta de un permiso: guarda el nuevo y quita el viejo. */
    fun replaceGrant(old: Uri, new: Uri) {
        runCatching { ctx.contentResolver.takePersistableUriPermission(new, grantFlags) }
            .onFailure { message = "Android no dejó guardar el permiso: ${it.message}"; return }
        prefs.grantedVolumes.filterValues { it == old.toString() }.keys.forEach { prefs.grantVolume(it, new.toString()) }
        if (old != new) {
            runCatching { ctx.contentResolver.releasePersistableUriPermission(old, grantFlags) }
            sources.remove("saf:$old")?.let { runCatching { it.close() } }
        }
        refreshVolumes()
        bump()
        message = "Carpeta cambiada."
    }

    /** Añade el permiso de una carpeta nueva, sin entrar en ella. */
    fun addGrant(uri: Uri) {
        runCatching { ctx.contentResolver.takePersistableUriPermission(uri, grantFlags) }
            .onFailure { message = "Android no dejó guardar el permiso: ${it.message}"; return }
        bump()
        message = "Permiso guardado."
    }

    /** Extensiones que no tiene sentido mandar a otra app: se ven mejor en el visor. */
    private val viewerExtensions = setOf(
        "rpf", "awc", "ymt", "ymf", "ydr", "ydd", "yft", "ytd", "ybn", "ycd",
        "xtd", "xft", "xdr", "xsc", "csc", "cft", "ctd", "img", "dat", "bin",
        "sav", "save", "nfo", "ini", "cfg", "meta", "rel", "gxt", "wbn", "wdr",
    )

    /** true si hay alguna app instalada que sepa abrir este archivo. */
    private fun canBeOpenedByAnotherApp(item: FileItem): Boolean {
        if (item.extension in viewerExtensions) return false
        if (item.sourceId != "local" && !item.sourceId.startsWith("vol:")) return false
        val mime = mimeOf(item.extension)
        if (mime == "*/*") return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply { setDataAndType(Uri.parse("file:///x"), mime) }
            ctx.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
        }.getOrDefault(true)
    }

    fun openExternally(item: FileItem) {
        if (item.sourceId != "local" && !item.sourceId.startsWith("vol:")) {
            message = "Para abrir este archivo, cópialo antes al móvil."
            return
        }
        runCatching {
            val file = File(item.path)
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeOf(item.extension))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(Intent.createChooser(intent, "Abrir con").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            message = "No hay ninguna app que pueda abrir “${item.name}”."
        }
    }

    fun share(items: List<FileItem>) {
        val locals = items.filter { !it.isDir && (it.sourceId == "local" || it.sourceId.startsWith("vol:")) }
        if (locals.isEmpty()) {
            message = "Solo se pueden compartir archivos del móvil."
            return
        }
        runCatching {
            val uris = ArrayList<Uri>(
                locals.map { FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(it.path)) },
            )
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = mimeOf(locals[0].extension)
                    putExtra(Intent.EXTRA_STREAM, uris[0])
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                }
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(Intent.createChooser(intent, "Compartir").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { message = "No se pudo compartir: ${it.message}" }
    }

    private fun mimeOf(ext: String): String = when (ext) {
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic" -> "image/*"
        "mp4", "mkv", "avi", "mov", "3gp", "webm" -> "video/*"
        "mp3", "wav", "ogg", "flac", "m4a", "aac" -> "audio/*"
        "pdf" -> "application/pdf"
        "txt", "log", "xml", "json", "md", "ini", "cfg", "dat", "meta" -> "text/plain"
        "apk" -> "application/vnd.android.package-archive"
        "zip", "jar" -> "application/zip"
        else -> "*/*"
    }

    // ---------------------------------------------------------- selección

    /** Último archivo tocado al seleccionar: desde ahí se cuenta el rango. */
    private var selectionAnchor: String? = null

    fun toggleSelect(item: FileItem) {
        if (folderPick != null) return
        val i = selected.indexOfFirst { it.key == item.key }
        if (i >= 0) selected.removeAt(i) else selected.add(item)
        selectionAnchor = if (selected.isEmpty()) null else item.key
    }

    /**
     * Mantener presionado: sin nada seleccionado, empieza la selección; con algo ya
     * seleccionado, marca todo lo que hay entre el último que se tocó y este.
     */
    fun longPress(item: FileItem) {
        if (folderPick != null) return
        if (selected.isEmpty()) {
            toggleSelect(item)
            return
        }
        val tab = activeTab ?: return
        val list = if (searching) searchResults else tab.items
        val anchor = selectionAnchor ?: selected.lastOrNull()?.key
        val add = com.bdfiles.core.RangeSelection.between(list, anchor, item)
        val merged = com.bdfiles.core.RangeSelection.merge(selected.toList(), add)
        selected.clear()
        selected.addAll(merged)
        selectionAnchor = item.key
    }

    /** Comprimidos o paquetes de Xbox 360 seleccionados, para el menú de extraer varios. */
    class MultiExtract(val items: List<FileItem>, val tapped: FileItem)
    var multiExtract by mutableStateOf<MultiExtract?>(null)

    private fun isExtractable(item: FileItem) = isArchiveFile(item) || isPackageFile(item)

    /**
     * Tocar algo en modo selección. Si son varios comprimidos y se toca uno que ya
     * estaba marcado, sale el menú de extraerlos todos; si no, se marca o desmarca.
     */
    fun tapWhileSelecting(item: FileItem) {
        if (pickMode) {  // eligiendo para otra app: tocar solo marca o desmarca
            toggleSelect(item)
            return
        }
        if (isSelected(item) && selected.size >= 2 && selected.all { isExtractable(it) }) {
            multiExtract = MultiExtract(selected.toList(), item)
            return
        }
        toggleSelect(item)
    }

    /**
     * Extrae todos los comprimidos o paquetes, uno tras otro: junto a cada uno
     * ([newFolders] = false) o cada uno en una carpeta con su nombre.
     */
    fun extractMany(items: List<FileItem>, newFolders: Boolean) {
        multiExtract = null
        closeArchive()
        runTask("Extraer ${items.size} comprimidos") {
            val errors = ArrayList<String>()
            var ok = 0
            for (item in items) {
                if (cancelRequested) throw CancelledException()
                val file = File(item.path)
                val parent = file.parentFile ?: continue
                val archive = Archives.isArchive(item.name)
                val dest = if (!newFolders) parent
                else if (archive) archiveFolder(item, parent)
                else stfsFolder(item, true) ?: parent
                val r = try {
                    if (archive) {
                        Archives.extract(file, dest, null, report = { setProgress(it) }, isCancelled = { cancelRequested })
                    } else {
                        StfsOps.extract(file, dest, null, report = { setProgress(it) }, isCancelled = { cancelRequested })
                    }
                } catch (e: CancelledException) {
                    throw e
                } catch (e: Exception) {
                    OpResult("Error", "", listOf(e.message ?: e.javaClass.simpleName))
                }
                if (r.ok) ok++
                errors += r.errors.map { "${item.name}: $it" }
            }
            withContext(Dispatchers.Main + NonCancellable) {
                clearSelection()
                selectionAnchor = null
                result = OpResult(
                    "Extraídos",
                    "$ok de ${items.size} sin problemas" +
                        if (newFolders) ", cada uno en una carpeta con su nombre." else ", junto a cada comprimido.",
                    errors,
                )
                reload()
            }
        }
    }

    /** Carpeta nueva con el nombre del comprimido, sin la extensión (y sin repetir). */
    private fun archiveFolder(item: FileItem, parent: File): File {
        val base = item.name.substringBeforeLast('.', item.name).removeSuffix(".tar")
        var dest = File(parent, base)
        var n = 2
        while (dest.exists()) dest = File(parent, "$base ($n)").also { n++ }
        return dest
    }

    fun isSelected(item: FileItem) = selected.any { it.key == item.key }

    fun selectAll() {
        if (folderPick != null) return
        val tab = activeTab ?: return
        val list = if (searching) searchResults else tab.items
        selected.clear()
        selected.addAll(list)
    }

    fun clearSelection() {
        selected.clear()
        selectionAnchor = null
    }

    // ---------------------------------------------------------- favoritos y anclados

    fun toggleFavorite(item: FileItem) {
        val added = prefs.toggleFavorite(Shortcut(item.name, item.path, item.sourceId, if (item.isDir) "📁" else "📄"))
        message = if (added) "“${item.name}” añadido a favoritos." else "“${item.name}” quitado de favoritos."
        bump()
    }

    fun isFavorite(item: FileItem) = prefs.isFavorite(item.path, item.sourceId)

    fun togglePinned(item: FileItem) {
        val added = prefs.togglePinned(item.key)
        message = if (added) "“${item.name}” anclado arriba del todo." else "“${item.name}” desanclado."
        resort()
    }

    fun isPinned(item: FileItem) = item.key in prefs.pinned

    // ---------------------------------------------------------- segundo plano

    /** Vuelve a comprobar si hace falta el segundo plano (al cambiar el ajuste o cerrar una conexión). */
    fun refreshBackground() = TaskHub.updateBackground()

    /** true desde que se cerró esta pantalla. Sus tareas siguen, pero ya no hay dónde enseñar el resultado. */
    private var closed = false

    private fun joinHub() {
        TaskHub.join(ctx)
        // Lo que terminó mientras no había ninguna pantalla abierta.
        viewModelScope.launch(Dispatchers.Main) {
            TaskHub.unseen.collect { u ->
                if (u == null) return@collect
                TaskHub.unseen.value = null
                u.result?.let { result = it }
                u.message?.let { message = it }
                reload()
            }
        }
        viewModelScope.launch(Dispatchers.Main) { TaskHub.disconnected.collect { reload() } }
    }

    private var greetedHere = false

    /** Al abrir la app: si hay algo en marcha se enseña, y si quedó una copia a medias se pregunta. */
    fun greet() {
        if (greetedHere) return
        greetedHere = true
        tasks.firstOrNull { it.active }?.let { showTask(it); return }
        val half = interrupted.firstOrNull() ?: return askLeftovers()
        if (TaskHub.greeted) return
        TaskHub.greeted = true
        askContinue(half)
    }

    /**
     * Las versiones viejas, si Android las mataba cambiando un comprimido, dejaban botada una copia entera. Se buscan una
     * sola vez y se pregunta antes de borrar nada.
     */
    private fun askLeftovers() {
        if (prefs.leftoversSearched || !hasAllFilesAccess()) return
        val before = System.currentTimeMillis()
        val roots = (listOf(internalRoot) + volumes.mapNotNull { it.path }).distinct()
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) { roots.flatMap { com.bdfiles.core.Leftovers.find(File(it), before) } }
            if (found.isEmpty()) { prefs.leftoversSearched = true; return@launch }
            while (confirm != null || foregroundTask != null) kotlinx.coroutines.delay(1000)
            prefs.leftoversSearched = true
            val size = withContext(Dispatchers.IO) { found.sumOf { it.length() } }
            confirm = ConfirmRequest(
                title = "Hay ${com.bdfiles.core.formatSize(size)} botados",
                text = "Son copias a medias que BD Files dejó al cambiar un comprimido y no terminar. El archivo bueno está al lado de " +
                    "cada una y no se toca:\n\n" + found.take(8).joinToString("\n") { "• ${it.name} (${com.bdfiles.core.formatSize(it.length())})" } +
                    (if (found.size > 8) "\n…y ${found.size - 8} más" else "") + "\n\n¿Las borro?",
                confirmLabel = "Borrar",
                danger = true,
                cancelLabel = "Dejarlas",
                onConfirm = {
                    runTask("Borrar copias a medias", lockOn = emptyList()) {
                        val left = found.filter { !it.delete() }
                        withContext(Dispatchers.Main + NonCancellable) {
                            message = if (left.isEmpty()) "Listo: quedaron ${com.bdfiles.core.formatSize(size)} libres."
                            else "No se pudo borrar: ${left.joinToString { it.name }}"
                        }
                    }
                },
            )
        }
    }

    // ---------------------------------------------------------- copias a medias

    /** Copias que se cortaron (se cerró la app a la fuerza, se apagó el celular, se soltó la memoria…). */
    val interrupted get() = TaskHub.interrupted

    fun askContinue(j: CopyJournal) {
        tasksOpen = false
        confirm = ConfirmRequest(
            title = "Quedó a medias",
            text = "${j.job.title}\n\n${halfText(j)}\n\n«Seguir» pasa solo lo que falta. Si había una memoria o una consola, " +
                "conéctala antes. Si prefieres dejarlo para luego, está en la lista de tareas.",
            confirmLabel = "Seguir",
            cancelLabel = "Luego",
            onConfirm = { continueCopy(j) },
        )
    }

    fun halfText(j: CopyJournal): String {
        val done = com.bdfiles.core.formatSize(j.doneBytes)
        return if (j.totalBytes > j.doneBytes) "Iba en $done de ${com.bdfiles.core.formatSize(j.totalBytes)}." else "Ya habían pasado $done."
    }

    fun askForget(j: CopyJournal) {
        tasksOpen = false
        confirm = ConfirmRequest(
            title = "¿Olvidar esta copia?",
            text = "${j.job.title}\n\nLo que ya pasó completo se queda donde está. Solo se borra el pedazo del archivo que " +
                "iba a medias" + (if (j.job.move) "; su original no se toca" else "") + ".",
            confirmLabel = "Olvidar",
            danger = true,
            onConfirm = {
                interrupted.remove(j)
                TaskHub.scope.launch(Dispatchers.IO) {
                    for (h in j.halves.values) {
                        if (h.written.endsWith(com.bdfiles.core.PARTIAL_SUFFIX)) {
                            runCatching { source(j.job.toId).delete(h.written) }
                        }
                    }
                    j.delete()
                }
            },
        )
    }

    private fun continueCopy(j: CopyJournal) {
        if (!interrupted.remove(j)) return
        // Se vuelve a leer de lo guardado: así también sirve si se cortó en esta misma sesión.
        val again = CopyJournal.open(j.file)
        if (again == null) { message = "No se pudo leer lo que estaba anotado de esa copia."; return }
        runCopy(again, onFinish = null) { r -> result = r }
    }

    /** Copia o mueve lo que diga la libreta [j]. Si no termina, queda en [interrupted] para seguir después. */
    private fun runCopy(j: CopyJournal, onFinish: (() -> Unit)?, onDone: (OpResult) -> Unit) {
        val job = j.job
        var finished = false
        runTask(job.title, lockOn = listOf(job.fromId, job.toId), onFinish = {
            // Terminado o cancelado por ti, la libreta sobra. Si falló algo, se guarda para seguir.
            if (finished || it == TaskState.CANCELLED) j.delete() else { j.close(); interrupted.add(0, CopyJournal.open(j.file) ?: j) }
            onFinish?.invoke()
        }) {
            com.bdfiles.core.Backups.last = null
            val to = source(job.toId)
            val copied = operations().copy(
                from = source(job.fromId),
                items = job.items,
                to = to,
                destDir = job.destDir,
                move = job.move,
                // Dentro de un comprimido, pegar un archivo con el mismo nombre lo reemplaza.
                conflict = if (job.overwrite) Conflict.OVERWRITE else Conflict.KEEP_BOTH,
                journal = j,
            )
            finished = !copied.unfinished
            var detail = copied.detail
            // Si se cambió un paquete de Xbox 360, se dice dónde quedó el de antes.
            val backup = com.bdfiles.core.Backups.last?.takeIf { (to as? ArchiveSource)?.isXboxPackage == true }
            if (backup != null) detail += "\nLo de adentro se comparó con tu archivo y es idéntico.\nEl paquete anterior quedó guardado ${com.bdfiles.core.Backups.describe(backup)}."
            if (copied.unfinished) {
                detail += "\n\nFaltó algo por pasar. En la lista de tareas, en «A medias», puedes seguir solo con lo que falta."
                task.failedParts = true
            }
            val r = OpResult(copied.title, detail, copied.errors, copied.unfinished)
            withContext(Dispatchers.Main + NonCancellable) { onDone(r) }
        }
    }

    // ---------------------------------------------------------- tareas

    /**
     * Lo que puede hacer una tarea mientras corre: avisar de cómo va y mirar si la cancelaron.
     * Cada tarea tiene lo suyo, así varias pueden ir a la vez sin pisarse.
     */
    inner class TaskScope(val task: BgTask, scope: CoroutineScope) : CoroutineScope by scope {
        fun setProgress(p: OpProgress?) {
            task.progress.value = p
            TaskHub.tick()
        }
        val cancelRequested: Boolean get() = task.cancelled
        /** Al terminar, quita la selección solo si la tarea no se mandó a segundo plano (no se borra lo que estés marcando). */
        fun clearSelection() { if (!task.background) selected.clear() }
    }

    /** Todas las tareas: las que están en marcha y las últimas que terminaron (las más nuevas primero). */
    val tasks get() = TaskHub.tasks
    /** La tarea cuya ventana de progreso se está enseñando (null = ninguna, se puede usar la app). */
    var foregroundTask by mutableStateOf<BgTask?>(null)
        private set
    /** Lista de tareas abierta. */
    var tasksOpen by mutableStateOf(false)

    /**
     * La consola por FTP, el disco de la Xbox por USB y los comprimidos solo aguantan una cosa a la vez:
     * dos tareas sobre el mismo van en fila. Lo del celular puede ir a la vez.
     */
    private val taskLocks get() = TaskHub.locks
    private val lockOwners get() = TaskHub.lockOwners

    private fun lockKeyOf(sourceId: String?): String? = when {
        sourceId == null -> null
        sourceId.startsWith("ftp:") || sourceId.startsWith("arc:") || sourceId == com.bdfiles.usb.FatxSource.ID -> sourceId
        else -> null
    }

    /** true si ese origen lo tiene ocupado una tarea que está en segundo plano. */
    fun busyInBackground(sourceId: String?): Boolean {
        val key = lockKeyOf(sourceId) ?: return false
        return lockOwners[key]?.background == true
    }

    private fun lockTitle(key: String): String =
        runCatching { sources[key]?.title }.getOrNull() ?: key.substringAfter(':').substringAfterLast('/')

    val activeTaskCount: Int get() = tasks.count { it.active }

    private fun runTask(
        title: String = "Tarea",
        lockOn: List<String?> = listOf(activeTab?.sourceId),
        onFinish: ((TaskState) -> Unit)? = null,
        block: suspend TaskScope.() -> Unit,
    ) {
        val keys = lockOn.mapNotNull(::lockKeyOf).distinct().sorted()
        val t = BgTask(TaskHub.nextTaskId++, title)
        // Si había otra ventana de progreso abierta, esa tarea sigue sola en segundo plano.
        foregroundTask?.let { if (it.active) it.background = true }
        tasks.add(0, t)
        trimTasks()
        foregroundTask = t
        t.job = TaskHub.scope.launch(Dispatchers.IO) {
            val scope = TaskScope(t, this)
            val held = ArrayList<String>()
            var state = TaskState.DONE
            var outcome = "Terminada"
            try {
                for (k in keys) {
                    val m = taskLocks.getOrPut(k) { Mutex() }
                    if (!m.tryLock()) {
                        scope.setProgress(OpProgress("En fila", "Espera a que termine la otra tarea en «${lockTitle(k)}»", indeterminate = true))
                        m.lock()
                        scope.setProgress(null)
                    }
                    held.add(k)
                    lockOwners[k] = t
                }
                withContext(Dispatchers.Main) { t.state = TaskState.RUNNING; TaskHub.tick() }
                scope.block()
            } catch (e: CancelledException) {
                state = TaskState.CANCELLED; outcome = "Cancelada"
                withContext(Dispatchers.Main + NonCancellable) { message = listOf("Operación cancelada.", e.note).filter { it.isNotEmpty() }.joinToString("\n\n") }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Cancelada mientras esperaba en la fila.
                state = TaskState.CANCELLED; outcome = "Cancelada"
            } catch (e: OutOfMemoryError) {
                state = TaskState.FAILED; outcome = "No hay memoria suficiente"
                withContext(Dispatchers.Main + NonCancellable) { message = "No hay memoria suficiente." }
            } catch (e: Exception) {
                // Si se canceló, falló porque se le cortó lo que estaba esperando.
                val text = if (t.cancelled) "Operación cancelada." else e.message ?: e.javaClass.simpleName
                state = if (t.cancelled) TaskState.CANCELLED else TaskState.FAILED
                outcome = if (t.cancelled) "Cancelada" else text
                withContext(Dispatchers.Main + NonCancellable) { message = text }
            } finally {
                for (k in held) {
                    lockOwners.remove(k, t)
                    taskLocks[k]?.unlock()
                }
                t.progress.value = null
                withContext(Dispatchers.Main + NonCancellable) {
                    t.state = state
                    t.outcome = if (state == TaskState.DONE && t.failedParts) "Faltó algo por pasar" else outcome
                    if (foregroundTask === t) foregroundTask = null
                    runCatching { onFinish?.invoke(state) }
                    if (closed) {
                        // Esta pantalla ya no existe: se le deja a la próxima que se abra.
                        val before = TaskHub.unseen.value
                        TaskHub.unseen.value = TaskHub.Unseen(result ?: before?.result, message ?: before?.message)
                        result = null; message = null
                    } else {
                        reload()
                    }
                    TaskHub.taskEnded(t)
                }
            }
        }
    }

    /** Deja como mucho 15 tareas terminadas en la lista. */
    private fun trimTasks() {
        val done = tasks.filter { !it.active }
        if (done.size > 15) done.drop(15).forEach { tasks.remove(it) }
    }

    /** «Segundo plano»: esconde la ventana de progreso y la tarea sigue sola. */
    fun sendToBackground() {
        val t = foregroundTask ?: return
        t.background = true
        foregroundTask = null
        message = "La tarea sigue en segundo plano. Para verla, toca el icono de la hoja con el lápiz, arriba."
    }

    /** Desde la lista de tareas: vuelve a enseñar la ventana de progreso de una tarea en marcha. */
    fun showTask(t: BgTask) {
        if (!t.active) return
        foregroundTask?.let { if (it !== t && it.active) it.background = true }
        tasksOpen = false
        foregroundTask = t
    }

    fun cancelTask(t: BgTask) {
        TaskHub.cancel(t)
    }

    fun cancelAllTasks() = tasks.filter { it.active }.forEach { cancelTask(it) }

    fun clearFinishedTasks() = tasks.removeAll { !it.active }

    private fun TaskScope.operations() = FileOperations(
        report = { setProgress(it) },
        isCancelled = { cancelRequested },
        verify = prefs.verifyCopies,
    )
    // ---------------------------------------------------------- copiar, mover, pegar

    fun copySelection(move: Boolean) {
        val tab = activeTab ?: return
        if (selected.isEmpty()) return
        // Sacar algo de un paquete de Xbox 360 "moviéndolo" lo borraría del paquete, y un paquete
        // no deja volver a meter lo que se quita: se copia y listo.
        val fromPackage = (source(tab.sourceId) as? ArchiveSource)?.isXboxPackage == true
        val realMove = move && !fromPackage
        val what = if (selected.size == 1) "“${selected[0].name}”" else "${selected.size} elementos"
        val from = if (tab.path == "/") source(tab.sourceId).title else nameOf(tab.path)
        val clip = Clipboard(tab.sourceId, selected.toList(), realMove, "${if (realMove) "Mover" else "Copiar"} $what de «$from»")
        clipboard = clip
        // También queda en la lista de tareas, para pegarlo luego aunque copies otra cosa.
        pendingClips.add(0, clip)
        while (pendingClips.size > 20) pendingClips.removeAt(pendingClips.lastIndex)
        message = when {
            move && fromPackage ->
                "Dentro de un paquete de Xbox 360 no se puede mover (se borraría del paquete y no se puede volver " +
                    "a meter). Se han copiado ${selected.size} elemento(s) y el paquete queda intacto."
            move -> "${selected.size} elemento(s) cortados. Entra en la carpeta de destino y pulsa «Pegar»."
            else -> "${selected.size} elemento(s) copiados. Entra en la carpeta de destino y pulsa «Pegar»."
        }
        selected.clear()
    }

    /** Lo copiado o cortado que todavía se puede pegar, lo más nuevo primero (lista de tareas). */
    val pendingClips = mutableStateListOf<Clipboard>()

    /** Quita algo de la lista de pendientes (no toca los archivos). */
    fun forgetClip(clip: Clipboard) {
        if (clip.running) return
        pendingClips.remove(clip)
        if (clipboard === clip) clipboard = null
    }

    fun paste() {
        clipboard?.let { pasteClip(it) }
    }

    /** Desde la lista de tareas: pega lo elegido en la carpeta que esté abierta ahora. */
    fun pasteFromTasks(clip: Clipboard) {
        val tab = activeTab
        if (screen != Screen.BROWSER || tab == null || tab.atHome) {
            message = "Entra antes en la carpeta donde lo quieres poner y vuelve a tocarlo en la lista de tareas."
            return
        }
        if (!source(tab.sourceId).canWrite) {
            message = "En esta carpeta no se puede escribir. Entra en otra y vuelve a tocarlo."
            return
        }
        tasksOpen = false
        pasteClip(clip)
    }

    private fun pasteClip(clip: Clipboard) {
        val tab = activeTab ?: return
        val dest = tab.path
        // Una copia guardada («….copia2») se pega con su nombre de siempre: la consola cargaría las dos.
        val items = if ("/${com.bdfiles.core.Backups.FOLDER}/" in "$dest/") clip.items
        else clip.items.map { if (it.isDir) it else it.copy(name = com.bdfiles.core.Backups.cleanName(it.path)) }
        if (clip.isMove && clip.running) {
            message = "Eso ya se está moviendo. Mira cómo va en la lista de tareas."
            return
        }
        if (clip.items.any { it.isDir && dest.startsWith(it.path) && clip.sourceId == tab.sourceId }) {
            message = "No se puede pegar una carpeta dentro de sí misma."
            return
        }
        // En la consola (FTP): si ya hay un archivo con ese nombre, se pregunta si reemplazarlo. Con FTP 360 V2.0
        // reemplazar manda solo los trozos que cambiaron.
        val target = source(tab.sourceId)
        val here = tab.items.filter { !it.isDir }.map { it.name }.toSet()
        val clash = items.filter { !it.isDir && it.name in here }
        if (target.isRemote && !source(clip.sourceId).isRemote && clash.isNotEmpty()) {
            val names = clash.take(3).joinToString("\n") { "• ${it.name}" } + if (clash.size > 3) "\n…y ${clash.size - 3} más" else ""
            confirm = ConfirmRequest(
                title = "Ya está en la consola",
                text = "$names\n\n«Reemplazar» los cambia por los del celular. Si la consola tiene FTP 360 V2.0, solo se " +
                    "mandan los trozos que cambiaron y luego se comprueban con la consola; si no, se suben enteros.\n\n" +
                    "Hazlo con el juego cerrado (desde Aurora). Si cancelas, no se toca nada.",
                confirmLabel = "Reemplazar",
                onConfirm = { pasteWith(clip, items, tab, dest, Conflict.OVERWRITE) },
            )
            return
        }
        val versions = clash.filter { com.bdfiles.core.Backups.versionOf(File(it.path)) != null }
        if (versions.isNotEmpty() && items.size == versions.size && target !is ArchiveSource && isLocalFile(tab.items.first { it.name == versions[0].name })) {
            confirm = ConfirmRequest(
                title = "¿Volver a esta versión?",
                text = versions.joinToString("\n") { "• ${it.name}, versión ${com.bdfiles.core.Backups.versionOf(File(it.path))}" } +
                    "\n\nEl que está ahora aquí se guarda también como una copia más, así que puedes devolverte.",
                confirmLabel = "Usar esta versión",
                onConfirm = {
                    viewModelScope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            versions.all { v -> val now = File(dest, v.name); com.bdfiles.core.Backups.store(now)?.let { it.moved || now.delete() } ?: false }
                        }
                        if (ok) pasteWith(clip, items, tab, dest, Conflict.KEEP_BOTH)
                        else message = "No se pudo guardar una copia del que está ahora, así que no se cambió nada."
                    }
                },
            )
            return
        }
        pasteWith(clip, items, tab, dest, if (target is ArchiveSource) Conflict.OVERWRITE else Conflict.KEEP_BOTH)
    }

    private fun pasteWith(clip: Clipboard, items: List<FileItem>, tab: Tab, dest: String, conflict: Conflict) {
        val what = if (clip.items.size == 1) "“${clip.items[0].name}”" else "${clip.items.size} elementos"
        val title = "${if (clip.isMove) "Mover" else "Copiar"} $what a «${nameOf(dest)}»"
        clip.running = true
        val job = CopyJournal.Job(title, clip.sourceId, tab.sourceId, dest, clip.isMove, conflict == Conflict.OVERWRITE, items)
        val journal = try {
            CopyJournal.create(TaskHub.newJournalFile(ctx), job)
        } catch (e: Exception) {
            clip.running = false
            message = "No se pudo empezar: el celular no tiene espacio ni para anotar la copia (${e.message})."
            return
        }
        runCopy(journal, onFinish = { clip.running = false }) { r ->
            if (clip.isMove) {
                if (clipboard === clip) clipboard = null
                pendingClips.remove(clip)
            }
            result = r
        }
    }

    // ---------------------------------------------------------- borrar

    fun askDelete(items: List<FileItem>) {
        if (items.isEmpty()) return
        // Borrar algo de un paquete de Xbox 360 puede dejarlo sin archivos que el juego necesita.
        if ((source(items.first().sourceId) as? ArchiveSource)?.isXboxPackage == true) {
            confirm = ConfirmRequest(
                title = "¿Borrar del paquete?",
                text = "Vas a quitar ${if (items.size == 1) "“${items[0].name}”" else "${items.size} elementos"} " +
                    "de un paquete de Xbox 360. Un paquete no deja volver a meter lo que se quita, y la consola puede " +
                    "no arrancarlo si le falta algo. El original se guarda en “${com.bdfiles.core.Backups.FOLDER}”.",
                confirmLabel = "Borrar",
                danger = true,
                onConfirm = { deleteRequest = DeleteRequest(items, canUseTrash = false) },
            )
            return
        }
        val local = items.all { it.sourceId == "local" || it.sourceId.startsWith("vol:") }
        deleteRequest = DeleteRequest(items, canUseTrash = local && prefs.useTrash)
    }

    fun doDelete(items: List<FileItem>, toTrash: Boolean) {
        deleteRequest = null
        val tab = activeTab ?: return
        val what = if (items.size == 1) "“${items[0].name}”" else "${items.size} elementos"
        runTask(if (toTrash) "Mandar $what a la papelera" else "Borrar $what") {
            val src = source(tab.sourceId)
            val r = if (toTrash) {
                operations().moveToTrash(src, items, joinPath(src.rootPath, TRASH_DIR))
            } else {
                operations().delete(src, items)
            }
            withContext(Dispatchers.Main + NonCancellable) {
                clearSelection()
                result = r
            }
        }
    }

    fun emptyTrash() {
        val src = source("local")
        val trash = joinPath(src.rootPath, TRASH_DIR)
        val items = runCatching { src.list(trash) }.getOrDefault(emptyList())
        if (items.isEmpty()) {
            message = "La papelera ya está vacía."
            return
        }
        confirm = ConfirmRequest(
            "Vaciar papelera",
            "Se borrarán ${items.size} elemento(s) para siempre.",
            "Vaciar",
            danger = true,
        ) {
            runTask("Vaciar la papelera", lockOn = emptyList()) {
                val r = operations().delete(src, items)
                withContext(Dispatchers.Main + NonCancellable) { result = r }
            }
        }
    }

    fun openTrash() {
        val src = source("local")
        val trash = joinPath(src.rootPath, TRASH_DIR)
        runCatching { src.mkdirs(trash) }
        navigate(trash, "local")
    }

    // ---------------------------------------------------------- crear y renombrar

    fun askCreateFolder() {
        val tab = activeTab ?: return
        nameRequest = NameRequest(
            "Nueva carpeta", "", "Crear",
            hint = "Se creará en ${nameOf(tab.path)}",
        ) { name ->
            nameRequest = null
            if (folderPick != null) {
                // Eligiendo carpeta: se crea y se entra en ella, lista para guardar.
                val path = joinPath(tab.path, DocumentIds.safeName(name))
                runCatching { source(tab.sourceId).mkdirs(path) }
                    .onSuccess { navigate(path, tab.sourceId) }
                    .onFailure { message = it.message }
                return@NameRequest
            }
            runCatching { source(tab.sourceId).mkdirs(joinPath(tab.path, name.trim())) }
                .onSuccess { reload(); message = "Carpeta “$name” creada." }
                .onFailure { message = it.message }
        }
    }

    fun askCreateFile() {
        val tab = activeTab ?: return
        nameRequest = NameRequest(
            "Nuevo archivo", "", "Crear",
            hint = "Por ejemplo: notas.txt",
        ) { name ->
            nameRequest = null
            runCatching { source(tab.sourceId).createFile(joinPath(tab.path, name.trim())) }
                .onSuccess { reload(); message = "Archivo “$name” creado." }
                .onFailure { message = it.message }
        }
    }

    fun askRename(item: FileItem) {
        nameRequest = NameRequest("Renombrar", item.name, "Renombrar") { name ->
            nameRequest = null
            val clean = name.trim()
            if (clean.isEmpty() || clean == item.name) return@NameRequest
            runTask("Renombrar “${item.name}”", lockOn = listOf(item.sourceId)) {
                val src = source(item.sourceId)
                if (src is ArchiveSource) src.rename(item.path, clean, { setProgress(it) }) { cancelRequested }
                else src.rename(item.path, clean)
                withContext(Dispatchers.Main + NonCancellable) { clearSelection(); message = "Renombrado a “$clean”." }
            }
        }
    }

    // ---------------------------------------------------------- comprimir y extraer

    fun askCompress(items: List<FileItem>) {
        val tab = activeTab ?: return
        if (items.isEmpty()) return
        if (items.any { it.sourceId != "local" && !it.sourceId.startsWith("vol:") }) {
            message = "Solo se puede comprimir lo que está en el móvil."
            return
        }
        val suggested = if (items.size == 1) "${items[0].name.substringBeforeLast('.', items[0].name)}.zip"
        else "${nameOf(tab.path)}.zip"
        nameRequest = NameRequest("Comprimir en ZIP", suggested, "Comprimir", "Se guardará en esta carpeta") { name ->
            nameRequest = null
            val target = File(tab.path, if (name.endsWith(".zip", true)) name else "$name.zip")
            runTask("Comprimir en “${target.name}”") {
                val r = Archives.createZip(
                    items.map { File(it.path) }, target,
                    report = { setProgress(it) },
                    isCancelled = { cancelRequested },
                )
                withContext(Dispatchers.Main + NonCancellable) {
                    clearSelection()
                    result = r
                }
            }
        }
    }

    fun extractArchive(item: FileItem, intoNewFolder: Boolean) {
        closeArchive()
        archiveMenu = null
        val parent = File(item.path).parentFile ?: return
        val base = item.name.substringBeforeLast('.', item.name)
            .removeSuffix(".tar") // .tar.gz, .tar.xz…
        var dest = if (intoNewFolder) File(parent, base) else parent
        if (intoNewFolder) {
            var n = 2
            while (dest.exists()) dest = File(parent, "$base ($n)").also { n++ }
        }
        val finalDest = dest
        runTask("Extraer “${item.name}”") {
            val r = Archives.extract(
                File(item.path), finalDest, null,
                report = { setProgress(it) },
                isCancelled = { cancelRequested },
            )
            withContext(Dispatchers.Main + NonCancellable) { result = r; reload() }
        }
    }

    /** Extrae solo lo marcado en la carpeta donde está el comprimido. */
    fun extractMarked(archive: FileItem, paths: Set<String>) {
        closeArchive()
        val parent = File(archive.path).parentFile ?: return
        runTask("Extraer de “${archive.name}”") {
            val r = Archives.extract(
                File(archive.path), parent, paths,
                report = { setProgress(it) },
                isCancelled = { cancelRequested },
            )
            withContext(Dispatchers.Main + NonCancellable) { result = r; reload() }
        }
    }

    fun copyMoveInArchive(archive: FileItem, paths: Set<String>, destDir: String, move: Boolean) {
        closeArchive()
        runTask("${if (move) "Mover" else "Copiar"} dentro de “${archive.name}”") {
            val r = Archives.copyWithinZip(
                File(archive.path), paths, destDir, move,
                report = { setProgress(it) }, isCancelled = { cancelRequested },
            )
            withContext(Dispatchers.Main + NonCancellable) { result = r; reload() }
        }
    }

    fun testArchive(item: FileItem) {
        archiveMenu = null
        runTask("Comprobar “${item.name}”") {
            setProgress(OpProgress("Comprobando", item.name, indeterminate = true))
            val r = Archives.test(
                File(item.path),
                report = { setProgress(it) },
                isCancelled = { cancelRequested },
            )
            withContext(Dispatchers.Main + NonCancellable) { result = r }
        }
    }

    fun browseArchive(item: FileItem) {
        archiveToBrowse = item
        archiveEntries = null
        archiveError = null
        viewModelScope.launch(Dispatchers.IO) {
            val r = runCatching { Archives.listEntries(File(item.path)) }
            withContext(Dispatchers.Main) {
                r.onSuccess { archiveEntries = it }.onFailure { archiveError = it.message }
            }
        }
    }

    // ---------------------------------------------------------- paquetes de Xbox 360

    private fun openStfsMenu(item: FileItem) {
        stfsMenu = item
        stfsInfo = null
        viewModelScope.launch(Dispatchers.IO) {
            val r = runCatching {
                StfsPackage.open(File(item.path)).use { p ->
                    StfsInfo(
                        game = p.displayName.ifBlank { p.titleName },
                        title = p.titleName,
                        type = StfsPackage.contentTypeName(p.contentType),
                        blocks = p.totalBlocks,
                        canRewrite = p.canRewrite,
                        files = p.entries.count { !it.isDir },
                        isGtaSave = com.bdfiles.core.GtaSave.isSave(p),
                        isConsoleOwned = p.doubleTables,
                    )
                }
            }
            withContext(Dispatchers.Main) {
                r.onSuccess { stfsInfo = it }.onFailure {
                    stfsMenu = null
                    message = it.message ?: "No se pudo leer el paquete."
                }
            }
        }
    }

    /** Abre la partida y enseña lo que se le puede cambiar. */
    fun editSave(item: FileItem) {
        stfsMenu = null
        viewModelScope.launch(Dispatchers.IO) {
            val r = runCatching {
                val file = File(item.path)
                StfsPackage.open(file).use { p ->
                    val data = p.openRead(GtaSave.entryOf(p)).use { it.readBytes() }
                    val key = gtaKey(file, data)
                    val save = GtaSave.open(data, key)
                    val fromFolder = Regex("/Content/(E[0-9A-F]{15})/545408A7/", RegexOption.IGNORE_CASE).find(item.path)
                    SaveEditor(
                        item = item,
                        key = key,
                        title = p.displayName,
                        owner = p.profileId,
                        suggestedOwner = fromFolder?.groupValues?.get(1)?.uppercase() ?: prefs.xboxProfile,
                        money = GtaSave.PEOPLE.indices.map { save.money(it) },
                        skills = GtaSave.PEOPLE.indices.map { save.skills(it) },
                        copies = com.bdfiles.core.Backups.of(file).map { f ->
                            f to runCatching { StfsPackage.open(f).use { it.displayName } }.getOrDefault("No se puede leer")
                        },
                    )
                }
            }
            withContext(Dispatchers.Main) {
                r.onSuccess { saveEditor = it }.onFailure { message = it.message ?: "No se pudo leer la partida." }
            }
        }
    }

    /** La llave de las partidas: la que ya se usó, o un archivo de 32 bytes al lado de la partida, en Descargas o en la raíz. */
    private fun gtaKey(file: File, data: ByteArray): ByteArray {
        val saved = File(ctx.filesDir, "llave-partidas-gta.dat")
        runCatching { saved.readBytes() }.getOrNull()?.takeIf { GtaSave.keyFits(data, it) }?.let { return it }
        val folders = listOfNotNull(file.parentFile, File(internalRoot, Environment.DIRECTORY_DOWNLOADS), File(internalRoot))
        val key = GtaSave.findKey(data, folders) ?: throw UserError(
            "Falta la llave de las partidas. Pon el archivo “llave_partida.dat” en Descargas o al lado de la partida, y vuelve a tocar «Editar partida».",
        )
        runCatching { saved.writeBytes(key) }
        return key
    }

    fun saveGame(s: SaveEditor, money: List<Long>, maxSkills: List<Boolean>, owner: String?) {
        saveEditor = null
        runTask("Guardar “${s.item.name}”") {
            setProgress(OpProgress("Guardando la partida", s.item.name, indeterminate = true))
            val r = StfsOps.saveGame(File(s.item.path), s.key, money, maxSkills, owner)
            if (owner != null) prefs.xboxProfile = owner
            val id = owner ?: s.owner
            val where = "\nEn la Xbox va en Content/$id/545408A7/00000001/"
            withContext(Dispatchers.Main + NonCancellable) { result = OpResult(r.title, r.detail + where, r.errors); reload() }
        }
    }

    fun askRestoreSave(s: SaveEditor, copy: File) {
        confirm = ConfirmRequest(
            title = "¿Devolver esta copia?",
            text = "Se pone la copia ${com.bdfiles.core.Backups.versionOf(copy)} en lugar de “${s.item.name}”. La que hay ahora también se guarda.",
            confirmLabel = "Devolver",
            onConfirm = {
                saveEditor = null
                runTask("Devolver “${s.item.name}”") {
                    setProgress(OpProgress("Devolviendo la copia", s.item.name, indeterminate = true))
                    val r = StfsOps.restore(File(s.item.path), copy)
                    withContext(Dispatchers.Main + NonCancellable) { result = r; reload() }
                }
            },
        )
    }

    // ---------------------------------------------------------- carátulas de Freestyle

    /** Los juegos de un Freestyle, para cambiarles las imágenes. */
    class CoverLibrary(val sourceId: String, val root: String, val games: List<FreestyleGame>)

    /** El juego abierto: lo que tiene hoy en la consola ([original], null si nada) y lo que se va escogiendo. */
    class CoverEditor(val game: FreestyleGame, val original: ByteArray?, val current: Map<CoverSlot, Picture>, val copies: List<File>) {
        var chosen by mutableStateOf(emptyMap<CoverSlot, Picture>())
        /** true mientras se leen las imágenes escogidas. */
        var reading by mutableStateOf(false)
        /** Lo escogido más lo que se saca de ahí. */
        val ready by androidx.compose.runtime.derivedStateOf { CoverSlot.complete(chosen) }
    }

    var coverLibrary by mutableStateOf<CoverLibrary?>(null)
    var coverEditor by mutableStateOf<CoverEditor?>(null)

    /** Donde se arma la copia antes de guardarla: en la misma memoria, para no copiarla dos veces. */
    private val coverWork get() = File(internalRoot, "BD Files/Temporal")

    private fun freestyle(root: String, t: TaskScope, sourceId: String) = FreestyleLibrary(source(sourceId), root) { t.cancelRequested }

    /** «Carátulas de Freestyle»: busca Freestyle en la consola de esta pestaña y lee la lista de juegos. */
    fun openCovers() {
        val tab = activeTab ?: return
        val id = tab.sourceId
        val here = tab.path
        coverLibrary = null
        coverEditor = null
        runTask("Leer los juegos de Freestyle", lockOn = listOf(id)) {
            setProgress(OpProgress("Buscando Freestyle en la consola", indeterminate = true))
            val root = FreestyleLibrary.findRoot(source(id), here, prefs.freestyleRoot(id)) { if (cancelRequested) throw CancelledException() }
                ?: throw UserError(FreestyleLibrary.NOT_FOUND)
            setProgress(OpProgress("Leyendo la lista de juegos", root, indeterminate = true))
            val games = freestyle(root, this, id).games(ctx.cacheDir)
            prefs.saveFreestyleRoot(id, root)
            withContext(Dispatchers.Main + NonCancellable) {
                coverLibrary = CoverLibrary(id, root, games)
                screen = Screen.COVERS
            }
        }
    }

    fun openCover(game: FreestyleGame) {
        val lib = coverLibrary ?: return
        runTask("Traer la carátula de “${game.name}”", lockOn = listOf(lib.sourceId)) {
            setProgress(OpProgress("Trayendo sus imágenes", game.name, indeterminate = true))
            val data = freestyle(lib.root, this, lib.sourceId).load(game) { setProgress(OpProgress("Trayendo sus imágenes", game.name, doneBytes = it, indeterminate = true)) }
            val e = coverEditorOf(game, data)
            withContext(Dispatchers.Main + NonCancellable) { coverEditor = e }
        }
    }

    private fun coverEditorOf(game: FreestyleGame, data: ByteArray?): CoverEditor {
        val byType = data?.let { Fsda.pictures(it, CoverSlot.entries.map { s -> s.type }) }.orEmpty()
        val now = CoverSlot.entries.mapNotNull { s -> byType[s.type]?.let { s to it } }.toMap()
        return CoverEditor(game, data, now, FreestyleLibrary.copies(game, coverWork))
    }

    /** Las imágenes del celular: con [slot], para ese sitio; si no, cada una se acomoda sola. */
    fun addCoverPictures(uris: List<Uri>, slot: CoverSlot?) {
        val e = coverEditor ?: return
        if (uris.isEmpty()) return
        e.reading = true
        viewModelScope.launch(Dispatchers.IO) {
            val got = LinkedHashMap<CoverSlot, Picture>()
            val bad = ArrayList<String>()
            for (u in uris.take(20)) {
                try {
                    val p = PictureFile.read(ctx, u)
                    got[slot ?: CoverSlot.guess(p.name, p.picture.width, p.picture.height)] = p.picture
                } catch (x: Exception) {
                    bad += x.message ?: x.javaClass.simpleName
                } catch (x: OutOfMemoryError) {
                    bad += "es demasiado grande"
                }
            }
            withContext(Dispatchers.Main) {
                e.reading = false
                e.chosen = e.chosen + got
                if (bad.isNotEmpty()) message = (if (bad.size == 1) "Una imagen no se pudo abrir: " else "${bad.size} imágenes no se pudieron abrir: ") + bad.distinct().joinToString("; ")
            }
        }
    }

    fun saveCover() {
        val e = coverEditor ?: return
        if (e.chosen.isEmpty()) return
        val pictures = e.ready.entries.associate { (s, p) -> s.type to p }
        writeCover(e, "Guardar la carátula de “${e.game.name}”") { Fsda.put(e.original, pictures) }
    }

    fun askRestoreCover(copy: File) {
        val e = coverEditor ?: return
        val n = com.bdfiles.core.Backups.versionOf(copy)
        confirm = ConfirmRequest(
            title = "¿Devolver esta copia?",
            text = "«${e.game.name}» vuelve a tener las imágenes de la copia $n${if (n == 0) ", la original" else ""}. Las que tiene ahora también se guardan.",
            confirmLabel = "Devolver",
            onConfirm = { writeCover(e, "Devolver la carátula de “${e.game.name}”") { copy.readBytes().also { Fsda.pictures(it, emptyList()) } } },
        )
    }

    private fun writeCover(e: CoverEditor, title: String, make: () -> ByteArray) {
        val lib = coverLibrary ?: return
        runTask(title, lockOn = listOf(lib.sourceId)) {
            setProgress(OpProgress("Armando el archivo de Freestyle", e.game.name, indeterminate = true))
            val data = make()
            val library = freestyle(lib.root, this, lib.sourceId)
            val copy = library.save(e.game, e.original, data, coverWork) { what, done ->
                setProgress(OpProgress(what, e.game.name, doneBytes = done, totalBytes = data.size.toLong(), fraction = (done.toFloat() / data.size).coerceIn(0f, 1f)))
            }
            val next = coverEditorOf(e.game, data)
            withContext(Dispatchers.Main + NonCancellable) {
                if (coverEditor === e) coverEditor = next
                result = OpResult(
                    "Carátula guardada",
                    "«${e.game.name}» ya tiene sus imágenes en la consola, y comprobé que llegaron enteras.\n\n" +
                        "Para verlas, sal de Freestyle y vuelve a entrar." +
                        (copy?.let { "\n\nLas de antes quedaron ${com.bdfiles.core.Backups.describe(it)}." } ?: ""),
                )
            }
        }
    }

    fun browseStfs(item: FileItem) {
        stfsMenu = null
        archiveToBrowse = item
        archiveIsStfs = true
        archiveEntries = null
        archiveError = null
        viewModelScope.launch(Dispatchers.IO) {
            val r = runCatching {
                StfsPackage.open(File(item.path)).use { p ->
                    p.entries.map { com.bdfiles.core.ArchiveEntry(it.path, it.isDir, it.size, 0) }
                }
            }
            withContext(Dispatchers.Main) {
                r.onSuccess { archiveEntries = it }.onFailure { archiveError = it.message }
            }
        }
    }

    private fun stfsFolder(item: FileItem, newFolder: Boolean): File? {
        val parent = File(item.path).parentFile ?: return null
        if (!newFolder) return parent
        val base = item.name.substringBeforeLast('.', item.name).ifBlank { "paquete" }
        var dest = File(parent, base)
        var n = 2
        while (dest.exists()) dest = File(parent, "$base ($n)").also { n++ }
        return dest
    }

    fun extractStfs(item: FileItem, newFolder: Boolean, only: Set<String>? = null) {
        closeArchive()
        val dest = stfsFolder(item, newFolder && only == null) ?: return
        runTask("Extraer “${item.name}”") {
            val r = StfsOps.extract(
                File(item.path), dest, only,
                report = { setProgress(it) }, isCancelled = { cancelRequested },
            )
            withContext(Dispatchers.Main + NonCancellable) { result = r; reload() }
        }
    }

    fun testStfs(item: FileItem) {
        stfsMenu = null
        runTask("Comprobar “${item.name}”") {
            setProgress(OpProgress("Comprobando", item.name, indeterminate = true))
            val r = StfsOps.test(File(item.path), { setProgress(it) }, { cancelRequested })
            withContext(Dispatchers.Main + NonCancellable) { result = r }
        }
    }

    /** Cambia un archivo de dentro del paquete por el que se haya copiado en el explorador. */
    fun replaceInStfs(item: FileItem, entryPath: String) {
        val clip = clipboard
        val newItem = clip?.items?.singleOrNull()
        if (clip == null || newItem == null || newItem.isDir || clip.isMove) {
            message = "Primero copia en el explorador el archivo nuevo (uno solo) con «Copiar», y vuelve a probar."
            return
        }
        if (clip.sourceId != "local" && !clip.sourceId.startsWith("vol:")) {
            message = "El archivo nuevo tiene que estar en el móvil, no en un servidor."
            return
        }
        val replacement = File(newItem.path)
        confirm = ConfirmRequest(
            title = "¿Reemplazar “${entryPath.substringAfterLast('/')}”?",
            text = "Se cambia por “${newItem.name}” (${formatSize(newItem.size)}) dentro de “${item.name}”. " +
                "El paquete de ahora se queda guardado como copia, por si algo sale mal.",
            confirmLabel = "Reemplazar",
            danger = false,
            onConfirm = {
                closeArchive()
                runTask("Reemplazar dentro de “${item.name}”") {
                    val r = StfsOps.replace(
                        File(item.path), entryPath, replacement,
                        report = { setProgress(it) }, isCancelled = { cancelRequested },
                    )
                    withContext(Dispatchers.Main + NonCancellable) { result = r; reload() }
                }
            },
        )
    }

    fun closeArchive() {
        archiveIsStfs = false
        stfsMenu = null
        archiveMenu = null
        bigFileMenu = null
        archiveToBrowse = null
        archiveEntries = null
        archiveError = null
    }

    fun addToArchive(archive: FileItem, files: List<FileItem>) {
        runTask("Añadir a “${archive.name}”") {
            val r = Archives.addToZip(
                File(archive.path), files.map { File(it.path) }, "",
                report = { setProgress(it) }, isCancelled = { cancelRequested },
            )
            withContext(Dispatchers.Main + NonCancellable) { result = r }
        }
    }

    fun removeFromArchive(archive: FileItem, paths: Set<String>) {
        closeArchive()
        runTask("Quitar de “${archive.name}”") {
            val r = Archives.removeFromZip(
                File(archive.path), paths,
                report = { setProgress(it) }, isCancelled = { cancelRequested },
            )
            withContext(Dispatchers.Main + NonCancellable) { result = r }
        }
    }

    // ---------------------------------------------------------- ver por dentro

    /**
     * Carga el principio de un archivo para enseñarlo en el visor.
     * Funciona con cualquier cosa, también con los formatos que ninguna app
     * del móvil sabe abrir (.rpf, .dat, partidas guardadas...).
     */
    fun viewFile(item: FileItem, limit: Int = 512 * 1024) {
        if (item.isDir) return
        runTask("Leer “${item.name}”", lockOn = listOf(item.sourceId)) {
            setProgress(OpProgress("Leyendo", item.name, indeterminate = true))
            val want = if (item.size in 1..limit.toLong()) item.size.toInt() else limit
            val buf = ByteArray(want.coerceAtLeast(1))
            var read = 0
            source(item.sourceId).openRead(item.path).use { input ->
                while (read < want) {
                    if (cancelRequested) throw CancelledException()
                    val n = input.read(buf, read, want - read)
                    if (n < 0) break
                    read += n
                }
            }
            val bytes = buf.copyOf(read)
            val truncated = item.size > read
            withContext(Dispatchers.Main + NonCancellable) {
                viewer = com.bdfiles.ui.ViewerState(
                    item = item,
                    bytes = bytes,
                    truncated = truncated,
                    looksText = com.bdfiles.ui.looksLikeText(bytes),
                )
            }
        }
    }

    /** Si [block] no termina (se canceló, falló), borra lo que alcanzó a crear en vez de dejarlo ocupando sitio. */
    private inline fun orDelete(src: FileSource, created: () -> List<String>, block: () -> Unit) {
        try { block() } catch (e: Exception) {
            created().forEach { runCatching { src.delete(it) } }
            throw e
        }
    }

    /**
     * Corta el principio de un archivo grande y lo guarda aparte, en la misma carpeta.
     * Sirve para mandar una muestra pequeña (cabecera y lista de archivos) de algo
     * que pesa cientos de MB, sin tener que subirlo entero.
     */
    fun cutSample(item: FileItem, megabytes: Int = 2) {
        if (item.isDir) return
        val src = source(item.sourceId)
        runTask("Cortar muestra de “${item.name}”", lockOn = listOf(item.sourceId)) {
            setProgress(OpProgress("Cortando muestra", item.name, indeterminate = true))
            val limit = megabytes.toLong() * 1024 * 1024
            val parent = parentOf(item.path) ?: "/"
            val existing = runCatching { src.list(parent).map { it.name }.toSet() }.getOrDefault(emptySet())
            val outName = uniqueName(existing, "${item.name}.muestra.bin")
            val outPath = joinPath(parent, outName)
            val want = minOf(limit, if (item.size > 0) item.size else limit)
            var copied = 0L
            orDelete(src, { listOf(outPath) }) { src.openRead(item.path).use { input ->
                src.openWrite(outPath, want).use { out ->
                    val buf = ByteArray(128 * 1024)
                    while (copied < want) {
                        if (cancelRequested) throw CancelledException()
                        val n = input.read(buf, 0, minOf(buf.size.toLong(), want - copied).toInt())
                        if (n < 0) break
                        out.write(buf, 0, n)
                        copied += n
                    }
                }
            } }
            withContext(Dispatchers.Main + NonCancellable) {
                result = OpResult(
                    "Muestra creada",
                    "Se guardaron los primeros ${formatSize(copied)} de “${item.name}” como “$outName” " +
                        "en la misma carpeta. Ese es el archivo que hay que adjuntar.",
                )
                reload()
            }
        }
    }

    /**
     * Parte un archivo en trozos de [partMb] MB, en la misma carpeta
     * ("nombre.parte1.bin", "nombre.parte2.bin"…). Sirve para mandar archivos
     * que no caben en un solo envío; al juntar los trozos en orden sale el original.
     */
    /** Archivo para el que se está eligiendo el tamaño de las partes. */
    var splitAsk by mutableStateOf<FileItem?>(null)

    fun askSplit(item: FileItem) {
        if (!item.isDir) splitAsk = item
    }

    fun splitFile(item: FileItem, partMb: Int = 25) {
        if (item.isDir) return
        val src = source(item.sourceId)
        runTask("Dividir “${item.name}”", lockOn = listOf(item.sourceId)) {
            val partSize = partMb.toLong() * 1024 * 1024
            val parent = parentOf(item.path) ?: "/"
            val existing = runCatching { src.list(parent).map { it.name }.toSet() }.getOrDefault(emptySet())
            val total = item.size.coerceAtLeast(1)
            val names = ArrayList<String>()
            var done = 0L
            val start = System.currentTimeMillis()
            val made = ArrayList<String>()
            orDelete(src, { made }) { src.openRead(item.path).use { input ->
                val buf = ByteArray(128 * 1024)
                var part = 1
                var eof = false
                while (!eof) {
                    val name = uniqueName(existing + names, "${item.name}.parte$part.bin")
                    val path = joinPath(parent, name)
                    var inPart = 0L
                    var wroteAny = false
                    made.add(path)
                    src.openWrite(path, minOf(partSize, (total - done).coerceAtLeast(0))).use { out ->
                        while (inPart < partSize) {
                            if (cancelRequested) throw CancelledException()
                            val n = input.read(buf, 0, minOf(buf.size.toLong(), partSize - inPart).toInt())
                            if (n < 0) { eof = true; break }
                            out.write(buf, 0, n)
                            inPart += n
                            done += n
                            wroteAny = true
                            val elapsed = ((System.currentTimeMillis() - start) / 1000).coerceAtLeast(1)
                            val speed = done.toDouble() / elapsed
                            setProgress(OpProgress(
                                action = "Dividiendo",
                                currentName = name,
                                doneBytes = done,
                                totalBytes = total,
                                doneFiles = part - 1,
                                totalFiles = ((total + partSize - 1) / partSize).toInt(),
                                bytesPerSecond = speed,
                                elapsedSeconds = elapsed,
                                remainingSeconds = if (speed > 1) ((total - done) / speed).toLong() else -1,
                                fraction = (done.toFloat() / total).coerceIn(0f, 1f),
                            ))
                        }
                    }
                    if (!wroteAny) {
                        // El archivo acababa justo al final de la parte anterior.
                        runCatching { src.delete(path) }
                    } else {
                        names.add(name)
                        part++
                    }
                }
            } }
            withContext(Dispatchers.Main + NonCancellable) {
                result = OpResult(
                    "Archivo dividido",
                    "“${item.name}” se partió en ${names.size} " +
                        "parte${if (names.size == 1) "" else "s"} de hasta $partMb MB, en la misma carpeta:\n" +
                        names.joinToString("\n") { "• $it" } +
                        "\n\nAdjunta todas las partes.",
                )
                reload()
            }
        }
    }

    // ---------------------------------------------------------- búsqueda

    fun startSearch() {
        searching = true
    }

    fun clearSearch() {
        searching = false
        searchQuery = ""
        searchResults.clear()
        searchJob?.cancel()
        searchRunning = false
    }

    private var searchJob: Job? = null

    /** Busca por todo el almacenamiento, no solo en la carpeta actual. */
    fun runSearch(wholeDevice: Boolean) {
        val tab = activeTab ?: return
        val q = searchQuery.trim()
        if (q.length < 2) {
            message = "Escribe al menos 2 letras para buscar."
            return
        }
        if (busyInBackground(tab.sourceId)) {
            message = "Aquí no se puede buscar mientras la tarea en segundo plano esté usando «${source(tab.sourceId).title}»."
            return
        }
        searchJob?.cancel()
        searchResults.clear()
        searchRunning = true
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            val src = source(tab.sourceId)
            val roots = if (wholeDevice) {
                buildList {
                    add(src.rootPath)
                    if (tab.sourceId == "local") {
                        // Las memorias que sí se pueden leer por ruta.
                        volumes.forEach { v ->
                            val p = v.path
                            if (p != null && p != internalRoot) add(p)
                        }
                    }
                }
            } else {
                listOf(tab.path)
            }
            val found = ArrayList<FileItem>()
            val seen = HashSet<String>()
            try {
                for (root in roots) {
                    walkSearch(src, root, q.lowercase(), found, seen, 0)
                }
            } catch (_: CancelledException) {
                // búsqueda parada: se queda lo encontrado
            }
            withContext(Dispatchers.Main) {
                searchResults.clear()
                searchResults.addAll(found.take(2000))
                searchRunning = false
            }
        }
    }

    private suspend fun walkSearch(
        src: FileSource,
        path: String,
        query: String,
        out: ArrayList<FileItem>,
        seen: HashSet<String>,
        depth: Int,
    ) {
        if (depth > 24 || out.size >= 2000) return
        if (searchJob?.isActive != true) throw CancelledException()
        val items = runCatching { src.list(path) }.getOrNull() ?: return
        for (item in items) {
            if (item.isHidden && !prefs.showHidden) continue
            if (item.name.lowercase().contains(query) && seen.add(item.path)) {
                out.add(item)
                if (out.size % 20 == 0) {
                    val snapshot = out.toList()
                    withContext(Dispatchers.Main) {
                        searchResults.clear()
                        searchResults.addAll(snapshot)
                    }
                }
            }
        }
        for (item in items) {
            if (item.isDir && !(item.isHidden && !prefs.showHidden)) {
                walkSearch(src, item.path, query, out, seen, depth + 1)
            }
        }
    }

    // ---------------------------------------------------------- red

    /** Detalle de la última conexión FTP que falló, para poder enseñarlo. */
    var lastFtpLog by mutableStateOf<String?>(null)

    /** Abre el disco duro de una Xbox 360 (FATX) conectado por USB, en una pestaña nueva y solo para leer. */
    fun openXboxDisk(device: android.hardware.usb.UsbDevice) {
        runTask("Abrir el disco de la Xbox 360", lockOn = listOf(com.bdfiles.usb.FatxSource.ID)) {
            setProgress(OpProgress("Abriendo el disco de la Xbox 360", "Esperando a que el disco arranque…", indeterminate = true))
            sources.remove(com.bdfiles.usb.FatxSource.ID)?.let { runCatching { it.close() } }
            val usb = ctx.getSystemService(android.content.Context.USB_SERVICE) as android.hardware.usb.UsbManager
            val dev = com.bdfiles.usb.UsbMassStorage.open(usb, device, readyMs = 30_000)
            val s = try {
                com.bdfiles.usb.FatxSource(dev, "Disco Xbox 360")
            } catch (e: Exception) {
                runCatching { dev.close() }
                throw e
            }
            val parts = s.list("/").joinToString(", ") { it.name }
            sources[com.bdfiles.usb.FatxSource.ID] = s
            withContext(Dispatchers.Main + NonCancellable) {
                setProgress(null)
                newTab(com.bdfiles.usb.FatxSource.ID, "/")
                screen = Screen.BROWSER
                message = "Disco de Xbox 360 abierto (solo lectura): $parts"
            }
        }
    }

    /** Copia el disco del lector de CD/DVD conectado por USB a un .iso en Download/BD Files/ISO. */
    fun ripDisc(device: android.hardware.usb.UsbDevice) {
        runTask("Copiar disco a ISO", lockOn = emptyList()) {
            setProgress(OpProgress("Preparando el lector", "Esperando a que el disco gire…", indeterminate = true))
            val usb = ctx.getSystemService(android.content.Context.USB_SERVICE) as android.hardware.usb.UsbManager
            val dev = com.bdfiles.usb.UsbMassStorage.open(usb, device, readyMs = 40_000)
            val res = try {
                val out = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BD Files/ISO")
                com.bdfiles.usb.DiscRipper.rip(dev, out, report = { setProgress(it) }, isCancelled = { cancelRequested })
            } finally {
                runCatching { dev.close() }
            }
            val detail = buildString {
                append("${res.info.description}\n${res.file.name} · ${formatSize(res.bytes)}\nEn ${res.file.parent}")
                if (res.badSectors.isEmpty()) append("\n\nSe leyó todo el disco sin errores.")
                else append("\n\n${res.badSectors.size} sectores no se pudieron leer y quedaron en ceros. La lista está en el .txt de al lado. Si son pocos, lo normal es que el juego funcione igual.")
            }
            withContext(Dispatchers.Main + NonCancellable) {
                result = OpResult(if (res.badSectors.isEmpty()) "Disco copiado" else "Disco copiado con daños", detail)
            }
        }
    }

    fun connectServer(config: FtpServerConfig) {
        runTask("Conectar a ${config.name}", lockOn = listOf(config.id)) {
            setProgress(OpProgress("Conectando", "${config.host}:${config.port}", indeterminate = true))
            // Si ya había una conexión con ese nombre, se cierra antes.
            sources.remove(config.id)?.let { runCatching { it.close() } }
            val s = FtpSource(config)
            val info = try {
                s.testConnection()
            } catch (e: Exception) {
                val log = runCatching { s.connectionLog }.getOrDefault("")
                runCatching { s.close() }
                withContext(Dispatchers.Main + NonCancellable) {
                    lastFtpLog = log.ifBlank { null }
                }
                throw e
            }
            sources[config.id] = s
            withContext(Dispatchers.Main + NonCancellable) {
                prefs.saveServer(config)
                lastFtpLog = null
                setProgress(null)
                newTab(config.id, config.startPath)
                screen = Screen.BROWSER
                message = info
                refreshBackground()
            }
        }
    }

    /** Prueba la conexión y devuelve el resultado y el detalle de lo hablado con el servidor. */
    fun testServer(config: FtpServerConfig, onDone: (String, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val source = FtpSource(config)
            val text = runCatching { source.testConnection() }
                .getOrElse { "No se pudo conectar:\n${it.message}" }
            val log = runCatching { source.connectionLog }.getOrDefault("")
            runCatching { source.close() }
            withContext(Dispatchers.Main) { onDone(text, log) }
        }
    }

    /** Descarga un enlace directo en la carpeta que esté abierta. */
    fun downloadFromUrl(url: String, suggestedName: String) {
        val tab = activeTab ?: return
        if (tab.sourceId.startsWith("ftp:")) {
            message = "Entra antes en una carpeta del móvil: las descargas se guardan ahí."
            return
        }
        runTask("Descargar en “${nameOf(tab.path)}”") {
            val file = com.bdfiles.net.Downloader.download(
                url, File(tab.path),
                report = { setProgress(it) },
                isCancelled = { cancelRequested },
                suggestedName = suggestedName,
            )
            withContext(Dispatchers.Main + NonCancellable) {
                result = OpResult("Descargado", com.bdfiles.net.Downloader.describe(file) + " en esta carpeta.")
            }
        }
    }

    /**
     * Guarda un servidor editado. Si cambió el nombre se borra el antiguo (para no
     * duplicarlo) y se olvida la conexión que había abierta, que seguiría usando
     * la dirección vieja.
     */
    fun updateServer(oldName: String?, config: com.bdfiles.net.FtpServerConfig) {
        if (oldName != null && oldName != config.name) prefs.removeServer(oldName)
        prefs.saveServer(config)
        listOfNotNull(oldName, config.name).distinct().forEach { n ->
            sources.remove("ftp:$n")?.let { runCatching { it.close() } }
        }
        bump()
    }

    fun removeServer(name: String) {
        prefs.removeServer(name)
        sources.remove("ftp:$name")?.let { runCatching { it.close() } }
        bump()
    }

    // ---------------------------------------------------------- permisos

    fun hasAllFilesAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager() else true

    fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            runCatching {
                ctx.startActivity(
                    Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    override fun onCleared() {
        closed = true
        // Lo que se estaba enseñando sigue solo, y su resultado saldrá al volver a abrir.
        tasks.forEach { if (it.active) it.background = true }
        TaskHub.leave()
        super.onCleared()
    }

    companion object {
        const val TRASH_DIR = ".BDFiles/Papelera"
        /** Los perfiles guardados en el disco de la consola: 16 letras y números que empiezan por E. */
        val PROFILE_ID = Regex("E[0-9A-F]{15}")
    }
}
