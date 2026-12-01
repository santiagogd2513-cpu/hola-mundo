package moe.shizuku.manager.receiver

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.annotation.RequiresApi
import moe.shizuku.manager.AppConstants
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.adb.AdbClient
import moe.shizuku.manager.adb.AdbKey
import moe.shizuku.manager.adb.AdbMdns
import moe.shizuku.manager.adb.PreferenceAdbKeyStore
import moe.shizuku.manager.starter.Starter
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Arranque de Shizuku tras reiniciar el móvil, con depuración inalámbrica.
 * Reintenta mientras no haya servicio (hasta unos 8 minutos) y espera a que haya Wi-Fi.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class BootStartJobService : JobService() {

    @Volatile
    private var stopped = false
    private var worker: Thread? = null

    override fun onStartJob(params: JobParameters): Boolean {
        stopped = false
        worker = Thread {
            var ok = false
            try {
                ok = startWithRetries()
            } catch (e: Throwable) {
                Log.w(AppConstants.TAG, "BootStartJob", e)
            }
            jobFinished(params, !ok && !stopped)
        }.also { it.start() }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        stopped = true
        return true
    }

    private fun startWithRetries(): Boolean {
        val cr = contentResolver
        val deadline = System.currentTimeMillis() + 8 * 60_000L
        var attempt = 0
        while (!stopped && System.currentTimeMillis() < deadline) {
            if (Shizuku.pingBinder()) return true
            attempt++
            try {
                Settings.Global.putInt(cr, "adb_wifi_enabled", 1)
                Settings.Global.putInt(cr, Settings.Global.ADB_ENABLED, 1)
                Settings.Global.putLong(cr, "adb_allowed_connection_time", 0L)
                if (tryOnce()) {
                    // Da tiempo a que el servicio levante y avise.
                    for (i in 0 until 10) {
                        if (Shizuku.pingBinder()) return true
                        Thread.sleep(500)
                    }
                    return true
                }
            } catch (e: Throwable) {
                Log.w(AppConstants.TAG, "Arranque al encender, intento $attempt", e)
            }
            Thread.sleep(6_000)
        }
        return false
    }

    /** Busca el puerto de la depuración inalámbrica por mDNS y lanza Shizuku por ahí. */
    private fun tryOnce(): Boolean {
        val latch = CountDownLatch(1)
        var started = false
        val mdns = AdbMdns(this, AdbMdns.TLS_CONNECT) { port ->
            if (port <= 0 || started) return@AdbMdns
            try {
                val key = AdbKey(PreferenceAdbKeyStore(ShizukuSettings.getPreferences()), "shizuku")
                val client = AdbClient("127.0.0.1", port, key)
                client.connect()
                client.shellCommand(Starter.internalCommand, null)
                client.close()
                started = true
            } catch (e: Exception) {
                Log.w(AppConstants.TAG, "No se pudo conectar por ADB", e)
            }
            latch.countDown()
        }
        mdns.start()
        latch.await(10, TimeUnit.SECONDS)
        mdns.stop()
        return started
    }

    companion object {
        private const val JOB_ID = 0x5A1C

        fun schedule(context: Context) {
            val js = context.getSystemService(JobScheduler::class.java)
            val info = JobInfo.Builder(JOB_ID, ComponentName(context, BootStartJobService::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(false)
                .setBackoffCriteria(30_000L, JobInfo.BACKOFF_POLICY_LINEAR)
                .build()
            js.schedule(info)
        }
    }
}
