package com.bdfiles

import com.bdfiles.core.CancelledException
import com.bdfiles.core.Conflict
import com.bdfiles.core.CopyJournal
import com.bdfiles.core.FileItem
import com.bdfiles.core.FileOperations
import com.bdfiles.core.FileSource
import com.bdfiles.core.LocalSource
import com.bdfiles.core.OpResult
import com.bdfiles.core.PARTIAL_SUFFIX
import com.bdfiles.core.combineCrc
import com.bdfiles.core.partialName
import com.bdfiles.net.FtpDeviceType
import com.bdfiles.net.FtpServerConfig
import com.bdfiles.net.FtpSource
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.InputStream
import java.util.zip.CRC32
import kotlin.random.Random

/** Copias que se cortan: que lo que queda a medias no parezca bueno, que se pueda seguir y que nunca se pierda nada. */
class ResumeTest {
    /** Hace de «Android mató la app»: no es una Exception, así que nadie de la app llega a limpiar nada. */
    private class Killed : Error("muerta")

    private lateinit var tmp: File
    private lateinit var src: File
    private lateinit var dst: File
    private var server: FakeFtpServer? = null

    @Before
    fun setUp() {
        tmp = File.createTempFile("bdsigue", "").let { it.delete(); it.mkdirs(); it }
        src = File(tmp, "origen").apply { mkdirs() }
        dst = File(tmp, "destino").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        server?.stop()
        tmp.deleteRecursively()
    }

    /** Un almacenamiento que se muere (o falla) tras escribir [budget] bytes, y que anota puntos seguros muy seguido. */
    private class Frail(root: File, var budget: Long, val fail: () -> Throwable = { Killed() }, val step: Int = 5_000) :
        LocalSource("fragil", "Memoria USB", root.absolutePath) {
        var gone = false
        var written = 0L
        override fun list(path: String): List<FileItem> {
            if (gone) throw java.io.IOException("no está")
            return super.list(path)
        }

        override fun writePart(
            path: String, input: InputStream, size: Long, offset: Long,
            onProgress: (Long) -> Unit, checkCancelled: () -> Unit, onSafe: (Long) -> Unit,
        ) {
            java.io.RandomAccessFile(path, "rw").use { out ->
                out.setLength(offset); out.seek(offset)
                val buf = ByteArray(1000)
                var total = offset
                var safe = offset
                while (true) {
                    checkCancelled()
                    val n = input.read(buf)
                    if (n < 0) break
                    if (budget in 0 until n.toLong()) {
                        // Se alcanza a escribir un pedazo, y encima mal.
                        out.write(ByteArray(budget.toInt()) { 0x55 })
                        budget = -1
                        throw fail()
                    }
                    if (budget >= 0) budget -= n
                    out.write(buf, 0, n)
                    written += n
                    total += n
                    onProgress(total)
                    if (total - safe >= step) { onSafe(total); safe = total }
                }
            }
        }
    }

    private fun local(root: File) = LocalSource("local", "Celular", root.absolutePath)
    private fun item(f: File) = FileItem(f.name, f.absolutePath, f.isDirectory, f.length(), f.lastModified())
    private val log get() = File(tmp, "copia.log")

    private fun begin(items: List<FileItem>, dest: String, move: Boolean, overwrite: Boolean = false) =
        CopyJournal.create(log, CopyJournal.Job("Prueba", "a", "b", dest, move, overwrite, items))

    private fun run(from: FileSource, to: FileSource, j: CopyJournal, verify: Boolean, cancelled: () -> Boolean = { false }): OpResult =
        FileOperations({ }, cancelled, verify).copy(
            from, j.job.items, to, j.job.destDir, j.job.move,
            if (j.job.overwrite) Conflict.OVERWRITE else Conflict.KEEP_BOTH, j,
        )

    private fun makeGame(): Map<String, ByteArray> {
        val r = Random(7)
        val sizes = mapOf("GTA/default.xex" to 40_123, "GTA/common.rpf" to 90_001, "GTA/data/audio.rpf" to 61_000,
            "GTA/data/vacio.txt" to 0, "GTA/data/hondo/mapa.rpf" to 33_333)
        return sizes.mapValues { (name, n) ->
            r.nextBytes(n).also { File(src, name).apply { parentFile!!.mkdirs(); writeBytes(it) } }
        }
    }

    private fun check(game: Map<String, ByteArray>, root: File) {
        for ((name, data) in game) assertArrayEquals(name, data, File(root, name).readBytes())
        val extra = root.walk().filter { it.isFile }.map { it.relativeTo(root).path }.toSet() - game.keys
        assertEquals("Sobró algo", emptySet<String>(), extra)
    }

