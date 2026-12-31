package com.bdfiles.covers

import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import com.bdfiles.AppViewModel
import com.bdfiles.FakeFtpServer
import com.bdfiles.MainActivity
import com.bdfiles.Screen
import com.bdfiles.core.Backups
import com.bdfiles.net.FtpDeviceType
import com.bdfiles.net.FtpServerConfig
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** Todo el camino, contra un FTP que se porta como el de Freestyle. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w384dp-h832dp-xhdpi")
class CoversFlowTest {
    private val console = File.createTempFile("bdc", "").let { it.delete(); it.mkdirs(); it }
    private val fsd = File(console, "Hdd1/apps/Freestyle")
    private val server = FakeFtpServer(console, namesOnly = true)
    private lateinit var vm: AppViewModel
    private val rootOf = Backups.rootOf

    @Before
    fun setUp() {
        org.robolectric.shadows.ShadowEnvironment.setExternalStorageState(android.os.Environment.MEDIA_MOUNTED)
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("interna")
        RuntimeEnvironment.setFontScale(1.3f)
        File(fsd, "Data/Databases").mkdirs()
        File(fsd, "Data/GameData").mkdirs()
        File(console, "Hdd1/GAMES").mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(File(fsd, "Data/Databases/content.db"), null)
        db.execSQL("create table ContentItems (ContentItemId integer primary key, ContentItemTitleId integer, ContentItemName text, ContentItemPath text)")
        for ((id, title, name, path) in listOf(
            listOf(2, 0x545408A7, "Grand Theft Auto V", "\\GAMES\\GTA V\\default.xex"),
            listOf(0x65, 0x584E4331, "XenonCast", "\\apps\\XC\\xenoncast.xex"),
            listOf(0x66, 0x42444636, "BD Files", "\\apps\\BD-Files-360\\default.xex"),
        )) db.execSQL("insert into ContentItems values (?, ?, ?, ?)", arrayOf(id, title, name, path))
        db.close()
        val g = File(fsd, "Data/GameData/00000065").also { it.mkdirs() }
        File(g, "00000065.assets").writeBytes(freestyleAssets(mapOf(1 to samplePicture(64, 64))))
        File(g, "GameCoverInfo.bin").writeText("no me toques")
        server.start()

        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        vm = ViewModelProvider(activity)[AppViewModel::class.java]
        val phone = File(vm.internalRoot)
        Backups.rootOf = { phone }
        vm.connectServer(FtpServerConfig("Xbox", "127.0.0.1", server.port, "usuario", "secreto", FtpDeviceType.XBOX360, startPath = "/"))
        waitTasks()
        assertEquals(Screen.BROWSER, vm.screen)
    }

    @After
    fun tearDown() {
        Backups.rootOf = rootOf
        server.stop()
        console.deleteRecursively()
        com.bdfiles.TaskHub.sources.clear()
    }

