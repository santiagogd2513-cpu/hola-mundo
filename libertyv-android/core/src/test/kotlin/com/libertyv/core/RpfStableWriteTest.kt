package com.libertyv.core

import com.libertyv.core.io.ByteArraySource
import com.libertyv.core.io.FileChannelSource
import com.libertyv.core.io.FileSource
import com.libertyv.core.rpf.Rpf7Archive
import com.libertyv.core.rpf.Rpf7Writer
import com.libertyv.core.rpf.RpfDirectory
import com.libertyv.core.rpf.RpfFileEntry
import com.libertyv.core.rpf.RpfRegularFile
import com.libertyv.core.rpf.RpfResource
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import kotlin.random.Random

/** «Guardar sin mover nada»: lo que no cambió queda en su sitio y el archivo cambia en pocos lugares. */
class RpfStableWriteTest {
    private val key = Random(42).nextBytes(32)
    private val platform = ConsolePlatform.XBOX360

    private fun rsc7(payload: ByteArray, sys: Int, gfx: Int): ByteArray {
        val h = ByteArray(16)
        "RSC7".toByteArray().copyInto(h)
        fun put(o: Int, v: Int) { h[o] = (v ushr 24).toByte(); h[o + 1] = (v ushr 16).toByte(); h[o + 2] = (v ushr 8).toByte(); h[o + 3] = v.toByte() }
        put(4, RpfResource.versionFromFlags(sys, gfx)); put(8, sys); put(12, gfx)
        return h + payload
    }

    private val flagS = (1 shl 17) or (0x2 shl 28)
    private val flagG = (1 shl 17) or (0xA shl 28)

    private fun sampleBytes(): ByteArray {
        val res = ByteArray(platform.systemPageBase + platform.graphicsPageBase) { (it * 31 % 97).toByte() }
        return TestRpfBuilder(platform, key).build(
            TestRpfBuilder.Dir(
                "",
                listOf(
                    TestRpfBuilder.Dir(
                        "common",
                        listOf(
                            TestRpfBuilder.File("vehicles.meta", "<a> adder </a>\n".repeat(3000).toByteArray(), compress = true, encrypt = true),
                            TestRpfBuilder.File("raw.bin", Random(7).nextBytes(50_000), compress = false, encrypt = false),
                        ),
                    ),
                    TestRpfBuilder.File("medio.bin", Random(8).nextBytes(300_000), compress = false, encrypt = false),
                    TestRpfBuilder.Resource("adder.xft", res, flagS, flagG),
                    TestRpfBuilder.File("zz_ultimo.bin", Random(11).nextBytes(20_000), compress = false, encrypt = false),
                ),
            ),
        )
    }

    /** Escribe con el escritor normal (como queda tras guardar en LibertyV) y lo deja en un archivo. */
    private fun fileWith(bytes: ByteArray): File {
        val a = Rpf7Archive.open(ByteArraySource(bytes), platform, key, "x.rpf")
        val f = File.createTempFile("estable", ".rpf").apply { deleteOnExit() }
        RandomAccessFile(f, "rw").use { Rpf7Writer.write(a, it.channel) }
        return f
    }

    private fun <T> editStable(f: File, edit: (Rpf7Archive) -> Unit, check: (Rpf7Archive, Rpf7Writer.StableReport) -> T): T {
        RandomAccessFile(f, "rw").use { raf ->
            val a = Rpf7Archive.open(FileChannelSource(raf.channel), platform, key, f.name)
            edit(a)
            val report = Rpf7Writer.writeStable(a, raf.channel)
            val problems = Rpf7Writer.verify(a, FileSource(f), key)
            assertTrue(problems.toString(), problems.isEmpty())
            val b = Rpf7Archive.open(FileSource(f), platform, key, f.name)
            return check(b, report)
        }
    }

    private fun offsets(a: Rpf7Archive): Map<String, Long> = a.root.allFiles().associate { it.path to it.offset }

    private fun content(a: Rpf7Archive, path: String): ByteArray {
        var cur: RpfDirectory = a.root
        val parts = path.split('/')
        for (p in parts.dropLast(1)) cur = cur.get(p) as RpfDirectory
        return a.openContent(cur.get(parts.last()) as RpfFileEntry).use { it.readBytes() }
    }

    /** Rangos de 4 KB que cambiaron entre dos versiones del archivo. */
    private fun changedBlocks(x: ByteArray, y: ByteArray): Int {
        var n = 0
        val len = maxOf(x.size, y.size)
        var i = 0
        while (i < len) {
            val end = minOf(len, i + 4096)
            var diff = false
            for (k in i until end) if (k >= x.size || k >= y.size || x[k] != y[k]) { diff = true; break }
            if (diff) n++
            i = end
        }
        return n
    }