    @Test
    fun juntaHuellas() {
        val data = Random(3).nextBytes(100_000)
        fun crc(from: Int, to: Int) = CRC32().apply { update(data, from, to - from) }.value
        for (cut in listOf(0, 1, 7, 4096, 65_537, 99_999, 100_000)) {
            assertEquals(crc(0, 100_000), combineCrc(crc(0, cut), crc(cut, 100_000), 100_000L - cut))
        }
    }

    @Test
    fun elNombreProvisionalCabeEnLaXbox() {
        assertEquals("default.xex$PARTIAL_SUFFIX", partialName("default.xex"))
        val a = partialName("Un nombre larguisimo de cuarenta y dos A.x")
        val b = partialName("Un nombre larguisimo de cuarenta y dos B.x")
        assertTrue(a.length <= 42 && b.length <= 42 && a != b && a.endsWith(PARTIAL_SUFFIX))
    }

    /** Se mata la app en muchos puntos distintos; al seguir, todo queda igual y no se vuelve a pasar lo ya pasado. */
    private fun killEverywhere(move: Boolean, verify: Boolean) {
        val total = 40_123 + 90_001 + 61_000 + 33_333L
        for (at in (0L..total step 9_973) + listOf(1L, 40_123L, total - 1)) {
            src.deleteRecursively(); dst.deleteRecursively(); src.mkdirs(); dst.mkdirs()
            val game = makeGame()
            val usb = Frail(dst, at)
            val j = begin(listOf(item(File(src, "GTA"))), dst.absolutePath, move)
            try { run(local(src), usb, j, verify); if (at < total) throw AssertionError("no murió en $at") } catch (_: Killed) { }
            j.close()

            // Nada con su nombre bueno puede estar incompleto, y nada puede faltar en los dos lados a la vez.
            for ((name, data) in game) {
                val d = File(dst, name)
                if (d.exists()) assertArrayEquals("$name a medias con nombre bueno (corte en $at)", data, d.readBytes())
                else assertArrayEquals("$name se perdió (corte en $at)", data, File(src, name).readBytes())
            }

            val again = CopyJournal.open(log)!!
            val healthy = Frail(dst, -1)
            val r = run(local(src), healthy, again, verify)
            again.close()
            assertTrue("corte en $at: ${r.errors}", r.ok && !r.unfinished)
            check(game, dst)
            assertTrue("corte en $at: repitió demasiado (${healthy.written})", healthy.written <= total - at + 6_000)
            if (move) assertFalse("quedó el original", File(src, "GTA").exists()) else check(game, src)
        }
    }

    @Test fun copiarSiguePorDondeIba() = killEverywhere(move = false, verify = true)
    @Test fun copiarSinVerificarSiguePorDondeIba() = killEverywhere(move = false, verify = false)
    @Test fun moverSiguePorDondeIba() = killEverywhere(move = true, verify = true)
    @Test fun moverSinVerificarSiguePorDondeIba() = killEverywhere(move = true, verify = false)

    @Test
    fun siguiendoVaAlMismoSitioAunqueSeLlameDistinto() {
        val game = makeGame()
        File(dst, "GTA").mkdirs()
        val j = begin(listOf(item(File(src, "GTA"))), dst.absolutePath, false)
        try { run(local(src), Frail(dst, 60_000), j, false) } catch (_: Killed) { }
        j.close()
        assertTrue(run(local(src), Frail(dst, -1), CopyJournal.open(log)!!, false).ok)
        for ((name, data) in game) assertArrayEquals(data, File(dst, name.replaceFirst("GTA", "GTA (2)")).readBytes())
        assertEquals(setOf("GTA", "GTA (2)"), dst.list()!!.toSet())
        assertEquals(0, File(dst, "GTA").list()!!.size)
    }

    @Test
    fun siLaMemoriaSeDesconectaSeParaYDespuesSigue() {
        val game = makeGame()
        lateinit var usb: Frail
        usb = Frail(dst, 70_000, { usb.gone = true; java.io.IOException("EIO") })
        val j = begin(listOf(item(File(src, "GTA"))), dst.absolutePath, true)
        val e = runCatching { run(local(src), usb, j, false) }.exceptionOrNull()
        assertTrue("$e", e?.message.orEmpty().contains("Se perdió la conexión"))
        j.close()
        // Todavía desconectada: no puede dar por movido lo que no ve.
        assertNotNull(runCatching { run(local(src), usb, CopyJournal.open(log)!!, false) }.exceptionOrNull())
        usb.gone = false
        val r = run(local(src), usb, CopyJournal.open(log)!!, false)
        assertTrue(r.errors.toString(), r.ok)
        check(game, dst)
        assertFalse(File(src, "GTA").exists())
    }

