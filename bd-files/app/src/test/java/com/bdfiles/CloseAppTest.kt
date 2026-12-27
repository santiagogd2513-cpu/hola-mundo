package com.bdfiles

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import com.bdfiles.core.CopyJournal
import com.bdfiles.core.FileItem
import com.bdfiles.core.LocalSource
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers
import java.io.File
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import kotlin.random.Random

/** El fallo de los 40 minutos: cerrar la app deslizándola en «recientes» mataba la copia. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CloseAppTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private lateinit var tmp: File
    private lateinit var src: File
    private lateinit var dst: File
    private val data = Random(5).nextBytes(3_000_000)

    /** Una memoria lenta: escribe la mitad y espera a que la prueba le dé permiso. */
    private class Slow(root: File, val half: CountDownLatch, val go: CountDownLatch) :
        LocalSource("lenta", "Memoria lenta", root.absolutePath) {
        @Volatile var closed = false
        override fun close() { closed = true }
        override fun writePart(
            path: String, input: InputStream, size: Long, offset: Long,
            onProgress: (Long) -> Unit, checkCancelled: () -> Unit, onSafe: (Long) -> Unit,
        ) {
            super.writePart(path, object : java.io.FilterInputStream(input) {
                var seen = 0
                override fun read(b: ByteArray, off: Int, len: Int): Int {
                    if (seen > size / 2 && half.count > 0) { half.countDown(); go.await() }
                    return super.read(b, off, len).also { seen += it }
                }
            }, size, offset, onProgress, { checkCancelled(); if (closed) error("le cerraron la memoria") }, onSafe)
        }
    }

    @Before
    fun setUp() {
        org.robolectric.shadows.ShadowEnvironment.setExternalStorageState(android.os.Environment.MEDIA_MOUNTED)
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("interna")
        shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        tmp = File.createTempFile("bdcierra", "").let { it.delete(); it.mkdirs(); it }
        src = File(tmp, "origen").apply { mkdirs() }
        dst = File(tmp, "destino").apply { mkdirs() }
        File(src, "GTA").mkdirs()
        File(src, "GTA/audio.rpf").writeBytes(data)
    }

    @After
    fun tearDown() { tmp.deleteRecursively() }

    private fun open(intent: Intent = Intent(Intent.ACTION_MAIN)): ActivityController<MainActivity> =
        Robolectric.buildActivity(MainActivity::class.java, intent).create().start().resume().visible()

    /** Lo que hace Android al deslizar la app en «recientes». */
    private fun swipeAway(c: ActivityController<MainActivity>) {
        c.pause().stop()
        c.get().finish()
        c.destroy()
    }

    private fun vm(c: ActivityController<MainActivity>) =
        androidx.lifecycle.ViewModelProvider(c.get())[AppViewModel::class.java]

    private fun waitFor(what: String, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + 15_000
        while (!ok()) {
            shadowOf(Looper.getMainLooper()).idle()
            if (System.currentTimeMillis() > end) throw AssertionError("Se cansó de esperar: $what")
            Thread.sleep(10)
        }
    }

    private fun item(f: File) = FileItem(f.name, f.absolutePath, f.isDirectory, f.length(), f.lastModified())

    private fun paste(vm: AppViewModel, dest: String, move: Boolean) {
        val clip = Clipboard("local", listOf(item(File(src, "GTA"))), move, "x")
        vm.clipboard = clip
        vm.tabs[0] = Tab("lenta", dest, "Destino", atHome = false)
        vm.screen = Screen.BROWSER
        vm.paste()
    }

    /** Deja la app como recién arrancada: es lo que pasa cuando Android la mata y la abres otra vez. */
    private fun forgetProcess() {
        TaskHub.sources.clear(); TaskHub.tasks.clear(); TaskHub.interrupted.clear()
        TaskHub.greeted = false
        ReflectionHelpers.setField(TaskHub, "ctx", null)
    }

    @Test
    fun cerrarLaAppNoParaLaCopiaYSiCortaSePuedeSeguir() {
        val half = CountDownLatch(1)
        val go = CountDownLatch(1)
        val slow = Slow(dst, half, go)

        val first = open()
        TaskHub.sources["lenta"] = slow
        paste(vm(first), dst.absolutePath, move = true)
        waitFor("la mitad") { half.count == 0L }
        swipeAway(first)
        shadowOf(Looper.getMainLooper()).idle()

        val started = shadowOf(app).nextStartedService
        assertNotNull("tenía que arrancar el servicio al salir", started)
        assertEquals(BackgroundService::class.java.name, started.component?.className)
        assertFalse("cerró la memoria con la copia en marcha", slow.closed)
        assertEquals(1, TaskHub.tasks.count { it.active })
        assertEquals("a medias no puede tener el nombre bueno", listOf("audio.rpf.bdparte"), File(dst, "GTA").list()!!.toList())

        // Se vuelve a abrir en plena copia: ahí está, con su progreso.
        val second = open()
        assertNotNull("al volver tiene que enseñar la copia", vm(second).foregroundTask)
        swipeAway(second)

        go.countDown()
        waitFor("que termine sola") { TaskHub.tasks.none { it.active } }
        assertArrayEquals(data, File(dst, "GTA/audio.rpf").readBytes())
        assertFalse(File(src, "GTA").exists())
        waitFor("que cierre las conexiones") { slow.closed }
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertTrue("debe avisar que terminó", shadowOf(nm).allNotifications.any { shadowOf(it).contentTitle == "Terminó" })
        assertEquals(0, File(app.filesDir, "copias").list()!!.size)

        val third = open()
        waitFor("el resultado") { vm(third).result != null }
        assertEquals("Movido", vm(third).result!!.title)
        swipeAway(third)

        // ------ ahora Android mata la app del todo a mitad de una copia
        forgetProcess()
        File(src, "GTA").mkdirs(); File(src, "GTA/audio.rpf").writeBytes(data); File(dst, "GTA").deleteRecursively()
        File(dst, "GTA").mkdirs()
        val log = File(app.filesDir, "copias/1.txt")
        CopyJournal.create(log, CopyJournal.Job("Copiar “GTA”", "local", "lenta", dst.absolutePath, false, false, listOf(item(File(src, "GTA"))))).apply {
            setTotal(data.size.toLong()); setTarget(File(src, "GTA").absolutePath, "GTA"); close()
        }
        val fourth = open()
        val ask = vm(fourth).confirm
        assertEquals("Quedó a medias", ask?.title)
        TaskHub.sources["lenta"] = LocalSource("lenta", "Memoria", dst.absolutePath)
        vm(fourth).confirm = null
        ask!!.onConfirm()
        waitFor("que siga") { vm(fourth).result != null }
        assertTrue(vm(fourth).result!!.errors.toString(), vm(fourth).result!!.ok)
        assertArrayEquals(data, File(dst, "GTA/audio.rpf").readBytes())
        waitFor("borrar lo anotado") { !log.exists() }
        assertTrue(TaskHub.interrupted.isEmpty())
        swipeAway(fourth)
    }
}
