package com.bdfiles

import com.bdfiles.core.CancelledException
import com.bdfiles.core.Conflict
import com.bdfiles.core.FileItem
import com.bdfiles.core.FileOperations
import com.bdfiles.net.FtpDeviceType
import com.bdfiles.net.FtpServerConfig
import com.bdfiles.net.FtpSource
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.Socket
import kotlin.random.Random

/**
 * Copiar y mover dentro de la consola (FTP 360 V2.2) contra el servidor de verdad, compilado para Linux
 * (`make host` en ftp-360). Si no está compilado, estas pruebas se saltan.
 */
class InsideCopyTest {
    private val binary = File(System.getenv("FTP360_HOST") ?: "../../ftp-360/build/ftp-host")
    private lateinit var root: File
    private var server: Process? = null
    private var port = 0

    @Before
    fun setUp() {
        assumeTrue("Falta ftp-360/build/ftp-host (make host)", binary.canExecute())
        root = File.createTempFile("consola", "").let { it.delete(); it.mkdirs(); it }
        for (d in listOf("Hdd1", "Usb0", "Usb1", "Dvd")) File(root, d).mkdirs()
    }

    @After
    fun tearDown() {
        server?.destroy()
        server?.waitFor()
        if (::root.isInitialized) root.deleteRecursively()
    }

    private fun start(vararg env: Pair<String, String>): FtpSource {
        port = 30000 + Random.nextInt(20000)
        val ini = File(root, "ftp.ini")
        ini.writeText("[ftp]\nusuario=xbox\ncontraseña=xbox\npuerto=$port\nsolo_lectura=0\n")
        val pb = ProcessBuilder(binary.absolutePath, root.absolutePath, ini.absolutePath).redirectErrorStream(true)
            .redirectOutput(File(root.parentFile, root.name + "-servidor.log"))
        env.forEach { (k, v) -> pb.environment()[k] = v }
        server = pb.start()
        repeat(100) {
            if (runCatching { Socket("127.0.0.1", port).close() }.isSuccess) {
                return FtpSource(FtpServerConfig("consola", "127.0.0.1", port, "xbox", "xbox", FtpDeviceType.XBOX360))
            }
            Thread.sleep(50)
        }
        error("el servidor no abrió el puerto")
    }

    private fun makeGame(dir: File) {
        File(dir, "Content/datos/vacia").mkdirs()
        File(dir, "default.xex").writeBytes(Random.nextBytes(2 * 1024 * 1024 + 7))
        File(dir, "Content/datos/parte 1.bin").writeBytes(Random.nextBytes(300_001))
        File(dir, "Content/vacio.txt").writeBytes(ByteArray(0))
    }

    private fun tree(dir: File): Map<String, String> =
        dir.walkTopDown().associate { f ->
            f.relativeTo(dir).path to if (f.isDirectory) "carpeta" else f.readBytes().contentHashCode().toString()
        }

    private fun temps() = root.walkTopDown().filter { it.name.startsWith("~copia360-") }.toList()

    private fun ops(progress: MutableList<String> = ArrayList(), cancel: () -> Boolean = { false }) =
        FileOperations(report = { progress.add(it.action) }, isCancelled = cancel)

    private fun folder(source: FtpSource, path: String) = source.stat(path)!!.also { assertTrue(it.isDir) }

    @Test
    fun copiaUnaCarpetaDeDiscoAUsbSinPasarPorElMovil() {
        makeGame(File(root, "Hdd1/Juego"))
        val want = tree(File(root, "Hdd1/Juego"))
        val source = start()
        val seen = ArrayList<String>()
        val r = ops(seen).copy(source, listOf(folder(source, "/Hdd1/Juego")), source, "/Usb0", move = false)
        assertTrue(r.errors.toString(), r.ok)
        assertEquals(want, tree(File(root, "Usb0/Juego")))
        assertEquals(want, tree(File(root, "Hdd1/Juego")))
        assertTrue(seen.toString(), "Copiando en la consola" in seen)
        assertTrue(r.detail, r.detail.startsWith("3 archivos"))
        assertTrue(temps().isEmpty())
    }

    @Test
    fun mueveEntreDosUsbYEnElMismoDisco() {
        makeGame(File(root, "Usb1/Juego"))
        val want = tree(File(root, "Usb1/Juego"))
        val source = start()
        var r = ops().copy(source, listOf(folder(source, "/Usb1/Juego")), source, "/Usb0", move = true)
        assertTrue(r.errors.toString(), r.ok)
        assertEquals(want, tree(File(root, "Usb0/Juego")))
        assertFalse(File(root, "Usb1/Juego").exists())
        File(root, "Usb0/Juegos").mkdirs()
        r = ops().copy(source, listOf(folder(source, "/Usb0/Juego")), source, "/Usb0/Juegos", move = true)
        assertTrue(r.errors.toString(), r.ok)
        assertEquals(want, tree(File(root, "Usb0/Juegos/Juego")))
        assertFalse(File(root, "Usb0/Juego").exists())
        // Un archivo suelto, de la USB al disco.
        val file = source.stat("/Usb0/Juegos/Juego/default.xex")!!
        r = ops().copy(source, listOf(file), source, "/Hdd1", move = true)
        assertTrue(r.errors.toString(), r.ok)
        assertEquals(want["default.xex"], File(root, "Hdd1/default.xex").readBytes().contentHashCode().toString())
        assertFalse(File(root, "Usb0/Juegos/Juego/default.xex").exists())
    }

