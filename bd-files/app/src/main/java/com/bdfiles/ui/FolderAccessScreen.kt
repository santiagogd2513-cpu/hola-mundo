package com.bdfiles.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bdfiles.AppViewModel
import com.bdfiles.Screen
import com.bdfiles.ui.theme.BD

/**
 * Carpetas a las que BD Files tiene permiso (las que diste con el selector de Android).
 * Desde aquí se puede cambiar la carpeta de un permiso o quitarlo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderAccessScreen(vm: AppViewModel, onBack: () -> Unit) {
    // Se vuelve a leer la lista cada vez que cambia algo.
    val pickerContext = androidx.compose.ui.platform.LocalContext.current
    val revision = vm.uiRevision
    val folders = remember(revision) { vm.grantedFolders() }
    var changing by remember { mutableStateOf<Uri?>(null) }
    var removing by remember { mutableStateOf<AppViewModel.GrantedFolder?>(null) }
    var diag by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        val old = changing
        changing = null
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            if (old != null) vm.replaceGrant(old, uri) else vm.addGrant(uri)
        }
    }

    /** Dirección de Android/data o Android/obb para que el selector de Android empiece ahí. */
    // Con un carácter invisible al final, el selector de Android no aplica el bloqueo (lo mismo que hace MT Manager).
    fun androidFolder(): Uri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Android\u200B")

    /** Android/data u Android/obb de un almacenamiento ("primary" = el del móvil), con el truco de la prueba 5. */
    fun androidSub(volume: String, sub: String): Uri =
        DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents", "$volume:Android\u200B/$sub")

    fun launchPicker(initial: Uri?) {
        val intent = com.bdfiles.SystemPicker.route(
            pickerContext,
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
                )
                if (initial != null) putExtra(DocumentsContract.EXTRA_INITIAL_URI, initial)
            },
        )
        runCatching { picker.launch(intent) }.onFailure { vm.message = "Este móvil no deja elegir carpetas desde aquí." }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.background(BD.headerGradient()),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás", tint = BD.LightPurple)
                    }
                },
                title = { Text("Carpetas con permiso") },
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Android guarda a qué carpetas has dado acceso a BD Files (por ejemplo, una memoria USB). " +
                        "Aquí puedes cambiar la carpeta de un permiso o quitárselo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BD.TextLow,
                )
            }
            if (folders.isEmpty()) {
                item {
                    Text(
                        "BD Files no tiene ahora ningún permiso de carpeta guardado. Los de las memorias USB " +
                            "salen aquí cuando les das acceso desde el inicio.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            items(folders, key = { it.uri.toString() }) { f ->
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BD.SurfaceCard),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(f.title, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(f.detail, style = MaterialTheme.typography.bodySmall, color = if (f.canWrite) BD.Cyan else BD.Warning)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { changing = f.uri; launchPicker(f.uri) }, shape = RoundedCornerShape(14.dp)) {
                                Text("Cambiar carpeta")
                            }
                            TextButton(onClick = { removing = f }) { Text("Quitar permiso", color = BD.Danger) }
                        }
                    }
                }
            }
            item {
                Button(onClick = { changing = null; launchPicker(null) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Dar permiso a otra carpeta")
                }
            }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BD.SurfaceCard),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Android/data sin Shizuku", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        Text(
                            "Pide al selector de Android permiso para Android/data y Android/obb, como hace MT Manager. " +
                                "Cuando salga el selector, toca «Usar esta carpeta» y luego «Permitir». Hazlo con data y con obb de cada memoria. " +
                                "en los más nuevos Google lo bloquea y hace falta Shizuku.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BD.TextLow,
                        )
                        // Almacenamientos: el del móvil y las memorias con identificador (microSD, USB).
                        val sm = pickerContext.getSystemService(android.os.storage.StorageManager::class.java)
                        val vols = buildList {
                            add("primary" to "Móvil")
                            sm?.storageVolumes?.forEach { v -> v.uuid?.let { add(it to (v.getDescription(pickerContext) ?: it)) } }
                        }
                        vols.forEach { (id, name) ->
                            Text(name, style = MaterialTheme.typography.bodySmall, color = BD.Cyan)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { changing = null; launchPicker(androidSub(id, "data")) }, shape = RoundedCornerShape(14.dp)) { Text("Android/data") }
                                OutlinedButton(onClick = { changing = null; launchPicker(androidSub(id, "obb")) }, shape = RoundedCornerShape(14.dp)) { Text("Android/obb") }
                            }
                        }
                        TextButton(onClick = { changing = null; launchPicker(androidFolder()) }) { Text("Carpeta Android entera (móvil)") }
                        TextButton(onClick = { diag = androidDataDiagnosis(pickerContext) }) { Text("Diagnóstico del permiso") }
                    }
                }
            }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BD.SurfaceCard),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Apps con acceso a todos los archivos", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        Text(
                            "Los emuladores y demás apps que tienen permiso para todo el almacenamiento salen en otra pantalla.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BD.TextLow,
                        )
                        TextButton(onClick = { vm.screen = Screen.APP_PERMISSIONS }) { Text("Ver las apps") }
                    }
                }
            }
        }
    }

    diag?.let { text ->
        val clip = androidx.compose.ui.platform.LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { diag = null },
            title = { Text("Diagnóstico") },
            text = { Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) { Text(text, style = MaterialTheme.typography.bodySmall) } },
            confirmButton = { TextButton(onClick = { clip.setText(androidx.compose.ui.text.AnnotatedString(text)) }) { Text("Copiar") } },
            dismissButton = { TextButton(onClick = { diag = null }) { Text("Cerrar") } },
        )
    }

    removing?.let { f ->
        AlertDialog(
            onDismissRequest = { removing = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("¿Quitar el permiso?") },
            text = { Text("BD Files dejará de poder entrar en:\n\n${f.title}\n\nPodrás darle permiso otra vez cuando quieras.") },
            confirmButton = { TextButton(onClick = { vm.releaseGrant(f.uri); removing = null }) { Text("Quitar", color = BD.Danger) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancelar") } },
        )
    }
}


/**
 * Prueba, con cada permiso de Android/… guardado, varias formas de listar su contenido y cuenta lo que devuelve.
 * Sirve para saber cuál funciona en este móvil.
 */
private fun androidDataDiagnosis(ctx: android.content.Context): String {
    val sb = StringBuilder()
    val cr = ctx.contentResolver
    val grants = cr.persistedUriPermissions.filter { DocumentsContract.getTreeDocumentId(it.uri).contains("Android") }
    if (grants.isEmpty()) return "No hay ningún permiso de Android/data, Android/obb o Android guardado."
    for (g in grants) {
        val tree = g.uri
        val doc = DocumentsContract.getTreeDocumentId(tree)
        sb.append("Permiso: ").append(doc.replace("\u200B", "[invisible]")).append('\n')
        val clean = doc.replace("\u200B", "")
        val candidates = linkedSetOf(doc, clean, "$clean/", doc.trimEnd('/') + "/")
        // Dentro de la carpeta Android: data, obb y la carpeta de algunas apps (con el carácter invisible y sin él).
        if (clean.endsWith(":Android")) {
            val pkgs = listOf(ctx.packageName, "com.android.chrome", "com.google.android.youtube", "com.whatsapp", "com.android.vending")
            for (sub in listOf("data", "obb")) {
                candidates.add("$doc/$sub")
                for (pk in pkgs) { candidates.add("$doc/$sub/$pk"); candidates.add("$clean/$sub/$pk") }
            }
        }
        for (parent in candidates) {
            val label = parent.replace("\u200B", "[invisible]")
            try {
                val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
                val names = ArrayList<String>()
                cr.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_DOCUMENT_ID), null, null, null)?.use { c ->
                    while (c.moveToNext()) names.add(c.getString(0) + " (" + c.getString(1).replace("\u200B", "[invisible]") + ")")
                }
                sb.append("  · ").append(label).append(": ").append(names.size).append(" elementos")
                if (names.isNotEmpty()) sb.append(" → ").append(names.take(4).joinToString(", "))
                sb.append('\n')
            } catch (e: Throwable) {
                sb.append("  · ").append(label).append(": ERROR ").append(e.javaClass.simpleName).append(": ").append(e.message?.take(120)).append('\n')
            }
        }
        sb.append('\n')
    }
    return sb.toString()
}
