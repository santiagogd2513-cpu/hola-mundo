package com.iso2god.net

import com.iso2god.core.ByteArrayReader
import com.iso2god.core.God
import com.iso2god.core.IsoJob
import com.iso2god.core.Shortcut
import com.iso2god.core.Xdvdfs
import com.iso2god.core.Xex
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

class ShortcutTest {
    private val launcher = File("src/main/assets/acceso.xex").readBytes()
    private val icon = ByteArray(200) { it.toByte() }
    private lateinit var root: File
    private lateinit var server: FakeFtpServer

    @Before fun up() {
        root = File.createTempFile("consola", "").let { it.delete(); it.mkdirs(); it }
        File(root, "Hdd1").mkdirs()
        server = FakeFtpServer(root).also { it.start() }
    }
    @After fun down() { server.stop(); root.deleteRecursively() }

    private fun console() = Console("127.0.0.1", server.port, "usuario", "secreto")

    /** Un ejecutable de mentira: solo el encabezado que se mira. */
    private fun xex(title: Long, flags: Int = 1, extra: Int = 100_000): ByteArray {
        val b = ByteArray(64 + extra)
        "XEX2".toByteArray().copyInto(b)
        fun put(o: Int, v: Long) { for (i in 0..3) b[o + i] = (v shr (24 - 8 * i)).toByte() }
        put(4, flags.toLong()); put(8, 64); put(20, 1); put(24, 0x40006); put(28, 32); put(32, 0xCAFE); put(44, title)
        return b
    }
    private fun place(path: String, b: ByteArray) = File(root, path).apply { parentFile!!.mkdirs(); writeBytes(b) }

    @Test fun elProgramitaQuedaConSuTitleIdYSuHuella() {
        val header = Xex.be32(launcher, 8).toInt()
        val sec = Xex.be32(launcher, 0x10).toInt()
        // la cuenta de la huella es la misma con la que salió de fábrica
        assertArrayEquals(launcher.copyOfRange(sec + 0x164, sec + 0x178), Shortcut.headerDigest(launcher, header, sec))
        val b = Shortcut.withTitleId(launcher, 0x5144BEEF)
        assertEquals("5144BEEF", Xex.parse(b).titleIdHex)
        assertArrayEquals(b.copyOfRange(sec + 0x164, sec + 0x178), Shortcut.headerDigest(b, header, sec))
        assertArrayEquals(launcher.copyOfRange(header, launcher.size), b.copyOfRange(header, b.size))
    }

    @Test fun losDiscosDeCadaFtp() {
        assertEquals("Hdd1", Shortcut.diskOf("Hdd1:")); assertEquals("Hdd1", Shortcut.diskOf("HDD1"))
        assertEquals("Usb0", Shortcut.diskOf("/Usb0/")); assertNull(Shortcut.diskOf("Game:")); assertNull(Shortcut.diskOf("Flash"))
        assertThrows(IOException::class.java) { Shortcut.target("/Game/default.xex", null, 1) }
        assertThrows(IOException::class.java) { Shortcut.target("/default.xex", null, 1) }
        assertEquals("DL", Shortcut.suggestName(Shortcut.target("/Hdd1/Apps/DL/default.xex", null, 1)))
        assertEquals("XeLLous", Shortcut.suggestName(Shortcut.target("/Hdd1/Apps/XeLLous.xex", null, 1)))
    }

    @Test fun creaElAccesoYLoReemplaza() {
        place("Hdd1/Apps/Año nuevo/default.xex", xex(0xABCD1234))
        console().use { c ->
            val path = "/Hdd1/Apps/" + c.list("/Hdd1/Apps").single().name + "/default.xex"
            val t = c.inspect(path, 100_064)
            assertEquals(0xABCD1234, t.titleId); assertEquals(0xCAFEL, t.mediaId)
            val d = c.create(t, "Año nuevo", launcher, icon) {}
            assertFalse(d.replaced)
            check(d.folder, t, "Año nuevo")
            assertTrue(c.create(t, "Otro nombre", launcher, icon) {}.replaced)
            check(d.folder, t, "Otro nombre")
            assertEquals(1, File(root, "Hdd1/Content/0000000000000000").list()!!.size)
        }
    }