    @Test
    fun siYaExisteRespetaLoQueSeEligio() {
        makeGame(File(root, "Hdd1/Juego"))
        File(root, "Usb0/Juego").mkdirs()
        File(root, "Usb0/Juego/default.xex").writeText("viejo")
        val source = start()
        // Conservar los dos: va a «Juego (2)» y el de allá no se toca.
        var r = ops().copy(source, listOf(folder(source, "/Hdd1/Juego")), source, "/Usb0", move = false)
        assertTrue(r.errors.toString(), r.ok)
        assertEquals("viejo", File(root, "Usb0/Juego/default.xex").readText())
        assertEquals(tree(File(root, "Hdd1/Juego")), tree(File(root, "Usb0/Juego (2)")))
        // Reemplazar: se junta y el archivo queda nuevo.
        r = ops().copy(source, listOf(folder(source, "/Hdd1/Juego")), source, "/Usb0", move = false,
            conflict = Conflict.OVERWRITE)
        assertTrue(r.errors.toString(), r.ok)
        assertEquals(tree(File(root, "Hdd1/Juego")), tree(File(root, "Usb0/Juego")))
    }

    @Test
    fun siNoCabeLoDiceYNoDejaNadaAMedias() {
        File(root, "Hdd1/grande.bin").writeBytes(Random.nextBytes(5 * 1024 * 1024))
        val source = start("FTP_PRUEBA_LIBRE" to "1000000")
        val r = ops().copy(source, listOf(source.stat("/Hdd1/grande.bin")!!), source, "/Usb0", move = true)
        assertFalse(r.ok)
        assertTrue(r.errors.toString(), r.errors.single().contains("No cabe"))
        assertFalse(File(root, "Usb0/grande.bin").exists())
        assertTrue(File(root, "Hdd1/grande.bin").exists())
    }

    @Test
    fun cancelarParaLaConsolaYBorraLoDeAMedias() {
        File(root, "Hdd1/grande.bin").writeBytes(Random.nextBytes(20 * 1024 * 1024))
        val source = start("FTP_PRUEBA_LENTO" to "40")
        var copying = false
        val o = FileOperations(report = { if (it.action == "Moviendo en la consola" && it.doneBytes > 0) copying = true },
            isCancelled = { copying })
        try {
            o.copy(source, listOf(source.stat("/Hdd1/grande.bin")!!), source, "/Usb1", move = true)
            throw AssertionError("tenía que cancelarse")
        } catch (_: CancelledException) {
        }
        Thread.sleep(1500)
        assertTrue(temps().toString(), temps().isEmpty())
        assertFalse(File(root, "Usb1/grande.bin").exists())
        assertEquals(20 * 1024 * 1024L, File(root, "Hdd1/grande.bin").length())
        // Y la consola sigue atendiendo.
        assertTrue(source.list("/Hdd1").any { it.name == "grande.bin" })
    }

    @Test
    fun copiarDelLectorSiMoverNo() {
        File(root, "Dvd/default.xex").writeBytes(Random.nextBytes(1000))
        val source = start()
        var r = ops().copy(source, listOf(source.stat("/Dvd/default.xex")!!), source, "/Hdd1", move = false)
        assertTrue(r.errors.toString(), r.ok)
        assertTrue(File(root, "Hdd1/default.xex").exists())
        r = ops().copy(source, listOf(source.stat("/Dvd/default.xex")!!), source, "/Usb0", move = true)
        assertFalse(r.ok)
        assertTrue(File(root, "Dvd/default.xex").exists())
        assertFalse(File(root, "Usb0/default.xex").exists())
    }

    @Test
    fun conOtroServidorNoLaIntenta() {
        // FakeFtpServer no anuncia SITE COPIA: BD Files pregunta una vez (FEAT) y sigue por el camino de siempre.
        // (Copiar dentro de un mismo servidor pasando por el móvil ya fallaba así antes de la V2.2; no cambia.)
        val fakeRoot = File(root, "fake").apply { mkdirs() }
        File(fakeRoot, "a").mkdirs()
        File(fakeRoot, "a/x.bin").writeBytes(Random.nextBytes(5000))
        File(fakeRoot, "b").mkdirs()
        val fake = FakeFtpServer(fakeRoot).also { it.start() }
        try {
            val source = FtpSource(FtpServerConfig("otro", "127.0.0.1", fake.port, "usuario", "secreto", FtpDeviceType.PC_OTHER))
            ops().copy(source, listOf(source.stat("/a")!!), source, "/b", move = false)
            ops().copy(source, listOf(source.stat("/a")!!), source, "/b", move = false)
            val log = fake.commandLog.toList()
            assertEquals(log.toString(), 1, log.count { it == "FEAT" })
            assertTrue(log.none { it.startsWith("SITE") })
            assertTrue(File(fakeRoot, "a/x.bin").exists())
        } finally {
            fake.stop()
        }
    }
}
