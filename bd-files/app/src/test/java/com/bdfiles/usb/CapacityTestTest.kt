package com.bdfiles.usb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Memoria simulada: dice tener [claimed] pero solo guarda [real]. */
private class FakeDrive(val claimed: Long, val real: Long, val mode: String) : TestStore {
    private val disk = ByteArray(real.toInt())
    private val files = HashMap<String, Pair<Long, Long>>() // nombre -> (inicio global, longitud)
    private var next = 0L
    override fun freeBytes() = claimed
    override fun create(name: String): OutputStream {
        val start = next
        files[name] = start to 0L
        return object : OutputStream() {
            override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
            override fun write(b: ByteArray, off: Int, len: Int) {
                val pos = next
                if (mode == "lleno" && pos + len > real) throw IOException("sin espacio")
                for (i in 0 until len) {
                    val p = pos + i
                    when (mode) {
                        "vuelta" -> disk[(p % real).toInt()] = b[off + i]
                        "descarta", "lleno", "honesta" -> if (p < real) disk[p.toInt()] = b[off + i]
                    }
                }
                next += len
                files[name] = start to (next - start)
            }
        }
    }
    override fun open(name: String): InputStream {
        val (start, len) = files[name] ?: throw IOException("no existe")
        val data = ByteArray(len.toInt()) { i ->
            val p = start + i
            when (mode) {
                "vuelta" -> disk[(p % real).toInt()]
                else -> if (p < real) disk[p.toInt()] else 0
            }
        }
        return ByteArrayInputStream(data)
    }
    override fun delete(name: String) { files.remove(name) }
}

class CapacityTestTest {
    @Test fun honestDrivePasses() {
        val r = CapacityTest.run(FakeDrive(96L shl 20, 96L shl 20, "honesta"), 0)
        assertTrue(r.message, r.ok)
    }

    @Test fun wrapAroundFakeIsDetected() {
        val r = CapacityTest.run(FakeDrive(200L shl 20, 20L shl 20, "vuelta"), 0)
        assertFalse(r.message, r.ok)
        assertTrue("estimado ${r.estimatedRealBytes}", r.estimatedRealBytes in (5L shl 20)..(130L shl 20))
    }

    @Test fun discardingFakeIsDetectedNearRealSize() {
        val r = CapacityTest.run(FakeDrive(200L shl 20, 20L shl 20, "descarta"), 0)
        assertFalse(r.message, r.ok)
        assertEquals(20L shl 20, r.estimatedRealBytes)
    }

    @Test fun fullDriveReportsRealSize() {
        val r = CapacityTest.run(FakeDrive(200L shl 20, 20L shl 20, "lleno"), 0)
        assertFalse(r.message, r.ok)
        assertTrue(r.estimatedRealBytes in (15L shl 20)..(21L shl 20))
    }

    @Test fun patternIsDeterministic() {
        val a = ByteArray(1024); val b = ByteArray(1024)
        CapacityTest.pattern(5, a); CapacityTest.pattern(5, b)
        assertTrue(a.contentEquals(b))
        CapacityTest.pattern(6, b)
        assertFalse(a.contentEquals(b))
    }
}