    /** Un último bloque a medias no lo lee la consola: tiene que salir entero pese lo que pese el programita. */
    @Test fun siempreTerminaEnBloqueEntero() {
        place("Hdd1/Apps/x/default.xex", xex(0xABCD1234))
        val t = console().use { it.inspect("/Hdd1/Apps/x/default.xex", 100_064) }
        for (extra in listOf(0, 2048, 4096, 6144)) {
            val p = Shortcut.build(launcher + ByteArray(extra), "x", t, 0x51440001, icon)
            assertEquals("con $extra de más", 0, p.data.size % God.BLOCK)
            assertTrue(Shortcut.readNote(p.data)!!.same(t))
        }
    }

    private fun check(folder: String, t: Shortcut.Target, name: String) {
        val type = File(root, "Hdd1/$folder/00007000")
        val header = type.listFiles()!!.single { it.isFile }.readBytes()
        val data = type.listFiles()!!.single { it.isDirectory }.listFiles()!!.single().readBytes()
        val info = God.readHeader(header)!!
        assertEquals(name, info.title); assertEquals(folder.takeLast(8), info.titleIdHex)
        assertTrue(God.hasIcon(header)); assertNull(God.whyNotFixable(header))
        // de vuelta a ISO, con todas las huellas revisadas
        val iso = ByteArrayOutputStream()
        God.toIso(1, { ByteArrayInputStream(data) }, iso, 0, { _, _ -> }, { false })
        val r = ByteArrayReader(iso.toByteArray())
        val rep = IsoJob.analyze(r)
        assertEquals(folder.takeLast(8), rep.xex!!.titleIdHex)
        val e = rep.volume.find("acceso.txt")!!
        val note = ByteArray(e.size.toInt()).also { r.readFully(rep.volume.offsetOf(e), it) }
        assertArrayEquals(Shortcut.note(name, t), note)
        assertEquals(launcher.size.toLong(), rep.volume.find("default.xex")!!.size)
        assertTrue(Shortcut.readNote(data)!!.same(t))
    }

    @Test fun siElNumeroEsDeOtroUsaElSiguiente() {
        place("Hdd1/a/default.xex", xex(1)); place("Hdd1/b/default.xex", xex(2))
        console().use { c ->
            val a = c.inspect("/Hdd1/a/default.xex", 100_064); val b = c.inspect("/Hdd1/b/default.xex", 100_064)
            val first = c.create(a, "a", launcher, icon) {}
            // el acceso de «a» puesto donde iría el de «b»
            val spot = File(root, "Hdd1/Content/0000000000000000/%08X".format(Shortcut.titleId(b)))
            File(root, "Hdd1/${first.folder}").copyRecursively(spot)
            val before = spot.walk().filter { it.isFile }.sumOf { it.readBytes().contentHashCode().toLong() }
            val d = c.create(b, "b", launcher, icon) {}
            assertFalse(d.replaced)
            assertEquals("%08X".format(Shortcut.titleId(b, 1)), d.folder.takeLast(8))
            assertEquals(before, spot.walk().filter { it.isFile }.sumOf { it.readBytes().contentHashCode().toLong() })
        }
    }

    @Test fun unoQueQuedoAMediasSeVuelveAUsar() {
        place("Hdd1/a/default.xex", xex(1))
        console().use { c ->
            val a = c.inspect("/Hdd1/a/default.xex", 100_064)
            place("Hdd1/Content/0000000000000000/%08X/00007000/00000000.data/Data0000".format(Shortcut.titleId(a)), ByteArray(500))
            val d = c.create(a, "a", launcher, icon) {}
            assertEquals("%08X".format(Shortcut.titleId(a)), d.folder.takeLast(8)); check(d.folder, a, "a")
        }
    }

    @Test fun rechazaPluginsYLoQueNoEsPrograma() {
        place("Hdd1/p.xex", xex(1, flags = 0xA)); place("Hdd1/n.xex", ByteArray(5000)); place("Hdd1/v.xex", ByteArray(0))
        console().use { c ->
            assertTrue(assertThrows(IOException::class.java) { c.inspect("/Hdd1/p.xex", 100_064) }.message!!.contains("plugin"))
            assertThrows(IOException::class.java) { c.inspect("/Hdd1/n.xex", 5000) }
            assertThrows(IOException::class.java) { c.inspect("/Hdd1/v.xex", 0) }
            assertEquals(5, c.list("/Hdd1").size + 2) // y la conexión sigue sirviendo
        }
    }
}
