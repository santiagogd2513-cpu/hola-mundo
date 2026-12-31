package com.bdfiles

import com.bdfiles.net.DeltaUpload
import com.bdfiles.net.FtpClient
import com.bdfiles.net.FtpDeviceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import kotlin.random.Random

/** «Solo lo que cambió»: lo que se puede probar sin la consola (contra FTP 360 se prueba en ftp-360/tests). */
class DeltaUploadTest {
    private val piece = 4096

    private fun sums(b: ByteArray) = DeltaUpload.localSums(b.inputStream(), piece).first

    @Test
    fun tramosCambiados() {
        val a = Random(1).nextBytes(piece * 10 + 100)
        val b = a.copyOf()
        b[5] = (b[5] + 1).toByte()
        b[piece * 3 + 1] = 9; b[piece * 4 + 1] = 9
        val runs = DeltaUpload.changedRuns(sums(b), sums(a), b.size.toLong(), piece)
        val expected = ArrayList<Pair<Long, Long>>()
        expected.add(0L to piece.toLong())
        // Los trozos 3 y 4 cambian (salvo que por casualidad ya tuvieran un 9 ahí) y van en un solo tramo.
        if (a[piece * 3 + 1] != 9.toByte() && a[piece * 4 + 1] != 9.toByte()) expected.add(piece * 3L to piece * 2L)
        assertEquals(expected, runs)
    }

    @Test
    fun creceYEncoge() {
        val a = Random(2).nextBytes(piece * 3)
        val bigger = a + ByteArray(10)
        assertEquals(listOf(piece * 3L to 10L), DeltaUpload.changedRuns(sums(bigger), sums(a), bigger.size.toLong(), piece))
        val smaller = a.copyOf(piece + 5)
        assertEquals(listOf(piece.toLong() to 5L), DeltaUpload.changedRuns(sums(smaller), sums(a), smaller.size.toLong(), piece))
    }

    @Test
    fun servidorSinSumasSubeEntero() {
        val root = File.createTempFile("ftproot", "").apply { delete(); mkdirs() }
        File(root, "x.bin").writeBytes(ByteArray(10000))
        val s = FakeFtpServer(root).also { it.start() }
        try {
            val c = FtpClient("127.0.0.1", s.port, "usuario", "secreto", FtpDeviceType.PC_OTHER).also { it.connect() }
            assertNull(DeltaUpload.run(c, "/x.bin", 10000, { ByteArray(10000).inputStream() }))
            c.disconnect()
        } finally {
            s.stop()
            root.deleteRecursively()
        }
    }
}
