package com.bdfiles

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/** Puente entre los botones de la notificación y la app. */
object BackgroundBridge {
    @Volatile var onCancel: (() -> Unit)? = null
    @Volatile var onDisconnect: (() -> Unit)? = null
}

/**
 * Mantiene vivas las copias y las conexiones FTP aunque salgas de la app: sin esto, Android frena la red y
 * la CPU de BD Files en cuanto pasa a segundo plano. Muestra una notificación con el progreso.
 */
class BackgroundService : Service() {
    private var wake: PowerManager.WakeLock? = null
    private var wifi: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> { BackgroundBridge.onCancel?.invoke(); return START_NOT_STICKY }
            ACTION_DISCONNECT -> { BackgroundBridge.onDisconnect?.invoke(); return START_NOT_STICKY }
        }
        acquireLocks()
        val n = buildNotification(
            this,
            intent?.getStringExtra(EXTRA_TITLE) ?: "BD Files",
            intent?.getStringExtra(EXTRA_TEXT) ?: "",
            if (intent?.hasExtra(EXTRA_FRACTION) == true) intent.getFloatExtra(EXTRA_FRACTION, 0f) else null,
            intent?.getBooleanExtra(EXTRA_CANCELLABLE, false) ?: false,
            intent?.getBooleanExtra(EXTRA_DISCONNECT, false) ?: false,
        )
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        runCatching { ServiceCompat.startForeground(this, ID, n, type) }
            .onFailure { stopSelf() }
        return START_NOT_STICKY
    }

    private fun acquireLocks() {
        if (wake == null) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "bdfiles:segundo-plano").apply {
                setReferenceCounted(false)
                acquire(6 * 60 * 60 * 1000L)
            }
        }
        if (wifi == null) {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val mode = if (Build.VERSION.SDK_INT >= 29) WifiManager.WIFI_MODE_FULL_LOW_LATENCY else WifiManager.WIFI_MODE_FULL_HIGH_PERF
            wifi = wm?.createWifiLock(mode, "bdfiles:wifi")?.apply { setReferenceCounted(false); acquire() }
        }
    }

    private fun releaseLocks() {
        runCatching { wake?.takeIf { it.isHeld }?.release() }
        runCatching { wifi?.takeIf { it.isHeld }?.release() }
        wake = null; wifi = null
    }

    /** Android 15 corta los servicios de transferencia tras unas horas: se para limpiamente. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    override fun onDestroy() {
        // Si lo paró Android y no nosotros, que la próxima vez se vuelva a arrancar.
        running = false
        releaseLocks()
        super.onDestroy()
    }

    companion object {
        const val ID = 4711
        private const val ID_DONE = 4712
        private const val CHANNEL_DONE = "terminadas"
        private const val CHANNEL = "segundo_plano"
        const val ACTION_CANCEL = "com.bdfiles.CANCELAR"
        const val ACTION_DISCONNECT = "com.bdfiles.DESCONECTAR"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TEXT = "text"
        private const val EXTRA_FRACTION = "fraction"
        private const val EXTRA_CANCELLABLE = "cancellable"
        private const val EXTRA_DISCONNECT = "disconnect"

        private fun ensureChannel(ctx: Context) {
            if (Build.VERSION.SDK_INT >= 26) {
                val nm = ctx.getSystemService(NotificationManager::class.java)
                if (nm.getNotificationChannel(CHANNEL) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CHANNEL, "Segundo plano", NotificationManager.IMPORTANCE_LOW).apply {
                            description = "Copias en curso y conexiones FTP activas"
                            setShowBadge(false)
                        },
                    )
                }
            }
        }

        private fun buildNotification(
            ctx: Context, title: String, text: String, fraction: Float?, cancellable: Boolean, disconnect: Boolean,
        ): Notification {
            ensureChannel(ctx)
            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val b = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setColor(0xFF00EAFF.toInt())
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            if (fraction != null) b.setProgress(100, (fraction * 100).toInt().coerceIn(0, 100), false)
            else if (cancellable) b.setProgress(0, 0, true)
            fun action(label: String, act: String, code: Int) = NotificationCompat.Action(
                0, label,
                PendingIntent.getService(ctx, code, Intent(ctx, BackgroundService::class.java).setAction(act), PendingIntent.FLAG_IMMUTABLE),
            )
            if (cancellable) b.addAction(action("Cancelar", ACTION_CANCEL, 1))
            if (disconnect) b.addAction(action("Desconectar FTP", ACTION_DISCONNECT, 2))
            return b.build()
        }

        @Volatile private var running = false

        /** Arranca el servicio (si hace falta) y pone el texto. Se llama con la app a la vista. */
        fun show(ctx: Context, title: String, text: String, fraction: Float?, cancellable: Boolean, disconnect: Boolean) {
            val app = ctx.applicationContext
            if (!running) {
                val i = Intent(app, BackgroundService::class.java)
                    .putExtra(EXTRA_TITLE, title).putExtra(EXTRA_TEXT, text)
                    .putExtra(EXTRA_CANCELLABLE, cancellable).putExtra(EXTRA_DISCONNECT, disconnect)
                if (fraction != null) i.putExtra(EXTRA_FRACTION, fraction)
                try {
                    ContextCompat.startForegroundService(app, i)
                    running = true
                } catch (_: Exception) {
                    return
                }
            } else if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                // El servicio ya está en primer plano: basta con cambiar su notificación.
                runCatching { NotificationManagerCompat.from(app).notify(ID, buildNotification(app, title, text, fraction, cancellable, disconnect)) }
            }
        }

        /** Aviso de que una tarea acabó mientras no estabas mirando la app. */
        fun announce(ctx: Context, title: String, text: String) {
            val app = ctx.applicationContext
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            if (Build.VERSION.SDK_INT >= 26) {
                app.getSystemService(NotificationManager::class.java).createNotificationChannel(
                    NotificationChannel(CHANNEL_DONE, "Tareas terminadas", NotificationManager.IMPORTANCE_DEFAULT),
                )
            }
            val open = PendingIntent.getActivity(
                app, 3, Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = NotificationCompat.Builder(app, CHANNEL_DONE)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setColor(0xFF00EAFF.toInt())
                .build()
            runCatching { NotificationManagerCompat.from(app).notify(ID_DONE, n) }
        }

        fun stop(ctx: Context) {
            if (!running) return
            running = false
            ctx.applicationContext.stopService(Intent(ctx.applicationContext, BackgroundService::class.java))
        }
    }
}
