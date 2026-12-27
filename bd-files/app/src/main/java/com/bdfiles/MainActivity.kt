package com.bdfiles

import android.content.Intent
import android.os.Bundle
import androidx.core.content.FileProvider
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import com.bdfiles.core.FolderSize
import com.bdfiles.core.FolderTally
import com.bdfiles.core.formatSizeExact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import com.bdfiles.core.ShizukuBridge
import com.bdfiles.core.StorageVolumes
import com.bdfiles.ui.AppPermissionsScreen
import com.bdfiles.ui.ArchiveMenuSheet
import com.bdfiles.ui.BigFileMenuSheet
import com.bdfiles.ui.StfsMenuSheet
import com.bdfiles.ui.ArchiveSheet
import com.bdfiles.ui.BrowserScreen
import com.bdfiles.ui.CloudScreen
import com.bdfiles.ui.HomeScreen
import com.bdfiles.ui.ConfirmDialog
import com.bdfiles.ui.FolderAccessScreen
import com.bdfiles.ui.DeleteDialog
import com.bdfiles.ui.FileViewerDialog
import com.bdfiles.ui.InfoDialog
import com.bdfiles.ui.ItemMenuSheet
import com.bdfiles.ui.MessageDialog
import com.bdfiles.ui.NameDialog
import com.bdfiles.ui.ProgressOverlay
import com.bdfiles.ui.ResultDialog
import com.bdfiles.ui.SettingsScreen
import com.bdfiles.ui.ShortcutsScreen
import com.bdfiles.ui.theme.BDFilesTheme
import com.bdfiles.core.Archives
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, _ ->
        vm.refreshShizuku()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        runCatching { Shizuku.addRequestPermissionResultListener(shizukuListener) }
        if (savedInstanceState == null) handleIntent(intent)
        if (intent?.action == null || intent.action == Intent.ACTION_MAIN) vm.greet()
        askNotificationPermission()

        setContent {
            val dark = vm.prefs.darkMode ?: isSystemInDarkTheme()
            BDFilesTheme(dark = dark) {
                // Permite achicar un poco la letra solo dentro de la app, sin tocar
                // el tamaño de texto de todo el móvil.
                val base = LocalDensity.current
                val scale = vm.prefs.textScale
                CompositionLocalProvider(
                    LocalDensity provides Density(base.density, base.fontScale * scale),
                ) {
                    AppRoot(vm)
                }
            }
        }
    }

    private val notificationPermission =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }

    /** Android 13 en adelante: sin este permiso la notificación de segundo plano no se ve (la copia sigue igual). Se pide una vez. */
    private fun askNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT < 33 || vm.prefs.askedNotifications) return
        if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        vm.prefs.askedNotifications = true
        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /** Otra app nos pide abrir una carpeta, un comprimido o elegir un archivo. */
    private fun handleIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_GET_CONTENT, Intent.ACTION_PICK, Intent.ACTION_OPEN_DOCUMENT -> {
                vm.pickMode = true
                vm.pickMultiple = intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
                vm.clearSelection()
                vm.pickManyHandler = { files ->
                    runCatching {
                        val uris = files.map { FileProvider.getUriForFile(this, "$packageName.fileprovider", it) }
                        val clip = android.content.ClipData.newRawUri(files[0].name, uris[0])
                        for (i in 1 until uris.size) clip.addItem(android.content.ClipData.Item(uris[i]))
                        setResult(
                            RESULT_OK,
                            Intent().setData(uris[0]).apply {
                                clipData = clip
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                            },
                        )
                        finish()
                    }.onFailure { vm.message = "No se pudieron mandar los archivos: ${it.message}" }
                }
                vm.pickHandler = { file ->
                    runCatching {
                        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
                        setResult(
                            RESULT_OK,
                            Intent().setData(uri).apply {
                                clipData = android.content.ClipData.newRawUri(file.name, uri)
                                // Lectura y escritura: así LibertyV puede guardar encima del archivo que eligió.
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                            },
                        )
                        finish()
                    }.onFailure { vm.message = "No se pudo mandar el archivo: ${it.message}" }
                }
                vm.pickCancel = {
                    vm.pickMode = false
                    vm.pickMultiple = false
                    setResult(RESULT_CANCELED)
                    finish()
                }
            }
            Intent.ACTION_CREATE_DOCUMENT -> {
                // Otra app quiere guardar un archivo: se elige la carpeta y BD Files crea el archivo vacío en ella.
                vm.treePickSaveName = intent.getStringExtra(Intent.EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "archivo"
                vm.treePickMode = true
                vm.treePickHandler = { uri ->
                    setResult(
                        RESULT_OK,
                        Intent().setData(uri).addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                        ),
                    )
                    finish()
                }
                vm.pickCancel = {
                    vm.treePickMode = false
                    vm.treePickSaveName = null
                    setResult(RESULT_CANCELED)
                    finish()
                }
            }
            Intent.ACTION_OPEN_DOCUMENT_TREE -> {
                vm.treePickSaveName = null
                // Una app (un emulador, por ejemplo) pide una carpeta: se le ofrece una de las que BD Files ya tiene
                vm.treePickMode = true
                vm.treePickHandler = { treeUri ->
                    setResult(
                        RESULT_OK,
                        Intent().setData(treeUri).addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION,
                        ),
                    )
                    finish()
                }
                vm.pickCancel = {
                    vm.treePickMode = false
                    setResult(RESULT_CANCELED)
                    finish()
                }
            }
            else -> vm.handleIncoming(intent)
        }
    }

    override fun onStart() {
        super.onStart()
        TaskHub.onVisible()
    }

    override fun onStop() {
        TaskHub.onHidden()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        vm.refreshShizuku()
        // Por si has conectado una memoria o acabas de dar el permiso de archivos.
        vm.refreshVolumes()
    }

    override fun onDestroy() {
        runCatching { Shizuku.removeRequestPermissionResultListener(shizukuListener) }
        super.onDestroy()
    }
}

