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
import kotlin.random.Random

/** El FTP de Freestyle: ninguna orden acepta la ruta entera, hay que entrar a la carpeta y dar el nombre. */
class FreestyleFtpTest {
    private val console = temp()
    private val phone = temp()
    private val dir = "/Hdd1/Content/0000000000000000/545408A7/000B0000"
    private val tu = "tu00000009_00000000"
    private val data = Random(9).nextBytes(3_000_000)
    private val server = FakeFtpServer(console, namesOnly = true)
    private val cel = LocalSource("cel", "Celular", phone.path)
    private val fsd by lazy {
        File(console, dir).mkdirs()
        server.start()
        FtpSource(FtpServerConfig("fsd", "127.0.0.1", server.port, "usuario", "secreto", FtpDeviceType.XBOX360))
    }

    private fun temp() = File.createTempFile("bdf", "").let { it.delete(); it.mkdirs(); it }
    private fun onConsole(name: String) = File(console, "$dir/$name")
    private fun ops() = FileOperations({}, { false })
    private fun send(vararg names: String): OpResult =
        ops().copy(cel, cel.list(phone.path).filter { it.name in names }, fsd, dir, false, conflict = com.bdfiles.core.Conflict.OVERWRITE)

    @After
    fun tearDown() {
        server.stop()
        console.deleteRecursively()
        phone.deleteRecursively()
    }

    @Test
    fun `sube un archivo y no deja nada provisional`() {
        File(phone, tu).writeBytes(data)
        val r = send(tu)
        assertTrue(r.errors.toString(), r.ok)
        assertArrayEquals(data, onConsole(tu).readBytes())
        assertEquals(listOf(tu), File(console, dir).list()!!.toList())
    }

    @Test
    fun `reemplaza el que ya estaba`() {
        fsd
        onConsole(tu).writeBytes(ByteArray(5_000_000))
        File(phone, tu).writeBytes(data)
        val r = send(tu)
        assertTrue(r.errors.toString(), r.ok)
        assertArrayEquals(data, onConsole(tu).readBytes())
        assertEquals(listOf(tu), File(console, dir).list()!!.toList())
    }

    @Test
    fun `sube una carpeta con carpetas adentro`() {
        File(phone, "apps/Mod/datos").mkdirs()
        File(phone, "apps/Mod/default.xex").writeBytes(data)
        File(phone, "apps/Mod/datos/con espacios.txt").writeText("hola")
        val r = send("apps")
        assertTrue(r.errors.toString(), r.ok)
        assertArrayEquals(data, onConsole("apps/Mod/default.xex").readBytes())
        assertEquals("hola", onConsole("apps/Mod/datos/con espacios.txt").readText())
    }

    @Test
    fun `crea renombra mueve y borra`() {
        fsd.mkdirs("$dir/nueva/otra")
        fsd.createFile("$dir/nueva/a.txt")
        fsd.rename("$dir/nueva/a.txt", "b.txt")
        assertTrue(onConsole("nueva/b.txt").isFile)
        // Entre carpetas no sabe: se avisa, y copiar y mover lo hace por el otro camino.
        assertFalse(fsd.moveWithin("$dir/nueva/b.txt", "$dir/b.txt"))
        assertTrue(onConsole("nueva/b.txt").isFile)
        fsd.list(dir)
        fsd.delete("$dir/nueva")
        assertFalse(onConsole("nueva").exists())
    }

    @Test
    fun `aprende la forma y deja de insistir con la ruta entera`() {
        repeat(6) { File(phone, "f$it").writeBytes(data.copyOf(50_000 + it)) }
        assertTrue(send("f0", "f1", "f2", "f3", "f4", "f5").ok)
        repeat(6) { assertEquals(50_000L + it, onConsole("f$it").length()) }
        val whole = server.commandLog.filter { it.startsWith("STOR /") }
        assertEquals(whole.toString(), 1, whole.size)
    }

    @Test
    fun `si rechaza la subida al final el siguiente intento va por su nombre`() {
        server.lateRefusal = true
        File(phone, tu).writeBytes(data)
        val r = send(tu)
        assertTrue(r.errors.toString(), r.ok)
        assertArrayEquals(data, onConsole(tu).readBytes())
    }

    @Test
    fun `una consola que acepta la ruta entera no recibe ordenes de mas`() {
        val other = FakeFtpServer(console).also { it.start() }
        try {
            File(console, dir).mkdirs()
            File(phone, tu).writeBytes(data)
            val x = FtpSource(FtpServerConfig("ftp360", "127.0.0.1", other.port, "usuario", "secreto", FtpDeviceType.XBOX360))
            assertTrue(ops().copy(cel, cel.list(phone.path), x, dir, false).ok)
            assertArrayEquals(data, onConsole(tu).readBytes())
            assertTrue(other.commandLog.filter { it.startsWith("STOR") }.all { it.startsWith("STOR /") })
        } finally {
            other.stop()
        }
    }
}
