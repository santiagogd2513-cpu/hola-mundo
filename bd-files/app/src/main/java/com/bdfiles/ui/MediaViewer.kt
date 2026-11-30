package com.bdfiles.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.BitmapFactory
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.widget.ImageView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.bdfiles.core.FileItem
import com.bdfiles.core.formatSize
import com.bdfiles.media.ImageLoading
import com.bdfiles.media.MediaKind
import com.bdfiles.media.PlayerHub
import com.bdfiles.ui.theme.BD
import java.io.File
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Lo que se está viendo o escuchando: la lista de archivos de la carpeta (del mismo tipo) y por cuál empezar. */
class MediaState(val items: List<FileItem>, val index: Int, val kind: MediaKind)

val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 2.5f)

fun speedLabel(s: Float): String = (if (s == s.toInt().toFloat()) s.toInt().toString() else s.toString().trimEnd('0')) + "×"

/** Visor a pantalla completa de imágenes, vídeos y audios, dentro del propio gestor. */
@Composable
fun MediaViewerDialog(
    state: MediaState,
    onClose: () -> Unit,
    onOpenWith: (FileItem) -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Box(Modifier.fillMaxSize().background(if (state.kind == MediaKind.AUDIO) BD.Night else Color.Black)) {
            when (state.kind) {
                MediaKind.IMAGE -> ImagePager(state, onClose, onOpenWith)
                else -> PlayerScreen(state, onClose, onOpenWith)
            }
        }
    }
}

// ---------------------------------------------------------------- imágenes

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ImagePager(state: MediaState, onClose: () -> Unit, onOpenWith: (FileItem) -> Unit) {
    val pager = rememberPagerState(initialPage = state.index) { state.items.size }
    var zoomed by remember { mutableStateOf(false) }
    var barsVisible by remember { mutableStateOf(true) }
    var menuOpen by remember { mutableStateOf(false) }
    val current = state.items[pager.currentPage]

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pager,
            userScrollEnabled = !zoomed,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            ZoomableImage(
                item = state.items[page],
                active = pager.currentPage == page,
                onZoom = { if (pager.currentPage == page) zoomed = it },
                onTap = { barsVisible = !barsVisible },
            )
        }
        AnimatedVisibility(barsVisible, modifier = Modifier.align(Alignment.TopCenter)) {
            TopBar(
                title = current.name,
                subtitle = "${pager.currentPage + 1} de ${state.items.size}  ·  ${formatSize(current.size)}",
                onClose = onClose,
            ) {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "Más", tint = Color.White) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.background(BD.SurfaceCard)) {
                    DropdownMenuItem(text = { Text("Abrir con otra app") }, onClick = { menuOpen = false; onOpenWith(current) })
                }
            }
        }
    }
}

@Composable
private fun TopBar(title: String, subtitle: String, onClose: () -> Unit, actions: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)))
            .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Cerrar", tint = Color.White) }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = BD.TextLow, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        actions()
    }
}

