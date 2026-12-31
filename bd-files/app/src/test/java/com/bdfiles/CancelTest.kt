package com.bdfiles

import android.content.Intent
import android.os.Looper
import com.bdfiles.core.Archives
import com.bdfiles.core.FileItem
import com.bdfiles.core.LocalSource
import com.bdfiles.net.FtpDeviceType
import com.bdfiles.net.FtpServerConfig
import com.bdfiles.net.FtpSource
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
import java.io.File
import kotlin.random.Random

/** «Le doy a cancelar y no frena»: se cancela por donde lo hace el botón y se mide cuánto tarda en parar de verdad. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CancelTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private lateinit var tmp: File
    private lateinit var phone: File
    private lateinit var console: File
    private lateinit var server: FakeFtpServer
    private lateinit var screen: ActivityController<MainActivity>
    private lateinit var vm: AppViewModel
    private val data = Random(5).nextBytes(12_000_000)

    @Before
    fun setUp() {
        org.robolectric.shadows.ShadowEnvironment.setExternalStorageState(android.os.Environment.MEDIA_MOUNTED)
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("interna")
        tmp = File.createTempFile("bdcancela", "").let { it.delete(); it.mkdirs(); it }
        phone = File(tmp, "celular").apply { mkdirs() }
        console = File(tmp, "consola").apply { mkdirs() }
        server = FakeFtpServer(console).also { it.start() }
        TaskHub.tasks.clear()
        screen = Robolectric.buildActivity(MainActivity::class.java, Intent(Intent.ACTION_MAIN)).create().start().resume().visible()
        vm = androidx.lifecycle.ViewModelProvider(screen.get())[AppViewModel::class.java]
        TaskHub.sources["cel"] = LocalSource("cel", "Celular", phone.absolutePath)
        TaskHub.sources["ftp:Consola"] = FtpSource(FtpServerConfig("Consola", "127.0.0.1", server.port, "usuario", "secreto", FtpDeviceType.XBOX360))
    }

    @After
    fun tearDown() {
        server.stop()
        screen.pause().stop().destroy()
        tmp.deleteRecursively()
    }

    private fun waitFor(what: String, seconds: Int = 20, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + seconds * 1000
        while (!ok()) {
            shadowOf(Looper.getMainLooper()).idle()
            if (System.currentTimeMillis() > end) throw AssertionError("Se cansó de esperar: $what")
            Thread.sleep(5)
        }
    }

    private fun paste(from: String, f: File, path: String, to: String, dest: String, move: Boolean = false): BgTask {
        vm.clipboard = Clipboard(from, listOf(FileItem(f.name, path, f.isDirectory, f.length(), f.lastModified(), sourceId = from)), move, "x")
        vm.tabs[0] = Tab(to, dest, "Destino", atHome = false)
        vm.screen = Screen.BROWSER
        vm.paste()
        waitFor("que empiece") { vm.tasks.isNotEmpty() }
        return vm.tasks[0]
    }

    /** Lo que hace el botón, y cuántos milisegundos pasan hasta que la tarea deja de correr. */
    private fun cancel(t: BgTask): Long {
        assertTrue("terminó antes de cancelarla: ${t.outcome}", t.active)
        val start = System.nanoTime()
        vm.cancelTask(t)
        assertTrue(t.cancelled)
        waitFor("que pare") { !t.active }
        val ms = (System.nanoTime() - start) / 1_000_000
        println("CANCELAR ${Throwable().stackTrace[1].methodName}: $ms ms")
        assertEquals(TaskState.CANCELLED, t.state)
        assertNull("no puede salir como terminada", vm.result)
        return ms
    }

    private fun upload(): BgTask {
        File(phone, "juego.iso").writeBytes(data)
        return paste("cel", File(phone, "juego.iso"), File(phone, "juego.iso").path, "ftp:Consola", "/")
    }

    private fun stalled() = waitFor("que se cuelgue") { server.stalled.count == 0L }

    @Test fun subiendoDespacio() {
        server.slowness = 20
        val t = upload()
        waitFor("que avance") { (t.progress.value?.doneBytes ?: 0) > 500_000 }
        assertTrue(cancel(t) < 2_000)
        waitFor("que no quede el pedazo") { console.list()!!.isEmpty() }
        assertArrayEquals(data, File(phone, "juego.iso").readBytes())
        // Y la conexión sigue sirviendo.
        server.slowness = 0
        val again = upload()
        waitFor("la segunda") { !again.active }
        assertEquals(TaskState.DONE, again.state)
        assertArrayEquals(data, File(console, "juego.iso").readBytes())
    }

    @Test fun subiendoYLaConsolaSeCuelga() {
        server.stallAfter = 300_000
        val t = upload()
        stalled()
        assertTrue(cancel(t) < 6_000)
    }

    @Test fun subidaCompletaPeroLaConsolaNoContesta() {
        server.muteEnd = true
        val t = upload()
        stalled()
        assertTrue(cancel(t) < 6_000)
    }

    @Test fun bajandoDespacio() {
        File(console, "juego.iso").writeBytes(data)
        server.slowness = 20
        val t = paste("ftp:Consola", File(console, "juego.iso"), "/juego.iso", "cel", phone.path)
        waitFor("que avance") { (t.progress.value?.doneBytes ?: 0) > 500_000 }
        assertTrue(cancel(t) < 2_000)
        assertTrue(phone.list()!!.isEmpty())
    }

    @Test fun bajandoYLaConsolaSeCuelga() {
        File(console, "juego.iso").writeBytes(data)
        server.stallAfter = 300_000
        val t = paste("ftp:Consola", File(console, "juego.iso"), "/juego.iso", "cel", phone.path)
        stalled()
        assertTrue(cancel(t) < 6_000)
        assertTrue(phone.list()!!.isEmpty())
    }

    /** El celular lee despacio, para poder cancelar a mitad. */
    private inner class SlowPhone : LocalSource("cel", "Celular", phone.absolutePath) {
        override fun openReadAt(path: String, offset: Long) = object : java.io.FilterInputStream(super.openReadAt(path, offset)) {
            override fun read(b: ByteArray, off: Int, len: Int): Int { Thread.sleep(5); return super.read(b, off, minOf(len, 16_384)) }
        }
    }

    private fun zip(): File {
        val z = File(phone, "cosas.zip")
        File(phone, "uno.txt").writeText("uno")
        Archives.createZip(listOf(File(phone, "uno.txt")), z, {}, { false })
        return z
    }

    @Test fun pegandoEnUnZip() {
        val z = zip()
        val before = z.readBytes()
        TaskHub.sources["cel"] = SlowPhone()
        File(phone, "juego.iso").writeBytes(data)
        val id = com.bdfiles.core.ArchiveSource.idFor(z)
        TaskHub.sources[id] = com.bdfiles.core.ArchiveSource(z, "cel")
        val t = paste("cel", File(phone, "juego.iso"), File(phone, "juego.iso").path, id, "/")
        waitFor("que avance") { (t.progress.value?.doneBytes ?: 0) > 500_000 }
        assertTrue(cancel(t) < 2_000)
        assertArrayEquals("el ZIP tiene que quedar idéntico", before, z.readBytes())
        assertEquals(setOf("cosas.zip", "uno.txt", "juego.iso"), phone.list()!!.toSet())
    }

    @Test fun copiandoEnElCelular() {
        TaskHub.sources["cel"] = SlowPhone()
        File(phone, "juego.iso").writeBytes(data)
        val dest = File(phone, "otra").apply { mkdirs() }
        val t = paste("cel", File(phone, "juego.iso"), File(phone, "juego.iso").path, "cel", dest.path)
        waitFor("que avance") { (t.progress.value?.doneBytes ?: 0) > 500_000 }
        assertTrue(cancel(t) < 2_000)
        assertFalse(File(dest, "juego.iso").exists())
        assertTrue(dest.list()!!.isEmpty())
    }
}
