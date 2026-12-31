package com.bdfiles

import android.app.Activity
import android.content.Intent
import android.os.Looper
import android.provider.DocumentsContract
import com.bdfiles.core.FileItem
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowEnvironment
import org.robolectric.util.ReflectionHelpers
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Elegir carpeta con la app entera: guardar, crear carpeta, cancelar y volver a donde se estaba. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FolderPickTest {
    private val app get() = org.robolectric.RuntimeEnvironment.getApplication()
    private lateinit var root: File
    private lateinit var saves: File
    private var opened: ActivityController<MainActivity>? = null

    @Before
    fun setUp() {
        ShadowEnvironment.setExternalStorageState(android.os.Environment.MEDIA_MOUNTED)
        TaskHub.sources.clear(); TaskHub.tasks.clear(); TaskHub.interrupted.clear()
        TaskHub.greeted = false
        ReflectionHelpers.setField(TaskHub, "ctx", null)
        ShadowEnvironment.addExternalDir("interna")
        // El permiso «Acceso a todos los archivos».
        shadowOf(app.getSystemService(android.app.AppOpsManager::class.java)).setMode(
            "android:manage_external_storage", android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_ALLOWED,
        )
        root = android.os.Environment.getExternalStorageDirectory().apply { mkdirs() }
        saves = File(root, "Partidas").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        opened?.pause()?.stop()?.destroy()
        root.deleteRecursively()
    }

    private fun open(intent: Intent): AppViewModel {
        val c = Robolectric.buildActivity(MainActivity::class.java, intent).create().start().resume().visible()
        opened = c
        return androidx.lifecycle.ViewModelProvider(c.get())[AppViewModel::class.java]
    }

    private val activity get() = opened!!.get()

    private fun waitFor(what: String, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + 15_000
        while (!ok()) {
            shadowOf(Looper.getMainLooper()).idle()
            if (System.currentTimeMillis() > end) throw AssertionError("Se cansó de esperar: $what")
            Thread.sleep(10)
        }
    }

    private fun goTo(vm: AppViewModel, dir: File) {
        vm.navigate(dir.absolutePath, "local")
        waitFor("que abra ${dir.name}") { vm.activeTab?.loading == false }
    }

    private fun save(name: String) = Intent(Intent.ACTION_CREATE_DOCUMENT).setType("*/*").putExtra(Intent.EXTRA_TITLE, name)

    @Test
    fun otraAppGuardaUnArchivo() {
        File(saves, "mapa.ytd").writeText("el de antes")
        val vm = open(save("mapa.ytd"))
        assertEquals("se abre la app entera, en el inicio", Screen.HOME, vm.screen)
        assertNotNull("en el inicio todavía no se puede guardar", vm.folderPickProblem())
        vm.acceptFolderPick()
        assertFalse(activity.isFinishing)

        goTo(vm, saves)
        assertNull(vm.folderPickProblem())
        vm.acceptFolderPick()
        assertTrue(activity.isFinishing)
        assertEquals(Activity.RESULT_OK, shadowOf(activity).resultCode)
        val uri = shadowOf(activity).resultIntent.data!!
        assertEquals("primary:Partidas/mapa (1).ytd", DocumentsContract.getDocumentId(uri))
        assertTrue(File(saves, "mapa (1).ytd").isFile)
        assertEquals("no se pisa el que ya estaba", "el de antes", File(saves, "mapa.ytd").readText())
    }

    @Test
    fun siNoSePuedeGuardarSeSigueEligiendo() {
        val vm = open(save("x".repeat(400)))
        goTo(vm, saves)
        vm.acceptFolderPick()
        assertNotNull(vm.message)
        assertFalse(activity.isFinishing)
        assertNotNull("sigue eligiendo", vm.folderPick)
        assertEquals(saves.absolutePath, vm.activeTab!!.path)
        assertEquals(Screen.BROWSER, vm.screen)
    }

    @Test
    fun otraAppPideUnaCarpetaYSeCreaAhiMismo() {
        val vm = open(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))
        goTo(vm, saves)
        vm.askCreateFolder()
        vm.nameRequest!!.onConfirm("Nueva")
        waitFor("que entre en la nueva") { vm.activeTab?.path == File(saves, "Nueva").absolutePath && !vm.activeTab!!.loading }
        assertTrue(File(saves, "Nueva").isDirectory)
        assertNull("sin avisos de por medio", vm.message)
        vm.acceptFolderPick()
        assertTrue(activity.isFinishing)
        val uri = shadowOf(activity).resultIntent.data!!
        assertEquals("primary:Partidas/Nueva", DocumentsContract.getTreeDocumentId(uri))
    }

    @Test
    fun atrasEnElInicioCancela() {
        val vm = open(save("a.txt"))
        goTo(vm, saves)
        activity.onBackPressedDispatcher.onBackPressed()
        waitFor("subir") { vm.activeTab?.path == root.absolutePath }
        activity.onBackPressedDispatcher.onBackPressed()
        assertEquals(Screen.HOME, vm.screen)
        assertFalse(activity.isFinishing)
        activity.onBackPressedDispatcher.onBackPressed()
        assertTrue(activity.isFinishing)
        assertEquals(Activity.RESULT_CANCELED, shadowOf(activity).resultCode)
        assertEquals(emptyList<String>(), saves.list()!!.toList())
    }

    @Test
    fun extraerEnOtraCarpetaYVolverADondeEstaba() {
        val zip = File(root, "mods.zip")
        val bytes = ByteArray(50_000) { (it * 7).toByte() }
        ZipOutputStream(zip.outputStream()).use { z ->
            for (n in listOf("uno.bin", "dos.bin")) { z.putNextEntry(ZipEntry(n)); z.write(bytes); z.closeEntry() }
        }
        val vm = open(Intent(Intent.ACTION_MAIN))
        goTo(vm, root)
        vm.openArchiveFolder(FileItem(zip.name, zip.absolutePath, false, zip.length(), 0, sourceId = "local"))
        waitFor("que abra el zip") { vm.activeTab!!.items.any { it.name == "uno.bin" } }
        val tab = vm.activeTab
        val saved = vm.prefs.openTabs
        vm.toggleSelect(vm.activeTab!!.items.first { it.name == "uno.bin" })

        // Cancelar: todo como estaba, con lo marcado.
        vm.extractSelectionToChosen()
        assertEquals(Screen.HOME, vm.screen)
        assertTrue(vm.selected.isEmpty())
        goTo(vm, saves)
        val file = FileItem("x", File(saves, "x").absolutePath, false, 1, 0, sourceId = "local")
        vm.open(file); vm.longPress(file); vm.selectAll()
        assertTrue("eligiendo carpeta no se marca nada", vm.selected.isEmpty())
        assertEquals("lo que se pasea no se recuerda", saved, vm.prefs.openTabs)
        vm.cancelFolderPick()
        assertSame(tab, vm.activeTab)
        assertEquals(Screen.BROWSER, vm.screen)
        assertEquals(2, vm.activeTab!!.items.size)
        assertEquals(listOf("uno.bin"), vm.selected.map { it.name })

        // Aceptar.
        vm.extractSelectionToChosen()
        goTo(vm, saves)
        vm.acceptFolderPick()
        assertSame(tab, vm.activeTab)
        waitFor("que extraiga") { vm.result != null }
        assertTrue(vm.result!!.errors.toString(), vm.result!!.ok)
        assertEquals(listOf("uno.bin"), saves.list()!!.toList())
        assertArrayEquals(bytes, File(saves, "uno.bin").readBytes())
        assertNull(vm.folderPick)
    }
}