    @Test
    fun loQueNoCambiaSeQuedaEnSuSitio() {
        val f = fileWith(sampleBytes())
        val before = f.readBytes()
        val orig = Rpf7Archive.open(FileSource(f), platform, key, f.name)
        val offs = offsets(orig)
        val smaller = Random(1).nextBytes(10_000)       // cabe en el hueco de raw.bin
        val bigger = Random(2).nextBytes(400_000)       // no cabe en el de medio.bin: va al final
        val newRes = ByteArray(platform.systemPageBase + platform.graphicsPageBase) { (it % 7).toByte() }
        editStable(f, { a ->
            val common = a.root.get("common") as RpfDirectory
            a.putFile(common, "raw.bin", ByteArraySource(smaller))
            a.putFile(a.root, "medio.bin", ByteArraySource(bigger))
            a.putFile(a.root, "adder.xft", ByteArraySource(rsc7(newRes, flagS, flagG)))
        }) { b, report ->
            val now = offsets(b)
            assertEquals(offs["common/vehicles.meta"], now["common/vehicles.meta"])
            assertEquals(offs["zz_ultimo.bin"], now["zz_ultimo.bin"])
            assertEquals(offs["common/raw.bin"], now["common/raw.bin"])
            assertTrue(now["medio.bin"]!! >= before.size)
            assertArrayEquals(smaller, content(b, "common/raw.bin"))
            assertArrayEquals(bigger, content(b, "medio.bin"))
            assertArrayEquals(newRes, content(b, "adder.xft"))
            assertEquals(3, report.writtenFiles)
        }
        val after = f.readBytes()
        // Cambia la tabla, el hueco de raw.bin, el recurso y lo nuevo del final; el resto igual.
        val tail = (after.size - before.size + 4095) / 4096
        assertTrue("cambiaron ${changedBlocks(before, after)} bloques", changedBlocks(before, after) <= 1 + 3 + 2 + tail + 1)
    }

    @Test
    fun elUltimoCreceEnSuSitio() {
        val f = fileWith(sampleBytes())
        val orig = Rpf7Archive.open(FileSource(f), platform, key, f.name)
        val last = orig.root.allFiles().maxBy { it.offset }
        val path = last.path
        repeat(3) { round ->
            val data = Random(20 + round).nextBytes(100_000 + round * 50_000)
            editStable(f, { a -> a.putFile(last.parent!!.let { p -> a.root.takeIf { p.path.isEmpty() } ?: a.root }, last.name, ByteArraySource(data)) }) { b, _ ->
                assertEquals(last.offset, offsets(b)[path])
                assertArrayEquals(data, content(b, path))
            }
        }
    }

    @Test
    fun tablaQueCreceMudaLosPrimeros() {
        val f = fileWith(sampleBytes())
        editStable(f, { a ->
            val d = a.ensureFolders(a.root, "carpeta_nueva_con_nombre_largo")
            for (i in 0 until 120) a.putFile(d, "archivo_nuevo_con_un_nombre_bastante_largo_$i.bin", ByteArraySource(Random(i).nextBytes(100 + i)))
        }) { b, _ ->
            assertArrayEquals(Random(7).nextBytes(50_000), content(b, "common/raw.bin"))
            assertArrayEquals(Random(8).nextBytes(300_000), content(b, "medio.bin"))
            assertEquals(120, (b.root.get("carpeta_nueva_con_nombre_largo") as RpfDirectory).children.size)
        }
    }

    @Test
    fun rpfDentroDeRpfCambiaPoco() {
        // vehicles.rpf (de mentiras) dentro de una «parte 1».
        val inner = fileWith(sampleBytes()).readBytes()
        val outerBytes = TestRpfBuilder(platform, key).build(
            TestRpfBuilder.Dir(
                "",
                listOf(
                    TestRpfBuilder.File("antes.bin", Random(30).nextBytes(200_000), compress = false, encrypt = false),
                    TestRpfBuilder.File("vehicles.rpf", inner, compress = false, encrypt = false),
                    TestRpfBuilder.File("despues.bin", Random(31).nextBytes(500_000), compress = false, encrypt = false),
                ),
            ),
        )
        val outer = fileWith(outerBytes)

        fun round(seed: Int): Pair<Int, Int> {
            // Como en la app: se copia el RPF de dentro, se guarda sin mover nada y se mete en el de fuera.
            val outerArchive = Rpf7Archive.open(FileSource(outer), platform, key, outer.name)
            val entry = outerArchive.root.get("vehicles.rpf") as RpfRegularFile
            val nested = File.createTempFile("anidado", ".rpf").apply { deleteOnExit() }
            nested.writeBytes(outerArchive.source.readFully(entry.offset, entry.storedSize.toInt()))
            val innerBefore = nested.readBytes()
            editStable(nested, { a ->
                val common = a.root.get("common") as RpfDirectory
                a.putFile(common, "raw.bin", ByteArraySource(Random(seed).nextBytes(60_000)))  // un poco más grande
            }) { _, _ -> }
            val innerChanged = changedBlocks(innerBefore, nested.readBytes())
            val before = outer.readBytes()
            editStable(outer, { a -> a.putFile(a.root, "vehicles.rpf", FileSource(nested), compress = false) }) { b, _ ->
                assertArrayEquals(nested.readBytes(), content(b, "vehicles.rpf"))
                assertArrayEquals(Random(31).nextBytes(500_000), content(b, "despues.bin"))
            }
            return innerChanged to changedBlocks(before, outer.readBytes())
        }
        val (in1, out1) = round(40)
        // La primera vez vehicles.rpf no cabe en su hueco y se va al final (se manda entero una vez).
        assertTrue(out1 >= in1)
        val (in2, out2) = round(41)
        println("RPF dentro de RPF: 1ª vez dentro $in1 / fuera $out1 bloques; 2ª vez dentro $in2 / fuera $out2 (de ${outer.length() / 4096})")
        // Las siguientes ya es lo último: crece en su sitio y solo cambia lo mismo que cambió por dentro (+ la tabla).
        assertTrue("dentro $in2, fuera $out2", out2 <= in2 + 3)
    }
}