    @Test
    fun siElOrigenDesapareceNoDaPorMovidoLoQueFalta() {
        makeGame()
        val j = begin(listOf(item(File(src, "GTA"))), dst.absolutePath, true)
        try { run(local(src), Frail(dst, 60_000), j, false) } catch (_: Killed) { }
        j.close()
        val hidden = File(tmp, "escondido").also { src.renameTo(it) }
        val e = runCatching { run(local(src), Frail(dst, -1), CopyJournal.open(log)!!, false) }.exceptionOrNull()
        assertTrue("$e", e?.message.orEmpty().startsWith("Conecta"))
        assertTrue(tmp.walk().map { it.path }.joinToString("\n"), File(hidden, "GTA").walk().any { it.isFile })
    }

    @Test
    fun moverUnaCarpetaNoBorraLoQueFallo() {
        val game = makeGame()
        val usb = Frail(dst, 50_000, { java.io.IOException("sector dañado") })
        // Sin libreta, como lo hacía antes: la carpeta original se borraba entera, con el archivo que no pasó.
        val r = FileOperations({ }, { false }, false).copy(
            local(src), listOf(item(File(src, "GTA"))), usb, dst.absolutePath, move = true,
        )
        assertFalse(r.ok)
        assertTrue(r.unfinished)
        val left = File(src, "GTA").walk().filter { it.isFile }.toList()
        assertEquals(1, left.size)
        assertArrayEquals(game[left[0].relativeTo(src).path], left[0].readBytes())
        assertTrue("no debe quedar un pedazo suelto", dst.walk().none { it.name.endsWith(PARTIAL_SUFFIX) })
    }

    @Test
    fun siElOriginalCambioEmpiezaEseDeCero() {
        val f = File(src, "a.bin").apply { writeBytes(Random(1).nextBytes(50_000)) }
        val j = begin(listOf(item(f)), dst.absolutePath, false)
        try { run(local(src), Frail(dst, 30_000), j, false) } catch (_: Killed) { }
        j.close()
        val other = Random(2).nextBytes(50_000)
        f.writeBytes(other); f.setLastModified(1_000_000_000_000)
        val again = CopyJournal.open(log)!!
        val fresh = CopyJournal.create(File(tmp, "x"), CopyJournal.Job("", "", "", dst.absolutePath, false, false, listOf(item(f))))
        fresh.delete()
        val r = FileOperations({ }, { false }, false).copy(
            local(src), listOf(item(f)), Frail(dst, -1), dst.absolutePath, false, Conflict.KEEP_BOTH, again,
        )
        assertTrue(r.errors.toString(), r.ok)
        assertArrayEquals(other, File(dst, "a.bin").readBytes())
    }

    @Test
    fun cancelarNoDejaPedazos() {
        makeGame()
        var calls = 0
        val j = begin(listOf(item(File(src, "GTA"))), dst.absolutePath, true)
        val e = runCatching { run(local(src), Frail(dst, -1), j, false) { ++calls > 60 } }.exceptionOrNull()
        assertTrue("$e", e is CancelledException)
        assertTrue(dst.walk().none { it.name.endsWith(PARTIAL_SUFFIX) })
    }

    @Test
    fun laLibretaAguantaUnaLineaCortadaYNombresRaros() {
        val raro = FileItem("a\tb\\n\nñ.bin", "/x/a\tb\\n\nñ.bin", false, 5, 6)
        val j = begin(listOf(raro), "/d", true, overwrite = true)
        j.setTarget(raro.path, raro.name); j.start("/d/q", "/d/q$PARTIAL_SUFFIX", 5, 6); j.point(3, 99)
        j.close()
        log.appendText("D\t/d/")
        val k = CopyJournal.open(log)!!
        assertEquals(raro, k.job.items[0].copy(isHidden = raro.isHidden))
        assertEquals(raro.name, k.targets[raro.path])
        assertEquals(99L, k.halves.getValue("/d/q").points.last().crc)
        k.finished("/d/q", 5); k.close()
        assertTrue(CopyJournal.open(log)!!.isDone("/d/q"))
        log.writeText("cualquier cosa\n")
        assertNull(CopyJournal.open(log))
    }

    // ---------------------------------------------------------------- por FTP

    private fun ftp(s: FakeFtpServer) = FtpSource(
        FtpServerConfig("consola", "127.0.0.1", s.port, "usuario", "secreto", FtpDeviceType.PC_OTHER),
    )

