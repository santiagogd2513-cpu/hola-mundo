package com.bdfiles.core

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/** Un archivo de texto ya leído: el texto con saltos "\n" y cómo hay que volver a guardarlo para no estropear nada. */
class DecodedText(
    val text: String,
    val charsetName: String,
    val bom: Boolean,
    val crlf: Boolean,
) {
    val description: String
        get() = charsetName + (if (bom) " con BOM" else "") + " · " + (if (crlf) "Windows (CRLF)" else "Linux (LF)")
}

object TextFiles {
    /** Peso máximo que se edita (más allá, el editor sería lento). */
    const val MAX_EDIT_BYTES = 1_500_000

    fun looksText(b: ByteArray, len: Int = b.size): Boolean {
        val n = minOf(len, 4096)
        if (n == 0) return true
        var bad = 0
        for (i in 0 until n) {
            val c = b[i].toInt() and 0xFF
            if (c == 0) return false
            if (c < 9 || (c in 14..31)) bad++
        }
        return bad * 20 < n
    }

    fun decode(b: ByteArray): DecodedText {
        var bom = false
        var charset: Charset
        var name: String
        var off = 0
        when {
            b.size >= 3 && b[0] == 0xEF.toByte() && b[1] == 0xBB.toByte() && b[2] == 0xBF.toByte() -> {
                bom = true; off = 3; name = "UTF-8"; charset = Charsets.UTF_8
            }
            b.size >= 2 && b[0] == 0xFF.toByte() && b[1] == 0xFE.toByte() -> {
                bom = true; off = 2; name = "UTF-16LE"; charset = Charsets.UTF_16LE
            }
            b.size >= 2 && b[0] == 0xFE.toByte() && b[1] == 0xFF.toByte() -> {
                bom = true; off = 2; name = "UTF-16BE"; charset = Charsets.UTF_16BE
            }
            else -> {
                val strict = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                try {
                    strict.decode(ByteBuffer.wrap(b)); name = "UTF-8"; charset = Charsets.UTF_8
                } catch (e: CharacterCodingException) {
                    name = "Windows-1252"; charset = Charset.forName("windows-1252")
                }
            }
        }
        val raw = String(b, off, b.size - off, charset)
        val crlfCount = Regex("\r\n").findAll(raw).count()
        val lfCount = raw.count { it == '\n' }
        val crlf = crlfCount > 0 && crlfCount * 2 >= lfCount
        val text = raw.replace("\r\n", "\n").replace('\r', '\n')
        return DecodedText(text, name, bom, crlf)
    }

    fun encode(text: String, like: DecodedText): ByteArray {
        val s = if (like.crlf) text.replace("\n", "\r\n") else text
        val charset = Charset.forName(like.charsetName)
        val body = s.toByteArray(charset)
        if (!like.bom) return body
        val bomBytes = when (like.charsetName) {
            "UTF-8" -> byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
            "UTF-16LE" -> byteArrayOf(0xFF.toByte(), 0xFE.toByte())
            "UTF-16BE" -> byteArrayOf(0xFE.toByte(), 0xFF.toByte())
            else -> ByteArray(0)
        }
        return bomBytes + body
    }
}
