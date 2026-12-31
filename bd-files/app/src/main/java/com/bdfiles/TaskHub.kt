package com.bdfiles

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import com.bdfiles.core.BackgroundText
import com.bdfiles.core.CopyJournal
import com.bdfiles.core.FileSource
import com.bdfiles.core.OpProgress
import com.bdfiles.core.OpResult
import com.bdfiles.data.Prefs
import com.bdfiles.net.FtpSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Lo que tiene que seguir vivo aunque cierres la pantalla: las tareas en marcha, las conexiones que usan y la
 * notificación. Antes todo esto era de la pantalla, y al deslizarla en «recientes» la copia se moría con ella.
 *
 * Mientras haya tareas, [BackgroundService] evita que Android mate la app; cuando acaba la última y no queda ninguna
 * pantalla, se cierran las conexiones y la notificación se quita sola.
 */
object TaskHub {
    /** Lo que terminó sin que hubiera pantalla para enseñarlo. */
    class Unseen(val result: OpResult?, val message: String?)

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val sources = ConcurrentHashMap<String, FileSource>()
    val tasks = mutableStateListOf<BgTask>()
    val locks = ConcurrentHashMap<String, Mutex>()
    val lockOwners = ConcurrentHashMap<String, BgTask>()
    val unseen = MutableStateFlow<Unseen?>(null)
    /** Se cortaron las conexiones FTP desde la notificación. */
    val disconnected = MutableSharedFlow<Unit>()
    val interrupted = mutableStateListOf<CopyJournal>()
    /** Ya se preguntó por la copia a medias desde que arrancó la app. */
    var greeted = false
    var nextTaskId = 1

    private val ticks = MutableStateFlow(0L)
    private var ctx: Context? = null
    private var prefs: Prefs? = null
    private var screens = 0
    private var visible = 0
    private var seenSince = 0L

    fun tick() { ticks.value = ticks.value + 1 }

    /** Se abrió una pantalla. */
    fun join(context: Context) {
        screens++
        if (ctx != null) return
        val app = context.applicationContext
        ctx = app
        prefs = Prefs(app)
        com.bdfiles.core.ZipNotes.dir = File(app.filesDir, "zips")
        com.bdfiles.core.Leftovers.dir = File(app.filesDir, "restos")
        val now = System.currentTimeMillis()
        // Un ZIP que se quedó a medio cambiar se arregla, y lo que se escribió aparte y nadie borró se quita.
        scope.launch(Dispatchers.IO) {
            runCatching { com.bdfiles.core.ZipNotes.heal() }
            runCatching { com.bdfiles.core.Leftovers.clean(app.cacheDir, now) }
        }
        // Lo que haya anotado y no sea de ahora se quedó a medias la vez pasada.
        journalDir(app).listFiles().orEmpty().sortedByDescending { it.name }.forEach { f ->
            val j = CopyJournal.open(f)
            if (j == null) f.delete() else interrupted.add(j)
        }
        BackgroundBridge.onCancel = { scope.launch { tasks.filter { it.active }.forEach { cancel(it) } } }
        BackgroundBridge.onDisconnect = { scope.launch { disconnectFtp() } }
        scope.launch { ticks.collect { updateBackground() } }
        // Cada 25 s se manda un NOOP a los servidores FTP libres para que no cierren la conexión por inactividad.
        // Solo a los que no está usando ninguna tarea (se aparta el servidor mientras tanto, para no cruzarse).
        scope.launch(Dispatchers.IO) {
            while (true) {
                delay(25_000)
                for ((id, s) in sources.entries.toList()) {
                    if (s !is FtpSource) continue
                    val m = locks.getOrPut(id) { Mutex() }
                    if (!m.tryLock()) continue
                    try { runCatching { s.keepAlive() } } finally { m.unlock() }
                }
                withContext(Dispatchers.Main) { updateBackground() }
            }
        }
    }