    @Test
    fun bajandoSiLaConsolaCortaNoSeBorraElOriginalYSeSigue() {
        for (polite in listOf(true, false)) for (rest in listOf(true, false)) {
            src.deleteRecursively(); dst.deleteRecursively(); src.mkdirs(); dst.mkdirs()
            server?.stop()
            val game = makeGame()
            val s = FakeFtpServer(src, noRest = !rest).also { it.start(); server = it }
            s.politeCut = polite; s.dieAfter = 77_000
            val gta = FileItem("GTA", "/GTA", true, sourceId = "ftp:consola")
            val j = begin(listOf(gta), dst.absolutePath, true)
            // La verificación apagada, que es como se perdían archivos.
            val r = run(ftp(s), local(dst), j, false)
            j.close()
            assertFalse("cortado $polite: tenía que avisar", r.ok)
            assertTrue(r.unfinished)
            for ((name, data) in game) {
                val d = File(dst, name)
                assertArrayEquals(name, data, (if (d.exists()) d else File(src, name)).readBytes())
            }
            val r2 = run(ftp(s), local(dst), CopyJournal.open(log)!!, false)
            assertTrue(r2.errors.toString(), r2.ok)
            check(game, dst)
            assertFalse(File(src, "GTA").exists())
        }
    }

    @Test
    fun subiendoSiLaConsolaSeApagaSeSigue() {
        for (rest in listOf(true, false)) for (rename in listOf(true, false)) {
            src.deleteRecursively(); dst.deleteRecursively(); src.mkdirs(); dst.mkdirs()
            server?.stop()
            val big = Random(9).nextBytes(41 shl 20)
            File(src, "GTA").mkdirs()
            File(src, "GTA/radio.rpf").writeBytes(big)
            File(src, "GTA/z.txt").writeText("fin")
            val s = FakeFtpServer(dst, noRest = !rest, noRename = !rename).also { it.start(); server = it }
            s.dieAfter = 38L shl 20
            val j = begin(listOf(item(File(src, "GTA"))), "/", true)
            val r = run(local(src), ftp(s), j, false)
            j.close()
            assertFalse(r.ok)
            assertArrayEquals(big, File(src, "GTA/radio.rpf").readBytes())
            if (rename) assertFalse("a medias con nombre bueno", File(dst, "GTA/radio.rpf").exists())
            s.commandLog.clear()
            val r2 = run(local(src), ftp(s), CopyJournal.open(log)!!, true)
            assertTrue("rest=$rest rename=$rename ${r2.errors}", r2.ok)
            assertArrayEquals(big, File(dst, "GTA/radio.rpf").readBytes())
            assertEquals("fin", File(dst, "GTA/z.txt").readText())
            assertEquals(2, File(dst, "GTA").list()!!.size)
            assertFalse(File(src, "GTA").exists())
            if (rest && rename) assertTrue(s.commandLog.toString(), s.commandLog.any { it.startsWith("REST ${16 shl 20}") })
        }
    }

    @Test
    fun lasCapturasDeFtp360PasanConLaVerificacionPrendida() {
        val foto = Random(4).nextBytes(180_000)
        File(src, "captura.jpg").writeBytes(foto)
        val s = FakeFtpServer(src).also { it.start(); server = it }
        // FTP 360 anuncia un tamaño aproximado: la foto no existe hasta que se pide.
        s.announced["captura.jpg"] = 345_600
        val from = ftp(s)
        val shown = from.list("/").first { it.name == "captura.jpg" }
        assertEquals(345_600, shown.size)
        val r = FileOperations({ }, { false }, true).copy(from, listOf(shown), local(dst), dst.absolutePath, false)
        assertTrue(r.errors.toString(), r.ok)
        assertArrayEquals(foto, File(dst, "captura.jpg").readBytes())
    }

    /** Un disco que guarda despacio: anota qué se guardó y cuánto se llevaba copiado en ese momento. */
    private class SlowDisk(root: File, val pause: Long, val breaks: Boolean = false) : LocalSource("lento", "Disco", root.absolutePath) {
        val settled = java.util.Collections.synchronizedList(ArrayList<String>())
        @Volatile var rest = 0
        override fun settle(path: String) {
            Thread.sleep(pause)
            if (breaks) throw java.io.IOException("se soltó el cable")
            settled.add(nameOfPath(path))
        }
        override fun settleRest() { rest++ }
        private fun nameOfPath(p: String) = p.substringAfterLast('/')
    }

    private fun bigGame() = (0 until 6).map { i -> File(src, "Data000$i").apply { writeBytes(Random(i).nextBytes(1_500_000)) } } +
        File(src, "chiquito.txt").apply { writeText("hola") }