    private fun waitTasks() {
        val end = System.currentTimeMillis() + 30_000
        do {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
            check(System.currentTimeMillis() < end) { "no terminó" }
        } while (vm.tasks.any { it.active } || vm.activeTab?.loading == true)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun assets(id: String) = File(fsd, "Data/GameData/$id/$id.assets")

    private fun openGame(name: String) {
        vm.openCover(vm.coverLibrary!!.games.first { it.name == name })
        waitTasks()
        assertNotNull(vm.message, vm.coverEditor)
    }

    @Test
    fun `encuentra Freestyle y lista los juegos`() {
        vm.openCovers(); waitTasks()
        assertNull(vm.message?.takeIf { "Conectado" !in it })
        assertEquals(Screen.COVERS, vm.screen)
        assertEquals("/Hdd1/apps/Freestyle", vm.coverLibrary!!.root)
        assertEquals(listOf("BD Files", "Grand Theft Auto V", "XenonCast"), vm.coverLibrary!!.games.map { it.name })
        assertEquals("00000065", vm.coverLibrary!!.games.last().folder)
        assertEquals("584E4331", vm.coverLibrary!!.games.last().titleId)
    }

    @Test
    fun `cambia una caratula guarda la de antes y la devuelve`() {
        val before = assets("00000065").readBytes()
        val db = File(fsd, "Data/Databases/content.db").readBytes()
        vm.openCovers(); waitTasks()
        openGame("XenonCast")
        assertEquals(setOf(CoverSlot.ICON), vm.coverEditor!!.current.keys)
        vm.coverEditor!!.chosen = mapOf(CoverSlot.FULL to samplePicture(900, 600, 8))
        vm.saveCover(); waitTasks()
        assertEquals("Carátula guardada", vm.result?.title)
        val now = assets("00000065").readBytes()
        assertEquals(setOf(1, 8, 128), Fsda.pictures(now, listOf(1, 2, 4, 8, 128)).keys)
        assertEquals(setOf(CoverSlot.ICON, CoverSlot.FULL, CoverSlot.FRONT), vm.coverEditor!!.current.keys)
        assertTrue(vm.coverEditor!!.chosen.isEmpty())
        // Lo demás de la consola, igual.
        assertArrayEquals(db, File(fsd, "Data/Databases/content.db").readBytes())
        assertEquals("no me toques", File(fsd, "Data/GameData/00000065/GameCoverInfo.bin").readText())
        assertEquals(listOf("00000065.assets", "GameCoverInfo.bin"), assets("00000065").parentFile!!.list()!!.sorted())
        // La copia es la de antes, y no queda nada provisional en el celular.
        val copy = vm.coverEditor!!.copies.single()
        assertArrayEquals(before, copy.readBytes())
        assertFalse(File(vm.internalRoot, "BD Files/Temporal").exists())
        vm.askRestoreCover(copy)
        vm.confirm!!.onConfirm(); waitTasks()
        assertArrayEquals(before, assets("00000065").readBytes())
        assertEquals(2, vm.coverEditor!!.copies.size)
        copy.parentFile!!.deleteRecursively()
    }

    @Test
    fun `un juego sin carpeta la estrena`() {
        vm.openCovers(); waitTasks()
        openGame("BD Files")
        assertNull(vm.coverEditor!!.original)
        vm.coverEditor!!.chosen = CoverSlot.entries.associateWith { samplePicture(it.width, it.height) }
        vm.saveCover(); waitTasks()
        assertEquals("Carátula guardada", vm.result?.title)
        assertEquals(5, Fsda.pictures(assets("00000066").readBytes(), listOf(1, 2, 4, 8, 128)).size)
        assertTrue(vm.coverEditor!!.copies.isEmpty())
    }

    @Test
    fun `si se corta avisa y la copia queda en el celular`() {
        val before = assets("00000065").readBytes()
        vm.openCovers(); waitTasks()
        openGame("XenonCast")
        vm.coverEditor!!.chosen = mapOf(CoverSlot.BANNER to samplePicture(420, 96))
        vm.message = null
        server.dieAfter = 100_000
        vm.saveCover(); waitTasks()
        assertNull(vm.result)
        assertTrue(vm.message, "Vuelve a intentarlo" in vm.message!! && "a salvo" in vm.message!!)
        val copy = File(vm.internalRoot, "BD Files/Copias").walk().single { it.name == "00000065.assets.copia0" }
        assertArrayEquals(before, copy.readBytes())
        copy.parentFile!!.deleteRecursively()
    }

    @Test
    fun `base de datos danada o sin Freestyle`() {
        val db = File(fsd, "Data/Databases/content.db")
        val good = db.readBytes()
        db.writeBytes(good.copyOf(good.size / 2))
        vm.message = null
        vm.openCovers(); waitTasks()
        assertTrue(vm.message, "Freestyle la estaba cambiando" in vm.message!!)
        assertEquals(Screen.BROWSER, vm.screen)
        fsd.deleteRecursively()
        vm.message = null
        vm.openCovers(); waitTasks()
        assertTrue(vm.message, "No encontré Freestyle" in vm.message!!)
    }

    @Test
    fun `con otro nombre lo encuentra si se abre desde adentro`() {
        fsd.renameTo(File(console, "Hdd1/apps/El abuelito"))
        vm.message = null
        vm.openCovers(); waitTasks()
        assertTrue(vm.message, "No encontré Freestyle" in vm.message!!)
        vm.navigate("/Hdd1/apps/El abuelito"); waitTasks()
        vm.openCovers(); waitTasks()
        assertEquals("/Hdd1/apps/El abuelito", vm.coverLibrary?.root)
    }
}
