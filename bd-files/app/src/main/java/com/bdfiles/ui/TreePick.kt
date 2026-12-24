package com.bdfiles.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bdfiles.AppViewModel
import com.bdfiles.BdDocumentsProvider
import com.bdfiles.DocumentIds
import com.bdfiles.ui.theme.BD
import java.io.File

/**
 * Otra app (LibertyV, un emulador…) pide una carpeta. Se elige aquí mismo, recorriendo el almacenamiento con el
 * permiso de «todos los archivos» de BD Files, y se le devuelve como carpeta de la ubicación «BD Files»
 * (BdDocumentsProvider): así funciona aunque el selector de Android esté desactivado o salga vacío.
 */
@Composable
fun TreePickDialog(vm: AppViewModel, saveName: String? = null, onPick: (Uri) -> Unit, onCancel: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val roots = remember { BdDocumentsProvider.roots(ctx) }
    // null = lista de raíces (interno, memorias); si no, la carpeta que se está viendo.
    var dir by remember { mutableStateOf<File?>(roots[DocumentIds.PRIMARY]?.second) }
    var refresh by remember { mutableStateOf(0) }
    var naming by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    val hasAccess = vm.hasAllFilesAccess()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            vm.addGrant(uri)
            onPick(uri)
        }
    }

    val current = dir
    val rootOfCurrent = current?.let { d -> roots.values.firstOrNull { DocumentIds.relative(it.second, d) != null } }
    val children = remember(current, refresh) {
        current?.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name.lowercase() }.orEmpty()
    }

    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = BD.SurfaceCard,
        title = { Text(if (saveName == null) "Elegir carpeta" else "Guardar «$saveName»") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (saveName == null) "Otra app pide una carpeta para guardar o leer archivos." else "Elige la carpeta donde guardar el archivo.", style = MaterialTheme.typography.bodySmall, color = BD.TextLow)
                if (!hasAccess) {
                    Text(
                        "BD Files no tiene el permiso «Acceso a todos los archivos». Ábrelo normal, dale el permiso y vuelve a intentarlo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BD.Danger,
                    )
                }
                // Ruta actual
                val label = when {
                    current == null -> "Ubicaciones"
                    rootOfCurrent == null -> current.path
                    else -> {
                        val rel = DocumentIds.relative(rootOfCurrent.second, current).orEmpty()
                        if (rel.isEmpty()) rootOfCurrent.first else "${rootOfCurrent.first}/$rel"
                    }
                }
                Text(label, color = BD.Cyan, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                HorizontalDivider()
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                    if (current == null) {
                        items(roots.values.toList()) { (title, file) ->
                            FolderRow("💾  $title") { dir = file }
                        }
                    } else {
                        item {
                            val atRoot = rootOfCurrent != null && DocumentIds.relative(rootOfCurrent.second, current) == ""
                            FolderRow("⬆  Subir") { dir = if (atRoot) null else current.parentFile }
                        }
                        items(children, key = { it.path }) { f -> FolderRow("📁  ${f.name}") { dir = f } }
                        if (children.isEmpty()) {
                            item { Text("(sin subcarpetas)", style = MaterialTheme.typography.bodySmall, color = BD.TextLow, modifier = Modifier.padding(8.dp)) }
                        }
                    }
                }
                HorizontalDivider()
                if (current != null && naming) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nombre de la carpeta nueva") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { naming = false; newName = "" }) { Text("Cancelar") }
                        TextButton(onClick = {
                            val made = File(current, DocumentIds.safeName(newName))
                            if (made.exists() || made.mkdirs()) {
                                naming = false
                                newName = ""
                                dir = made
                                refresh++
                            } else {
                                vm.message = "No se pudo crear la carpeta ${made.name}."
                            }
                        }) { Text("Crear") }
                    }
                } else if (current != null) {
                    TextButton(onClick = { naming = true }) { Text("+ Carpeta nueva") }
                }
                Button(
                    onClick = {
                        val d = current ?: return@Button
                        if (saveName == null) {
                            val uri = BdDocumentsProvider.treeUriFor(ctx, d)
                            if (uri == null) vm.message = "Esa carpeta no se puede compartir." else onPick(uri)
                        } else {
                            // Si ya existe uno igual, se guarda como «nombre (1).ext»: nunca se pisa nada sin preguntar.
                            val target = DocumentIds.uniqueChild(d, DocumentIds.safeName(saveName), false)
                            val ok = runCatching { target.createNewFile() }.getOrDefault(false)
                            val uri = if (ok) BdDocumentsProvider.documentUriFor(ctx, target) else null
                            if (uri == null) vm.message = "No se pudo crear ${target.name} en esa carpeta." else onPick(uri)
                        }
                    },
                    enabled = current != null && hasAccess,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (saveName == null) "Usar esta carpeta" else "Guardar aquí") }
                if (saveName == null) TextButton(
                    onClick = {
                        val intent = com.bdfiles.SystemPicker.route(
                            ctx,
                            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                                addFlags(
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
                                )
                            },
                        )
                        if (intent.component == null) {
                            vm.message = "El selector de carpetas de Android está desactivado en este móvil. Usa el de BD Files."
                        } else {
                            runCatching { picker.launch(intent) }
                                .onFailure { vm.message = "Este móvil no deja elegir carpetas desde aquí." }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Usar el selector de Android…") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar") } },
    )
}

@Composable
private fun FolderRow(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, maxLines = NAME_LINES, overflow = TextOverflow.Ellipsis)
    }
}
