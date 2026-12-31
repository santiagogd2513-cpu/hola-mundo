package com.libertyv.app.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.libertyv.app.UserMessage
import com.libertyv.core.audio.PcmAudio
import com.libertyv.core.audio.PcmShorts
import com.libertyv.core.audio.PcmTools
import com.libertyv.core.audio.WavReader
import java.io.IOException
import java.nio.ByteOrder

/** Lee un archivo de audio cualquiera (WAV, MP3, M4A, OGG, FLAC…): en mono o con sus canales. */
object AudioFileDecoder {
    fun decode(context: Context, uri: Uri, check: () -> Unit): PcmAudio {
        val head = ByteArray(12)
        val read = context.contentResolver.openInputStream(uri)?.use { it.read(head) } ?: throw IOException("No se pudo leer el archivo")
        if (read == 12 && WavReader.isWav(head)) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                return WavReader.read(bytes)
            } catch (_: WavReader.NotWav) {
                // WAV con un formato raro: se prueba con el decodificador de Android
            }
        }
        val s = decodeWithAndroid(context, uri, check)
        return PcmAudio(s.sampleRate, PcmTools.toMono(DoubleArray(s.frames * s.channels) { s.data[it] / 32768.0 }, s.channels))
    }

    /** Con los canales por separado (canciones en estéreo) y sin pasar a coma flotante, que ocuparía cuatro veces más. */
    fun decodeChannels(context: Context, uri: Uri, check: () -> Unit): PcmShorts {
        val head = ByteArray(12)
        val read = context.contentResolver.openInputStream(uri)?.use { it.read(head) } ?: throw IOException("No se pudo leer el archivo")
        if (read == 12 && WavReader.isWav(head)) {
            try {
                return WavReader.readShorts(context.contentResolver.openInputStream(uri)!!.use { it.readBytes() })
            } catch (_: WavReader.NotWav) {
                // WAV con un formato raro: se prueba con el decodificador de Android
            }
        }
        return decodeWithAndroid(context, uri, check)
    }

    private fun decodeWithAndroid(context: Context, uri: Uri, check: () -> Unit): PcmShorts {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(context, uri, null)
            var track = -1
            for (i in 0 until ex.trackCount) {
                if (ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) { track = i; break }
            }
            if (track < 0) throw UserMessage("Ese archivo no tiene audio que Android pueda leer.")
            ex.selectTrack(track)
            val fmt = ex.getTrackFormat(track)
            val mime = fmt.getString(MediaFormat.KEY_MIME)!!
            var rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val codec = MediaCodec.createDecoderByType(mime)
            try {
                codec.configure(fmt, null, null, 0)
                codec.start()
                val info = MediaCodec.BufferInfo()
                var pcm = ShortArray(1 shl 20)
                var n = 0
                var inputDone = false
                var outputDone = false
                while (!outputDone) {
                    check()
                    if (!inputDone) {
                        val ii = codec.dequeueInputBuffer(10_000)
                        if (ii >= 0) {
                            val buf = codec.getInputBuffer(ii)!!
                            val size = ex.readSampleData(buf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(ii, 0, size, ex.sampleTime, 0)
                                ex.advance()
                            }
                        }
                    }
                    val oi = codec.dequeueOutputBuffer(info, 10_000)
                    if (oi >= 0) {
                        val ob = codec.getOutputBuffer(oi)!!
                        ob.position(info.offset)
                        ob.limit(info.offset + info.size)
                        val sb = ob.order(ByteOrder.nativeOrder()).asShortBuffer()
                        val count = sb.remaining()
                        if (n + count > pcm.size) pcm = pcm.copyOf(maxOf(pcm.size * 2, n + count))
                        sb.get(pcm, n, count)
                        n += count
                        codec.releaseOutputBuffer(oi, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    } else if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val nf = codec.outputFormat
                        rate = nf.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = nf.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                }
                return PcmShorts(rate, channels, pcm, n)
            } finally {
                runCatching { codec.stop() }
                codec.release()
            }
        } finally {
            ex.release()
        }
    }
}
