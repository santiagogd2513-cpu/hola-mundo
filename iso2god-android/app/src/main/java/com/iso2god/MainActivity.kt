package com.iso2god

import android.os.Bundle
import com.iso2god.ui.Icono
import com.iso2god.core.God
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import android.graphics.BitmapFactory
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iso2god.core.IsoReport
import com.iso2god.core.Units
import com.iso2god.ui.FtpViewModel
import com.iso2god.ui.MainViewModel
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation

private val Bg = Color(0xFF0E0F14)
private val CardBg = Color(0xFF181A22)
private val Green = Color(0xFF7CDA45)   // verde Xbox
private val Low = Color(0xFF9AA0AE)
private val Warn = Color(0xFFFFB347)
private val Bad = Color(0xFFFF6B6B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Green, background = Bg, surface = CardBg)) {
                val vm: MainViewModel = viewModel()
                val ftp: FtpViewModel = viewModel()
                // mientras extrae, la pantalla no se apaga (Android podría frenar la app)
                LaunchedEffect(vm.working) {
                    if (vm.working) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                Screen(vm, ftp)
            }
        }
    }
}

@Composable
private fun Screen(vm: MainViewModel, ftp: FtpViewModel) {
    val pickIso = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.pickIso(uri)
    }
    val pickDir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.extractTo(uri)
    }
    val pickGodDest = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.isoToGod(uri)
    }
    val pickGameFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.pickFolder(uri)
    }
    val saveFolderIso = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) vm.folderToIso(uri)
    }
    val pickGod = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.pickGodFolder(uri)
    }
    val pickFolderGodDest = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.folderToGod(uri)
    }
    val pickIcon = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.pickIcon(uri)
    }
    val pickHeader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.pickHeader(uri)
    }
    val pickShortcutIcon = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) ftp.pickIcon(uri)
    }
    val inFtp = vm.mode == MainViewModel.Mode.FTP
    BackHandler(inFtp && ftp.canGoBack) { ftp.back() }
    var showInfo by remember { mutableStateOf(false) }
    if (showInfo) AboutDialog { showInfo = false }
    val saveGodIso = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) vm.godToIso(uri)
    }
    val rep = vm.report
    val idle = !vm.working && !vm.busy && ftp.busy == null
    LazyColumn(
        Modifier.fillMaxSize().background(Bg).safeDrawingPadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ISO 2 GOD", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Green, modifier = Modifier.weight(1f))
                IconButton(onClick = { showInfo = true }) {
                    Icon(Icons.Outlined.Info, "Información de la app", tint = Low)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ModeButton("ISO", vm.mode == MainViewModel.Mode.ISO, idle, Modifier.weight(1f)) { vm.mode = MainViewModel.Mode.ISO }
                ModeButton("Carpeta → ISO", vm.mode == MainViewModel.Mode.FOLDER, idle, Modifier.weight(1f)) { vm.mode = MainViewModel.Mode.FOLDER }
                ModeButton("GOD → ISO", vm.mode == MainViewModel.Mode.GOD, idle, Modifier.weight(1f)) { vm.mode = MainViewModel.Mode.GOD }
            }
            ModeButton("Crear rutas desde FTP", inFtp, idle, Modifier.fillMaxWidth()) { vm.mode = MainViewModel.Mode.FTP }
        }
        when (vm.mode) {
            MainViewModel.Mode.ISO -> {
                item { Text("Abre una ISO: dice qué juego es, la extrae a una carpeta o la convierte a GOD.", color = Low) }
                item {
                    BigButton("Elegir ISO", idle) { pickIso.launch(arrayOf("*/*")) }
                }
                vm.isoName?.let { name -> item { Text(name, color = Color.White, fontWeight = FontWeight.Medium) } }
            }
            MainViewModel.Mode.FOLDER -> {
                item {
                    Text(
                        "Elige la carpeta del juego o de la aplicación. Si el ejecutable está en otra carpeta de adentro o tiene otro nombre, se busca solo.",
                        color = Low,
                    )
                }
                item { BigButton("Elegir carpeta del juego", idle) { pickGameFolder.launch(null) } }
            }
            MainViewModel.Mode.GOD -> {
                item {
                    Text(
                        "Elige la carpeta del juego GOD: puede ser la del Title ID, la 00007000 o la que termina en .data. " +
                            "Se juntan los trozos Data, se comprueba cada bloque y sale una ISO.",
                        color = Low,
                    )
                }
                item { BigButton("Elegir carpeta GOD", idle) { pickGod.launch(null) } }
                item {
                    OutlinedButton(onClick = { pickHeader.launch(arrayOf("*/*")) }, enabled = idle, modifier = Modifier.fillMaxWidth()) {
                        Text("Solo arreglar la cabecera (el archivo de 44 KB)…", color = Color.White)
                    }
                }
            }
            MainViewModel.Mode.FTP -> ftpItems(ftp, idle) { pickShortcutIcon.launch(arrayOf("image/*")) }
        }
        if (!inFtp && vm.busy) item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.padding(end = 12.dp), color = Green)
                Text("Leyendo…", color = Low)
            }
        }
        if (!inFtp) vm.error?.let { e -> item { Text(e, color = Bad, fontWeight = FontWeight.SemiBold) } }
        if (vm.working) item { Progress(vm) }
        if (!inFtp) vm.result?.let { r -> item { Text(r, color = Green, fontWeight = FontWeight.SemiBold) } }

        when (vm.mode) {
            MainViewModel.Mode.FTP -> {}
            MainViewModel.Mode.ISO -> if (rep != null) {
                item { InfoCard(rep) }
                if (!vm.working) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BigButton("Extraer a una carpeta…", idle) { pickDir.launch(null) }
                            Text(
                                "Necesitas ${Units.size(rep.volume.totalBytes)} libres. Se crea una carpeta nueva dentro de la que elijas.",
                                color = Low, fontSize = 13.sp,
                            )
                        }
                    }
                    if (rep.xex != null) item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = vm.godTitle,
                                onValueChange = { vm.godTitle = it.take(63) },
                                label = { Text("Nombre del juego en el GOD") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            MenuOptions(vm, vm.godTitle, rep.xex.discNumber to rep.xex.discCount, idle) { pickIcon.launch(arrayOf("image/*")) }
                            BigButton("Convertir a GOD…", idle) { pickGodDest.launch(null) }
                            Text(
                                "Elige dónde guardarlo: se crea la carpeta ${rep.xex.titleIdHex}/00007000 con el juego adentro. " +
                                    "Necesitas ${Units.size(God.usedSize(rep.volume))} libres.",
                                color = Low, fontSize = 13.sp,
                            )
                        }
                    }
                }
                item { Text("Archivos (${rep.volume.files.size})", color = Green, fontWeight = FontWeight.SemiBold) }
                items(rep.volume.entries) { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(if (e.isDir) "📁" else "📄", modifier = Modifier.width(28.dp))
                        // nombre completo, sin cortarlo
                        Text(e.path, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        if (!e.isDir) Text(Units.size(e.size), color = Low, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            MainViewModel.Mode.FOLDER -> vm.folder?.let { f ->
                if (f.choices.size > 1) items(f.choices) { c ->
                    OutlinedButton(onClick = { vm.chooseLaunch(c) }, enabled = idle, modifier = Modifier.fillMaxWidth()) {
                        Text((if (f.chosen === c) "✓ " else "") + c.path + "  (" + c.info.titleIdHex + ")", color = if (f.chosen === c) Green else Color.White)
                    }
                }
                item {
                    InfoBox {
                        Line("Carpeta", f.name)
                        f.xex?.let { x ->
                            Line("Title ID", x.titleIdHex, mono = true)
                            Line("Media ID", x.mediaIdHex, mono = true)
                            Line("Versión", x.versionText)
                            if (x.discCount > 0) Line("Disco", "${x.discNumber} de ${x.discCount}")
                        }
                        if (f.chosen != null || f.choices.isEmpty()) {
                            Line("Archivos", "${f.plan.fileCount} (${Units.size(f.plan.dataBytes)})")
                            Line("ISO quedará de", Units.size(f.plan.imageBytes))
                        }
                        f.chosen?.let { c ->
                            if (c.renamed || c.folderPath.isNotEmpty()) Line("Ejecutable", c.path)
                            if (c.renamed) Text("Adentro del GOD o la ISO se llamará default.xex. En tu carpeta no se cambia nada.", color = Low, fontSize = 13.sp)
                            if (c.folderPath.isNotEmpty()) Text("Solo entra lo que hay en «${c.folderPath}». Lo de afuera de esa carpeta no va.", color = Warn, fontSize = 13.sp)
                        }
                        f.warning?.let { Text("⚠ $it", color = Warn, fontSize = 14.sp) }
                    }
                }
                if (!vm.working && (f.chosen != null || f.choices.isEmpty())) item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BigButton("Crear ISO…", idle) { saveFolderIso.launch(vm.suggestedIsoName()) }
                        Text("Necesitas ${Units.size(f.plan.imageBytes)} libres. Al final se vuelve a abrir la ISO para comprobarla.", color = Low, fontSize = 13.sp)
                    }
                }
                if (!vm.working && f.xex != null) item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = vm.godTitle,
                            onValueChange = { vm.godTitle = it.take(63) },
                            label = { Text("Nombre del juego en el GOD") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MenuOptions(vm, vm.godTitle, f.xex.discNumber to f.xex.discCount, idle) { pickIcon.launch(arrayOf("image/*")) }
                        BigButton("Convertir a GOD…", idle) { pickFolderGodDest.launch(null) }
                        Text(
                            "Va directo de la carpeta al GOD, sin hacer la ISO en medio. Elige dónde guardarlo: se crea " +
                                "${f.xex.titleIdHex}/00007000 con el juego adentro. Necesitas unos ${Units.size(f.plan.imageBytes)} libres.",
                            color = Low, fontSize = 13.sp,
                        )
                    }
                }
            }
            MainViewModel.Mode.GOD -> {
                if (vm.gods.size > 1) {
                    item { Text("Hay ${vm.gods.size} juegos GOD aquí. Toca el que quieres:", color = Color.White) }
                    items(vm.gods) { g ->
                        OutlinedButton(onClick = { vm.chooseGod(g) }, enabled = idle, modifier = Modifier.fillMaxWidth()) {
                            Text((if (vm.god === g) "✓ " else "") + g.label + "  (${g.parts.size} trozos)", color = if (vm.god === g) Green else Color.White)
                        }
                    }
                }
                vm.god?.let { g ->
                    item {
                        InfoBox {
                            Line("Juego", g.label)
                            g.info?.let { i ->
                                Line("Title ID", i.titleIdHex, mono = true)
                                Line("Media ID", i.mediaIdHex, mono = true)
                                if (i.discCount > 0) Line("Disco", "${i.discNumber} de ${i.discCount}")
                            }
                            if (g.parts.isNotEmpty()) Line("Trozos Data", "${g.parts.size} (${Units.size(g.parts.sumOf { it.size })})")
                            g.warning?.let { Text("⚠ $it", color = Warn, fontSize = 14.sp) }
                        }
                    }
                    if (!vm.working && g.parts.isNotEmpty()) item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BigButton("Crear ISO…", idle) { saveGodIso.launch(vm.suggestedGodIsoName()) }
                            Text("Necesitas unos ${Units.size(g.parts.sumOf { it.size })} libres.", color = Low, fontSize = 13.sp)
                        }
                    }
                    if (!vm.working && g.info != null && g.headerBytes != null) item {
                        val no = God.whyNotFixable(g.headerBytes)
                        InfoBox {
                            Text("¿No sale en «Mis juegos» del menú de Microsoft?", color = Green, fontWeight = FontWeight.SemiBold)
                            if (no != null) Text(no, color = Low, fontSize = 14.sp)
                            else {
                                MenuOptions(vm, g.info.title, g.info.discNumber to g.info.discCount, idle, God.hasIcon(g.headerBytes)) {
                                    pickIcon.launch(arrayOf("image/*"))
                                }
                                BigButton("Arreglar la cabecera", idle) { vm.fixHeader() }
                                Text("Tarda un segundo y no toca los trozos Data. No hay que volver a convertir el juego.", color = Low, fontSize = 13.sp)
                                if (vm.hasBackup(g)) TextButton(onClick = { vm.undoHeader() }, enabled = idle) { Text("Volver a la cabecera de antes", color = Warn) }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** La pestaña «Crear rutas desde FTP»: los datos de la consola, sus carpetas o el acceso que se va a crear. */
private fun LazyListScope.ftpItems(ftp: FtpViewModel, idle: Boolean, onPickIcon: () -> Unit) {
    val t = ftp.target
    if (!ftp.connected) {
        item {
            Text("Entra a la consola, toca un programa (.xex) y sale su acceso directo en «Mis juegos». El programa se queda donde está.", color = Low)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("IP de la consola", ftp.host, idle, Modifier.weight(2f)) { ftp.host = it }
                    Field("Puerto", ftp.port, idle, Modifier.weight(1f), KeyboardType.Number) { ftp.port = it }
                }
                Field("Usuario", ftp.user, idle) { ftp.user = it }
                Field("Contraseña", ftp.password, idle, keyboard = KeyboardType.Password) { ftp.password = it }
                Text("Se guardan solo en este celular.", color = Low, fontSize = 13.sp)
            }
        }
        item { BigButton("Conectar", idle) { ftp.connect() } }
    } else if (t == null) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (ftp.path == "/") "Discos de la consola" else ftp.path, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = { ftp.disconnect() }, enabled = idle) { Text("Desconectar", color = Warn) }
            }
        }
        if (ftp.path != "/") item { FtpRow("↑", "Subir una carpeta", null, idle) { ftp.back() } }
    }
    ftp.busy?.let { b ->
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.padding(end = 12.dp), color = Green)
                Text(b, color = Low, modifier = Modifier.weight(1f))
            }
        }
    }
    ftp.error?.let { e -> item { Text(e, color = Bad, fontWeight = FontWeight.SemiBold) } }
    if (ftp.connected && t == null) {
        items(ftp.entries) { e -> FtpRow(if (e.isDir) "📁" else "🎮", e.name, if (e.isDir) null else Units.size(e.size), idle) { ftp.open(e) } }
        item {
            val n = ftp.others
            Text(
                when {
                    ftp.entries.isEmpty() && n == 0 -> "Esta carpeta está vacía."
                    ftp.entries.isEmpty() -> "Aquí no hay carpetas ni programas."
                    n > 0 -> "Hay $n archivo${if (n == 1) "" else "s"} más que no ${if (n == 1) "es un programa" else "son programas"}."
                    else -> ""
                },
                color = Low, fontSize = 13.sp,
            )
        }
    }
    if (ftp.connected && t != null) {
        item {
            InfoBox {
                Line("Apunta a", t.shown)
                Line("Title ID", if (t.titleId == 0L) "no trae" else "%08X".format(t.titleId), mono = t.titleId != 0L)
                Line("Pesa", Units.size(t.size))
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Field("Nombre en «Mis juegos»", ftp.title, idle) { ftp.title = it.take(63) }
                IconPicker(ftp.icon, ftp.title, idle, false, onPickIcon)
                BigButton("Crear acceso directo", idle) { ftp.create() }
                OutlinedButton(onClick = { ftp.back() }, enabled = idle, modifier = Modifier.fillMaxWidth()) { Text("Escoger otro programa", color = Color.White) }
            }
        }
        ftp.result?.let { r -> item { Text(r, color = Green, fontWeight = FontWeight.SemiBold) } }
    }
}

