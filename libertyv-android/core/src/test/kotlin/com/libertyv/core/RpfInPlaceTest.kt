package com.libertyv.core

import com.libertyv.core.io.ByteArraySource
import com.libertyv.core.io.FileChannelSource
import com.libertyv.core.rpf.Rpf7Archive
import com.libertyv.core.rpf.Rpf7Writer
import com.libertyv.core.rpf.RpfDirectory
import com.libertyv.core.rpf.RpfRegularFile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import kotlin.random.Random

class RpfInPlaceTest {
    private val key = Random(42).nextBytes(32)
    private val awcOriginal = Random(1).nextBytes(10_000)
    private val otro = Random(2).nextBytes(7_000)

    private fun disk(): File {
        val bytes = TestRpfBuilder(ConsolePlatform.XBOX360, key).build(
            TestRpfBuilder.Dir("", listOf(
                TestRpfBuilder.Dir("sfx", listOf(
                    TestRpfBuilder.File("coche.awc", awcOriginal, compress = false, encrypt = false),
                    TestRpfBuilder.File("otro.awc", otro, compress = false, encrypt = false),
                )),
                TestRpfBuilder.File("texto.txt", "hola".toByteArray(), compress = false, encrypt = false),
            )),
        )
        val f = File.createTempFile("inplace", ".rpf"); f.deleteOnExit(); f.writeBytes(bytes); return f
    }

    private fun open(f: File): Rpf7Archive {
        val raf = RandomAccessFile(f, "r")
        return Rpf7Archive.open(FileChannelSource(raf.channel, raf), ConsolePlatform.XBOX360, key, "t.rpf")
    }

    @Test
    fun guardaSoloElAwcCambiadoYElRestoQuedaIgual() {
        val f = disk()
        val before = f.readBytes()
        val a = open(f)
        val sfx = a.root.get("sfx") as RpfDirectory
        val nuevo = Random(3).nextBytes(6_000)
        a.putFile(sfx, "coche.awc", ByteArraySource(nuevo))
        val plan = a.inPlacePlan()
        assertNull(plan.reason); assertNotNull(plan.changes)
        RandomAccessFile(f, "rw").use { Rpf7Writer.writeInPlace(plan.changes!!, it.channel) }
        val after = f.readBytes()
        assertEquals(before.size, after.size)
        // solo cambió el hueco del AWC
        val orig = (open(File.createTempFile("copia", ".rpf").also { it.deleteOnExit(); it.writeBytes(before) }).root.resolve("sfx/coche.awc") as RpfRegularFile)
        var changed = 0
        for (i in before.indices) if (before[i] != after[i]) { changed++; assertTrue("byte $i fuera del hueco", i >= orig.offset && i < orig.offset + orig.storedSize) }
        assertTrue(changed > 0)
        val b = open(f)
        val c = b.root.resolve("sfx/coche.awc") as RpfRegularFile
        val data = b.readContent(c)
        assertEquals(awcOriginal.size, data.size)                       // el RPF sigue diciendo 10.000
        assertArrayEquals(nuevo, data.copyOf(nuevo.size))              // el audio nuevo al principio
        assertTrue(data.drop(nuevo.size).all { it == 0.toByte() })     // y ceros de relleno
        assertArrayEquals(otro, b.readContent(b.root.resolve("sfx/otro.awc") as RpfRegularFile))
    }

    @Test
    fun noGuardaEnElSitioSiNoCabe() {
        val a = open(disk())
        a.putFile(a.root.get("sfx") as RpfDirectory, "coche.awc", ByteArraySource(ByteArray(10_001)))
        val plan = a.inPlacePlan()
        assertNull(plan.changes)
        assertTrue(plan.reason!!, plan.reason!!.contains("hueco"))
    }

    @Test
    fun noGuardaEnElSitioSiCambiaLaEstructura() {
        val a = open(disk())
        val sfx = a.root.get("sfx") as RpfDirectory
        a.putFile(sfx, "coche.awc", ByteArraySource(ByteArray(100)))
        a.putFile(sfx, "nuevo.awc", ByteArraySource(ByteArray(10)))
        assertNull(a.inPlacePlan().changes)
    }

    @Test
    fun noGuardaEnElSitioArchivosQueNoSonAwc() {
        val a = open(disk())
        a.putFile(a.root, "texto.txt", ByteArraySource("hi".toByteArray()))
        assertNull(a.inPlacePlan().changes)
    }

    @Test
    fun reemplazarDosVecesElMismoAwcSigueSiendoUnSoloReemplazo() {
        val a = open(disk())
        val sfx = a.root.get("sfx") as RpfDirectory
        a.putFile(sfx, "coche.awc", ByteArraySource(ByteArray(500) { 1 }))
        a.putFile(sfx, "coche.awc", ByteArraySource(ByteArray(800) { 2 }))
        val plan = a.inPlacePlan()
        assertEquals(1, plan.changes!!.size)
        assertEquals(800L, plan.changes!![0].data.size)
    }
}
