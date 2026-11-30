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
}
