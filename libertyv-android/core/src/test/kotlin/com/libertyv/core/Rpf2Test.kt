package com.libertyv.core

import com.libertyv.core.crypto.AesEcb
import com.libertyv.core.io.ByteArraySource
import com.libertyv.core.rpf.Rpf7Archive
import com.libertyv.core.rpf.RpfDirectory
import com.libertyv.core.rpf.RpfException
import com.libertyv.core.rpf.RpfRegularFile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import kotlin.random.Random

/** RPF2 de GTA IV: pruebas con un archivo inventado, sin datos de ningún juego. */
class Rpf2Test {
    private val key = Random(11).nextBytes(32)

    private fun le32(b: ByteArray, o: Int, v: Int) {
        b[o] = v.toByte(); b[o + 1] = (v ushr 8).toByte(); b[o + 2] = (v ushr 16).toByte(); b[o + 3] = (v ushr 24).toByte()
    }

    private fun deflate(d: ByteArray): ByteArray {
        val def = Deflater(Deflater.BEST_COMPRESSION, true)
        def.setInput(d); def.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!def.finished()) out.write(buf, 0, def.deflate(buf))
        return out.toByteArray()
    }

    private val text = "<vehicle> adder </vehicle>\n".repeat(500).toByteArray()
    private val bin = Random(3).nextBytes(5000)

    /** "/" -> [data -> [a.txt (comprimido), b.bin (sin comprimir)], readme.txt] */
    private fun build(encrypt: Boolean): ByteArray {
        val names = listOf("/", "data", "readme.txt", "a.txt", "b.bin")
        val nameOff = IntArray(names.size)
        val nb = ByteArrayOutputStream()
        names.forEachIndexed { i, n -> nameOff[i] = nb.size(); nb.write(n.toByteArray()); nb.write(0) }
        val tocSize = ((5 * 16 + nb.size() + 15) / 16) * 16
        var pos = 0x800 + ((tocSize + 2047) / 2048) * 2048
        val ct = deflate(text)
        val posA = pos; pos += ((ct.size + 2047) / 2048) * 2048
        val posB = pos; pos += ((bin.size + 2047) / 2048) * 2048
        val posR = pos; pos += 2048
        val readme = "hola".toByteArray()
        val toc = ByteArray(tocSize)
        fun entry(i: Int, a: Int, b: Int, c: Int) {
            le32(toc, i * 16, nameOff[i]); le32(toc, i * 16 + 4, a); le32(toc, i * 16 + 8, b); le32(toc, i * 16 + 12, c)
        }
        entry(0, 2, 0x80000001.toInt(), 2)          // raíz: hijos 1..2
        entry(1, 0, 0x80000003.toInt(), 2)          // data: hijos 3..4
        entry(2, readme.size, posR, readme.size)
        entry(3, text.size, posA, 0x40000000 or ct.size)
        entry(4, bin.size, posB, bin.size)
        nb.toByteArray().copyInto(toc, 5 * 16)
        if (encrypt) AesEcb(key).encryptInPlace(toc, 0, toc.size, 16)
        val file = ByteArray(pos)
        "RPF2".toByteArray().copyInto(file)
        le32(file, 4, tocSize); le32(file, 8, 5); le32(file, 16, if (encrypt) -1 else 0)
        toc.copyInto(file, 0x800)
        ct.copyInto(file, posA); bin.copyInto(file, posB); readme.copyInto(file, posR)
        return file
    }

    @Test
    fun abreYLeeUnRpf2Cifrado() {
        val src = ByteArraySource(build(true))
        assertTrue(Rpf7Archive.isRpf2(src))
        Rpf7Archive.openRpf2(src, key, "common.rpf").use { a ->
            assertTrue(a.isRpf2)
            val data = a.root.resolve("data") as RpfDirectory
            val t = data.get("a.txt") as RpfRegularFile
            assertTrue(t.isCompressed)
            assertEquals(text.size.toLong(), t.size)
            assertArrayEquals(text, a.readContent(t))
            assertArrayEquals(bin, a.readContent(data.get("b.bin") as RpfRegularFile))
            assertArrayEquals("hola".toByteArray(), a.readContent(a.root.get("readme.txt") as RpfRegularFile))
        }
    }

    @Test
    fun conLaClaveEquivocadaDaUnErrorClaro() {
        val src = ByteArraySource(build(true))
        try {
            Rpf7Archive.openRpf2(src, Random(99).nextBytes(32), "x.rpf")
            fail("debería fallar")
        } catch (e: RpfException) {
            assertTrue(e.message!!, e.message!!.isNotBlank())
        }
    }

    @Test
    fun noSePuedeModificarUnRpf2() {
        Rpf7Archive.openRpf2(ByteArraySource(build(true)), key, "x.rpf").use { a ->
            try { a.createFolder(a.root, "nueva"); fail() } catch (e: RpfException) { assertTrue(e.message!!.contains("solo lectura")) }
            try { a.delete(a.root.get("readme.txt")!!); fail() } catch (e: RpfException) { }
            assertFalse(a.isModified)
        }
    }

    @Test
    fun laClaveDeGta4SeReconoceSoloPorSuMd5() {
        assertFalse(Gta4Key.isValid(key))
        assertFalse(Gta4Key.isValid(ByteArray(31)))
    }
}
