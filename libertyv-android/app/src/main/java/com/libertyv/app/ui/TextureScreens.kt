package com.libertyv.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.libertyv.core.texture.XtdFile
import com.libertyv.core.texture.XtdReader
import com.libertyv.core.texture.XtdTexture
import com.libertyv.core.texture.XtdWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Visor de las texturas de un diccionario .xtd (Xbox 360). */
@Composable
fun TextureDialog(name: String, file: XtdFile, version: Int, onExport: (XtdTexture) -> Unit, onReplace: (XtdTexture) -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).statusBarsPadding().navigationBarsPadding().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Text("${file.textures.size} textura(s). Toca una para verla grande.", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onClose) { Text("Cerrar") }
            }
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(file.textures) { t -> TextureCard(file, t, version, onExport, onReplace) }
            }
        }
    }
}

@Composable
private fun TextureCard(file: XtdFile, t: XtdTexture, version: Int, onExport: (XtdTexture) -> Unit, onReplace: (XtdTexture) -> Unit) {
    var bitmap by remember(t) { mutableStateOf<Bitmap?>(null) }
    var big by remember(t) { mutableStateOf(false) }
    var full by remember(t) { mutableStateOf(false) }
    LaunchedEffect(t, version) {
        bitmap = withContext(Dispatchers.Default) {
            runCatching {
                val px = XtdReader.decode(file, t) ?: return@runCatching null
                Bitmap.createBitmap(px, t.width, t.height, Bitmap.Config.ARGB_8888)
            }.getOrNull()
        }
    }
    Card(Modifier.fillMaxWidth().clickable { big = !big }) {
        Column(Modifier.padding(10.dp)) {
            Text(t.name, style = MaterialTheme.typography.titleSmall)
            Text(
                "${t.width}×${t.height} · ${t.formatName}" + if (!t.supported) " · formato aún no soportado" else "",
                style = MaterialTheme.typography.bodySmall,
            )
            val bmp = bitmap
            if (bmp != null) {
                // Fondo a cuadros para ver la transparencia.
                Box(Modifier.padding(top = 6.dp).fillMaxWidth().background(androidx.compose.ui.graphics.Color(0xFF555555)), contentAlignment = Alignment.Center) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = t.name,
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.None,
                        modifier = if (big) Modifier.fillMaxWidth() else Modifier.height(96.dp).size(96.dp),
                    )
                }
            }
            if (full && bitmap != null) TextureFullDialog(t.name, bitmap!!) { full = false }
            if (t.supported) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { full = true }) { Text("Pantalla completa") }
                    TextButton(onClick = { onExport(t) }) { Text("Guardar PNG") }
                    if (XtdWriter.canWrite(t)) TextButton(onClick = { onReplace(t) }) { Text("Reemplazar…") }
                    else Text("No se puede reemplazar (${t.formatName})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
                }
            }
        }
    }
}

/** Una textura a pantalla completa: pellizcar para acercar, arrastrar para moverla, doble toque para restablecer. */
@Composable
fun TextureFullDialog(name: String, bitmap: Bitmap, onClose: () -> Unit) {
    var zoom by remember { mutableStateOf(1f) }
    var offX by remember { mutableStateOf(0f) }
    var offY by remember { mutableStateOf(0f) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF14171A)).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name, color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("${bitmap.width}×${bitmap.height}. Pellizca para acercar, arrastra para mover.", color = androidx.compose.ui.graphics.Color(0xFFB0B8C0), style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { zoom = 1f; offX = 0f; offY = 0f }) { Text("Restablecer") }
                TextButton(onClick = onClose) { Text("Cerrar") }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Color(0xFF444444))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, z, _ ->
                            zoom = (zoom * z).coerceIn(0.5f, 24f)
                            offX += pan.x; offY += pan.y
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(), contentDescription = name,
                    contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
                    modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = zoom, scaleY = zoom, translationX = offX, translationY = offY),
                )
            }
        }
    }
}
