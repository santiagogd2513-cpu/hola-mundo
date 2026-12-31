package com.bdfiles.usb

import com.bdfiles.core.CancelledException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

class DiscRipperTest {

    /** Lector falso de sectores de 2048: unos sectores fallan siempre y otros solo la primera vez. */
    private class FakeDrive(val data: ByteArray, val broken: Set<Long>, val flaky: MutableSet<Long>) : BlockDevice {
        override val sectorSize = 2048
        override val sectorCount = data.size / 2048L
        override fun read(lba: Long, count: Int, buf: ByteArray, off: Int) {
            for (k in 0 until count) {
                val s = lba + k
                if (s in broken) throw IOException("sector malo")
                if (flaky.remove(s)) throw IOException("falla una vez")
            }
            System.arraycopy(data, (lba * 2048).toInt(), buf, off, count * 2048)
        }
        override fun write(lba: Long, count: Int, buf: ByteArray, off: Int) = throw IOException("solo lectura")
        override fun close() {}
    }

    private fun wiiImage(sectors: Int): ByteArray {
        val d = ByteArray(sectors * 2048) { (it * 7 + (it shr 11)).toByte() }
        "SMNE01".toByteArray().copyInto(d, 0)
        byteArrayOf(0x5D, 0x1C, 0x9E.toByte(), 0xA3.toByte()).copyInto(d, 0x18)
        byteArrayOf(0, 0, 0, 0).copyInto(d, 0x1C)
        d.fill(0, 0x20, 0x60)
        "New Super Mario Bros. Wii".toByteArray().copyInto(d, 0x20)
        return d
    }

    private fun dir(): File = Files.createTempDirectory("rip").toFile().also { it.deleteOnExit() }

    @Test
    fun identifiesWiiAndGameCube() {
        val wii = DiscRipper.identify(wiiImage(1))
        assertEquals("Wii", wii.kind); assertEquals("SMNE01", wii.id)
        assertEquals("New Super Mario Bros. Wii [SMNE01]", wii.fileName)
        val gc = ByteArray(0x60)
        "GALE01".toByteArray().copyInto(gc, 0)
        byteArrayOf(0xC2.toByte(), 0x33, 0x9F.toByte(), 0x3D).copyInto(gc, 0x1C)
        "Smash: Melee?".toByteArray().copyInto(gc, 0x20)
        val g = DiscRipper.identify(gc)
        assertEquals("GameCube", g.kind); assertEquals("Smash_ Melee_ [GALE01]", g.fileName)
        assertEquals("Disco", DiscRipper.identify(ByteArray(0x60)).fileName)
    }

    @Test
    fun copiesEverythingAndRecoversFromErrors() {
        val data = wiiImage(200)
        val out = dir()
        val drive = FakeDrive(data, broken = setOf(40L, 41L, 199L), flaky = mutableSetOf(5L, 100L, 150L))
        var reports = 0
        val res = DiscRipper.rip(drive, out, report = { reports++ }, isCancelled = { false })
        assertEquals("New Super Mario Bros. Wii [SMNE01].iso", res.file.name)
        assertEquals(listOf(40L, 41L, 199L), res.badSectors)
        val got = res.file.readBytes()
        assertEquals(data.size, got.size)
        val expected = data.copyOf()
        for (s in res.badSectors) expected.fill(0, (s * 2048).toInt(), ((s + 1) * 2048).toInt())
        assertArrayEquals(expected, got)
        assertTrue(File(out, "New Super Mario Bros. Wii [SMNE01] - sectores dañados.txt").readText().contains("\n41\n"))
        assertTrue(reports > 0)
        // Una segunda copia no pisa la primera.
        val again = DiscRipper.rip(FakeDrive(data, emptySet(), mutableSetOf()), out, {}, { false })
        assertEquals("New Super Mario Bros. Wii [SMNE01] (2).iso", again.file.name)
        assertArrayEquals(data, again.file.readBytes())
    }

    @Test
    fun cancelDeletesPartialFile() {
        val out = dir()
        var calls = 0
        try {
            DiscRipper.rip(FakeDrive(wiiImage(200), emptySet(), mutableSetOf()), out, {}, { ++calls > 2 })
            fail("debía cancelarse")
        } catch (_: CancelledException) {}
        assertEquals(0, out.listFiles()!!.size)
    }
}
