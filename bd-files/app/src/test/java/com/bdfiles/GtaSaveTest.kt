package com.bdfiles

import com.bdfiles.core.Backups
import com.bdfiles.core.GtaSave
import com.bdfiles.core.StfsLayout
import com.bdfiles.core.StfsOps
import com.bdfiles.core.StfsPackage
import com.bdfiles.core.UserError
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Partidas inventadas, con una llave inventada: aquí no hay nada de ningún juego. */
class GtaSaveTest {
    private val key = ByteArray(32) { (it * 7 + 3).toByte() }
    private val root = File(System.getProperty("java.io.tmpdir"), "partida-" + System.nanoTime()).apply { mkdirs() }
    private val rootOf = Backups.rootOf

    @After fun limpia() { Backups.rootOf = rootOf; root.deleteRecursively() }

    private fun be(v: Int) = ByteArray(4) { (v ushr (24 - it * 8)).toByte() }
    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-1").digest(b)

    private val stats = listOf("TOTAL_CASH", "SPECIAL_ABILITY_UNLOCKED", "STAMINA", "SHOOTING_ABILITY", "STRENGTH",
        "STEALTH_ABILITY", "FLYING_ABILITY", "WHEELIE_ABILITY", "LUNG_CAPACITY")

    /** Una partida clara y cifrada: [filler] alarga el trozo de datos. */
    private fun save(filler: Int = 1000): ByteArray {
        val out = ByteArrayOutputStream()
        val body = ByteArrayOutputStream()
        body.write(ByteArray(filler / 16 * 16) { (it * 13).toByte() })
        val all = (0..2).flatMap { w -> stats.mapIndexed { i, s -> GtaSave.hash("SP${w}_$s") to (if (i == 0) 1000 * (w + 1) else 10 + i) } }
        body.write(be(0)); body.write(be(0))
        for ((h, v) in all.sortedWith { a, b -> Integer.compareUnsigned(a.first, b.first) }) { body.write(be(h)); body.write(be(v)) }
        body.write(be(-1)); body.write(be(0))
        out.write("PSIN".toByteArray()); out.write(be(body.size() + 8)); out.write(body.toByteArray())
        val sumAt = out.size()
        out.write("CHKS".toByteArray()); out.write(be(20)); out.write(be(sumAt + 20)); out.write(be(0)); out.write(be(0))
        while (out.size() % 16 != 0) out.write(0x70)
        val d = out.toByteArray()
        be(GtaSave.checksum(d, sumAt, sumAt + 20)).copyInto(d, sumAt + 12)
        return Cipher.getInstance("AES/ECB/NoPadding").run { init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES")); doFinal(d) }
    }

    /** Un paquete de partida como los de la consola: tablas dobles, y la que vale no es siempre la primera. */
    private fun pack(content: ByteArray, rootCopy: Int, childCopy: Int): File {
        val blocks = (content.size + 4095) / 4096
        val total = blocks + 2 // la lista de archivos, y al final un bloque libre
        val start = 0xA000
        val out = ByteArray(start + ((StfsLayout.blockPosDouble(total - 1) + 1) * 4096).toInt())
        "CON ".toByteArray().copyInto(out)
        be(0x971A).copyInto(out, 0x340); be(1).copyInto(out, 0x344); be(GtaSave.TITLE_ID).copyInto(out, 0x360)
        for (i in 0 until 8) out[0x371 + i] = (0xE0 + i).toByte()
        out[0x379] = 0x24; out[0x37B] = (rootCopy shl 1).toByte(); out[0x37C] = 1
        be(total).copyInto(out, 0x395)
        fun at(pos: Long) = start + (pos * 4096).toInt()
        val name = "SGTA50003".toByteArray()
        val ft = at(StfsLayout.blockPosDouble(0))
        name.copyInto(out, ft); out[ft + 0x28] = name.size.toByte()
        for (o in listOf(0x29, 0x2C)) { out[ft + o] = blocks.toByte(); out[ft + o + 1] = (blocks shr 8).toByte() }
        out[ft + 0x2F] = 1; out[ft + 0x32] = -1; out[ft + 0x33] = -1; be(content.size).copyInto(out, ft + 0x34)
        for (i in 0 until blocks) content.copyInto(out, at(StfsLayout.blockPosDouble(i + 1)), i * 4096, minOf(content.size, (i + 1) * 4096))
        val groups = StfsLayout.groups(total)
        val copy = if (groups == 1) rootCopy else childCopy
        fun digest(pos: Long) = sha(out.copyOfRange(at(pos), at(pos) + 4096))
        for (n in 0 until total) {
            val t = at(StfsLayout.l0PosDouble(n / 170) + copy) + (n % 170) * 24
            if (n == total - 1) continue
            digest(StfsLayout.blockPosDouble(n)).copyInto(out, t)
            be((0x80 shl 24) or (if (n == 0 || n == blocks) 0xFFFFFF else n + 1)).copyInto(out, t + 20)
        }
        val top = if (groups == 1) rootCopy.toLong() else StfsLayout.l1PosDouble(0) + rootCopy
        if (groups > 1) for (g in 0 until groups) {
            digest(StfsLayout.l0PosDouble(g) + copy).copyInto(out, at(top) + g * 24)
            out[at(top) + g * 24 + 20] = (0x80 or (childCopy shl 6)).toByte()
        }
        digest(top).copyInto(out, 0x381)
        sha(out.copyOfRange(0x344, start)).copyInto(out, 0x32C)
        val dir = File(root, "Content/E000/545408A7/00000001").apply { mkdirs() }
        return File(dir, "SGTA50003").apply { writeBytes(out) }
    }

    private fun read(f: File) = StfsPackage.open(f).use { p -> p.openRead(GtaSave.entryOf(p)).use { it.readBytes() } }

    @Test
    fun leePaquetesDeLaConsola() {
        // Una sola tabla y varias, con cada combinación de copias buenas.
        for (size in listOf(1000, 900_000, 1_700_000)) for (a in 0..1) for (b in 0..1) {
            val s = save(size)
            val f = pack(s, a, b)
            StfsPackage.open(f).use { p ->
                assertTrue(p.doubleTables)
                assertFalse(p.canRewrite)
                assertTrue(GtaSave.isSave(p))
                assertEquals("E0E1E2E3E4E5E6E7", p.profileId)
                assertEquals("tamaño $size, copias $a $b", emptyList<String>(), p.verify())
            }
            assertArrayEquals(s, read(f))
        }
    }

    @Test
    fun guardaDineroHabilidadesYPerfil() {
        Backups.rootOf = { root }
        for (size in listOf(1000, 1_700_000)) for (a in 0..1) for (b in 0..1) {
            val f = pack(save(size), a, b)
            val before = f.readBytes()
            val r = StfsOps.saveGame(f, key, listOf(5, 2000, GtaSave.MAX_MONEY), listOf(true, false, false), "E000ABCDEF012345")
            assertTrue(r.ok)
            StfsPackage.open(f).use { p ->
                assertEquals(emptyList<String>(), p.verify())
                assertEquals("E000ABCDEF012345", p.profileId)
            }
            val s = GtaSave.open(read(f), key)
            assertEquals(listOf(5L, 2000L, GtaSave.MAX_MONEY), (0..2).map { s.money(it) })
            assertTrue(s.skills(0).all { it.second == 100 })
            assertEquals((11..18).toList(), s.skills(1).map { it.second })
            assertEquals(before.size.toLong(), f.length())
            // La de antes quedó guardada, y se puede devolver.
            val copy = Backups.of(f).first()
            assertArrayEquals(before, copy.readBytes())
            StfsOps.restore(f, copy)
            assertArrayEquals(before, f.readBytes())
            File(root, "BD Files").deleteRecursively()
        }
    }

    @Test
    fun sinCambiosQuedaIdentica() {
        val s = save()
        assertArrayEquals(s, GtaSave.open(s, key).toBytes())
    }

    @Test
    fun noTocaLoQueNoEntiende() {
        Backups.rootOf = { root }
        val s = save()
        val other = ByteArray(32) { 1 }
        assertThrows(UserError::class.java) { GtaSave.open(s, other) }
        val broken = s.copyOf().also { it[200] = (it[200] + 1).toByte() }
        assertThrows(UserError::class.java) { GtaSave.open(broken, key) }
        val f = pack(broken, 0, 0)
        val before = f.readBytes()
        assertThrows(UserError::class.java) { StfsOps.saveGame(f, key, listOf(1, 1, 1), listOf(false, false, false), null) }
        assertThrows(UserError::class.java) { StfsOps.rename(f, "SGTA50003", "OTRO") }
        assertArrayEquals(before, f.readBytes())
        assertEquals(listOf("SGTA50003"), f.parentFile!!.list()!!.toList())
    }

    @Test
    fun encuentraLaLlavePorLoQueAbre() {
        val s = save()
        File(root, "no.dat").writeBytes(ByteArray(32))
        File(root, "otra.dat").writeBytes(ByteArray(40))
        assertEquals(null, GtaSave.findKey(s, listOf(root, File(root, "no existe"))))
        File(root, "llave_partida (1).dat").writeBytes(key)
        assertArrayEquals(key, GtaSave.findKey(s, listOf(root)))
    }
}
