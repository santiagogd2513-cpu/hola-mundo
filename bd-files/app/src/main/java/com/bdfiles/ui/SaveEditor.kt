package com.bdfiles.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bdfiles.AppViewModel
import com.bdfiles.core.Backups
import com.bdfiles.core.GtaSave
import com.bdfiles.core.formatDate
import com.bdfiles.ui.theme.BD
import java.io.File

/** Dinero, habilidades y dueño de una partida de GTA V. No se escribe nada hasta tocar «Guardar partida». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveEditorSheet(
    s: AppViewModel.SaveEditor,
    onDismiss: () -> Unit,
    onSave: (money: List<Long>, maxSkills: List<Boolean>, owner: String?) -> Unit,
    onRestore: (File) -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val money = remember(s) { mutableStateListOf(*s.money.map { it.toString() }.toTypedArray()) }
    val max = remember(s) { mutableStateListOf(*s.money.map { false }.toTypedArray()) }
    var owner by remember(s) { mutableStateOf(s.suggestedOwner ?: s.owner) }
    var showCopies by remember(s) { mutableStateOf(false) }

    val values = money.mapIndexed { i, t -> t.toLongOrNull()?.takeIf { it <= GtaSave.MAX_MONEY || it == s.money[i] } }
    val ownerOk = owner == s.owner || AppViewModel.PROFILE_ID.matches(owner)
    val changed = values.mapIndexed { i, v -> v != s.money[i] }.any { it } || max.any { it } || owner != s.owner

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = BD.SurfaceCard) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Editar partida", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(s.title, color = BD.Cyan)
            HorizontalDivider(color = BD.Outline)
            Text("Perfil", style = MaterialTheme.typography.titleMedium)
            Text(
                "La consola solo carga partidas de tu propio perfil. Si esta es de otra persona, escribe aquí el tuyo: es el " +
                    "nombre de la carpeta larga que empieza por E dentro de Content, en el disco de la Xbox.",
                style = MaterialTheme.typography.bodySmall, color = BD.TextLow,
            )
            OutlinedTextField(
                value = owner,
                onValueChange = { t -> owner = t.uppercase().filter { it in "0123456789ABCDEF" }.take(16) },
                label = { Text("Perfil dueño") },
                singleLine = true,
                isError = !ownerOk,
                supportingText = {
                    Text(
                        when {
                            !ownerOk -> "Son 16 letras y números y empieza por E. Llevas ${owner.length}."
                            owner == s.owner -> "Es el que ya trae la partida."
                            else -> "Va a pasar a este perfil."
                        },
                    )
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth(),
            )
            GtaSave.PEOPLE.forEachIndexed { i, name ->
                HorizontalDivider(color = BD.Outline)
                Text(name, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = money[i],
                    onValueChange = { t -> money[i] = t.filter(Char::isDigit).take(10) },
                    label = { Text("Dinero") },
                    singleLine = true,
                    isError = values[i] == null,
                    supportingText = if (values[i] == null) ({ Text("De 0 a ${GtaSave.MAX_MONEY}") }) else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { money[i] = GtaSave.MAX_MONEY.toString() }) { Text("Poner el máximo") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Habilidades al tope")
                        Text(
                            s.skills[i].joinToString(", ") { (n, v) -> "$n $v" },
                            style = MaterialTheme.typography.bodySmall, color = BD.TextLow,
                        )
                    }
                    Switch(checked = max[i], onCheckedChange = { max[i] = it })
                }
            }
            HorizontalDivider(color = BD.Outline)
            Button(
                onClick = { onSave(values.map { it!! }, max.toList(), owner.takeIf { it != s.owner }) },
                enabled = changed && ownerOk && values.none { it == null },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Guardar partida") }
            if (s.copies.isNotEmpty()) {
                TextButton(onClick = { showCopies = !showCopies }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showCopies) "Ocultar las copias" else "Devolver una copia (${s.copies.size})")
                }
                if (showCopies) s.copies.forEach { (f, title) ->
                    val n = Backups.versionOf(f)
                    SheetAction("↩️", "Copia $n" + if (n == 0) ", la original" else "", "$title · ${formatDate(f.lastModified())}") { onRestore(f) }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
        }
    }
}
