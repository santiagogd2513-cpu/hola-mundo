package com.bdfiles.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdfiles.AppViewModel
import com.bdfiles.ui.theme.BD

/** Otra app pide una carpeta: se le puede dar una de las que BD Files ya tiene, o elegir otra. */
@Composable
fun TreePickDialog(vm: AppViewModel, onPick: (Uri) -> Unit, onCancel: () -> Unit) {
    val folders = remember(vm.uiRevision) { vm.grantedFolders().filter { it.canWrite } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            vm.addGrant(uri)
            onPick(uri)
        }
    }
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = BD.SurfaceCard,
        title = { Text("Dar acceso a una carpeta") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Otra app pide una carpeta. Elige una de las que BD Files ya tiene, con permiso de lectura y escritura:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (folders.isEmpty()) {
                    Text("Todavía no hay ninguna. Elige una con el botón de abajo.", style = MaterialTheme.typography.bodySmall, color = BD.TextLow)
                }
                for (f in folders) {
                    Column(Modifier.fillMaxWidth().clickable { onPick(f.uri) }.padding(vertical = 8.dp)) {
                        Text(f.title, fontWeight = FontWeight.SemiBold)
                        Text(f.detail, style = MaterialTheme.typography.bodySmall, color = BD.Cyan)
                    }
                }
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                            addFlags(
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
                            )
                            // sin esto Android volvería a ofrecer BD Files como selector y se quedaría dando vueltas
                            setPackage("com.android.documentsui")
                        }
                        runCatching { picker.launch(intent) }.onFailure {
                            runCatching { picker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)) }
                                .onFailure { vm.message = "Este móvil no deja elegir carpetas desde aquí." }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Elegir otra carpeta…") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar") } },
    )
}
