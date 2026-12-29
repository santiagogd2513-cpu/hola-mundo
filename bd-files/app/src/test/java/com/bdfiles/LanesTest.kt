package com.bdfiles

import com.bdfiles.core.CancelledException
import com.bdfiles.core.Conflict
import com.bdfiles.core.FileOperations
import com.bdfiles.core.LocalSource
import com.bdfiles.core.OpResult
import com.bdfiles.net.FtpClient
import com.bdfiles.net.FtpDeviceType
import com.bdfiles.net.FtpServerConfig
import com.bdfiles.net.FtpSource
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.Socket
import kotlin.random.Random

/** Subir un archivo por varios carriles (FTP 360 V2.3) contra el servidor de verdad, compilado para Linux. */
class LanesTest {
    private val binary = File(System.getenv("FTP360_HOST") ?: "../../ftp-360/build/ftp-host")
    private lateinit var root: File
    private lateinit var phone: File
    private var server: Process? = null
    private var port = 0

    @Before
    fun setUp() {
        assumeTrue("Falta ftp-360/build/ftp-host (make host)", binary.canExecute())
        root = File.createTempFile("consola", "").let { it.delete(); it.mkdirs(); it }
        phone = File.createTempFile("movil", "").let { it.delete(); it.mkdirs(); it }
        for (d in listOf("Hdd1", "Usb0")) File(root, d).mkdirs()
    }

    @After
    fun tearDown() {
        server?.destroy()
        server?.waitFor()
        if (::root.isInitialized) root.deleteRecursively()
        if (::phone.isInitialized) phone.deleteRecursively()
    }

    private fun start(vararg env: Pair<String, String>): FtpSource {
        port = 30000 + Random.nextInt(20000)
        val ini = File(root, "ftp.ini")
        ini.writeText("[ftp]\nusuario=xbox\ncontraseña=xbox\npuerto=$port\nsolo_lectura=0\n")
        val pb = ProcessBuilder(binary.absolutePath, root.absolutePath, ini.absolutePath).redirectErrorStream(true)
            .redirectOutput(File(root, "servidor.log"))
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

    private fun send(name: String, to: FtpSource, conflict: Conflict = Conflict.OVERWRITE, cancel: () -> Boolean = { false }): OpResult {
        val local = LocalSource("local", "Móvil", phone.path)
        return FileOperations(report = {}, isCancelled = cancel)
            .copy(local, listOf(local.stat(File(phone, name).path)!!), to, "/Hdd1", move = false, conflict = conflict)
    }

    @Test
    fun archivoNuevoYReemplazo() {
        val source = start()
        val data = Random.nextBytes(20 * 1024 * 1024 + 123)
        File(phone, "tu").writeBytes(data)
        val first = send("tu", source)
        assertEquals(emptyList<String>(), first.errors)
        assertTrue(first.detail, "por 4 carriles" in first.detail)
        assertArrayEquals(data, File(root, "Hdd1/tu").readBytes())

        // Otra versión: cambian 6 MB del medio y uno suelto del final. Solo va eso, el tramo grande por carriles.
        Random.nextBytes(6 * 1024 * 1024).copyInto(data, 5_000_000)
        data[data.size - 1] = (data[data.size - 1] + 1).toByte()
        File(phone, "tu").writeBytes(data)
        val second = send("tu", source)
        assertEquals(emptyList<String>(), second.errors)
        assertTrue(second.detail, "Solo lo que cambió" in second.detail && "Velocidad media" in second.detail)
        assertArrayEquals(data, File(root, "Hdd1/tu").readBytes())
    }

    @Test
    fun conRedLentaVaMasRapido() {
        val source = start("FTP_PRUEBA_ESPERA" to "60")
        val data = Random.nextBytes(4 * 1024 * 1024)
        fun time(lanes: Boolean): Double {
            val c = FtpClient("127.0.0.1", port, "xbox", "xbox", FtpDeviceType.XBOX360)
            val t = System.nanoTime()
            c.uploadAt("/Hdd1/x", data.inputStream(), 0, if (lanes) data.size.toLong() else -1)
            assertEquals(if (lanes) 4 else 1, c.lastLanes)
            c.disconnect()
            assertArrayEquals(data, File(root, "Hdd1/x").readBytes())
            return (System.nanoTime() - t) / 1e9
        }
        val one = time(false)
        val four = time(true)
        println("Red lenta: un carril %.2f s, cuatro %.2f s".format(one, four))
        assertTrue("un carril $one s, cuatro $four s", one > 2.5 * four)
        source.close()
    }

    @Test
    fun cancelarDejaTodoLimpio() {
        val source = start("FTP_PRUEBA_LENTO" to "30")
        File(phone, "grande").writeBytes(Random.nextBytes(40 * 1024 * 1024))
        val until = System.currentTimeMillis() + 1500
        val cancelled = runCatching { send("grande", source, cancel = { System.currentTimeMillis() > until }) }
            .exceptionOrNull() is CancelledException
        assertTrue(cancelled)
        assertEquals(emptyList<String>(), File(root, "Hdd1").list()!!.toList())
        File(phone, "chico").writeBytes(Random.nextBytes(3_000_000))
        assertEquals(emptyList<String>(), send("chico", source).errors)
        assertArrayEquals(File(phone, "chico").readBytes(), File(root, "Hdd1/chico").readBytes())
    }

    @Test
    fun seCaeLaConsolaYLoDice() {
        val source = start("FTP_PRUEBA_LENTO" to "30")
        File(phone, "grande").writeBytes(Random.nextBytes(40 * 1024 * 1024))
        Thread { Thread.sleep(1200); server!!.destroyForcibly() }.start()
        val r = runCatching { send("grande", source) }
        assertTrue(r.isFailure || r.getOrThrow().errors.isNotEmpty())
        assertFalse(File(root, "Hdd1/grande").exists())
    }

    @Test
    fun losArchivosPequenosVanComoSiempre() {
        val source = start()
        File(phone, "chico").writeBytes(Random.nextBytes(500_000))
        val r = send("chico", source)
        assertEquals(emptyList<String>(), r.errors)
        assertFalse("Velocidad media" in r.detail)
        assertFalse("CARRILES" in source.connectionLog)
        assertArrayEquals(File(phone, "chico").readBytes(), File(root, "Hdd1/chico").readBytes())
    }
}
