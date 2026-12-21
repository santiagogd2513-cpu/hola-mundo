package com.iso2god

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.iso2god.ui.MainViewModel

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
                // mientras extrae, la pantalla no se apaga (Android podría frenar la app)
                LaunchedEffect(vm.working) {
                    if (vm.working) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                Screen(vm)
            }
        }
    }
}

@Composable
private fun Screen(vm: MainViewModel) {
    val pickIso = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.pickIso(uri)
    }
    val pickDir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.extractTo(uri)
    }
    val rep = vm.report
    LazyColumn(
        Modifier.fillMaxSize().background(Bg).safeDrawingPadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            Text("ISO 2 GOD", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Green)
            Text("Paso 1: abrir la ISO, ver qué juego es y extraerla", color = Low)
        }
        item {
            Button(
                onClick = { pickIso.launch(arrayOf("*/*")) },
                enabled = !vm.working && !vm.busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.Black),
            ) { Text("Elegir ISO", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        }
        vm.isoName?.let { name -> item { Text(name, color = Color.White, fontWeight = FontWeight.Medium) } }
        if (vm.busy) item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.padding(end = 12.dp), color = Green)
                Text("Leyendo la ISO…", color = Low)
            }
        }
        vm.error?.let { e -> item { Text(e, color = Bad, fontWeight = FontWeight.SemiBold) } }
        if (rep != null) {
            item { InfoCard(rep) }
            item {
                if (vm.working) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val f = if (vm.total > 0) vm.done.toFloat() / vm.total else 0f
                        LinearProgressIndicator(progress = { f }, modifier = Modifier.fillMaxWidth(), color = Green)
                        Text("${(f * 100).toInt()} %  ·  ${Units.size(vm.done)} de ${Units.size(vm.total)}", color = Color.White)
                        Text(vm.current, color = Low, fontSize = 13.sp)
                        Text("No cierres la app mientras extrae.", color = Warn, fontSize = 13.sp)
                        OutlinedButton(onClick = { vm.cancelWork() }) { Text("Cancelar", color = Bad) }
                    }
                } else {
                    Button(
                        onClick = { pickDir.launch(null) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.Black),
                    ) { Text("Extraer a una carpeta…", fontWeight = FontWeight.Bold) }
                    Text(
                        "Necesitas ${Units.size(rep.volume.totalBytes)} libres. Se crea una carpeta nueva dentro de la que elijas.",
                        color = Low, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            vm.result?.let { r -> item { Text(r, color = Green, fontWeight = FontWeight.SemiBold) } }
            item { Text("Archivos (${rep.volume.files.size})", color = Green, fontWeight = FontWeight.SemiBold) }
            items(rep.volume.entries) { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text(if (e.isDir) "📁" else "📄", modifier = Modifier.width(28.dp))
                    // nombre completo, sin cortarlo
                    Text(e.path, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    if (!e.isDir) Text(Units.size(e.size), color = Low, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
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
