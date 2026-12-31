package com.libertyv.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.libertyv.core.model.MeshRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Visor 3D de un modelo a pantalla completa: un dedo gira, pellizcar acerca/aleja. */
@Composable
fun ModelDialog(mv: com.libertyv.app.AppViewModel.ModelView, onClose: () -> Unit) {
    var selected by remember { mutableStateOf(mv.defaultSelected) }
    var showPieces by remember { mutableStateOf(false) }
    var textured by remember { mutableStateOf(true) }
    var wire by remember { mutableStateOf(false) }
    var renderer by remember { mutableStateOf<MeshRenderer?>(null) }
    var stats by remember { mutableStateOf("") }
    var yaw by remember { mutableFloatStateOf(0.6f) }
    var pitch by remember { mutableFloatStateOf(0.4f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var boxW by remember { mutableStateOf(0) }
    var boxH by remember { mutableStateOf(0) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Al cambiar las piezas se reconstruye el modelo y sus texturas (fuera del hilo principal).
    LaunchedEffect(selected) {
        withContext(Dispatchers.Default) {
            if (selected.isEmpty()) { renderer = null; stats = "Sin piezas"; return@withContext }
            val model = mv.combined(selected)
            val r = MeshRenderer(model)
            r.textures = mv.texturesFor(model)
            stats = "${model.meshes.size} malla(s) · ${model.triangleCount} triángulos · texturas: ${r.textures.size}/${model.shaderTextures.size}"
            renderer = r
        }
    }

    // Se dibuja a una resolución moderada (máx. ~640 px) y se estira: así gira fluido en el móvil.
    LaunchedEffect(renderer, yaw, pitch, zoom, panX, panY, boxW, boxH, textured, wire) {
        val r = renderer
        if (r == null) { bitmap = null; return@LaunchedEffect }
        if (boxW <= 0 || boxH <= 0) return@LaunchedEffect
        val k = minOf(1f, 640f / maxOf(boxW, boxH))
        val w = maxOf(8, (boxW * k).toInt()); val h = maxOf(8, (boxH * k).toInt())
        bitmap = withContext(Dispatchers.Default) {
            val px = r.render(w, h, yaw, pitch, zoom, panX * k, panY * k, wireframe = wire, useTextures = textured)
            Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
        }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF14171A)).statusBarsPadding().navigationBarsPadding()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Text(mv.name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(
                    stats + when {
                        mv.xtdName != null -> " · ${mv.xtdName}"
                        else -> " · sin .xtd con el mismo nombre en la carpeta (se ve gris)"
                    },
                    color = Color(0xFFB0B8C0), style = MaterialTheme.typography.bodySmall,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { textured = !textured }) { Text(if (textured) "Texturas: sí" else "Texturas: no") }
                    TextButton(onClick = { wire = !wire }) { Text(if (wire) "Malla: sí" else "Malla: no") }
                    if (mv.pieces.size > 1) TextButton(onClick = { showPieces = !showPieces }) { Text("Piezas (${selected.size}/${mv.pieces.size})") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Un dedo gira · pellizca para acercar", color = Color(0xFF8A939C), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { yaw = 0.6f; pitch = 0.4f; zoom = 1f; panX = 0f; panY = 0f }) { Text("Restablecer") }
                    TextButton(onClick = onClose) { Text("Cerrar") }
                }
            }
            if (showPieces) {
                Column(Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                    Row {
                        TextButton(onClick = { selected = mv.pieces.indices.toSet() }) { Text("Todas") }
                        TextButton(onClick = { selected = mv.defaultSelected }) { Text("Una de cada tipo") }
                    }
                    mv.pieces.forEachIndexed { i, p ->
                        Row(
                            Modifier.fillMaxWidth().clickable { selected = if (i in selected) selected - i else selected + i },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = i in selected, onCheckedChange = { selected = if (it) selected + i else selected - i })
                            Text("${p.label} · ${p.model.triangleCount} triáng.", color = Color.White, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .onSizeChanged { boxW = it.width; boxH = it.height }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, z, _ ->
                            if (z != 1f) {
                                zoom = (zoom * z).coerceIn(0.2f, 12f)
                                panX += pan.x; panY += pan.y
                            } else {
                                yaw += pan.x * 0.01f
                                pitch = (pitch + pan.y * 0.01f).coerceIn(-1.5f, 1.5f)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                bitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(), contentDescription = mv.name,
                        contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.Low,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
