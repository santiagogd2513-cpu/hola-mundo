package com.bdfiles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdfiles.AppViewModel
import com.bdfiles.core.FileItem
import com.bdfiles.core.nameOf
import com.bdfiles.core.parentOf
import com.bdfiles.ui.theme.BD
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pequeño explorador de carpetas para elegir adónde se guarda lo que se extrae.
 * Con [localOnly] solo deja elegir sitios del móvil con ruta normal (los que usan los extractores de paquetes).
 */
@Composable
fun FolderChooserDialog(
    vm: AppViewModel,
    title: String,
    localOnly: Boolean,
    onPick: (sourceId: String, path: String) -> Unit,
    onCancel: () -> Unit,
) {
    // Raíces: almacenamiento interno y los demás volúmenes con ruta.
    val roots = remember(vm.uiRevision) {
        buildList {
            add(Triple("local", vm.internalRoot, "Almacenamiento interno"))
            vm.volumes.forEach { v ->
                val p = v.path
                if (p != null && p != vm.internalRoot) add(Triple("vol:$p", p, v.title))
            }
        }
    }
    var sourceId by remember { mutableStateOf<String?>(null) }
    var path by remember { mutableStateOf("") }
    var rootPath by remember { mutableStateOf("") }
    var folders by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadTick by remember { mutableStateOf(0) }
    var creating by remember { mutableStateOf(false) }

    LaunchedEffect(sourceId, path, reloadTick) {
        val id = sourceId
        if (id == null) { folders = emptyList(); error = null; return@LaunchedEffect }
        try {
            val list = withContext(Dispatchers.IO) { vm.source(id).list(path).filter { it.isDir }.sortedBy { it.name.lowercase() } }
            folders = list; error = null
        } catch (e: Throwable) {
            folders = emptyList(); error = e.message ?: "No se pudo abrir esta carpeta"
        }
    }

    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = BD.SurfaceCard,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (sourceId == null) "Elige dónde guardar:" else path,
                    style = MaterialTheme.typography.bodySmall, color = BD.Cyan,
                )
                if (sourceId != null) {
                    Row {
                        TextButton(onClick = {
                            val up = if (path.trimEnd('/') == rootPath.trimEnd('/')) null else parentOf(path)
                            if (up == null) sourceId = null else path = up
                        }) { Text("⬆ Subir") }
                        TextButton(onClick = { creating = true }) { Text("➕ Nueva carpeta") }
                    }
                }
                if (error != null) Text(error!!, color = BD.Danger, style = MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    if (sourceId == null) {
                        items(roots) { (id, p, name) ->
                            Column(Modifier.fillMaxWidth().clickable { sourceId = id; path = p; rootPath = p }.padding(vertical = 10.dp)) {
                                Text("💾 $name", fontWeight = FontWeight.SemiBold)
                                Text(p, style = MaterialTheme.typography.bodySmall, color = BD.TextLow)
                            }
                        }
                    } else {
                        if (folders.isEmpty() && error == null) item {
                            Text("No hay más carpetas aquí. Puedes guardar en esta o crear una nueva.", style = MaterialTheme.typography.bodySmall, color = BD.TextLow, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        items(folders, key = { it.path }) { f ->
                            Text("📁 ${f.name}", Modifier.fillMaxWidth().clickable { path = f.path }.padding(vertical = 10.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = sourceId != null, onClick = { onPick(sourceId!!, path) }) { Text("Aceptar: guardar aquí") }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar") } },
    )

    if (creating) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creating = false },
            containerColor = BD.SurfaceCard,
            title = { Text("Nueva carpeta") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Nombre") }) },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && '/' !in name, onClick = {
                    val id = sourceId
                    if (id != null) {
                        runCatching { vm.source(id).mkdirs(path.trimEnd('/') + "/" + name.trim()) }
                            .onFailure { error = it.message }
                        reloadTick++
                    }
                    creating = false
                }) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Cancelar") } },
        )
    }
}
