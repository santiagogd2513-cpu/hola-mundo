package com.bdfiles

import com.bdfiles.core.FileOperations
import com.bdfiles.core.LocalSource
import com.bdfiles.core.OpResult
import com.bdfiles.net.FtpDeviceType
import com.bdfiles.net.FtpServerConfig
import com.bdfiles.net.FtpSource
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Bajar de una consola que rechaza archivos: se piden de la otra forma, y el resumen no cuenta lo que no pasó. */
class RefusedFilesTest {
    private val root = temp()
    private val dest = temp()
    private var server: FakeFtpServer? = null
    private var topSpeed = 0.0

    private fun temp() = File.createTempFile("bdf", "").let { it.delete(); it.mkdirs(); it }
    private fun bytes(i: Int) = ByteArray(200_000) { (it * 7 + i).toByte() }
    private fun name(i: Int) = "545408A7202612291618%05d.bmp".format(i)

    @After
    fun tearDown() {
        server?.stop()
        root.deleteRecursively()
        dest.deleteRecursively()
    }

    private fun source(namesOnly: Boolean = false, refuse: IntRange = IntRange.EMPTY): FtpSource {
        File(root, "Hdd1/Capturas").mkdirs()
        repeat(18) { File(root, "Hdd1/Capturas/${name(it)}").writeBytes(bytes(it)) }
        val s = FakeFtpServer(root, namesOnly = namesOnly).also { server = it }
        refuse.forEach { s.refused.add(name(it)) }
        s.start()
        return FtpSource(FtpServerConfig("fsd", "127.0.0.1", s.port, "usuario", "secreto", FtpDeviceType.XBOX360))
    }

    private fun copy(from: FtpSource, move: Boolean = false): OpResult =
        FileOperations({ topSpeed = maxOf(topSpeed, it.bytesPerSecond) }, { false })
            .copy(from, from.list("/Hdd1/Capturas"), LocalSource("cel", "Celular", dest.path), dest.path, move)

    @Test
    fun `si solo los da por su nombre pasan todos`() {
        val r = copy(source(namesOnly = true))
        assertTrue(r.errors.toString(), r.ok)
        assertEquals("Copiado", r.title)
        repeat(18) { assertArrayEquals(bytes(it), File(dest, name(it)).readBytes()) }
        // La forma que sirvió se recuerda: solo el primero se pidió con la ruta entera.
        assertEquals(1, server!!.commandLog.count { it.startsWith("RETR /") })
    }

    @Test
    fun `por su nombre tambien sigue desde la mitad`() {
        val from = source(namesOnly = true)
        val got = from.openReadAt("/Hdd1/Capturas/${name(3)}", 150_000).use { it.readBytes() }
        assertArrayEquals(bytes(3).copyOfRange(150_000, 200_000), got)
        assertTrue(server!!.commandLog.contains("REST 150000"))
    }

    @Test
    fun `si no da ninguno no dice que copio ni inventa velocidad`() {
        val r = copy(source(refuse = 0..17))
        assertEquals("No se copió nada", r.title)
        assertTrue(r.detail, r.detail.startsWith("No pasó ninguno de 18 archivos."))
        assertEquals(18, r.errors.size)
        assertTrue(r.unfinished)
        assertEquals(0.0, topSpeed, 0.0)
        assertTrue(r.errors[0], "550 Invalid argument" in r.errors[0])
        assertEquals(0, dest.listFiles()!!.size)
    }

    @Test
    fun `si fallan dos los otros quedan guardados`() {
        val r = copy(source(refuse = 4..5))
        assertEquals("Copiado a medias", r.title)
        assertTrue(r.detail, r.detail.startsWith("Pasaron 16 de 18 archivos (3.05 MB)"))
        assertEquals(2, r.errors.size)
        assertEquals(16, dest.listFiles()!!.size)
        assertFalse(File(dest, name(4)).exists())
    }

    @Test
    fun `al mover los que fallan siguen en la consola`() {
        val r = copy(source(namesOnly = true, refuse = 0..2), move = true)
        assertEquals("Movido a medias", r.title)
        assertEquals(15, dest.listFiles()!!.size)
        assertEquals((0..2).map { name(it) }.toSet(), File(root, "Hdd1/Capturas").list()!!.toSet())
    }
}