@Composable
private fun AppRoot(vm: AppViewModel) {
    val appContext = androidx.compose.ui.platform.LocalContext.current
    var askedPermission by remember { mutableStateOf(false) }

    // Para pedirle a Android acceso a una memoria USB o tarjeta.
    val volumeAccess = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uri = result.data?.data
        val key = vm.pendingVolume?.key
        vm.pendingVolume = null
        if (uri != null) {
            vm.onVolumeAccessGranted(uri, key)
        }
    }

    fun askVolumeAccess(v: com.bdfiles.core.StorageVolumes.Volume) {
        vm.pendingVolume = v
        val intent = com.bdfiles.SystemPicker.route(appContext, v.accessIntent ?: StorageVolumes.genericAccessIntent())
        intent.addFlags(
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
        )
        runCatching { volumeAccess.launch(intent) }.onFailure {
            vm.pendingVolume = null
            vm.message = "Este móvil no deja elegir almacenamientos desde aquí."
        }
    }

    BackHandler(enabled = true) {
        when {
            vm.viewer != null -> vm.viewer = null
            vm.archiveMenu != null -> vm.archiveMenu = null
            vm.multiExtract != null -> vm.multiExtract = null
            vm.stfsMenu != null -> vm.stfsMenu = null
            vm.bigFileMenu != null -> vm.bigFileMenu = null
            vm.archiveToBrowse != null -> vm.closeArchive()
            vm.itemMenu != null -> vm.itemMenu = null
            vm.screen == Screen.BROWSER -> vm.goUp()
            vm.screen != Screen.HOME -> vm.screen = Screen.HOME
            vm.pickMode -> vm.pickCancel?.invoke()
            else -> vm.message = "Ya estás en el inicio. Usa el botón de inicio del móvil para salir."
        }
    }

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        when (vm.screen) {
            Screen.HOME -> HomeScreen(vm) { v -> askVolumeAccess(v) }
            Screen.BROWSER -> BrowserScreen(vm)
            Screen.SETTINGS -> SettingsScreen(vm) { vm.screen = Screen.HOME }
            Screen.SHORTCUTS -> ShortcutsScreen(vm) { vm.screen = Screen.HOME }
            Screen.CLOUD -> CloudScreen(vm) { vm.screen = Screen.HOME }
            Screen.APP_PERMISSIONS -> AppPermissionsScreen(vm) { vm.screen = Screen.HOME }
            Screen.FOLDER_ACCESS -> FolderAccessScreen(vm) { vm.screen = Screen.HOME }
            Screen.USB_TOOLS -> com.bdfiles.ui.UsbToolsScreen(vm) { vm.screen = Screen.HOME }
        }
        if (vm.pickMode) {
            // Aviso pequeño arriba a la derecha, junto a los iconos de la barra: no tapa la lista de archivos.
            androidx.compose.material3.Surface(
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 10.dp, end = 104.dp),
                shape = RoundedCornerShape(14.dp),
                color = com.bdfiles.ui.theme.BD.SurfaceHigh.copy(alpha = 0.94f),
                shadowElevation = 4.dp,
                onClick = { vm.pickCancel?.invoke() },
            ) {
                androidx.compose.foundation.layout.Row(
                    Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(
                        if (vm.pickMultiple) "Una app pide archivos\n(mantén presionado: varios)" else "Una app pide\nun archivo",
                        style = MaterialTheme.typography.labelSmall,
                        color = com.bdfiles.ui.theme.BD.TextHigh,
                        lineHeight = 13.sp,
                    )
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Filled.Close,
                        contentDescription = "Cancelar",
                        tint = com.bdfiles.ui.theme.BD.Danger,
                        modifier = Modifier.padding(start = 6.dp).size(16.dp),
                    )
                }
            }
            // Con archivos marcados (mantener presionado): botón azul para mandarlos todos de una vez.
            val marked = vm.selected.count { !it.isDir }
            if (marked > 0 && vm.screen == Screen.BROWSER) {
                androidx.compose.material3.Button(
                    onClick = { vm.pickSelected() },
                    modifier = Modifier
                        .align(androidx.compose.ui.Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = com.bdfiles.ui.theme.BD.Blue,
                        contentColor = androidx.compose.ui.graphics.Color.White,
                    ),
                    elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                ) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        if (marked == 1) "  Aceptar" else "  Aceptar ($marked)",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }

    // ------------------------------------------------------ diálogos

    vm.itemMenu?.let { item ->
        ItemMenuSheet(vm, item) { vm.itemMenu = null }
    }

    vm.archiveMenu?.let { item ->
        ArchiveMenuSheet(
            item = item,
            formatLabel = Archives.formatOf(item.name)?.label ?: "Comprimido",
            canEdit = Archives.formatOf(item.name)?.canWrite == true,
            onDismiss = { vm.archiveMenu = null },
            onView = { vm.archiveMenu = null; vm.openArchiveFolder(item) },
            onInstall = if (item.extension == "apk") ({ vm.archiveMenu = null; vm.openExternally(item) }) else null,
            onOpenWith = if (item.extension in setOf("apk", "xapk", "apks", "jar", "epub", "cbz")) {
                { vm.archiveMenu = null; vm.openExternally(item) }
            } else null,
            onExtractHere = { vm.extractArchive(item, false) },
            onExtractNewFolder = { vm.extractArchive(item, true) },
            onTest = { vm.testArchive(item) },
            onSplit = { vm.archiveMenu = null; vm.askSplit(item) },
        )
    }

    vm.multiExtract?.let { ask ->
        com.bdfiles.ui.MultiExtractSheet(
            items = ask.items,
            tapped = ask.tapped,
            onDismiss = { vm.multiExtract = null },
            onExtractHere = { vm.extractMany(ask.items, newFolders = false) },
            onExtractNewFolders = { vm.extractMany(ask.items, newFolders = true) },
            onUnselect = { vm.multiExtract = null; vm.toggleSelect(ask.tapped) },
        )
    }

    vm.stfsMenu?.let { item ->
        StfsMenuSheet(
            item = item,
            info = vm.stfsInfo,
            onDismiss = { vm.stfsMenu = null },
            onView = { vm.stfsMenu = null; vm.openArchiveFolder(item) },
            onExtractHere = { vm.extractStfs(item, false) },
            onExtractNewFolder = { vm.extractStfs(item, true) },
            onTest = { vm.testStfs(item) },
            onSplit = { vm.stfsMenu = null; vm.askSplit(item) },
        )
    }

    vm.splitAsk?.let { item ->
        com.bdfiles.ui.SplitSizeDialog(
            item = item,
            onDismiss = { vm.splitAsk = null },
            onChoose = { mb -> vm.splitAsk = null; vm.splitFile(item, mb) },
        )
    }

    vm.bigFileMenu?.let { item ->
        BigFileMenuSheet(
            item = item,
            onDismiss = { vm.bigFileMenu = null },
            onView = { vm.bigFileMenu = null; vm.viewFile(item) },
            onSplit = { vm.bigFileMenu = null; vm.askSplit(item) },
            onSample = { vm.bigFileMenu = null; vm.cutSample(item) },
            onOpenWith = { vm.bigFileMenu = null; vm.openExternally(item) },
        )
    }

    vm.extractAsk?.let { ask ->
        com.bdfiles.ui.FolderChooserDialog(
            vm = vm,
            title = ask.title,
            localOnly = true,
            onPick = { sid, path -> vm.extractAsk = null; ask.onPick(sid, path) },
            onCancel = { vm.extractAsk = null },
        )
    }

    vm.archiveToBrowse?.let { item ->
        ArchiveSheet(
            item = item,
            entries = vm.archiveEntries,
            error = vm.archiveError,
            canEdit = !vm.archiveIsStfs && Archives.formatOf(item.name)?.canWrite == true,
            onDismiss = { vm.closeArchive() },
            onExtractAll = { newFolder ->
                if (vm.archiveIsStfs) vm.extractStfs(item, newFolder) else vm.extractArchive(item, newFolder)
            },
            onExtractMarked = { paths ->
                if (vm.archiveIsStfs) vm.extractStfs(item, false, paths) else vm.extractMarked(item, paths)
            },
            onReplaceMarked = if (vm.archiveIsStfs) ({ path -> vm.replaceInStfs(item, path) }) else null,
            onExtractTo = { paths -> vm.extractSheetToChosen(item, paths) },
            onRemove = { paths -> vm.removeFromArchive(item, paths) },
            onCopyMove = { paths, dest, move -> vm.copyMoveInArchive(item, paths, dest, move) },
        )
    }

    vm.nameRequest?.let { r ->
        NameDialog(
            title = r.title,
            initial = r.initial,
            confirmLabel = r.confirmLabel,
            hint = r.hint,
            onDismiss = { vm.nameRequest = null },
            onConfirm = r.onConfirm,
        )
    }

    vm.deleteRequest?.let { r ->
        DeleteDialog(
            items = r.items,
            canUseTrash = r.canUseTrash,
            onCancel = { vm.deleteRequest = null },
            onTrash = { vm.doDelete(r.items, toTrash = true) },
            onDeleteForever = { vm.doDelete(r.items, toTrash = false) },
        )
    }

    vm.confirm?.let { c ->
        ConfirmDialog(
            title = c.title,
            text = c.text,
            confirmLabel = c.confirmLabel,
            danger = c.danger,
            cancelLabel = c.cancelLabel,
            onCancel = { vm.confirm = null },
            onConfirm = {
                vm.confirm = null
                c.onConfirm()
            },
        )
    }

    vm.infoItem?.let { item ->
        val extra = remember(item.key) {
            buildMap {
                put("Origen", vm.source(item.sourceId).title)
                if (item.isDir) {
                    val kids = runCatching { vm.source(item.sourceId).list(item.path) }.getOrNull()
                    if (kids != null) {
                        put(
                            "Contenido",
                            "${kids.count { it.isDir }} carpetas y ${kids.count { !it.isDir }} archivos",
                        )
                    }
                }
            }
        }
        // El tamaño de una carpeta se suma entero (subcarpetas incluidas) en segundo plano; se para al cerrar la ficha.
        var folderSize by remember(item.key) { mutableStateOf<String?>(null) }
        if (item.isDir) {
            LaunchedEffect(item.key) {
                val source = vm.source(item.sourceId)
                fun describe(t: FolderTally): String = buildString {
                    append(formatSizeExact(t.bytes))
                    append(if (t.done) "\n" else "\ncalculando… ")
                    append("${t.files} archivos en ${t.folders} carpetas")
                    if (t.unreadable > 0) append("\n${t.unreadable} carpetas no se pudieron leer (no sumadas)")
                }
                val total = withContext(Dispatchers.IO) {
                    FolderSize.measure(source, item.path, isActive = { isActive }) { t ->
                        folderSize = describe(t)
                    }
                }
                if (total.done) folderSize = describe(total)
            }
        }
        InfoDialog(item, extra, folderSize) { vm.infoItem = null }
    }

    if (vm.treePickMode) {
        com.bdfiles.ui.TreePickDialog(
            vm,
            saveName = vm.treePickSaveName,
            onPick = { vm.treePickHandler?.invoke(it) },
            onCancel = { vm.pickCancel?.invoke() },
        )
    }

    vm.viewer?.let { v -> FileViewerDialog(v) { vm.viewer = null } }

    vm.editing?.let { f ->
        com.bdfiles.ui.TextEditorDialog(
            item = f,
            onClose = { vm.editing = null },
            onSaved = { vm.reload() },
            onOpenWith = { vm.editing = null; vm.openExternally(f) },
            onShare = { vm.share(listOf(f)) },
        )
    }

    vm.media?.let { m ->
        com.bdfiles.ui.MediaViewerDialog(
            state = m,
            onClose = { vm.media = null },
            onOpenWith = { item -> vm.media = null; vm.openExternally(item) },
        )
    }

    vm.result?.let { r -> ResultDialog(r) { vm.result = null } }
    vm.message?.let { m ->
        MessageDialog(m, details = vm.lastFtpLog) {
            vm.message = null
            vm.lastFtpLog = null
        }
    }

    if (vm.tasksOpen) com.bdfiles.ui.TasksDialog(vm) { vm.tasksOpen = false }

    vm.foregroundTask?.let { task ->
        androidx.compose.runtime.key(task.id) {
            val progress by task.progress.collectAsStateWithLifecycle()
            progress?.let { p -> ProgressOverlay(p, onBackground = { vm.sendToBackground() }) { vm.cancelTask(task) } }
        }
    }

    // ------------------------------------------------------ permiso de almacenamiento

    if (!askedPermission && !vm.hasAllFilesAccess()) {
        AlertDialog(
            onDismissRequest = { askedPermission = true },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Permiso para ver tus archivos") },
            text = {
                Column {
                    Text(
                        "BD Files necesita el permiso «Acceso a todos los archivos» para poder entrar " +
                            "en todas las carpetas del móvil.",
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Al pulsar «Dar permiso» se abren los ajustes de Android: busca BD Files y " +
                            "activa el interruptor.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        askedPermission = true
                        vm.requestAllFilesAccess()
                    },
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Dar permiso") }
            },
            dismissButton = {
                TextButton(onClick = { askedPermission = true }) { Text("Ahora no") }
            },
        )
    }
}
