package com.bdfiles.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bdfiles.AppViewModel
import com.bdfiles.core.Archives
import com.bdfiles.core.FileItem
import com.bdfiles.core.StfsPackage
import com.bdfiles.core.formatSize
import com.bdfiles.data.Shortcut
import com.bdfiles.ui.theme.BD

/** Menú de los tres puntos de cada archivo o carpeta. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemMenuSheet(vm: AppViewModel, item: FileItem, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val inArc = item.sourceId.startsWith("arc:")
    val local = item.sourceId == "local" || item.sourceId.startsWith("vol:")
    val isArchive = !inArc && !item.isDir && local && Archives.isArchive(item.name)
    // Paquete de Xbox 360 (juego instalado, TU, DLC…): se comprueba mirando su cabecera.
    val isPackage = remember(item.key) {
        !inArc && !isArchive && !item.isDir && local && item.size >= 0xB000 &&
            item.extension in setOf("", "bin", "stfs", "pirs", "live", "con") &&
            StfsPackage.isCompletePackage(java.io.File(item.path))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = BD.SurfaceCard) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
        ) {
            // Cabecera con el nombre
            Row(
                Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(FileLook.emoji(item), fontSize = 28.sp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (item.isDir) "Carpeta" else formatSize(item.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = BD.TextLow,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = BD.Outline)

            // Dentro de un comprimido solo tiene sentido esto.
            if (inArc) {
                SheetAction("📤", "Extraer", "Lo deja en la carpeta donde está el comprimido") {
                    onDismiss(); vm.selected.clear(); vm.selected.add(item); vm.extractSelection()
                }
                if (!item.isDir) {
                    SheetAction("👁️", "Ver por dentro", "Texto o hexadecimal") { onDismiss(); vm.viewFile(item) }
                }
                SheetAction("✏️", "Renombrar") { onDismiss(); vm.askRename(item) }
                SheetAction("ℹ️", "Información") { vm.infoItem = item; onDismiss() }
                SheetAction("🗑️", "Borrar", danger = true) { onDismiss(); vm.askDelete(listOf(item)) }
                return@Column
            }

            // Marcar la carpeta: anclar y favoritos
            if (item.isDir) {
                SheetAction(
                    if (vm.isPinned(item)) "📌" else "📍",
                    if (vm.isPinned(item)) "Desanclar" else "Anclar arriba del todo",
                    "Las carpetas ancladas salen siempre las primeras de la lista",
                ) { vm.togglePinned(item); onDismiss() }
            } else {
                SheetAction(
                    if (vm.isPinned(item)) "📌" else "📍",
                    if (vm.isPinned(item)) "Desanclar" else "Anclar arriba del todo",
                ) { vm.togglePinned(item); onDismiss() }
            }
            SheetAction(
                if (vm.isFavorite(item)) "⭐" else "☆",
                if (vm.isFavorite(item)) "Quitar de favoritos" else "Añadir a favoritos",
                "Los favoritos están en la pestaña de atajos",
            ) { vm.toggleFavorite(item); onDismiss() }

            if (item.isDir) {
                SheetAction("🔗", "Guardar como atajo", "Para llegar aquí de un toque") {
                    vm.prefs.addShortcut(Shortcut(item.name, item.path, item.sourceId, "📁"))
                    vm.message = "Atajo a “${item.name}” guardado."
                    onDismiss()
                }
                SheetAction("🗂️", "Abrir en una pestaña nueva") {
                    vm.newTab(item.sourceId, item.path)
                    onDismiss()
                }
            }

            HorizontalDivider(color = BD.Outline)

            if (isArchive || isPackage) {
                SheetAction(
                    if (isPackage) "🎮" else "🗜️", "Abrir como carpeta",
                    "Mira lo de dentro como una carpeta más",
                ) { onDismiss(); vm.openArchiveFolder(item) }
                SheetAction("📤", "Extraer aquí", "Deja todo el contenido en esta carpeta") {
                    onDismiss(); if (isPackage) vm.extractStfs(item, false) else vm.extractArchive(item, false)
                }
                SheetAction("📂", "Extraer en una carpeta nueva", "Con el nombre sin la extensión") {
                    onDismiss(); if (isPackage) vm.extractStfs(item, true) else vm.extractArchive(item, true)
                }
                SheetAction("✅", "Comprobar", "Revisa que no está dañado") {
                    onDismiss(); if (isPackage) vm.testStfs(item) else vm.testArchive(item)
                }
                if (item.size > 25L * 1024 * 1024) {
                    SheetAction("🧩", "Dividir en partes…", "Eliges el tamaño de cada parte (25 MB, 256 MB, 1 GB…)") {
                        onDismiss(); vm.askSplit(item)
                    }
                }
            }
            if (!item.isDir) {
                SheetAction(
                    "👁️",
                    "Ver por dentro",
                    "Texto o hexadecimal, sirve para cualquier archivo",
                ) { onDismiss(); vm.viewFile(item) }
                if (item.size > 2L * 1024 * 1024) {
                    SheetAction(
                        "✂️",
                        "Cortar muestra (primeros 2 MB)",
                        "Guarda solo el principio en un archivo aparte, para mandarlo",
                    ) { onDismiss(); vm.cutSample(item) }
                }
                if (item.size > 25L * 1024 * 1024) {
                    SheetAction(
                        "🧩",
                        "Dividir en partes…",
                        "Eliges el tamaño de cada parte (25 MB, 256 MB, 1 GB…)",
                    ) { onDismiss(); vm.askSplit(item) }
                }
                SheetAction("▶️", "Abrir con otra app") { vm.openExternally(item); onDismiss() }
                SheetAction("📤", "Compartir") { vm.share(listOf(item)); onDismiss() }
            }

            HorizontalDivider(color = BD.Outline)

            SheetAction("📋", "Copiar") {
                vm.selected.clear(); vm.selected.add(item); vm.copySelection(move = false); onDismiss()
            }
            SheetAction("✂️", "Mover") {
                vm.selected.clear(); vm.selected.add(item); vm.copySelection(move = true); onDismiss()
            }
            SheetAction("✏️", "Renombrar") { onDismiss(); vm.askRename(item) }
            SheetAction("🗜️", "Comprimir en ZIP") { onDismiss(); vm.askCompress(listOf(item)) }
            SheetAction("ℹ️", "Información") { vm.infoItem = item; onDismiss() }
            SheetAction("🗑️", "Borrar", danger = true) { onDismiss(); vm.askDelete(listOf(item)) }
        }
    }
}
