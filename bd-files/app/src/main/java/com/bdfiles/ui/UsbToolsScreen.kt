package com.bdfiles.ui

import android.hardware.usb.UsbDevice
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bdfiles.AppViewModel
import com.bdfiles.core.FileSource
import com.bdfiles.core.formatSize
import com.bdfiles.ui.theme.BD
import com.bdfiles.usb.CapacityResult
import com.bdfiles.usb.CapacityTest
import com.bdfiles.usb.FatFormatter
import com.bdfiles.usb.FormatException
import com.bdfiles.usb.FormatOptions
import com.bdfiles.usb.FsKind
import com.bdfiles.usb.TestStore
import com.bdfiles.usb.UsbHost
import com.bdfiles.usb.UsbMassStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/** Herramientas de memorias USB: formatear, ver información y detectar el tamaño real. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsbToolsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var revision by remember { mutableStateOf(0) }
    val devices = remember(revision) { UsbHost.devices(ctx) }
    val volumes = remember(revision, vm.volumes) { vm.volumes.filter { it.isUsb || it.removable } }
    var selDevice by remember { mutableStateOf<String?>(null) }
    var selVolume by remember { mutableStateOf<String?>(null) }
    val device: UsbDevice? = devices.firstOrNull { it.deviceName == selDevice } ?: devices.firstOrNull()
    val volume = volumes.firstOrNull { it.key == selVolume } ?: volumes.firstOrNull()

    var showInfo by remember { mutableStateOf(false) }
    var showTest by remember { mutableStateOf(false) }
    var showFormat by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = BD.TextHigh) } },
                title = { Text("Memorias USB") },
                actions = { TextButton(onClick = { revision++; vm.refreshVolumes() }) { Text("Buscar", color = BD.Cyan) } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Conecta la memoria, el disco o el lector con el cable OTG y toca «Buscar». Formatear, abrir el disco de Xbox 360 y copiar un disco piden el permiso especial del USB.",
                style = MaterialTheme.typography.bodySmall, color = BD.TextLow,
            )

            Text("Almacenamiento detectado", style = MaterialTheme.typography.titleSmall, color = BD.Cyan)
            if (volumes.isEmpty()) Text("No veo ninguna memoria. Conéctala y toca «Buscar».", color = BD.TextLow)
            volumes.forEach { v ->
                val selected = v.key == volume?.key
                PickCard(selected, "🔌 ${v.title}", v.path ?: "Necesita permiso de carpeta (se pide al abrirla en el inicio)") { selVolume = v.key }
            }

            Text("Dispositivo USB (para formatear e información)", style = MaterialTheme.typography.titleSmall, color = BD.Cyan)
            if (devices.isEmpty()) Text("Android no muestra ninguna memoria por USB. Prueba otro cable o puerto.", color = BD.TextLow)
            devices.forEach { d ->
                val selected = d.deviceName == device?.deviceName
                val vendor = UsbHost.vendorName(d.vendorId) ?: "código ${"%04X".format(d.vendorId)}"
                PickCard(selected, "🧷 $vendor · ${"%04X".format(d.productId)}", d.deviceName) { selDevice = d.deviceName }
            }

            Spacer(Modifier.height(6.dp))
            // Formatear: el único con el degradado de la app.
            Box(
                Modifier.fillMaxWidth().height(54.dp).background(BD.gradient, RoundedCornerShape(16.dp))
                    .clickable(enabled = device != null) { showFormat = true },
                contentAlignment = Alignment.Center,
            ) { Text("Formatear…", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            OutlinedButton(onClick = { showInfo = true }, modifier = Modifier.fillMaxWidth(), enabled = device != null || volume != null) { Text("Información") }
            OutlinedButton(onClick = { showTest = true }, modifier = Modifier.fillMaxWidth(), enabled = volume != null) { Text("Detectar tamaño real") }
            OutlinedButton(
                onClick = {
                    val d = device ?: return@OutlinedButton
                    UsbHost.requestPermission(ctx, d) { granted ->
                        if (granted) { vm.openXboxDisk(d); onBack() }
                        else vm.message = "Sin el permiso del USB no se puede leer el disco."
                    }
                },
                modifier = Modifier.fillMaxWidth(), enabled = device != null,
            ) { Text("Abrir disco de Xbox 360 (FATX, solo lectura)") }
            OutlinedButton(
                onClick = {
                    val d = device ?: return@OutlinedButton
                    UsbHost.requestPermission(ctx, d) { granted ->
                        if (granted) { vm.ripDisc(d); onBack() }
                        else vm.message = "Sin el permiso del USB no se puede leer el lector."
                    }
                },
                modifier = Modifier.fillMaxWidth(), enabled = device != null,
            ) { Text("Copiar disco (DVD/CD) a ISO") }
            Text(
                "Un disco duro o un lector de DVD necesitan más corriente de la que da el celular por OTG. Si no arranca, " +
                    "conéctalo con un adaptador o hub que tenga su propia alimentación. El ISO queda en Download/BD Files/ISO.",
                style = MaterialTheme.typography.bodySmall, color = BD.TextLow,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showInfo) InfoDialog(vm, device, volume, onClose = { showInfo = false })
    if (showTest && volume != null) TestDialog(vm, volume, onClose = { showTest = false })
    if (showFormat && device != null) FormatDialog(
        scope = scope, device = device, volumeSize = volume?.let { v -> sizeOf(vm, v) } ?: -1L,
        onClose = { showFormat = false; revision++; vm.refreshVolumes() },
    )
}

@Composable
private fun PickCard(selected: Boolean, title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .border(2.dp, if (selected) BD.Pink else BD.Outline, RoundedCornerShape(14.dp))
            .background(BD.SurfaceCard, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(12.dp),
    ) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = BD.TextLow)
    }
}

private fun sourceOf(vm: AppViewModel, v: com.bdfiles.core.StorageVolumes.Volume): Pair<FileSource, String>? {
    val a = vm.volumeAction(v)
    return if (a is AppViewModel.VolumeAction.Open) runCatching { vm.source(a.sourceId) to a.path }.getOrNull() else null
}

private fun sizeOf(vm: AppViewModel, v: com.bdfiles.core.StorageVolumes.Volume): Long = sourceOf(vm, v)?.first?.totalSpace() ?: -1L

// ------------------------------------------------------------------ información

@Composable
private fun InfoDialog(vm: AppViewModel, device: UsbDevice?, volume: com.bdfiles.core.StorageVolumes.Volume?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val rows = remember {
        val l = ArrayList<Pair<String, String>>()
        if (volume != null) {
            l += "Nombre" to volume.title
            volume.path?.let { l += "Ruta" to it }
            sourceOf(vm, volume)?.first?.let { s ->
                val total = s.totalSpace(); val free = s.freeSpace()
                if (total > 0) l += "Tamaño que dice tener" to formatSize(total)
                if (free >= 0) l += "Espacio libre" to formatSize(free)
            }
            volume.path?.let { p -> mountFs(p)?.let { l += "Sistema de archivos" to it } }
            l += "Tipo" to if (volume.isUsb) "Memoria USB" else if (volume.removable) "Tarjeta o extraíble" else "Interno"
        }
        if (device != null) l += UsbHost.describe(ctx, device)
        l
    }
    AlertDialog(
        onDismissRequest = onClose, containerColor = BD.SurfaceCard,
        title = { Text("Información") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { (k, v) ->
                    Column { Text(k, style = MaterialTheme.typography.bodySmall, color = BD.Cyan); Text(v) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Cerrar") } },
    )
}

private fun mountFs(path: String): String? = runCatching {
    File("/proc/mounts").readLines().firstOrNull { l -> l.split(' ').getOrNull(1)?.let { it == path || path.startsWith("$it/") } == true && l.split(' ')[1].length > 5 }
        ?.split(' ')?.getOrNull(2)
}.getOrNull()

// ------------------------------------------------------------------ prueba de tamaño real

private class SourceStore(private val src: FileSource, private val dir: String) : TestStore {
    init { src.mkdirs(dir) }
    override fun freeBytes() = src.freeSpace()
    override fun create(name: String): OutputStream = src.openWrite("$dir/$name")
    override fun open(name: String): InputStream = src.openRead("$dir/$name")
    override fun delete(name: String) { runCatching { src.delete("$dir/$name") } }
    fun removeFolder() { runCatching { src.delete(dir) } }
}

@Composable
private fun TestDialog(vm: AppViewModel, volume: com.bdfiles.core.StorageVolumes.Volume, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(0L) }
    var total by remember { mutableStateOf(1L) }
    var speed by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<CapacityResult?>(null) }
    var cancel by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    val limits = longArrayOf(1L shl 30, 8L shl 30, 0L)

    AlertDialog(
        onDismissRequest = { if (!running) onClose() },
        containerColor = BD.SurfaceCard,
        title = { Text("Detectar tamaño real") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    result != null -> Text(result!!.message, color = if (result!!.ok) BD.Success else BD.Danger)
                    running -> {
                        Text("$phase… ${if (total > 0) (done * 100 / total) else 0} %")
                        LinearProgressIndicator(progress = if (total > 0) done.toFloat() / total else 0f, modifier = Modifier.fillMaxWidth())
                        Text(speed, style = MaterialTheme.typography.bodySmall, color = BD.TextLow)
                    }
                    else -> {
                        Text(
                            "Escribe archivos de prueba en el espacio libre, los lee y los compara. No toca lo que ya tienes y lo borra al terminar. " +
                                "Una memoria falsa falla cuando pasa de su tamaño real.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        listOf("Rápida: 1 GB (detecta falsas de pocos MB o de 1 GB)", "Media: 8 GB", "Completa: todo el espacio libre (puede tardar horas)").forEachIndexed { i, t ->
                            Row(Modifier.fillMaxWidth().clickable { mode = i }, verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = mode == i, onClick = { mode = i }); Text(t, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Text(
                            "Ojo: una falsa de 8 o 32 GB solo se delata al pasar de su tamaño real. Para pillarla, usa «Completa».",
                            style = MaterialTheme.typography.bodySmall, color = BD.Warning,
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                result != null -> TextButton(onClick = onClose) { Text("Cerrar") }
                running -> TextButton(onClick = { cancel = true }) { Text("Cancelar", color = BD.Danger) }
                else -> TextButton(onClick = {
                    val s = sourceOf(vm, volume)
                    if (s == null) { result = CapacityResult(false, 0, -1, "No se puede entrar a esta memoria. Ábrela primero desde el inicio."); return@TextButton }
                    running = true; cancel = false
                    job = scope.launch(Dispatchers.IO) {
                        var store: SourceStore? = null
                        val t0 = System.currentTimeMillis()
                        val r = try {
                            store = SourceStore(s.first, s.second.trimEnd('/') + "/BD_prueba")
                            CapacityTest.run(store, limits[mode], { p, d, t ->
                                phase = p; done = d; total = t
                                val secs = (System.currentTimeMillis() - t0) / 1000.0
                                speed = if (secs > 1) "%.1f MB/s".format(d / 1048576.0 / secs) else ""
                            }, { cancel })
                        } catch (e: Throwable) {
                            CapacityResult(false, 0, -1, "La prueba falló: ${e.message}")
                        } finally {
                            store?.removeFolder()
                        }
                        withContext(Dispatchers.Main) { result = r; running = false }
                    }
                }) { Text("Empezar") }
            }
        },
        dismissButton = { if (!running && result == null) TextButton(onClick = onClose) { Text("Cancelar") } },
    )
}

// ------------------------------------------------------------------ formatear

@Composable
private fun FormatDialog(scope: CoroutineScope, device: UsbDevice, volumeSize: Long, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var fs by remember { mutableStateOf(FsKind.FAT32) }
    var label by remember { mutableStateOf("") }
    var cluster by remember { mutableStateOf(0) }
    var zero by remember { mutableStateOf(false) }
    var confirmText by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(0L) }
    var total by remember { mutableStateOf(1L) }
    var message by remember { mutableStateOf<String?>(null) }
    var cancel by remember { mutableStateOf(false) }
    val clusters = listOf(0, 4096, 8192, 16384, 32768, 65536)

    AlertDialog(
        onDismissRequest = { if (!running) onClose() },
        containerColor = BD.SurfaceCard,
        title = { Text("Formatear") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when {
                    message != null -> Text(message!!)
                    running -> {
                        Text("$phase… ${if (total > 0) (done * 100 / total) else 0} %")
                        LinearProgressIndicator(progress = if (total > 0) done.toFloat() / total else 0f, modifier = Modifier.fillMaxWidth())
                        Text("No desconectes la memoria.", style = MaterialTheme.typography.bodySmall, color = BD.Warning)
                    }
                    else -> {
                        Text("Se borra TODO lo que hay en la memoria. No se puede deshacer.", color = BD.Danger, fontWeight = FontWeight.SemiBold)
                        Text("Sistema de archivos", style = MaterialTheme.typography.bodySmall, color = BD.Cyan)
                        // Uno debajo del otro: con la letra grande no caben al lado.
                        for ((kind, name) in listOf(FsKind.FAT32 to "FAT32 (consolas)", FsKind.FAT16 to "FAT16")) {
                            Row(Modifier.fillMaxWidth().clickable { fs = kind }, verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = fs == kind, onClick = { fs = kind }); Text(name)
                            }
                        }
                        Text("exFAT, NTFS y ext4: próximamente.", style = MaterialTheme.typography.bodySmall, color = BD.TextLow)
                        Text("Tabla de particiones: MBR (GPT: próximamente).", style = MaterialTheme.typography.bodySmall, color = BD.TextLow)
                        OutlinedTextField(
                            value = label, onValueChange = { label = it.take(11) }, singleLine = true,
                            label = { Text("Nombre (hasta 11 letras, sin tildes)") },
                        )
                        Text("Tamaño de cluster", style = MaterialTheme.typography.bodySmall, color = BD.Cyan)
                        // De lado: dos listas hacia abajo, una dentro de otra, cierran la app.
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            clusters.forEach { c ->
                                TextButton(onClick = { cluster = c }) {
                                    Text(if (c == 0) "Auto" else "${c / 1024} KB", color = if (cluster == c) BD.Pink else BD.TextLow, fontWeight = if (cluster == c) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().clickable { zero = !zero }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = zero, onCheckedChange = { zero = it })
                            Text("Borrado total (ceros en toda la memoria; tarda mucho más)", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(
                            value = confirmText, onValueChange = { confirmText = it }, singleLine = true,
                            label = { Text("Escribe FORMATEAR para confirmar") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                message != null -> TextButton(onClick = onClose) { Text("Cerrar") }
                running -> TextButton(onClick = { cancel = true }) { Text("Cancelar", color = BD.Danger) }
                else -> TextButton(enabled = confirmText.trim().equals("FORMATEAR", true), onClick = {
                    running = true; cancel = false; phase = "Pidiendo permiso"
                    UsbHost.requestPermission(ctx, device) { granted ->
                        if (!granted) { running = false; message = "Sin el permiso del USB no se puede formatear."; return@requestPermission }
                        scope.launch(Dispatchers.IO) {
                            var dev: UsbMassStorage? = null
                            val msg = try {
                                val usb = ctx.getSystemService(android.content.Context.USB_SERVICE) as android.hardware.usb.UsbManager
                                dev = UsbMassStorage.open(usb, device)
                                phase = "Formateando"
                                FatFormatter.format(dev, FormatOptions(fs, label, clusters[cluster.coerceIn(0, clusters.size - 1)], zero), { d, t -> done = d; total = t }, { cancel })
                                "Listo: ${fs.title}, ${formatSize(dev.sizeBytes)}. Si Android no la muestra enseguida, desconéctala y vuelve a conectarla."
                            } catch (e: FormatException) {
                                e.message ?: "No se pudo formatear"
                            } catch (e: Throwable) {
                                "Falló: ${e.message}"
                            } finally {
                                runCatching { dev?.close() }
                            }
                            withContext(Dispatchers.Main) { message = msg; running = false }
                        }
                    }
                }) { Text("Formatear", color = BD.Pink) }
            }
        },
        dismissButton = { if (!running && message == null) TextButton(onClick = onClose) { Text("Cancelar") } },
    )
}
