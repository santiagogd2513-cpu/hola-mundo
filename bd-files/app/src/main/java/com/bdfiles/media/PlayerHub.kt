package com.bdfiles.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import java.io.File

/** Un solo reproductor para todo el gestor (vídeo y audio), compartido con el servicio que lo mantiene vivo en segundo plano. */
object PlayerHub {
    private var player: ExoPlayer? = null
    private var session: MediaSession? = null

    fun player(context: Context): ExoPlayer = player ?: ExoPlayer.Builder(context.applicationContext)
        .setHandleAudioBecomingNoisy(true)
        .setAudioAttributes(AudioAttributes.DEFAULT, true)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build()
        .also { player = it }

    fun session(context: Context): MediaSession =
        session ?: MediaSession.Builder(context.applicationContext, player(context)).build().also { session = it }

    /** Pone en cola los archivos y empieza en [index]. */
    fun start(context: Context, files: List<File>, index: Int, startService: Boolean) {
        val p = player(context)
        val items = files.map {
            MediaItem.Builder()
                .setUri(Uri.fromFile(it))
                .setMediaMetadata(MediaMetadata.Builder().setTitle(it.nameWithoutExtension).build())
                .build()
        }
        p.setMediaItems(items, index.coerceIn(0, items.lastIndex), 0L)
        p.prepare()
        p.playWhenReady = true
        if (startService) {
            runCatching { context.applicationContext.startService(Intent(context.applicationContext, PlaybackService::class.java)) }
        }
    }

    /** Para y vacía la cola (al cerrar el reproductor). */
    fun stop(context: Context) {
        player?.let {
            it.stop()
            it.clearMediaItems()
            it.setPlaybackSpeed(1f)
            it.volume = 1f
            it.repeatMode = androidx.media3.common.Player.REPEAT_MODE_OFF
            it.shuffleModeEnabled = false
        }
        runCatching { context.applicationContext.stopService(Intent(context.applicationContext, PlaybackService::class.java)) }
    }
}

/** Mantiene el audio sonando con la pantalla apagada y muestra los controles en la notificación. */
class PlaybackService : MediaSessionService() {
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = PlayerHub.session(this)

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = PlayerHub.player(this)
        if (!p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }
}