@Composable
private fun FtpRow(mark: String, name: String, detail: String?, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(mark, color = Color.White, modifier = Modifier.width(32.dp))
        Text(name, color = Color.White, modifier = Modifier.weight(1f))
        if (detail != null) Text(detail, color = Low, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun Field(
    label: String, value: String, enabled: Boolean, modifier: Modifier = Modifier.fillMaxWidth(),
    keyboard: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit,
) = OutlinedTextField(
    value = value, onValueChange = onChange, label = { Text(label) }, enabled = enabled, singleLine = true, modifier = modifier,
    keyboardOptions = KeyboardOptions(keyboardType = keyboard),
    visualTransformation = if (keyboard == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None,
)

/** El icono del juego y, si son varios discos, si se marca como disco único. */
@Composable
private fun MenuOptions(vm: MainViewModel, title: String, disc: Pair<Int, Int>, idle: Boolean, hasIcon: Boolean = false, onPick: () -> Unit) {
    IconPicker(vm.icon, title, idle, hasIcon, onPick)
    if (disc.second > 1) Row(
        Modifier.fillMaxWidth().toggleable(vm.singleDisc, enabled = idle, role = Role.Checkbox) { vm.singleDisc = it },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = vm.singleDisc, onCheckedChange = null, enabled = idle, modifier = Modifier.padding(end = 10.dp))
        Text(
            "Marcarlo como disco único. Dice «${disc.first} de ${disc.second}». Úsalo en juegos como GTA V, donde un disco " +
                "solo instala. Si el juego pide cambiar de disco mientras juegas, déjalo sin marcar.",
            color = Color.White, fontSize = 13.sp,
        )
    }
}

/** El icono que va a quedar y el botón para elegir otro. */
@Composable
private fun IconPicker(chosen: ByteArray?, title: String, idle: Boolean, hasIcon: Boolean, onPick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (chosen != null || !hasIcon) {
            val img = remember(chosen, title) {
                val b = chosen ?: Icono.fromTitle(title)
                BitmapFactory.decodeByteArray(b, 0, b.size).asImageBitmap()
            }
            Image(img, "Icono del juego", Modifier.size(64.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                if (chosen != null) "Icono elegido" else if (hasIcon) "Ya trae icono (se queda ese)" else "Icono con las iniciales",
                color = Low, fontSize = 13.sp,
            )
            OutlinedButton(onClick = onPick, enabled = idle) { Text("Elegir imagen…", color = Color.White) }
        }
    }
}

/** Información de la app (el icono de la «i»). */
@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text("ISO 2 GOD", color = Green, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Line("Versión", "v${BuildConfig.VERSION_NAME}")
                Line("Compilación", "número ${BuildConfig.BUILD_NUMBER}")
                Line("Autor original", BuildConfig.ORIGINAL_AUTHOR)
                Line("Adaptación hecha por", BuildConfig.ADAPTED_BY)
                Spacer(Modifier.height(4.dp))
                Text(
                    "El formato GOD se armó siguiendo cómo lo hace iso2god-rs (de iliazeus), otra versión libre de Iso2God.",
                    color = Low, fontSize = 13.sp,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar", color = Green) } },
    )
}

@Composable
private fun ModeButton(text: String, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    if (selected) {
        Button(
            onClick = onClick, enabled = enabled, modifier = modifier,
            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.Black),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        ) { Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
    } else {
        OutlinedButton(
            onClick = onClick, enabled = enabled, modifier = modifier,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        ) { Text(text, fontSize = 13.sp, color = Color.White) }
    }
}

@Composable
private fun BigButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.Black),
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
}

