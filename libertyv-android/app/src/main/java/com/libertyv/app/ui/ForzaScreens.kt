package com.libertyv.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.libertyv.app.AppViewModel
import com.libertyv.app.FsbChoice
import com.libertyv.app.ForzaState
import com.libertyv.core.audio.AwcTrack
import com.libertyv.core.audio.FsbSample

/** Colores de la sección de Forza: tema oscuro con naranja (el verde ya es de la interfaz principal). */
object ForzaColors {
    val Orange = Color(0xFFFF8A1F)
    val OrangeSoft = Color(0xFFFFB066)
    val Bg = Color(0xFF0A0A0D)
    val Card = Color(0xFF17171D)
    val Text = Color(0xFFF2EDE6)
    val Low = Color(0xFFA9A39B)
}

private fun secs(s: FsbSample) = "%.2f s".format(s.seconds)

/** Lista de sonidos de un banco de Forza: escuchar y exportar a WAV. */
@Composable
fun ForzaDialog(vm: AppViewModel, st: ForzaState, onExportAll: () -> Unit) {
    Dialog(
        onDismissRequest = { vm.closeForza() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false),
    ) {
        Column(Modifier.fillMaxSize().background(ForzaColors.Bg).statusBarsPadding().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Color(0xFF3A1B00), Color(0xFF1B0D00))))
                    .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("🏁 Sonidos de Forza", color = ForzaColors.Orange, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text(st.name, color = ForzaColors.Low, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { vm.closeForza() }) { Icon(Icons.Filled.Close, "Cerrar", tint = ForzaColors.OrangeSoft) }
            }
            val usable = st.fsb.samples.count { it.usable }
            Text(
                "${st.fsb.samples.size} sonido(s) · $usable se pueden escuchar y exportar",
                color = ForzaColors.Low, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(st.fsb.samples, key = { it.index }) { s ->
                    Card(colors = CardDefaults.cardColors(containerColor = ForzaColors.Card), shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.name, color = ForzaColors.Text, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (s.usable) secs(s) + " · ${s.sampleRate} Hz" + if (s.loopEnd > s.loopStart) " · bucle" else ""
                                    else "Formato no admitido todavía (${if (s.isXma) "${s.channels} canales" else "no es XMA"})",
                                    color = ForzaColors.Low, fontSize = 12.sp,
                                )
                            }
                            if (s.usable) {
                                if (vm.playingFsb == s.index) TextButton(onClick = { vm.stopAudio() }) { Text("⏹ Parar", color = ForzaColors.Orange) }
                                else TextButton(onClick = { vm.playFsb(s) }) { Text("▶ Escuchar", color = ForzaColors.Orange) }
                            }
                        }
                    }
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Para usar uno en GTA: abre un AWC dentro del RPF, pulsa «Reemplazar» en una pista y elige «Un sonido de Forza».",
                    color = ForzaColors.Low, fontSize = 12.sp,
                )
                Button(
                    onClick = onExportAll, enabled = usable > 0, modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForzaColors.Orange, contentColor = Color(0xFF1B0D00)),
                ) { Text("Exportar todo a WAV", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** De dónde sale el audio nuevo de una pista. */
@Composable
fun ReplaceSourceDialog(track: AwcTrack, onMobile: () -> Unit, onForza: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Reemplazar pista ${track.id}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("¿De dónde sale el audio nuevo? Se convierte solo al formato de la Xbox 360.", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onMobile, modifier = Modifier.fillMaxWidth()) { Text("Un audio del móvil (WAV, MP3, M4A…)") }
                Button(
                    onClick = onForza, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ForzaColors.Orange, contentColor = Color(0xFF1B0D00)),
                ) { Text("🏁 Un sonido de Forza (.fsb)") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar") } },
    )
}

/** Elegir el sonido del .fsb y cómo meterlo: tal cual o recodificado. */
@Composable
fun FsbChoiceDialog(vm: AppViewModel, c: FsbChoice) {
    val usable = remember(c) { c.fsb.samples.filter { it.usable } }
    var sel by remember(c) { mutableIntStateOf(usable.first().index) }
    var direct by remember(c) { mutableStateOf(true) }
    var kbps by remember(c) { mutableIntStateOf(56) }
    var rate by remember(c) { mutableIntStateOf(24000) }
    AlertDialog(
        onDismissRequest = { vm.cancelFsbChoice() },
        title = { Text("Sonido de Forza para la pista ${c.track.id}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(c.name, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                for (s in usable) {
                    Row(Modifier.fillMaxWidth().selectable(selected = sel == s.index, onClick = { sel = s.index }), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = sel == s.index, onClick = { sel = s.index }, colors = RadioButtonDefaults.colors(selectedColor = ForzaColors.Orange))
                        Column { Text(s.name); Text(secs(s) + " · ${s.sampleRate} Hz", style = MaterialTheme.typography.bodySmall) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Cómo ponerlo", fontWeight = FontWeight.Medium)
                Row(Modifier.fillMaxWidth().selectable(selected = direct, onClick = { direct = true }), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = direct, onClick = { direct = true }, colors = RadioButtonDefaults.colors(selectedColor = ForzaColors.Orange))
                    Column {
                        Text("Sin recodificar")
                        Text("Usa los mismos datos de Forza: los hizo el codificador de Microsoft. Experimental.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(Modifier.fillMaxWidth().selectable(selected = !direct, onClick = { direct = false }), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !direct, onClick = { direct = false }, colors = RadioButtonDefaults.colors(selectedColor = ForzaColors.Orange))
                    Column {
                        Text("Recodificar")
                        Text("Con el codificador de LibertyV; eliges peso y frecuencia.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(Modifier.fillMaxWidth().selectable(selected = vm.fitInSlot, onClick = { vm.fitInSlot = !vm.fitInSlot }), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = vm.fitInSlot, onCheckedChange = { vm.fitInSlot = it })
                    Column {
                        Text("Que quepa en el hueco original")
                        Text("Solo al recodificar. Así «Guardar» escribe solo ese AWC, sin reescribir el RPF.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (!direct) {
                    Spacer(Modifier.height(6.dp))
                    Text("Peso", fontWeight = FontWeight.Medium)
                    for (k in listOf(41, 56, 80, 128)) {
                        Row(Modifier.fillMaxWidth().selectable(selected = kbps == k, onClick = { kbps = k }), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = kbps == k, onClick = { kbps = k }, colors = RadioButtonDefaults.colors(selectedColor = ForzaColors.Orange))
                            Text("$k kbps")
                        }
                    }
                    Text("Frecuencia", fontWeight = FontWeight.Medium)
                    for (r in listOf(24000, 32000, 44100, 48000)) {
                        Row(Modifier.fillMaxWidth().selectable(selected = rate == r, onClick = { rate = r }), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = rate == r, onClick = { rate = r }, colors = RadioButtonDefaults.colors(selectedColor = ForzaColors.Orange))
                            Text("$r Hz")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.applyFsbReplace(usable.first { it.index == sel }, direct, kbps, rate) }) {
                Text("Reemplazar", color = ForzaColors.Orange)
            }
        },
        dismissButton = { TextButton(onClick = { vm.cancelFsbChoice() }) { Text("Cancelar") } },
    )
}

/** Elegir peso y frecuencia para convertir un audio a XMA fuera de un RPF. */
@Composable
fun ConvertDialog(name: String, onCancel: () -> Unit, onConfirm: (kbps: Int, rate: Int) -> Unit) {
    var kbps by remember { mutableIntStateOf(56) }
    var rate by remember { mutableIntStateOf(24000) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Convertir a XMA") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(name, style = MaterialTheme.typography.bodyMedium)
                Text("Se guarda como .xma (XMA2 mono, el formato de la Xbox 360).", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Text("Peso máximo (el del juego ronda 56 kbps)", fontWeight = FontWeight.Medium)
                for (k in listOf(41, 56, 80, 128)) {
                    Row(Modifier.fillMaxWidth().selectable(selected = kbps == k, onClick = { kbps = k }), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = kbps == k, onClick = { kbps = k })
                        Text("$k kbps")
                    }
                }
                Text("Frecuencia", fontWeight = FontWeight.Medium)
                for (r in listOf(24000, 32000, 44100, 48000)) {
                    Row(Modifier.fillMaxWidth().selectable(selected = rate == r, onClick = { rate = r }), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = rate == r, onClick = { rate = r })
                        Text("$r Hz" + if (r == 24000) " · la habitual del juego" else "")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(kbps, rate) }) { Text("Convertir y guardar…") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar") } },
    )
}