@Composable
private fun ZoomableImage(item: FileItem, active: Boolean, onZoom: (Boolean) -> Unit, onTap: () -> Unit) {
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val maxSide = (max(dm.widthPixels, dm.heightPixels) * 2).coerceIn(1024, 4096)
    val loaded by produceState<Result<Drawable>?>(null, item.path) {
        value = withContext(Dispatchers.IO) { runCatching { ImageLoading.load(File(item.path), maxSide) } }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(active) {
        if (!active) { scale = 1f; offset = Offset.Zero }
    }
    fun clamp(o: Offset, s: Float): Offset {
        val mx = size.width * (s - 1f) / 2f
        val my = size.height * (s - 1f) / 2f
        return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { p ->
                        if (scale > 1f) {
                            scale = 1f; offset = Offset.Zero; onZoom(false)
                        } else {
                            scale = 2.5f
                            val center = Offset(size.width / 2f, size.height / 2f)
                            offset = clamp((center - p) * (scale - 1f), scale)
                            onZoom(true)
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (event.changes.size > 1 || scale > 1f) {
                            val ns = (scale * zoom).coerceIn(1f, 8f)
                            scale = ns
                            offset = if (ns <= 1f) Offset.Zero else clamp(offset + pan, ns)
                            onZoom(ns > 1f)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val result = loaded
        when {
            result == null -> CircularProgressIndicator(color = BD.Cyan)
            result.isFailure -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text("No se pudo mostrar esta imagen", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(result.exceptionOrNull()?.message ?: "", color = BD.TextLow, style = MaterialTheme.typography.bodySmall)
            }
            else -> {
                val d = result.getOrThrow()
                AndroidView(
                    factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                    update = { iv ->
                        iv.setImageDrawable(d)
                        (d as? Animatable)?.start()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- vídeo y audio

/** Lo que le pasa al reproductor, como estado de Compose. */
private class PlayerUi(val player: Player) {
    var isPlaying by mutableStateOf(player.isPlaying)
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var speed by mutableFloatStateOf(player.playbackParameters.speed)
    var repeatMode by mutableIntStateOf(player.repeatMode)
    var shuffle by mutableStateOf(player.shuffleModeEnabled)
    var index by mutableIntStateOf(player.currentMediaItemIndex)
    var error by mutableStateOf<PlaybackException?>(null)
    var muted by mutableStateOf(player.volume == 0f)

    val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { this@PlayerUi.isPlaying = isPlaying }
        override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) { speed = playbackParameters.speed }
        override fun onRepeatModeChanged(repeatMode: Int) { this@PlayerUi.repeatMode = repeatMode }
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { shuffle = shuffleModeEnabled }
        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            index = player.currentMediaItemIndex
            error = null
        }
        override fun onPlaybackStateChanged(playbackState: Int) {
            durationMs = player.duration.coerceAtLeast(0L)
        }
        override fun onPlayerError(error: PlaybackException) { this@PlayerUi.error = error }
    }

    fun refresh() {
        positionMs = player.currentPosition.coerceAtLeast(0L)
        durationMs = player.duration.let { if (it < 0) 0L else it }
    }
}

private fun formatTime(ms: Long): String {
    val s = (ms / 1000).toInt()
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

@Composable
private fun PlayerScreen(state: MediaState, onClose: () -> Unit, onOpenWith: (FileItem) -> Unit) {
    val context = LocalContext.current
    val isVideo = state.kind == MediaKind.VIDEO
    val player = remember { PlayerHub.player(context) }
    val ui = remember(player) { PlayerUi(player) }

    LaunchedEffect(state) {
        PlayerHub.start(context, state.items.map { File(it.path) }, state.index, startService = !isVideo)
    }
    DisposableEffect(player) {
        player.addListener(ui.listener)
        onDispose {
            player.removeListener(ui.listener)
            PlayerHub.stop(context)
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    LaunchedEffect(player) {
        while (true) {
            ui.refresh()
            delay(250)
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var touchTick by remember { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var menuPage by remember { mutableStateOf("main") }
    var fit by remember { mutableIntStateOf(0) }
    var landscape by remember { mutableStateOf(false) }
    val current = state.items.getOrNull(ui.index) ?: state.items[state.index]

    LaunchedEffect(controlsVisible, ui.isPlaying, menuOpen, touchTick) {
        if (isVideo && controlsVisible && ui.isPlaying && !menuOpen) {
            delay(3500)
            controlsVisible = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (isVideo) {
            AndroidView(
                factory = { ctx -> PlayerView(ctx).apply { useController = false; this.player = player } },
                update = { v ->
                    v.resizeMode = when (fit) {
                        1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    v.keepScreenOn = ui.isPlaying
                },
                onRelease = { it.player = null },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { controlsVisible = !controlsVisible; touchTick++ },
                            onDoubleTap = { p ->
                                val half = size.width / 2
                                player.seekTo((player.currentPosition + if (p.x < half) -10_000 else 10_000).coerceAtLeast(0))
                                touchTick++
                            },
                        )
                    },
            )
        } else {
            AudioBody(state, ui, player, current)
        }

        if (ui.error != null) {
            ErrorPanel(current, ui.error!!, onClose, onOpenWith)
        }

        val showControls = !isVideo || controlsVisible || ui.error != null
        AnimatedVisibility(showControls, modifier = Modifier.align(Alignment.TopCenter)) {
            TopBar(
                title = current.name,
                subtitle = (if (state.items.size > 1) "${ui.index + 1} de ${state.items.size}  ·  " else "") + formatSize(current.size),
                onClose = onClose,
            ) {
                if (isVideo) {
                    IconButton(onClick = {
                        landscape = !landscape
                        (context as? Activity)?.requestedOrientation =
                            if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }) { Icon(Icons.Filled.ScreenRotation, "Girar", tint = Color.White) }
                }
                IconButton(onClick = { menuOpen = true; menuPage = "main"; touchTick++ }) {
                    Icon(Icons.Filled.MoreVert, "Más", tint = Color.White)
                }
                PlayerMenu(
                    expanded = menuOpen,
                    page = menuPage,
                    onPage = { menuPage = it },
                    onDismiss = { menuOpen = false },
                    ui = ui,
                    player = player,
                    isVideo = isVideo,
                    fit = fit,
                    onFit = { fit = it },
                    onOpenWith = { menuOpen = false; onOpenWith(current) },
                )
            }
        }
        AnimatedVisibility(showControls && ui.error == null, modifier = Modifier.align(Alignment.BottomCenter)) {
            BottomControls(ui, player, isVideo, onTouch = { touchTick++ })
        }
    }
}

@Composable
private fun PlayerMenu(
    expanded: Boolean,
    page: String,
    onPage: (String) -> Unit,
    onDismiss: () -> Unit,
    ui: PlayerUi,
    player: Player,
    isVideo: Boolean,
    fit: Int,
    onFit: (Int) -> Unit,
    onOpenWith: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, modifier = Modifier.background(BD.SurfaceCard)) {
        when (page) {
            "speed" -> {
                DropdownMenuItem(text = { Text("← Velocidad", color = BD.Cyan) }, onClick = { onPage("main") })
                for (s in PLAYBACK_SPEEDS) {
                    DropdownMenuItem(
                        text = { Text(speedLabel(s) + if (s == 1f) "  (normal)" else "") },
                        trailingIcon = { if (ui.speed == s) Icon(Icons.Filled.Check, null, tint = BD.Cyan) },
                        onClick = { player.setPlaybackSpeed(s); onDismiss() },
                    )
                }
            }
            "fit" -> {
                DropdownMenuItem(text = { Text("← Formato de pantalla", color = BD.Cyan) }, onClick = { onPage("main") })
                listOf("Ajustar (sin recortar)", "Llenar recortando", "Estirar").forEachIndexed { i, label ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        trailingIcon = { if (fit == i) Icon(Icons.Filled.Check, null, tint = BD.Cyan) },
                        onClick = { onFit(i); onDismiss() },
                    )
                }
            }
            else -> {
                DropdownMenuItem(text = { Text("Velocidad  ·  ${speedLabel(ui.speed)}") }, onClick = { onPage("speed") })
                if (isVideo) DropdownMenuItem(text = { Text("Formato de pantalla") }, onClick = { onPage("fit") })
                DropdownMenuItem(
                    text = { Text(when (ui.repeatMode) { Player.REPEAT_MODE_ONE -> "Repetir: este"; Player.REPEAT_MODE_ALL -> "Repetir: todos"; else -> "Repetir: no" }) },
                    onClick = {
                        player.repeatMode = when (ui.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                            else -> Player.REPEAT_MODE_OFF
                        }
                    },
                )
                DropdownMenuItem(
                    text = { Text(if (ui.muted) "Activar sonido" else "Silenciar") },
                    onClick = { ui.muted = !ui.muted; player.volume = if (ui.muted) 0f else 1f; onDismiss() },
                )
                DropdownMenuItem(text = { Text("Abrir con otra app") }, onClick = onOpenWith)
            }
        }
    }
}

@Composable
private fun BottomControls(ui: PlayerUi, player: Player, isVideo: Boolean, onTouch: () -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val dur = ui.durationMs
    val frac = if (dragging) dragValue else if (dur > 0) (ui.positionMs.toFloat() / dur).coerceIn(0f, 1f) else 0f
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = if (isVideo) 0.8f else 0f))))
            .padding(horizontal = 12.dp)
            .padding(top = 18.dp, bottom = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(formatTime(if (dragging) (dragValue * dur).toLong() else ui.positionMs), color = Color.White, fontSize = 12.sp)
            Slider(
                value = frac,
                onValueChange = { dragging = true; dragValue = it; onTouch() },
                onValueChangeFinished = { player.seekTo((dragValue * dur).toLong()); dragging = false },
                colors = SliderDefaults.colors(thumbColor = BD.Cyan, activeTrackColor = BD.Cyan, inactiveTrackColor = BD.Outline),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text(formatTime(dur), color = Color.White, fontSize = 12.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            if (!isVideo) {
                IconButton(onClick = { player.shuffleModeEnabled = !ui.shuffle }) {
                    Icon(Icons.Filled.Shuffle, "Aleatorio", tint = if (ui.shuffle) BD.Cyan else BD.TextLow)
                }
            }
            IconButton(onClick = { player.seekToPreviousMediaItem(); onTouch() }) { Icon(Icons.Filled.SkipPrevious, "Anterior", tint = Color.White, modifier = Modifier.size(32.dp)) }
            IconButton(onClick = { player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0)); onTouch() }) { Icon(Icons.Filled.Replay10, "Atrás 10 s", tint = Color.White) }
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(32.dp)).background(BD.gradient)
                    .clickable { if (ui.isPlaying) player.pause() else { if (player.playbackState == Player.STATE_ENDED) player.seekTo(0); player.play() }; onTouch() },
                contentAlignment = Alignment.Center,
            ) { Icon(if (ui.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (ui.isPlaying) "Pausa" else "Reproducir", tint = Color.White, modifier = Modifier.size(36.dp)) }
            IconButton(onClick = { player.seekTo(player.currentPosition + 10_000); onTouch() }) { Icon(Icons.Filled.Forward10, "Adelante 10 s", tint = Color.White) }
            IconButton(onClick = { player.seekToNextMediaItem(); onTouch() }) { Icon(Icons.Filled.SkipNext, "Siguiente", tint = Color.White, modifier = Modifier.size(32.dp)) }
            if (!isVideo) {
                IconButton(onClick = {
                    player.repeatMode = when (ui.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                }) {
                    Icon(
                        if (ui.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        "Repetir",
                        tint = if (ui.repeatMode == Player.REPEAT_MODE_OFF) BD.TextLow else BD.Cyan,
                    )
                }
            }
        }
        if (ui.speed != 1f) {
            Text("Velocidad ${speedLabel(ui.speed)}", color = BD.Cyan, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp))
        }
    }
}

@Composable
private fun ErrorPanel(item: FileItem, e: PlaybackException, onClose: () -> Unit, onOpenWith: (FileItem) -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)).padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No se puede reproducir aquí", color = Color.White, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "El reproductor del gestor no entiende el formato de “${item.name}” (${item.extension.uppercase()}). " +
                "Puedes abrirlo con otra app que sí lo soporte.",
            color = BD.TextLow,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(4.dp))
        Text(e.errorCodeName, color = BD.TextLow, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))
        Button(onClick = { onOpenWith(item) }) { Text("Abrir con otra app") }
        TextButton(onClick = onClose) { Text("Cerrar") }
    }
}

// ---------------------------------------------------------------- audio

@Composable
private fun AudioBody(state: MediaState, ui: PlayerUi, player: Player, current: FileItem) {
    val meta by produceState(Triple<String?, String?, androidx.compose.ui.graphics.ImageBitmap?>(null, null, null), current.path) {
        value = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(current.path)
                val art = r.embeddedPicture?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                Triple(
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                    art,
                )
            } catch (_: Exception) {
                Triple(null, null, null)
            } finally {
                runCatching { r.release() }
            }
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BD.Night, BD.Surface, BD.Night)))
            .padding(top = 84.dp, bottom = 190.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.padding(horizontal = 40.dp).fillMaxWidth().aspectRatio(1f, matchHeightConstraintsFirst = false)
                .clip(RoundedCornerShape(24.dp)).background(BD.gradientSoft),
            contentAlignment = Alignment.Center,
        ) {
            val art = meta.third
            if (art != null) Image(art, null, Modifier.fillMaxSize())
            else Icon(Icons.Filled.MusicNote, null, tint = BD.LightPurple, modifier = Modifier.size(96.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(meta.first ?: current.name.substringBeforeLast('.'), color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp))
        if (meta.second != null) Text(meta.second!!, color = BD.TextLow, style = MaterialTheme.typography.bodyMedium)
        if (state.items.size > 1) {
            Spacer(Modifier.height(10.dp))
            val listState = rememberLazyListState()
            LaunchedEffect(ui.index) { listState.animateScrollToItem(ui.index.coerceIn(0, state.items.lastIndex)) }
            LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp)) {
                itemsIndexed(state.items) { i, it ->
                    Text(
                        it.name,
                        color = if (i == ui.index) BD.Cyan else BD.TextHigh,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().clickable { player.seekTo(i, 0L); player.play() }.padding(vertical = 8.dp, horizontal = 8.dp),
                    )
                }
            }
        }
    }
}
