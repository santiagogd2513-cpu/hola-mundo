package com.bdfiles.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bdfiles.core.FileItem
import com.bdfiles.core.formatSize
import com.bdfiles.ui.theme.BD

/** Lo que se está mirando: el archivo, sus primeros bytes y si se cortó. */
class ViewerState(
    val item: FileItem,
    val bytes: ByteArray,
    val truncated: Boolean,
    /** true si el contenido parece texto normal. */
    val looksText: Boolean,
)

/**
 * Visor de archivos: en texto si lo parece y en hexadecimal si no.
 * Sirve para mirar por dentro cualquier cosa, incluidos los .rpf y demás
 * formatos que ninguna app del móvil sabe abrir.
 */
@Composable
fun FileViewerDialog(state: ViewerState, onClose: () -> Unit) {
    var hexMode by remember(state.item.path) { mutableStateOf(!state.looksText) }
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    val textLines = remember(state.bytes, hexMode) {
        if (hexMode) hexLines(state.bytes) else textLines(state.bytes)
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            Modifier
                .fillMaxSize()
                .padding(8.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BD.SurfaceCard),
        ) {
            Column(Modifier.fillMaxSize()) {
                // Cabecera
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(BD.headerGradient())
                        .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            state.item.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            buildString {
                                append(formatSize(state.item.size))
                                if (state.truncated) {
                                    append("  ·  viendo los primeros ${formatSize(state.bytes.size.toLong())}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = BD.TextLow,
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Filled.Close, "Cerrar", tint = BD.LightPurple)
                    }
                }

                // Modo texto / hexadecimal
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = !hexMode,
                        onClick = { hexMode = false },
                        label = { Text("Texto") },
                        shape = RoundedCornerShape(50),
                    )
                    FilterChip(
                        selected = hexMode,
                        onClick = { hexMode = true },
                        label = { Text("Hexadecimal") },
                        shape = RoundedCornerShape(50),
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        // Se copia el principio, que es lo que suele hacer falta
                        // para saber qué formato es un archivo.
                        val header = hexLines(state.bytes.copyOf(minOf(256, state.bytes.size)))
                            .joinToString("\n")
                        clipboard.setText(AnnotatedString("${state.item.name}\n$header"))
                        copied = true
                    }) {
                        Text(if (copied) "¡Copiado!" else "Copiar cabecera", color = BD.Cyan)
                    }
                }
                HorizontalDivider(color = BD.Outline)

                // Contenido
                val hScroll = rememberScrollState()
                LazyColumn(Modifier.fillMaxSize()) {
                    items(textLines.size) { i ->
                        Text(
                            textLines[i],
                            Modifier
                                .horizontalScroll(hScroll)
                                .padding(horizontal = 10.dp, vertical = 1.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (hexMode) 11.sp else 13.sp,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (state.truncated) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    "… el archivo sigue, aquí solo se ven los primeros " +
                                        formatSize(state.bytes.size.toLong()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BD.TextLow,
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(20.dp)) }
                }
            }
        }
    }
}

/** Convierte los bytes a líneas de texto, recortando las larguísimas. */
private fun textLines(bytes: ByteArray): List<String> =
    String(bytes, Charsets.UTF_8).lines().map { if (it.length > 4000) it.take(4000) + "…" else it }

/** Vuelca los bytes en el formato de siempre: posición, 16 bytes y letras. */
fun hexLines(bytes: ByteArray): List<String> {
    val out = ArrayList<String>((bytes.size / 16) + 1)
    var i = 0
    val sb = StringBuilder(80)
    while (i < bytes.size) {
        sb.setLength(0)
        sb.append(String.format("%08X  ", i))
        for (j in 0 until 16) {
            if (i + j < bytes.size) {
                sb.append(String.format("%02X ", bytes[i + j]))
            } else {
                sb.append("   ")
            }
            if (j == 7) sb.append(' ')
        }
        sb.append(" |")
        for (j in 0 until 16) {
            if (i + j >= bytes.size) break
            val c = bytes[i + j].toInt() and 0xFF
            sb.append(if (c in 32..126) c.toChar() else '.')
        }
        sb.append('|')
        out.add(sb.toString())
        i += 16
    }
    if (out.isEmpty()) out.add("(archivo vacío)")
    return out
}

/** true si el contenido parece texto legible. */
fun looksLikeText(b: ByteArray): Boolean {
    if (b.isEmpty()) return true
    val sample = minOf(b.size, 4096)
    var weird = 0
    for (i in 0 until sample) {
        val c = b[i].toInt() and 0xFF
        if (c == 0) return false
        if (c < 9 || c in 14..31) weird++
    }
    return weird * 20 < sample
}
