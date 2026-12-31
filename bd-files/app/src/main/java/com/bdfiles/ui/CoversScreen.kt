package com.bdfiles.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bdfiles.AppViewModel
import com.bdfiles.SystemPicker
import com.bdfiles.core.Backups
import com.bdfiles.core.formatDate
import com.bdfiles.covers.CoverSlot
import com.bdfiles.covers.Picture
import com.bdfiles.covers.PictureFile
import com.bdfiles.ui.theme.BD

/** Las carátulas de Freestyle: la lista de juegos y, al tocar uno, sus imágenes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoversScreen(vm: AppViewModel, onBack: () -> Unit) {
    val editor = vm.coverEditor
    val list = rememberLazyListState()
    var search by rememberSaveable { mutableStateOf("") }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.background(BD.headerGradient()),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = { if (editor != null) vm.coverEditor = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás", tint = BD.LightPurple)
                    }
                },
                title = { Text(editor?.game?.name ?: "Carátulas de Freestyle", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        },
        bottomBar = { if (editor != null) SaveBar(vm, editor) },
    ) { pad ->
        if (editor != null) {
            CoverEditorContent(vm, editor, Modifier.padding(pad))
            return@Scaffold
        }
        val games = vm.coverLibrary?.games.orEmpty()
        val shown = remember(games, search) { games.filter { search.isBlank() || it.name.contains(search.trim(), true) || it.path.contains(search.trim(), true) } }
        LazyColumn(Modifier.padding(pad).fillMaxSize().imePadding(), state = list) {
            item {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Toca un juego o programa para ver sus imágenes y cambiarlas.", color = BD.TextLow)
                    OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Buscar") })
                }
            }
            items(shown, key = { it.id }) { g ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.openCover(g) }.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🎮", Modifier.width(38.dp))
                    Column {
                        Text(g.name, fontWeight = FontWeight.Medium)
                        Text(g.path, style = MaterialTheme.typography.bodySmall, color = BD.TextLow)
                    }
                }
                HorizontalDivider(color = BD.Outline.copy(alpha = 0.4f))
            }
            if (shown.isEmpty()) item { Text("No hay ninguno con ese nombre.", Modifier.padding(18.dp), color = BD.TextLow) }
        }
    }
}

@Composable
private fun SaveBar(vm: AppViewModel, e: AppViewModel.CoverEditor) {
    Box(Modifier.background(BD.SurfaceCard).navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp)) {
        Button(onClick = { vm.saveCover() }, enabled = e.chosen.isNotEmpty() && !e.reading, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Text(if (e.reading) "Abriendo las imágenes…" else "Guardar en la consola")
        }
    }
}

@Composable
private fun CoverEditorContent(vm: AppViewModel, e: AppViewModel.CoverEditor, modifier: Modifier) {
    val ctx = LocalContext.current
    // Para qué sitio se está escogiendo (null = varias, cada una se acomoda sola). Sobrevive a que Android cierre la app un momento.
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val clip = r.data?.clipData
        val uris: List<Uri> = if (clip != null) (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri } else listOfNotNull(r.data?.data)
        vm.addCoverPictures(uris, target?.let { CoverSlot.valueOf(it) })
    }
    fun pick(slot: CoverSlot?) {
        target = slot?.name
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, slot == null)
        runCatching { picker.launch(SystemPicker.route(ctx, intent)) }.onFailure { vm.message = "Este celular no deja escoger imágenes desde aquí." }
    }

    var showCopies by remember(e) { mutableStateOf(false) }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(onClick = { pick(null) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("Escoger varias imágenes") }
        Text(
            "Mantén presionada una y marca las demás: cada una se acomoda sola en su sitio. O toca un cuadro de abajo para cambiar solo ese.",
            style = MaterialTheme.typography.bodySmall, color = BD.TextLow,
        )
        for (s in listOf(CoverSlot.FULL, CoverSlot.FRONT, CoverSlot.BANNER, CoverSlot.ICON, CoverSlot.BACKGROUND)) {
            SlotCard(s, e.ready[s], e.current[s], chosen = s in e.chosen, onUndo = { e.chosen = e.chosen - s }) { pick(s) }
        }
        if (e.copies.isNotEmpty()) {
            TextButton(onClick = { showCopies = !showCopies }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showCopies) "Ocultar las copias" else "Devolver una copia (${e.copies.size})")
            }
            if (showCopies) e.copies.forEach { f ->
                val n = Backups.versionOf(f)
                SheetAction("↩️", "Copia $n" + if (n == 0) ", la original" else "", formatDate(f.lastModified())) { vm.askRestoreCover(f) }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun SlotCard(slot: CoverSlot, new: Picture?, current: Picture?, chosen: Boolean, onUndo: () -> Unit, onPick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(BD.SurfaceCard)
            .border(1.dp, if (new != null) BD.Cyan else BD.Outline, shape).clickable(onClick = onPick).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(slot.label, fontWeight = FontWeight.Bold)
        Text(
            when {
                chosen -> "Nueva, sin guardar todavía"
                new != null -> if (slot == CoverSlot.FRONT) "Nueva: sacada de la carátula completa" else "Nueva: armada con el frente"
                current != null -> "La que tiene ahora. Toca para cambiarla"
                else -> "No tiene. ${slot.hint}. Toca para ponerla"
            },
            style = MaterialTheme.typography.bodySmall, color = if (new != null) BD.Cyan else BD.TextLow,
        )
        val picture = new ?: current
        if (picture != null) {
            val image = remember(picture) { PictureFile.toBitmap(picture).asImageBitmap() }
            val small = slot == CoverSlot.ICON || slot == CoverSlot.FRONT
            Image(
                image, slot.label,
                Modifier.then(if (small) Modifier.heightIn(max = if (slot == CoverSlot.ICON) 72.dp else 200.dp) else Modifier.fillMaxWidth())
                    .aspectRatio(picture.ratio.toFloat(), matchHeightConstraintsFirst = small).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit,
            )
        }
        if (chosen) TextButton(onClick = onUndo) { Text("Quitar esta y dejar la de antes") }
    }
}
