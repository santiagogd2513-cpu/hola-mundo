package com.libertyv.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.libertyv.app.AppViewModel
import com.libertyv.app.formatSize
import com.libertyv.core.ConsolePlatform
import com.libertyv.core.rpf.ResourceExportMode
import com.libertyv.core.rpf.RpfDirectory
import com.libertyv.core.rpf.RpfEntry
import com.libertyv.core.rpf.RpfFileEntry
import com.libertyv.core.rpf.RpfRegularFile
import com.libertyv.core.rpf.RpfResource

private enum class FolderPick { EXPORT, AWC, IMPORT, IMPORT_CONTENTS, FSB }

@Composable
fun AppRoot(vm: AppViewModel) {
    var folderPick by remember { mutableStateOf(FolderPick.EXPORT) }

    LaunchErrors.report = { msg -> vm.message = msg }
    val openRpf = rememberLauncherForActivityResult(PickDocument()) { uri ->
        if (uri != null) vm.openRpf(uri)
    }
    val openKey = rememberLauncherForActivityResult(PickDocument()) { uri ->
        if (uri != null) vm.loadKey(uri)
    }
    val createFile = rememberLauncherForActivityResult(SaveDocument("application/octet-stream")) { uri ->
        val e = vm.pendingExport
        vm.pendingExport = null
        if (uri != null && e is RpfFileEntry) vm.exportFileTo(e, uri)
    }
    val pickFolder = rememberLauncherForActivityResult(PickTree()) { uri ->
        when (folderPick) {
            FolderPick.AWC -> if (uri != null) vm.exportAwcToFolder(uri)
            FolderPick.FSB -> if (uri != null) vm.exportFsbToFolder(uri)
            FolderPick.IMPORT -> if (uri != null) vm.importFolder(uri)
            FolderPick.IMPORT_CONTENTS -> if (uri != null) vm.importFolder(uri, contentsOnly = true)
            FolderPick.EXPORT -> {
                val many = vm.pendingExportMany
                vm.pendingExportMany = null
                if (many != null) {
                    if (uri != null) vm.exportManyToFolder(many, uri)
                    return@rememberLauncherForActivityResult
                }
                val e = vm.pendingExport
                vm.pendingExport = null
                if (uri != null && e != null) vm.exportToFolder(e, uri)
            }
        }
    }
    val importFiles = rememberLauncherForActivityResult(PickDocuments()) { uris ->
        vm.importFiles(uris)
    }
    val replaceWith = rememberLauncherForActivityResult(PickDocument()) { uri ->
        val e = vm.pendingReplace
        vm.pendingReplace = null
        if (uri != null && e != null) vm.replaceFile(e, uri)
    }
    val pickAudio = rememberLauncherForActivityResult(PickDocument()) { uri ->
        vm.audioPickedForTrack(uri)
    }
    val pickFsb = rememberLauncherForActivityResult(PickDocument()) { uri ->
        if (vm.awcPendingTrack != null) vm.fsbPickedForTrack(uri) else vm.openFsb(uri)
    }
    val pickAudioConvert = rememberLauncherForActivityResult(PickDocument()) { uri -> vm.audioPickedForConvert(uri) }
    val pickAwcFile = rememberLauncherForActivityResult(PickDocument()) { uri -> vm.openAwcFile(uri) }
    val pickAwcEdit = rememberLauncherForActivityResult(PickDocument()) { uri -> vm.openAwcFile(uri, editing = true) }
    val pickNewSong = rememberLauncherForActivityResult(PickDocument()) { uri -> vm.songPickedForNew(uri) }
    val pickNewTracks = rememberLauncherForActivityResult(PickDocuments()) { uris -> vm.tracksPickedForNew(uris) }
    val createAwc = rememberLauncherForActivityResult(SaveDocument("application/octet-stream")) { uri -> vm.saveAwc(uri) }
    val pickAwcParts = rememberLauncherForActivityResult(PickDocuments()) { uris -> vm.startAwcCreate(uris) }
    val pickGroup = rememberLauncherForActivityResult(PickDocuments()) { uris -> vm.openGroup(uris) }
    val createXma = rememberLauncherForActivityResult(SaveDocument("application/octet-stream")) { uri -> vm.convertAudioToXma(uri) }
    val createListing = rememberLauncherForActivityResult(SaveDocument("text/plain")) { uri -> vm.writeListing(uri) }
    val saveAs = rememberLauncherForActivityResult(SaveDocument("application/octet-stream")) { uri ->
        if (uri != null) vm.saveAs(uri)
    }

    val actions = remember(vm) {
        BrowserActions(
            exportFile = { e ->
                vm.pendingExport = e
                if (vm.needsFolder(e)) {
                    folderPick = FolderPick.EXPORT
                    pickFolder.safe(null)
                } else {
                    createFile.safe(vm.suggestedName(e))
                }
            },
            exportMany = { list ->
                vm.pendingExportMany = list
                folderPick = FolderPick.EXPORT
                pickFolder.safe(null)
            },
            exportFolder = { d ->
                vm.pendingExport = d
                folderPick = FolderPick.EXPORT
                pickFolder.safe(null)
            },
            importFiles = { importFiles.safe(arrayOf("*/*")) },
            importFolder = {
                folderPick = FolderPick.IMPORT
                pickFolder.safe(null)
            },
            importFolderContents = {
                folderPick = FolderPick.IMPORT_CONTENTS
                pickFolder.safe(null)
            },
            replaceFile = { e ->
                vm.pendingReplace = e
                replaceWith.safe(arrayOf("*/*"))
            },
            saveAs = { name -> saveAs.safe(name) },
            exportListing = { d -> vm.pendingListing = d; createListing.safe("lista_" + (vm.current?.title ?: "rpf").substringBeforeLast('.') + ".txt") },
        )
    }

    if (vm.currentDir == null) {
        HomeScreen(
            vm = vm,
            onOpenRpf = { openRpf.safe(arrayOf("*/*")) },
            onLoadKey = { openKey.safe(arrayOf("*/*")) },
            onOpenForza = { vm.awcPendingTrack = null; pickFsb.safe(arrayOf("*/*")) },
            onConvertAudio = { pickAudioConvert.safe(arrayOf("audio/*", "application/ogg")) },
            onOpenAwcFile = { pickAwcFile.safe(arrayOf("*/*")) },
            onEditAwc = { pickAwcEdit.safe(arrayOf("*/*")) },
            onOpenGroup = { pickGroup.safe(arrayOf("*/*")) },
        )
    } else {
        BrowserScreen(vm, actions)
    }

    vm.selected?.let { FileSheet(vm, it, actions) }

    vm.awcState?.let { st ->
        AwcDialog(vm, st, onExportAll = {
            folderPick = FolderPick.AWC
            pickFolder.safe(null)
        }, onReplace = { t ->
            if (st.awc.isMultiChannel) { if (vm.prepareSong(t)) pickAudio.safe(arrayOf("audio/*", "application/ogg")) } else vm.askReplaceSource(t)
        }, onCreate = { pickAwcParts.safe(arrayOf("*/*")) },
            onReplaceSong = { if (vm.prepareSong(null)) pickAudio.safe(arrayOf("audio/*", "application/ogg")) },
            onSave = { createAwc.safe(st.name) })
    }
    if (vm.awcNewAsk) AwcNewDialog(
        onSong = { vm.awcNewAsk = false; pickNewSong.safe(arrayOf("audio/*", "application/ogg")) },
        onLoose = { vm.awcNewAsk = false; pickNewTracks.safe(arrayOf("*/*")) },
        onCancel = { vm.awcNewAsk = false },
    )
    vm.newSong?.let { NewSongDialog(vm, it) }
    vm.newTracks?.let { NewTracksDialog(vm, it, onAdd = { pickNewTracks.safe(arrayOf("*/*")) }) }
    vm.awcCreate?.let { plan -> AwcCreateDialog(vm, plan) }

    vm.awcSourceAsk?.let { t ->
        ReplaceSourceDialog(
            track = t,
            onMobile = { vm.awcSourceAsk = null; vm.awcPendingTrack = t; pickAudio.safe(arrayOf("audio/*", "application/ogg")) },
            onForza = { vm.awcSourceAsk = null; vm.awcPendingTrack = t; pickFsb.safe(arrayOf("*/*")) },
            onCancel = { vm.awcSourceAsk = null },
        )
    }
    vm.fsbChoice?.let { FsbChoiceDialog(vm, it) }
    vm.convertAsk?.let { r ->
        ConvertDialog(r.name, onCancel = { vm.cancelConvert() }) { kbps, rate ->
            vm.confirmConvert(kbps, rate)?.let { createXma.safe(it) }
        }
    }
    vm.forza?.let { st ->
        ForzaDialog(vm, st, onExportAll = { folderPick = FolderPick.FSB; pickFolder.safe(null) })
    }

    vm.awcReplaceRequest?.let { AwcReplaceDialog(vm, it) }

    vm.textPreview?.let { (name, text) -> PreviewDialog(name, text) { vm.textPreview = null } }

    vm.model3d?.let { mv -> ModelDialog(mv) { vm.model3d = null } }
    val pickTextureImage = rememberLauncherForActivityResult(PickDocument()) { uri -> vm.replaceTexture(uri) }
    val pickTextureFolder = rememberLauncherForActivityResult(PickTree()) { uri -> vm.exportAllTextures(uri) }
    val createTexturePng = rememberLauncherForActivityResult(SaveDocument("image/png")) { uri -> vm.exportTexturePng(uri) }
    vm.textures?.let { (name, file) ->
        TextureDialog(
            name, file, vm.textureVersion,
            onExport = { t -> vm.texturePending = t; createTexturePng.safe(t.name + ".png") },
            onReplace = { t -> vm.texturePending = t; pickTextureImage.safe(arrayOf("image/*")) },
            onExportAll = { pickTextureFolder.safe(null) },
            onClose = { vm.textures = null },
        )
    }

    vm.importPlan?.let { ImportDialog(vm, it) }
    vm.renaming?.let { e ->
        NameDialog("Renombrar", e.name, "Renombrar", onDismiss = { vm.renaming = null }) { vm.rename(e, it) }
    }
    if (vm.creatingFolder) {
        NameDialog("Nueva carpeta", "", "Crear", onDismiss = { vm.creatingFolder = false }) { vm.createFolder(it) }
    }
    vm.confirm?.let { c ->
        AlertDialog(
            onDismissRequest = { vm.confirm = null },
            title = { Text(c.title) },
            text = { Text(c.text) },
            confirmButton = {
                TextButton(onClick = {
                    vm.confirm = null
                    c.onConfirm()
                }) { Text(c.confirmLabel) }
            },
            dismissButton = { TextButton(onClick = { vm.confirm = null }) { Text("Cancelar") } },
        )
    }

    vm.message?.let { msg ->
        AlertDialog(
            onDismissRequest = { vm.message = null },
            confirmButton = { TextButton(onClick = { vm.message = null }) { Text("Aceptar") } },
            text = { Text(msg, modifier = Modifier.verticalScroll(rememberScrollState())) },
        )
    }

    val busy by vm.busy.collectAsStateWithLifecycle()
    busy?.let { b ->
        AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text(b.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column {
                    if (b.detail.isNotEmpty()) {
                        Text(b.detail, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                    }
                    val p = b.progress
                    if (p == null) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(progress = { p.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        Text("${(p * 100).toInt().coerceIn(0, 100)} %", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { vm.cancelTask() }) { Text("Cancelar") } },
        )
    }
}

class BrowserActions(
    val exportFile: (RpfFileEntry) -> Unit,
    val exportFolder: (RpfDirectory) -> Unit,
    val exportMany: (List<RpfEntry>) -> Unit,
    val importFiles: () -> Unit,
    val importFolder: () -> Unit,
    /** Importa lo que hay dentro de una carpeta (sin crear la carpeta), mezclándolo con la actual. */
    val importFolderContents: () -> Unit,
    val replaceFile: (RpfFileEntry) -> Unit,
    val saveAs: (String) -> Unit,
    val exportListing: (RpfDirectory) -> Unit = {},
)

// ---------------------------------------------------------------- inicio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    vm: AppViewModel,
    onOpenRpf: () -> Unit,
    onLoadKey: () -> Unit,
    onOpenForza: () -> Unit,
    onConvertAudio: () -> Unit,
    onOpenAwcFile: () -> Unit,
    onEditAwc: () -> Unit,
    onOpenGroup: () -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text("LibertyV") }) }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Explorador y editor de archivos RPF de Grand Theft Auto V para PlayStation 3 y Xbox 360.",
                style = MaterialTheme.typography.bodyLarge,
            )

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Claves de cifrado", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Los RPF de consola van cifrados. Carga tu key_xbox360.dat o key_ps3.dat " +
                            "(se guarda dentro de la app; se comprueba que sea la correcta).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    for (p in ConsolePlatform.entries) {
                        val ok = vm.keys.containsKey(p)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (ok) "✅" else "⬜", fontSize = 20.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.displayName, fontWeight = FontWeight.SemiBold)
                                Text(if (ok) "Clave cargada" else "Falta ${p.keyFileName}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (ok) TextButton(onClick = { vm.deleteKey(p) }) { Text("Quitar") }
                        }
                    }
                    run {
                        val ok4 = vm.gta4Key != null
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (ok4) "✅" else "⬜", fontSize = 20.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text("GTA IV · Xbox 360", fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (ok4) "Clave cargada (solo lectura)" else "Falta ${com.libertyv.core.Gta4Key.FILE_NAME}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (ok4) TextButton(onClick = { vm.deleteGta4Key() }) { Text("Quitar") }
                        }
                    }
                    FilledTonalButton(onClick = onLoadKey, modifier = Modifier.fillMaxWidth()) { Text("Cargar clave (.dat)") }
                }
            }

            Button(
                onClick = onOpenRpf,
                enabled = vm.keys.isNotEmpty() || vm.gta4Key != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) { Text("2. Abrir archivo RPF", fontSize = 18.sp) }
            if (vm.keys.isEmpty() && vm.gta4Key == null) {
                Text("Primero carga al menos una clave.", style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = onOpenGroup,
                enabled = vm.keys.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = androidx.compose.ui.graphics.Color(0xFF2F6FEB),
                    contentColor = androidx.compose.ui.graphics.Color.White,
                ),
            ) { Text("🔵 Abrir varios RPF juntos", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            vm.rpfGroup?.let { g -> RpfGroupCard(vm, g) }

            Button(
                onClick = onOpenForza,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = com.libertyv.app.ui.ForzaColors.Orange,
                    contentColor = androidx.compose.ui.graphics.Color(0xFF1B0D00),
                ),
            ) { Text("🏁 Forza · sonidos (.fsb)", fontSize = 18.sp, fontWeight = FontWeight.Bold) }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Al exportar recursos", style = MaterialTheme.typography.titleMedium)
                    Text("Modelos, texturas, scripts… (.xft, .xtd, .xsc, .cft…)", style = MaterialTheme.typography.bodySmall)
                    for (m in ResourceExportMode.entries) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(selected = vm.resourceMode == m, onClick = { vm.chooseResourceMode(m) })
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = vm.resourceMode == m, onClick = { vm.chooseResourceMode(m) })
                            Column {
                                Text(m.label)
                                Text(m.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Text(
                        "Para editar un recurso y volver a meterlo, expórtalo en modo RSC7.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Text(
                    "Mantén pulsado un archivo o carpeta para seleccionarlo (copiar al móvil, renombrar, borrar). " +
                        "En el menú ⋮ puedes importar, crear carpetas y guardar. " +
                        "Los cambios no se escriben hasta que pulsas «Guardar».",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            val pickerCtx = androidx.compose.ui.platform.LocalContext.current
            var useBd by remember { mutableStateOf(BdPicker.enabled(pickerCtx)) }
            val bdInstalled = remember { BdPicker.installed(pickerCtx) }
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Elegir archivos con BD Files", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (bdInstalled) "Abrir, guardar y elegir carpetas con BD Files en vez del selector de Android. " +
                                "Aunque esté apagado, se usa BD Files si el selector de Android está desactivado en el móvil."
                            else "BD Files no está instalado en este móvil.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = useBd && bdInstalled, enabled = bdInstalled,
                        onCheckedChange = { useBd = it; BdPicker.setEnabled(pickerCtx, it) },
                    )
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Convertir", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Para convertir, editar o crear audio sin abrir ningún RPF.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    FilledTonalButton(onClick = onConvertAudio, modifier = Modifier.fillMaxWidth()) {
                        Text("Audio del móvil → XMA (.xma)")
                    }
                    FilledTonalButton(onClick = onOpenAwcFile, modifier = Modifier.fillMaxWidth()) {
                        Text("AWC suelto → WAV")
                    }
                    FilledTonalButton(onClick = onOpenForza, modifier = Modifier.fillMaxWidth()) {
                        Text("FSB de Forza → WAV")
                    }
                    FilledTonalButton(onClick = onEditAwc, modifier = Modifier.fillMaxWidth()) {
                        Text("Editar AWC ya existente")
                    }
                    FilledTonalButton(onClick = { vm.awcNewAsk = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Crear AWC desde cero")
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- explorador

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowserScreen(vm: AppViewModel, actions: BrowserActions) {
    val dir = vm.currentDir ?: return
    val open = vm.current ?: return
    val version = vm.treeVersion
    var searching by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val selecting = vm.marked.isNotEmpty()
    val modified = vm.isModified

    BackHandler {
        if (searching && vm.search.isEmpty() && !selecting) {
            searching = false
        } else {
            vm.back()
        }
    }

    Scaffold(
        topBar = {
            if (selecting) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    navigationIcon = { IconButton(onClick = { vm.marked.clear() }) { Icon(Icons.Filled.Close, "Quitar selección") } },
                    title = { Text("${vm.marked.size} seleccionado${if (vm.marked.size == 1) "" else "s"}") },
                    actions = {
                        TextButton(onClick = { actions.exportMany(vm.marked.toList()) }) {
                            Icon(Icons.Filled.Share, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Copiar al móvil")
                        }
                        if (vm.marked.size == 1) {
                            IconButton(onClick = { vm.renaming = vm.marked[0] }) { Icon(Icons.Filled.Edit, "Renombrar") }
                        }
                        IconButton(onClick = { vm.askDelete(vm.marked.toList()) }) { Icon(Icons.Filled.Delete, "Borrar") }
                    },
                )
            } else {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { vm.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") }
                    },
                    title = {
                        Column {
                            Text((if (modified) "• " else "") + open.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                (if (modified) "Sin guardar · " else "") +
                                    "${open.archive.platform.displayName} · /${dir.path.takeIf { dir.parent != null } ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        if (modified) {
                            IconButton(onClick = { vm.save() }) {
                                Icon(Icons.Filled.Check, if (open.isNested) "Aplicar al RPF padre" else "Guardar")
                            }
                        }
                        IconButton(onClick = { searching = !searching; if (!searching) { vm.search = ""; vm.clearDeepSearch() } }) {
                            Icon(Icons.Filled.Search, "Buscar")
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Más opciones") }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Importar archivos…") }, onClick = { menu = false; actions.importFiles() })
                                DropdownMenuItem(text = { Text("Importar carpeta…") }, onClick = { menu = false; actions.importFolder() })
                                DropdownMenuItem(
                                    text = { Text("Importar contenido de carpeta…") },
                                    onClick = { menu = false; actions.importFolderContents() },
                                )
                                DropdownMenuItem(text = { Text("Nueva carpeta") }, onClick = { menu = false; vm.creatingFolder = true })
                                HorizontalDivider()
                                if (open.isNested) {
                                    DropdownMenuItem(
                                        text = { Text("Aplicar cambios al RPF padre") },
                                        enabled = modified,
                                        onClick = { menu = false; vm.applyToParent() },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Aplicar sin mover nada (pocos cambios)") },
                                        enabled = modified,
                                        onClick = { menu = false; vm.saveWithoutMoving() },
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text("Guardar") },
                                        enabled = modified && open.uri != null,
                                        onClick = { menu = false; vm.save() },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Guardar sin mover nada (pocos cambios)") },
                                        enabled = modified && open.uri != null,
                                        onClick = { menu = false; vm.saveWithoutMoving() },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Guardar como…") },
                                        onClick = { menu = false; actions.saveAs(open.title) },
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(text = { Text("Exportar esta carpeta…") }, onClick = { menu = false; actions.exportFolder(dir) })
                                DropdownMenuItem(text = { Text("Exportar la lista de contenido (.txt)") }, onClick = { menu = false; actions.exportListing(dir) })
                                DropdownMenuItem(text = { Text("Cerrar RPF") }, onClick = { menu = false; vm.closeAll() })
                            }
                        }
                    },
                )
            }
        },
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize(),
        ) {
            if (searching && !selecting) {
                OutlinedTextField(
                    value = vm.search,
                    onValueChange = { vm.search = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    singleLine = true,
                    placeholder = { Text(if (vm.deepSearch) "Buscar en este RPF y en los de dentro…" else "Buscar en todo el RPF…") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { if (vm.deepSearch) vm.runDeepSearch(vm.search) }),
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = vm.deepSearch, onCheckedChange = { vm.deepSearch = it; vm.clearDeepSearch() })
                    Text("También dentro de los RPF de dentro", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    if (vm.deepSearch) TextButton(onClick = { vm.runDeepSearch(vm.search) }) { Text("Buscar") }
                }
            }
            val deep = vm.deepHits
            if (searching && !selecting && vm.deepSearch && deep != null) {
                Text(vm.deepInfo, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                HorizontalDivider()
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(deep) { h ->
                        Column(
                            Modifier.fillMaxWidth().clickable { vm.openDeepHit(h) }.padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text((if (h.isDirectory) "📁 " else "") + h.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                h.displayPath + if (!h.isDirectory) " · ${formatSize(h.size)}" else "",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(Modifier.padding(start = 16.dp))
                    }
                }
                return@Column
            }

            val query = vm.search.trim()
            val entries: List<RpfEntry> = remember(dir, query, version) {
                if (query.isEmpty()) {
                    dir.children
                } else {
                    open.archive.root.allFiles().filter { it.name.contains(query, ignoreCase = true) }.take(1000)
                }
            }

            if (query.isEmpty()) {
                val files = remember(dir, version) { dir.allFiles() }
                Text(
                    "${dir.children.size} elementos · ${files.size} archivos en total · ${formatSize(files.sumOf { it.size })}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            } else {
                Text(
                    if (entries.size >= 1000) "Más de 1000 resultados (se muestran 1000)" else "${entries.size} resultados",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            HorizontalDivider()

            if (entries.isEmpty() && query.isEmpty()) {
                Text(
                    "Carpeta vacía. Usa el menú ⋮ para importar archivos.",
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(entries) { e ->
                    val isMarked = vm.marked.any { it === e }
                    EntryRow(
                        e,
                        showPath = query.isNotEmpty(),
                        marked = isMarked,
                        onClick = {
                            when {
                                selecting -> vm.toggleMark(e)
                                e is RpfDirectory -> vm.enter(e)
                                e is RpfFileEntry -> vm.selected = e
                            }
                        },
                        onLongClick = { vm.toggleMark(e) },
                    )
                    HorizontalDivider(Modifier.padding(start = 56.dp))
                }
            }
        }
    }
}

private fun iconFor(e: RpfEntry): String = when {
    e is RpfDirectory -> "📁"
    e.extension == "rpf" -> "📦"
    e.extension == "awc" -> "🎵"
    e.extension == "xtd" -> "🖼️"
    e.extension in setOf("xdr", "xdd", "xft") -> "🧊"
    e is RpfResource -> "🧩"
    e.extension in setOf("xml", "meta", "txt", "dat", "ide", "ipl", "ymt", "cfg", "ini", "csv", "lua") -> "📝"
    else -> "📄"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryRow(e: RpfEntry, showPath: Boolean, marked: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (marked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (marked) "☑️" else iconFor(e), fontSize = 24.sp, modifier = Modifier.size(32.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            // nombre completo, hasta 20 renglones (antes se cortaba con «…»)
            Text(e.name, maxLines = 20, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            val sub = when (e) {
                is RpfDirectory -> "${e.children.size} elementos"
                is RpfFileEntry -> buildString {
                    append(formatSize(e.size))
                    if (e is RpfResource) append(" · recurso v${e.version}")
                    if (e is RpfRegularFile && e.isCompressed) append(" · comprimido")
                    if ((e is RpfRegularFile && e.isEncrypted) || (e is RpfResource && e.isEncrypted)) append(" · cifrado")
                    if (e.isImported) append(" · nuevo")
                }
            }
            Text(
                if (showPath) "${e.path} · $sub" else sub,
                style = MaterialTheme.typography.bodySmall,
                maxLines = if (showPath) 20 else 1,
                overflow = TextOverflow.Ellipsis,
                color = if (e is RpfFileEntry && e.isImported) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------- hoja de archivo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileSheet(vm: AppViewModel, e: RpfFileEntry, actions: BrowserActions) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { vm.selected = null }, sheetState = state) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(iconFor(e), fontSize = 28.sp)
                Spacer(Modifier.width(8.dp))
                Text(e.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(e.path, style = MaterialTheme.typography.bodySmall)
            InfoLine("Tamaño", formatSize(e.size))
            InfoLine("Ocupa en el RPF", if (e.isImported) "se calcula al guardar" else formatSize(e.storedSize))
            when (e) {
                is RpfRegularFile -> {
                    InfoLine("Comprimido", if (e.isCompressed) "Sí" else "No")
                    InfoLine("Cifrado", if (e.isEncrypted) "Sí" else "No")
                }
                is RpfResource -> {
                    InfoLine("Recurso", "tipo ${e.resourceType}, versión ${e.version}")
                    InfoLine("System / Graphics", "${formatSize(e.systemSize)} / ${formatSize(e.graphicsSize)}")
                    InfoLine("Cifrado", if (e.isEncrypted) "Sí" else "No")
                }
            }
            if (e.isImported) {
                Text("Archivo nuevo: se escribirá al guardar el RPF.", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))

            if (e.extension == "rpf") {
                Button(onClick = { vm.selected = null; vm.openNestedRpf(e) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Abrir este RPF")
                }
            }
            if (e is RpfResource && e.extension in setOf("xdr", "xdd", "xft")) {
                Button(onClick = { vm.selected = null; vm.openModel(e) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Ver modelo 3D")
                }
            }
            if (e is RpfResource && e.extension == "xtd") {
                Button(onClick = { vm.selected = null; vm.openTextures(e) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Ver texturas")
                }
            }
            if (e.extension == "awc") {
                Button(onClick = { vm.selected = null; vm.openAwc(e) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Escuchar / exportar a WAV")
                }
            }
            FilledTonalButton(onClick = { vm.selected = null; actions.exportFile(e) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (e is RpfResource) "Exportar (${vm.resourceMode.label})" else "Exportar")
            }
            OutlinedButton(onClick = { vm.selected = null; vm.preview(e) }, modifier = Modifier.fillMaxWidth()) {
                Text("Ver contenido")
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text("Editar", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = { vm.selected = null; actions.replaceFile(e) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (e is RpfResource) "Reemplazar (archivo RSC7)…" else "Reemplazar por otro archivo…")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.selected = null; vm.renaming = e }, modifier = Modifier.weight(1f)) {
                    Text("Renombrar")
                }
                OutlinedButton(onClick = { vm.askDelete(listOf(e)) }, modifier = Modifier.weight(1f)) {
                    Text("Borrar", color = MaterialTheme.colorScheme.error)
                }
            }
            if (e.extension == "awc") {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("Convertir", style = MaterialTheme.typography.titleSmall)
                Text(
                    "¿Sin ganas de convertir el audio antes? Elige aquí un audio de tu móvil o un sonido de Forza y se " +
                        "convierte solo al formato de la Xbox 360 y se mete en la pista.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(onClick = { vm.selected = null; vm.openAwc(e) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Reemplazar el audio de una pista…")
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

// ---------------------------------------------------------------- audio

@Composable
private fun AwcDialog(
    vm: AppViewModel, st: com.libertyv.app.AwcState, onExportAll: () -> Unit, onReplace: (com.libertyv.core.audio.AwcTrack) -> Unit,
    onCreate: () -> Unit, onReplaceSong: () -> Unit, onSave: () -> Unit,
) {
    val song = st.awc.isMultiChannel
    AlertDialog(
        onDismissRequest = { vm.requestCloseAwc() },
        title = { Text(st.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            LazyColumn {
                item {
                    Text(
                        (if (song) "Canción de ${st.awc.tracks.size} canal(es)" else "${st.awc.tracks.size} pista(s)") +
                            if (st.dirty) " · sin guardar" else "",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (st.canReplace) item {
                    if (song) TextButton(onClick = onReplaceSong) { Text("Cambiar la canción entera…") }
                    else TextButton(onClick = onCreate) { Text(if (st.editing) "Cambiar varias pistas de una vez…" else "Crear AWC con mis audios (mismas pistas)…") }
                }
                items(st.awc.tracks, key = { it.id }) { t ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        val i = st.awc.tracks.indexOf(t)
                        val label = if (song && st.awc.tracks.size == 2) (if (i == 0) "Canal izquierdo" else "Canal derecho")
                        else st.names[t.id] ?: "Pista ${t.id}"
                        val secs = t.durationSeconds.toInt()
                        Text(label, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("%d:%02d · %d Hz".format(secs / 60, secs % 60, t.sampleRate), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            if (vm.playingTrack == t.id) {
                                TextButton(onClick = { vm.stopAudio() }) { Text("⏹ Parar") }
                            } else {
                                TextButton(onClick = { vm.playTrack(t) }) { Text("▶ Escuchar") }
                            }
                            if (st.canReplace) TextButton(onClick = { onReplace(t) }) { Text("Reemplazar") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (st.editing) TextButton(onClick = onSave) { Text("Guardar AWC…") }
            else TextButton(onClick = onExportAll) { Text("Exportar WAV") }
        },
        dismissButton = { TextButton(onClick = { vm.requestCloseAwc() }) { Text("Cerrar") } },
    )
}

/** «Crear AWC desde cero»: qué se va a crear. */
@Composable
private fun AwcNewDialog(onSong: () -> Unit, onLoose: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("¿Qué vas a crear?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onSong, modifier = Modifier.fillMaxWidth()) { Text("Canción de radio") }
                Text("Un audio, en estéreo y del largo que sea.", style = MaterialTheme.typography.bodySmall)
                FilledTonalButton(onClick = onLoose, modifier = Modifier.fillMaxWidth()) { Text("Efectos o voces") }
                Text("Uno o varios audios cortos, cada uno en su pista.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar") } },
    )
}

@Composable
private fun NewSongDialog(vm: AppViewModel, req: AppViewModel.NewSong) {
    var name by remember(req) { mutableStateOf(vm.gameName(req.fileName)) }
    AlertDialog(
        onDismissRequest = { vm.newSong = null },
        title = { Text("Canción nueva") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(req.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Nombre en el juego") }, modifier = Modifier.fillMaxWidth())
                Text(
                    "El juego encuentra la canción por este nombre. Si va a ocupar el puesto de una que ya existe, " +
                        "escribe el nombre exacto de su AWC (sin .awc).",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = { TextButton(onClick = { vm.createSong(name) }, enabled = name.isNotBlank()) { Text("Crear") } },
        dismissButton = { TextButton(onClick = { vm.newSong = null }) { Text("Cancelar") } },
    )
}

/** Pistas del AWC de efectos: nombre de cada una, si se repite, y la calidad de todas. */
@Composable
private fun NewTracksDialog(vm: AppViewModel, list: List<AppViewModel.NewTrack>, onAdd: () -> Unit) {
    var file by remember { mutableStateOf(list.firstOrNull()?.name ?: "nuevo") }
    var rate by remember { mutableStateOf(32000) }
    var kbps by remember { mutableStateOf(80) }
    AlertDialog(
        // Un toque fuera sin querer borraría los nombres ya escritos.
        onDismissRequest = {},
        title = { Text("AWC nuevo") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    OutlinedTextField(value = file, onValueChange = { file = it }, singleLine = true, label = { Text("Nombre del AWC") }, modifier = Modifier.fillMaxWidth())
                    Text(
                        "Cada pista necesita el nombre (o el número de id) con el que el juego la busca. " +
                            "Si vas a imitar un AWC del juego, copia los números que salen al abrirlo.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                items(list.size) { i ->
                    val t = list[i]
                    Column {
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Text(t.fileName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        OutlinedTextField(value = t.name, onValueChange = { t.name = it }, singleLine = true, label = { Text("Pista ${i + 1}") }, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(checked = t.loop, onCheckedChange = { t.loop = it })
                            Text("Se repite sin parar", modifier = Modifier.weight(1f))
                            IconButton(onClick = { vm.newTracks = list - t }) { Icon(Icons.Filled.Delete, "Quitar") }
                        }
                    }
                }
                item {
                    TextButton(onClick = onAdd) { Text("Añadir más audios…") }
                    Text("Calidad", fontWeight = FontWeight.Medium)
                    for ((k, r, label) in listOf(Triple(56, 24000, "Como el juego"), Triple(80, 32000, "Buena"), Triple(128, 44100, "Alta (pesa más)"))) {
                        val on = kbps == k
                        Row(Modifier.fillMaxWidth().selectable(selected = on, onClick = { kbps = k; rate = r }), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = on, onClick = { kbps = k; rate = r })
                            Text("$label · $r Hz")
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.createLoose(file, rate, kbps) }, enabled = list.isNotEmpty() && file.isNotBlank()) { Text("Crear") } },
        dismissButton = { TextButton(onClick = { vm.newTracks = null }) { Text("Cancelar") } },
    )
}

/** Opciones para codificar el audio nuevo: peso (kbps) y frecuencia. */
@Composable
private fun AwcReplaceDialog(vm: AppViewModel, req: com.libertyv.app.AwcReplaceRequest) {
    val rates = listOf(24000, 32000, 44100, 48000)
    var rate by remember(req) { mutableStateOf(rates.firstOrNull { it >= req.track.sampleRate } ?: 24000) }
    var kbps by remember(req) { mutableStateOf(56) }
    AlertDialog(
        onDismissRequest = { vm.cancelAwcReplace() },
        title = { Text("Reemplazar pista ${req.track.id}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Audio nuevo: ${req.name}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Se convierte a XMA2 mono, el formato de la Xbox 360. El audio original de la pista dura " +
                        "%.1f s.".format(req.track.durationSeconds),
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                Text("Peso máximo (el del juego ronda 56 kbps)", fontWeight = FontWeight.Medium)
                for (k in listOf(41, 56, 80, 128)) {
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = kbps == k, onClick = { kbps = k }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = kbps == k, onClick = { kbps = k })
                        Text("$k kbps" + when (k) { 41 -> " · pequeño"; 56 -> " · como el juego"; 128 -> " · calidad alta"; else -> "" })
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (vm.awcState?.editing != true) Row(
                    Modifier.fillMaxWidth().selectable(selected = vm.fitInSlot, onClick = { vm.fitInSlot = !vm.fitInSlot }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Checkbox(checked = vm.fitInSlot, onCheckedChange = { vm.fitInSlot = it })
                    Column {
                        Text("Que quepa en el hueco original")
                        Text(
                            "El audio se ajusta (más ruido o más corto) para no pasar del tamaño del original. Así «Guardar» escribe solo ese AWC: rápido y sin tocar el resto del RPF. Imprescindible en RPF de varios GB.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Frecuencia", fontWeight = FontWeight.Medium)
                for (r in rates) {
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = rate == r, onClick = { rate = r }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = rate == r, onClick = { rate = r })
                        Text("$r Hz" + if (r == 24000) " · la habitual del juego" else "")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.applyAwcReplace(kbps, rate) }) { Text("Reemplazar") } },
        dismissButton = { TextButton(onClick = { vm.cancelAwcReplace() }) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------- vista previa

@Composable
private fun PreviewDialog(name: String, text: String, onClose: () -> Unit) {
    val lines = remember(text) { text.lines() }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(Modifier.fillMaxSize().padding(12.dp)) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Cerrar") }
                }
                HorizontalDivider()
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                    items(lines.size) { i ->
                        Text(lines[i], fontFamily = FontFamily.Monospace, fontSize = 12.sp, softWrap = true)
                    }
                }
            }
        }
    }
}


/** Tabla para confirmar qué audio va en cada pista antes de crear el AWC. */
@Composable
private fun AwcCreateDialog(vm: AppViewModel, plan: AppViewModel.AwcCreatePlan) {
    val items = remember(plan) {
        androidx.compose.runtime.mutableStateListOf<AppViewModel.AwcCreatePart?>().apply { addAll(plan.parts); addAll(plan.extra) }
    }
    val n = plan.tracks.size
    fun swap(a: Int, b: Int) { if (a in items.indices && b in items.indices) { val t = items[a]; items[a] = items[b]; items[b] = t } }
    AlertDialog(
        onDismissRequest = { vm.cancelAwcCreate() },
        title = { Text("Orden de las pistas") },
        text = {
            LazyColumn {
                item {
                    Text(
                        "Cada audio va a la pista de su fila. Usa ▲ ▼ para cambiar el orden. Las pistas sin audio se quedan como están. " +
                            "Los .xma se meten tal cual; otros audios (WAV, MP3…) se convierten a XMA.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                items(items.size) { i ->
                    val part = items[i]
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            if (i < n) {
                                val t = plan.tracks[i]
                                Text("Pista ${i + 1} · id ${t.id} · %.1f s".format(t.durationSeconds), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            } else {
                                Text("Sobra (no se usa)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            Text(part?.name ?: "— sin cambiar —", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = { swap(i, i - 1) }, enabled = i > 0) { Text("▲") }
                        TextButton(onClick = { swap(i, i + 1) }, enabled = i < items.size - 1) { Text("▼") }
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.buildAwcCreate(items.take(n)) }) { Text("Crear AWC") } },
        dismissButton = { TextButton(onClick = { vm.cancelAwcCreate() }) { Text("Cancelar") } },
    )
}


/** Varios RPF abiertos a la vez: lista y buscador que mira en todos (y en sus RPF de dentro). */
@Composable
private fun RpfGroupCard(vm: AppViewModel, group: List<AppViewModel.GroupMember>) {
    var query by remember { mutableStateOf("") }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${group.size} RPF juntos", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.closeGroup() }) { Text("Cerrar grupo") }
            }
            group.forEachIndexed { i, m ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.openGroupMember(i) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("📦", fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${formatSize(m.size)} · ${m.archive.root.allFiles().size} archivos", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Abrir", color = MaterialTheme.colorScheme.primary)
                }
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar en todos (y en sus RPF de dentro)…") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { vm.searchGroup(query) }),
            )
            Button(onClick = { vm.searchGroup(query) }, modifier = Modifier.fillMaxWidth()) { Text("Buscar en los ${group.size}") }
            val hits = vm.groupHits
            if (hits != null) {
                Text(vm.groupInfo, style = MaterialTheme.typography.bodySmall)
                // Lista corta en la tarjeta: el inicio ya se desplaza entero.
                hits.take(300).forEach { (i, h) ->
                    Column(Modifier.fillMaxWidth().clickable { vm.openGroupMember(i, h) }.padding(vertical = 6.dp)) {
                        Text((if (h.isDirectory) "📁 " else "") + h.name)
                        Text(
                            group[i].name + " › " + h.displayPath + if (!h.isDirectory) " · ${formatSize(h.size)}" else "",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()
                }
                if (hits.size > 300) Text("Se muestran los primeros 300: afina la búsqueda para ver el resto.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
