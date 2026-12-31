package com.libertyv.core.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Un flujo XMA2 dentro de un contenedor RIFF (.xma), que entienden FFmpeg, vgmstream y similares. */
object XmaRiff {
    fun wrap(x: XmaStream): ByteArray {
        val samples = x.frames * 512
        val blocks = x.data.size / 2048
        val extra = ByteBuffer.allocate(34).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(1)          // NumStreams
            putInt(1)            // ChannelMask (mono)
            putInt(samples)      // SamplesEncoded
            putInt(2048)         // BytesPerBlock
            putInt(0)            // PlayBegin
            putInt(samples)      // PlayLength
            putInt(0); putInt(0) // LoopBegin, LoopLength
            put(0)               // LoopCount
            put(4)               // EncoderVersion
            putShort(blocks.toShort())
        }.array()
        val fmt = ByteBuffer.allocate(18 + 34).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(0x166.toShort()); putShort(1); putInt(x.sampleRate); putInt(x.sampleRate * 2)
            putShort(2); putShort(16); putShort(34)
            put(extra)
        }.array()
        val bodySize = 4 + 8 + fmt.size + 8 + x.data.size
        val out = ByteBuffer.allocate(8 + bodySize).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray()); out.putInt(bodySize); out.put("WAVE".toByteArray())
        out.put("fmt ".toByteArray()); out.putInt(fmt.size); out.put(fmt)
        out.put("data".toByteArray()); out.putInt(x.data.size); out.put(x.data)
        return out.array()
    }

    /**
     * Lee un .xma (RIFF con formato XMA2, 0x166) y devuelve su flujo. Solo mono: es lo que lleva cada pista de un AWC.
     * Sirve para los .xma que crea LibertyV y los de herramientas que usan el mismo formato (FFmpeg, vgmstream…).
     */
    fun read(bytes: ByteArray): XmaStream {
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(bytes.size >= 12 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "RIFF" && String(bytes, 8, 4, Charsets.ISO_8859_1) == "WAVE") {
            "No es un archivo .xma (falta la cabecera RIFF/WAVE)"
        }
        var p = 12
        var rate = -1
        var channels = -1
        var streams = 1
        var data: ByteArray? = null
        while (p + 8 <= bytes.size) {
            val id = String(bytes, p, 4, Charsets.ISO_8859_1)
            val size = b.getInt(p + 4)
            val body = p + 8
            if (size < 0 || body + size > bytes.size) break
            when (id) {
                "fmt " -> {
                    val tag = b.getShort(body).toInt() and 0xFFFF
                    require(tag == 0x166) { "El archivo no es XMA2 (formato 0x${tag.toString(16)}). Conviértelo primero con «Convertir» de LibertyV." }
                    channels = b.getShort(body + 2).toInt()
                    rate = b.getInt(body + 4)
                    if (size >= 20) streams = b.getShort(body + 18).toInt()
                }
                "data" -> data = bytes.copyOfRange(body, body + size)
            }
            p = body + size + (size and 1)
        }
        require(rate > 0 && data != null) { "El .xma no tiene formato o datos" }
        require(channels == 1 && streams == 1) { "El .xma es estéreo o multicanal: cada pista de un AWC tiene que ser mono" }
        require(data.size % 2048 == 0) { "El audio XMA está cortado (no son paquetes completos de 2048 bytes)" }
        val frames = XmaTools.frameCount(data)
        require(frames > 0) { "El .xma no tiene audio" }
        return XmaStream(data, frames, rate, data.size * 8.0 / (frames * 512.0 / rate) / 1000)
    }
}