    @Test
    fun copiaSinPausasYEsperaAlFinal() {
        val files = bigGame()
        val to = SlowDisk(dst, 300)
        val seen = java.util.Collections.synchronizedList(ArrayList<Pair<String, Long>>())
        val t0 = System.currentTimeMillis()
        val j = begin(files.map(::item), dst.path, false)
        val r = FileOperations({ seen.add(it.action to System.currentTimeMillis() - t0) }, { false }, false)
            .copy(local(src), j.job.items, to, dst.path, false, Conflict.KEEP_BOTH, j)
        assertTrue(r.errors.toString(), r.ok)
        assertTrue(r.detail, "Ya quedó guardado en el disco" in r.detail)
        val firstWait = seen.first { it.first == "Guardando en el disco" }.second
        assertTrue("la copia no espera al disco: $firstWait ms", firstWait < 1200)            // guardar los 6 toma 1800 ms
        assertTrue("al final sí espera", System.currentTimeMillis() - t0 >= 1800)
        assertEquals(files.take(6).map { it.name }, to.settled.toList())
        assertEquals(1, to.rest)
        for (f in files) { assertArrayEquals(f.readBytes(), File(dst, f.name).readBytes()); assertTrue(j.isDone("${dst.path}/${f.name}")) }
        assertTrue(j.halves.isEmpty())
    }

    @Test
    fun siElDiscoFallaGuardandoNoDiceQueQuedoBien() {
        val files = bigGame()
        val j = begin(files.map(::item), dst.path, false)
        val r = run(local(src), SlowDisk(dst, 0, breaks = true), j, false)
        assertTrue(r.unfinished && r.errors.size == 6 && "Ya quedó" !in r.detail)
        assertFalse(j.isDone("${dst.path}/Data0000"))
    }

    @Test
    fun cancelarLaEsperaDejaLoCopiado() {
        val files = bigGame()
        var stop = false
        val j = begin(files.map(::item), dst.path, false)
        val r = FileOperations({ if (it.action == "Guardando en el disco") stop = true }, { stop }, false)
            .copy(local(src), j.job.items, SlowDisk(dst, 500), dst.path, false, Conflict.KEEP_BOTH, j)
        assertTrue(r.detail, "no lo desconectes todavía" in r.detail)
        for (f in files) assertArrayEquals(f.readBytes(), File(dst, f.name).readBytes())
    }

    @Test
    fun loQueElDiscoNoAlcanzoAGuardarSeNotaAlSeguir() {
        // Uno pasó entero y otro iba por la mitad cuando se fue la luz: los dos quedaron del tamaño bueno, pero con ceros.
        val a = File(src, "a.bin").apply { writeBytes(Random(1).nextBytes(200_000)) }
        val b = File(src, "b.bin").apply { writeBytes(Random(2).nextBytes(200_000)) }
        val c = File(src, "c.bin").apply { writeBytes(Random(3).nextBytes(200_000)) }
        fun crc(d: ByteArray, n: Int) = CRC32().apply { update(d, 0, n) }.value
        val j = begin(listOf(a, b, c).map(::item), dst.path, false)
        for (f in listOf(a, b, c)) j.setTarget(f.path, f.name)
        for (f in listOf(a, c)) j.start("${dst.path}/${f.name}", "${dst.path}/${f.name}$PARTIAL_SUFFIX", f.length(), f.lastModified())
        File(dst, "a.bin").writeBytes(a.readBytes().also { it.fill(0, 150_000, 160_000) })
        File(dst, "c.bin").writeBytes(c.readBytes())
        val d = b.readBytes()
        j.start("${dst.path}/b.bin", "${dst.path}/b.bin$PARTIAL_SUFFIX", b.length(), b.lastModified())
        j.point(50_000, crc(d, 50_000)); j.point(100_000, crc(d, 100_000)); j.point(150_000, crc(d, 150_000))
        File(dst, "b.bin$PARTIAL_SUFFIX").writeBytes(d.copyOf(150_000).also { it.fill(0, 120_000, 130_000) })
        j.close()
        val to = Frail(dst, -1)
        val r = run(local(src), to, CopyJournal.open(log)!!, false)
        assertTrue(r.errors.toString(), r.ok)
        for (f in listOf(a, b, c)) assertArrayEquals(f.name, f.readBytes(), File(dst, f.name).readBytes())
        assertEquals(setOf("a.bin", "b.bin", "c.bin"), dst.list()!!.toSet())
        assertEquals("el bueno no se repite y b sigue desde 100.000", 200_000L + 100_000L, to.written)
    }
}