@Composable
private fun Progress(vm: MainViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val f = if (vm.total > 0) (vm.done.toFloat() / vm.total).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(progress = { f }, modifier = Modifier.fillMaxWidth(), color = Green)
        Text("${(f * 100).toInt()} %  ·  ${Units.size(vm.done)} de ${Units.size(vm.total)}", color = Color.White)
        Text(vm.current, color = Low, fontSize = 13.sp)
        Text("No cierres la app mientras trabaja.", color = Warn, fontSize = 13.sp)
        OutlinedButton(onClick = { vm.cancelWork() }) { Text("Cancelar", color = Bad) }
    }
}

@Composable
private fun InfoBox(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}

@Composable
private fun InfoCard(rep: IsoReport) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val x = rep.xex
            if (x != null) {
                Line("Title ID", x.titleIdHex, mono = true)
                Line("Media ID", x.mediaIdHex, mono = true)
                Line("Versión", x.versionText)
                if (x.discCount > 0) Line("Disco", "${x.discNumber} de ${x.discCount}")
            }
            Line("Formato", rep.volume.layout.label)
            Line("Archivos", "${rep.volume.files.size} (${Units.size(rep.volume.totalBytes)})")
            Line("Tamaño de la ISO", Units.size(rep.fileSize))
            for (w in rep.warnings) Text("⚠ $w", color = Warn, fontSize = 14.sp)
            if (x != null && rep.warnings.isEmpty()) Text("✓ La ISO se lee bien", color = Green, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Line(label: String, value: String, mono: Boolean = false) {
    Row {
        Text(label, color = Low, modifier = Modifier.width(130.dp))
        Text(value, color = Color.White, fontWeight = FontWeight.Medium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default, modifier = Modifier.weight(1f))
    }
}