    /** Se cerró una pantalla. */
    fun leave() {
        screens--
        closeIfIdle()
    }

    private fun closeIfIdle() {
        if (screens > 0 || tasks.any { it.active }) { updateBackground(); return }
        val open = sources.values.toList()
        sources.clear()
        ctx?.let { BackgroundService.stop(it) }
        // Despedirse de un FTP usa la red, y eso Android no lo deja hacer en el hilo de la pantalla.
        scope.launch(Dispatchers.IO) { open.forEach { runCatching { it.close() } } }
    }

    fun onVisible() { visible++ }

    fun onHidden() {
        visible--
        // Con la app a punto de salir de la vista es la última oportunidad: después Android ya no deja arrancar el
        // servicio que mantiene viva la copia.
        updateBackground(now = true)
    }

    fun cancel(t: BgTask) {
        if (t.cancelled) return
        t.cancelled = true
        // Si todavía está en la fila, se quita de una vez.
        if (t.state == TaskState.QUEUED) t.job?.cancel()
        // Lo normal es que pare solo enseguida. Si está esperando a una consola que no contesta, se le corta la conexión;
        // y otra vez más tarde, por si se quedó pegado borrando el pedazo que ya había pasado.
        scope.launch(Dispatchers.IO) {
            for (wait in longArrayOf(1_500, 15_000, 30_000)) {
                delay(wait)
                if (!t.active) return@launch
                lockOwners.filterValues { it === t }.keys.forEach { sources[it]?.let { s -> runCatching { s.breakNow() } } }
            }
        }
    }

    fun taskEnded(t: BgTask) {
        val app = ctx
        if (app != null && visible <= 0 && t.state != TaskState.CANCELLED) {
            val title = if (t.state == TaskState.DONE && !t.failedParts) "Terminó" else "No terminó"
            BackgroundService.announce(app, title, if (title == "Terminó") t.title else "${t.title}\n${t.outcome}")
        }
        tick()
        closeIfIdle()
    }

    private suspend fun disconnectFtp() {
        for (id in sources.keys.filter { it.startsWith("ftp:") }) {
            sources.remove(id)?.let { s -> withContext(Dispatchers.IO) { runCatching { s.close() } } }
        }
        updateBackground()
        disconnected.emit(Unit)
    }

    /** Pone la notificación de segundo plano según lo que haya en marcha: tareas, o conexiones FTP abiertas. */
    fun updateBackground(now: Boolean = false) {
        val app = ctx ?: return
        if (prefs?.backgroundMode == false) { BackgroundService.stop(app); return }
        val running = tasks.filter { it.active }
        if (running.isNotEmpty()) {
            val time = System.currentTimeMillis()
            if (seenSince == 0L) seenSince = time
            if (!now && time - seenSince < 1500) return // las tareas cortas no merecen notificación
            val p = running.firstNotNullOfOrNull { it.progress.value }
                ?: OpProgress(running[0].title, indeterminate = true)
            val t = BackgroundText.describe(p)
            val title = if (running.size == 1) t.title else "${running.size} tareas en marcha · ${t.title}"
            BackgroundService.show(app, title, t.text, t.fraction, cancellable = true, disconnect = false)
            return
        }
        seenSince = 0L
        val ftp = sources.values.filterIsInstance<FtpSource>()
        if (ftp.isEmpty() || screens <= 0) BackgroundService.stop(app)
        else BackgroundService.show(
            app,
            if (ftp.size == 1) "Conectado a ${ftp[0].config.name}" else "${ftp.size} conexiones FTP activas",
            "BD Files mantiene la conexión viva mientras haces otras cosas.",
            null, cancellable = false, disconnect = true,
        )
    }

    private fun journalDir(context: Context) = File(context.filesDir, "copias")

    fun newJournalFile(context: Context): File {
        val dir = journalDir(context)
        var n = System.currentTimeMillis()
        while (File(dir, "$n.txt").exists()) n++
        return File(dir, "$n.txt")
    }
}
