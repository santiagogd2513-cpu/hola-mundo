package com.bdfiles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bdfiles.AppViewModel
import com.bdfiles.BgTask
import com.bdfiles.Clipboard
import com.bdfiles.TaskState
import com.bdfiles.core.formatSize
import com.bdfiles.ui.theme.BD

/**
 * Lista de tareas (el icono de la hoja con el lápiz): lo que está en marcha, lo copiado o cortado
 * que falta por pegar, y lo último que terminó.
 */
@Composable
fun TasksDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val running = vm.tasks.filter { it.active }
    val finished = vm.tasks.filter { !it.active }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Lista de tareas") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (running.isEmpty() && vm.pendingClips.isEmpty() && finished.isEmpty() && vm.interrupted.isEmpty()) {
                    Text("No hay nada todavía. Lo que copies, cortes o hagas aparece aquí.", color = BD.TextLow)
                }

                if (running.isNotEmpty()) {
                    Section("EN MARCHA")
                    Text("Toca una para ver su progreso o cancelarla.", style = MaterialTheme.typography.bodySmall, color = BD.TextLow)
                    Spacer(Modifier.height(6.dp))
                    running.forEach { t -> RunningRow(t) { vm.showTask(t) } }
                }

                if (vm.interrupted.isNotEmpty()) {
                    Section("A MEDIAS")
                    Text(
                        "Se cortaron antes de terminar. Toca una para seguir solo con lo que falta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BD.TextLow,
                    )
                    Spacer(Modifier.height(6.dp))
                    vm.interrupted.toList().forEach { j ->
                        HalfRow(j.job.title, vm.halfText(j), onClick = { vm.askContinue(j) }, onForget = { vm.askForget(j) })
                    }
                }

                if (vm.pendingClips.isNotEmpty()) {
                    Section("PARA PEGAR")
                    Text(
                        "Entra en la carpeta donde lo quieres poner y toca uno: empieza ahí mismo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BD.TextLow,
                    )
                    Spacer(Modifier.height(6.dp))
                    vm.pendingClips.toList().forEach { c ->
                        PendingRow(c, onClick = { vm.pasteFromTasks(c) }, onForget = { vm.forgetClip(c) })
                    }
                }

                if (finished.isNotEmpty()) {
                    Section("TERMINADAS")
                    finished.forEach { t -> FinishedRow(t) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
        dismissButton = {
            if (finished.isNotEmpty()) {
                TextButton(onClick = { vm.clearFinishedTasks() }) { Text("Borrar terminadas", color = BD.TextLow) }
            }
        },
    )
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(14.dp))
    Text(title, style = MaterialTheme.typography.labelLarge, color = BD.Violet, fontSize = 11.sp)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun RowCard(onClick: (() -> Unit)?, content: @Composable () -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = BD.SurfaceCard),
    ) { content() }
}

@Composable
private fun RunningRow(t: BgTask, onClick: () -> Unit) {
    val p by t.progress.collectAsStateWithLifecycle()
    RowCard(onClick) {
        Column(Modifier.padding(12.dp)) {
            Text(t.title, maxLines = NAME_LINES, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            val cur = p
            val detail = when {
                t.cancelled -> "Cancelando…"
                t.state == TaskState.QUEUED -> cur?.currentName?.ifEmpty { null } ?: "En fila"
                cur == null -> "En marcha…"
                else -> buildString {
                    append(cur.action)
                    cur.fraction?.let { append(" · ${(it * 100).toInt()} %") }
                    if (cur.totalBytes > 0) append(" · ${formatSize(cur.doneBytes)} / ${formatSize(cur.totalBytes)}")
                    if (cur.currentName.isNotEmpty()) append("\n${cur.currentName}")
                }
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = BD.Cyan, maxLines = NAME_LINES)
        }
    }
}

@Composable
private fun PendingRow(c: Clipboard, onClick: () -> Unit, onForget: () -> Unit) {
    RowCard(if (c.running && c.isMove) null else onClick) {
        Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(c.label.ifEmpty { "${c.items.size} elemento(s)" }, maxLines = NAME_LINES)
                if (c.running) {
                    Text("Pegándose ahora…", style = MaterialTheme.typography.bodySmall, color = BD.Cyan)
                } else {
                    Text(
                        if (c.isMove) "Toca para moverlo aquí" else "Toca para copiarlo aquí",
                        style = MaterialTheme.typography.bodySmall,
                        color = BD.TextLow,
                    )
                }
            }
            if (!c.running) {
                IconButton(onClick = onForget) {
                    Icon(Icons.Filled.Close, "Quitar de la lista", tint = BD.TextLow)
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
        }
    }
}

@Composable
private fun HalfRow(title: String, detail: String, onClick: () -> Unit, onForget: () -> Unit) {
    RowCard(onClick) {
        Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(title, maxLines = NAME_LINES)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = BD.Pink)
            }
            IconButton(onClick = onForget) {
                Icon(Icons.Filled.Close, "Olvidar esta copia", tint = BD.TextLow)
            }
        }
    }
}

@Composable
private fun FinishedRow(t: BgTask) {
    RowCard(null) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                when (t.state) {
                    TaskState.DONE -> if (t.failedParts) "⚠️" else "✅"
                    TaskState.CANCELLED -> "⏹"
                    else -> "⚠️"
                },
                fontSize = 18.sp,
            )
            Column {
                Text(t.title, maxLines = NAME_LINES)
                Text(
                    t.outcome,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (t.state == TaskState.FAILED) BD.Danger else BD.TextLow,
                    maxLines = NAME_LINES,
                )
            }
        }
    }
}
