package com.bdfiles

import com.bdfiles.core.Languages
import com.bdfiles.core.SyntaxHighlighter
import com.bdfiles.core.TextFiles
import com.bdfiles.core.Tok
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorCoreTest {
    private fun toks(code: String, ext: String) =
        SyntaxHighlighter.highlight(code, Languages.forExtension(ext)!!).map { code.substring(it.start, it.end) to it.tok }

    @Test
    fun javaColoreaPalabrasCadenasComentariosNumerosYAnotaciones() {
        val t = toks("@Override\npublic int x = 42; // hola\nString s = \"a\\\"b\"; /* c */", "java")
        assertTrue("@Override" to Tok.ANNOTATION in t)
        assertTrue("public" to Tok.KEYWORD in t)
        assertTrue("int" to Tok.KEYWORD in t)
        assertTrue("42" to Tok.NUMBER in t)
        assertTrue("// hola" to Tok.COMMENT in t)
        assertTrue("String" to Tok.TYPE in t)
        assertTrue("\"a\\\"b\"" to Tok.STRING in t)
        assertTrue("/* c */" to Tok.COMMENT in t)
    }

    @Test
    fun noPintaPalabrasClaveDentroDeCadenasNiComentarios() {
        val t = toks("// if for\nval s = \"class\"", "kt")
        assertEquals(listOf("// if for" to Tok.COMMENT, "val" to Tok.KEYWORD, "\"class\"" to Tok.STRING), t)
    }

    @Test
    fun pythonTripleComillasYAlmohadilla() {
        val t = toks("def f():\n    \"\"\"doc\n    mas\"\"\"  # fin\n    return None", "py")
        assertTrue("def" to Tok.KEYWORD in t)
        assertTrue("\"\"\"doc\n    mas\"\"\"" to Tok.STRING in t)
        assertTrue("# fin" to Tok.COMMENT in t)
        assertTrue("None" to Tok.KEYWORD in t)
    }

    @Test
    fun xmlEtiquetasAtributosYComentarios() {
        val t = toks("<!-- c --><item name=\"Adder\" id='3'>x</item>", "meta")
        assertTrue("<!-- c -->" to Tok.COMMENT in t)
        assertTrue("<item" to Tok.TAG in t)
        assertTrue("name" to Tok.ATTR in t)
        assertTrue("\"Adder\"" to Tok.STRING in t)
        assertTrue("</item" to Tok.TAG in t)
    }

    @Test
    fun jsonDistingueClavesDeValores() {
        val t = toks("{\"a\": \"b\", \"n\": 1.5e3, \"ok\": true}", "json")
        assertTrue("\"a\"" to Tok.ATTR in t)
        assertTrue("\"b\"" to Tok.STRING in t)
        assertTrue("1.5e3" to Tok.NUMBER in t)
        assertTrue("true" to Tok.KEYWORD in t)
    }

    @Test
    fun sqlIgnoraMayusculas() {
        val t = toks("SELECT * FROM t -- fin", "sql")
        assertTrue("SELECT" to Tok.KEYWORD in t)
        assertTrue("FROM" to Tok.KEYWORD in t)
        assertTrue("-- fin" to Tok.COMMENT in t)
    }

    @Test
    fun unArchivoGrandeSeColoreaRapido() {
        val big = "int x = 1; // c\n".repeat(60_000)
        val t0 = System.nanoTime()
        val spans = SyntaxHighlighter.highlight(big, Languages.forExtension("c")!!)
        val ms = (System.nanoTime() - t0) / 1_000_000
        assertTrue(spans.size > 100_000)
        assertTrue("tardó $ms ms", ms < 2000)
    }

    @Test
    fun cadenaSinCerrarNoSeComeElResto() {
        val t = toks("a = \"abc\nb = 2", "py")
        assertTrue("2" to Tok.NUMBER in t)
    }

    @Test
    fun conoceLasExtensiones() {
        for (e in listOf("java", "kt", "txt", "json", "xml", "meta", "py", "js", "cpp", "yml", "ini", "sql", "sh"))
            assertNotNull(e, Languages.forExtension(e))
        assertFalse("png" in Languages.textExtensions)
        assertFalse("rpf" in Languages.textExtensions)
    }

    @Test
    fun utf8ConAcentosYCrlfSeGuardaIgual() {
        val bytes = "línea 1\r\nñandú\r\n".toByteArray(Charsets.UTF_8)
        val d = TextFiles.decode(bytes)
        assertEquals("línea 1\nñandú\n", d.text)
        assertTrue(d.crlf)
        assertEquals("UTF-8", d.charsetName)
        assertArrayEquals(bytes, TextFiles.encode(d.text, d))
    }

    @Test
    fun conservaElBomDeUtf8() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "hola\n".toByteArray()
        val d = TextFiles.decode(bytes)
        assertTrue(d.bom)
        assertEquals("hola\n", d.text)
        assertArrayEquals(bytes, TextFiles.encode(d.text, d))
    }

    @Test
    fun detectaLatin1CuandoNoEsUtf8() {
        val bytes = byteArrayOf('c'.code.toByte(), 'a'.code.toByte(), 'f'.code.toByte(), 0xE9.toByte(), '\n'.code.toByte())
        val d = TextFiles.decode(bytes)
        assertEquals("café\n", d.text)
        assertEquals("Windows-1252", d.charsetName)
        assertArrayEquals(bytes, TextFiles.encode(d.text, d))
    }

    @Test
    fun utf16ConBom() {
        val bytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + "ab\n".toByteArray(Charsets.UTF_16LE)
        val d = TextFiles.decode(bytes)
        assertEquals("ab\n", d.text)
        assertArrayEquals(bytes, TextFiles.encode(d.text, d))
    }

    @Test
    fun distingueTextoDeBinario() {
        assertTrue(TextFiles.looksText("hola mundo\n".toByteArray()))
        assertFalse(TextFiles.looksText(byteArrayOf(0, 1, 2, 3, 0, 0)))
    }
}

class BackgroundTextTest {
    @org.junit.Test
    fun describeUnaCopiaEnMarcha() {
        val p = com.bdfiles.core.OpProgress(
            action = "Copiando", currentName = "partida.sav", doneBytes = 50, totalBytes = 200,
            doneFiles = 2, totalFiles = 10, bytesPerSecond = 3.0 * 1024 * 1024, remainingSeconds = 130, fraction = 0.25f,
        )
        val t = com.bdfiles.core.BackgroundText.describe(p)
        org.junit.Assert.assertEquals("Copiando · partida.sav", t.title)
        org.junit.Assert.assertTrue(t.text, t.text.startsWith("25 %"))
        org.junit.Assert.assertTrue(t.text, t.text.contains("2 de 10 archivos"))
        org.junit.Assert.assertTrue(t.text, t.text.contains("faltan 2 min"))
        org.junit.Assert.assertEquals(0.25f, t.fraction!!, 0.001f)
    }

    @org.junit.Test
    fun sinPorcentajeCuandoNoSePuedeCalcular() {
        val t = com.bdfiles.core.BackgroundText.describe(com.bdfiles.core.OpProgress("Comprobando", "x", indeterminate = true))
        org.junit.Assert.assertNull(t.fraction)
        org.junit.Assert.assertEquals("En marcha…", t.text)
    }
}
