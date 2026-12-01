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
import androidx.compose.foundation.layout.padding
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
import com.libertyv.core.model.DrawableModel
import com.libertyv.core.model.MeshRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Visor 3D de un modelo (.xdr) a pantalla completa: un dedo gira, pellizcar acerca/aleja. */
@Composable
fun ModelDialog(name: String, model: DrawableModel, textures: Map<Int, MeshRenderer.Tex>, note: String, onClose: () -> Unit) {
    val renderer = remember(model) { MeshRenderer(model).also { it.textures = textures } }
    var yaw by remember { mutableFloatStateOf(0.6f) }
    var pitch by remember { mutableFloatStateOf(0.4f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var boxW by remember { mutableStateOf(0) }
    var boxH by remember { mutableStateOf(0) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Se dibuja a una resolución moderada (máx. ~640 px) y se estira: así gira fluido en el móvil.
    LaunchedEffect(yaw, pitch, zoom, panX, panY, boxW, boxH) {
        if (boxW <= 0 || boxH <= 0) return@LaunchedEffect
        val k = minOf(1f, 640f / maxOf(boxW, boxH))
        val w = maxOf(8, (boxW * k).toInt()); val h = maxOf(8, (boxH * k).toInt())
        bitmap = withContext(Dispatchers.Default) {
            val px = renderer.render(w, h, yaw, pitch, zoom, panX * k, panY * k)
            Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
        }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF14171A)).statusBarsPadding().navigationBarsPadding()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Text(name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${model.meshes.size} malla(s) · ${model.triangleCount} triángulos" + if (note.isNotEmpty()) " · $note" else "",
                    color = Color(0xFFB0B8C0), style = MaterialTheme.typography.bodySmall,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Un dedo gira · pellizca para acercar", color = Color(0xFF8A939C), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { yaw = 0.6f; pitch = 0.4f; zoom = 1f; panX = 0f; panY = 0f }) { Text("Restablecer") }
                    TextButton(onClick = onClose) { Text("Cerrar") }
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
                        bitmap = it.asImageBitmap(), contentDescription = name,
                        contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.Low,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
