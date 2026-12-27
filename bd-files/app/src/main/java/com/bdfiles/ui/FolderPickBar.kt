package com.bdfiles.ui

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bdfiles.AppViewModel
import com.bdfiles.SystemPicker
import com.bdfiles.ui.theme.BD

/**
 * Barra de abajo mientras se elige una carpeta. El explorador es el de siempre, a pantalla completa:
 * a la izquierda se guarda en la carpeta que se está viendo y a la derecha se crea una nueva.
 */
@Composable
fun FolderPickBar(vm: AppViewModel, pick: AppViewModel.FolderPick) {
    val ctx = LocalContext.current
    val problem = vm.folderPickProblem()
    val androidPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            vm.addGrant(uri)
            pick.onAndroidTree?.invoke(uri)
        }
    }

    Surface(color = BD.SurfaceHigh, shadowElevation = 8.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                    Text(
                        pick.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = BD.TextHigh,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        problem ?: "En «${vm.activeTab?.let { vm.tabLabel(it) }.orEmpty()}»",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (problem == null) BD.Cyan else BD.TextLow,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { vm.cancelFolderPick() }) {
                    Icon(Icons.Filled.Close, "Cancelar", tint = BD.Danger)
                }
            }
            // Los dos botones miden igual aunque la letra del móvil sea grande y alguno pase a dos renglones.
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { vm.acceptFolderPick() },
                    enabled = problem == null,
                    modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 50.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BD.Blue,
                        contentColor = Color.White,
                        disabledContainerColor = BD.Outline.copy(alpha = 0.35f),
                        disabledContentColor = BD.TextLow,
                    ),
                ) { ButtonText(pick.confirmLabel) }
                OutlinedButton(
                    onClick = { vm.askCreateFolder() },
                    enabled = problem == null,
                    modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 50.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BD.CyanSoft, disabledContentColor = BD.TextLow),
                ) { ButtonText("Crear carpeta") }
            }
            if (pick.onAndroidTree != null) {
                TextButton(
                    onClick = {
                        val intent = SystemPicker.route(
                            ctx,
                            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
                            ),
                        )
                        if (intent.component == null) {
                            vm.message = "El selector de carpetas de Android está desactivado en este móvil. Usa el de BD Files."
                        } else {
                            runCatching { androidPicker.launch(intent) }
                                .onFailure { vm.message = "Este móvil no deja elegir carpetas desde aquí." }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Usar el selector de Android…", style = MaterialTheme.typography.bodySmall, color = BD.CyanSoft) }
            }
        }
    }
}

@Composable
private fun ButtonText(text: String) =
    Text(text, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
