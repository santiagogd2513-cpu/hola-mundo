package com.bdcaptura

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.view.Surface
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Donde se escribe un video: MediaMuxer en el celular, una de mentiras en las pruebas */
interface Caja {
    fun pista(f: MediaFormat): Int
    fun empieza()
    fun mete(pista: Int, d: ByteBuffer, i: MediaCodec.BufferInfo)
    fun cierra()
}

/** Acomoda imagen y sonido en el archivo: espera a que estén los dos, los pone a la misma hora y sigue en otro archivo antes de los 4 GB */
class Cinta(conSonido: Boolean, private val nueva: () -> Caja, private val lista: (bien: Boolean) -> Unit, private val tope: Long = 3_600_000_000L) {
    private class Pedazo(val d: ByteBuffer, val i: MediaCodec.BufferInfo, val video: Boolean)
    private var caja: Caja? = null
    private var pista = -1
    private var pistaS = -1
    private var formato: MediaFormat? = null
    private var formatoS: MediaFormat? = null
    private var sinSonido = !conSonido
    private var base = -1L
    private val esperan = ArrayList<Pedazo>()
    private var ultimoV = -1L
    private var ultimoS = -1L
    private var enEste = 0L
    var anda = false; private set
    @Volatile var escritos = 0L; private set

    @Synchronized fun formatoVideo(f: MediaFormat) { formato = f; arranca() }
    @Synchronized fun formatoSonido(f: MediaFormat) { formatoS = f; arranca() }

    /** El sonido no arrancó: se graba sin él antes que perder el video */
    @Synchronized fun noEsperes() { if (!anda && formatoS == null) { sinSonido = true; arranca() } }

    @Synchronized fun acaba() { noEsperes(); cierraCaja() }

    private fun arranca() {
        if (formato == null || anda || (!sinSonido && formatoS == null)) return
        abreCaja()
        anda = true
        val van = esperan.sortedBy { it.i.presentationTimeUs }
        esperan.clear()
        // la primera imagen manda la hora: el sonido de antes no se necesita
        val primera = van.firstOrNull { it.video && it.i.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME != 0 } ?: return
        van.filter { it.i.presentationTimeUs >= primera.i.presentationTimeUs && it !== primera }.let { listOf(primera) + it }.forEach { pon(it.d, it.i, it.video) }
    }

    private fun abreCaja() {
        val m = nueva()
        caja = m
        pista = m.pista(formato!!)
        pistaS = if (sinSonido) -1 else m.pista(formatoS!!)
        m.empieza()
        base = -1
        ultimoV = -1
        ultimoS = -1
        enEste = 0
    }

    private fun cierraCaja() {
        val m = caja ?: return
        caja = null
        var bien = false
        try { m.cierra(); bien = true } finally { lista(bien) }
    }

    @Synchronized fun escribe(d: ByteBuffer, i: MediaCodec.BufferInfo, esVideo: Boolean) {
        if (anda) return pon(d, i, esVideo)
        if (esperan.size > 600) return
        val c = ByteBuffer.allocateDirect(i.size)
        d.position(i.offset).limit(i.offset + i.size)
        c.put(d).flip()
        esperan += Pedazo(c, MediaCodec.BufferInfo().apply { set(0, i.size, i.presentationTimeUs, i.flags) }, esVideo)
    }

    private fun pon(d: ByteBuffer, i: MediaCodec.BufferInfo, esVideo: Boolean) {
        val clave = esVideo && i.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME != 0
        if (clave && enEste > tope) { cierraCaja(); abreCaja() }
        if (base < 0) { if (!clave) return; base = i.presentationTimeUs }          // el archivo empieza en una imagen completa
        var t = i.presentationTimeUs - base
        if (t < 0 || (!esVideo && pistaS < 0)) return
        if (esVideo) { if (t <= ultimoV) t = ultimoV + 1; ultimoV = t } else { if (t <= ultimoS) t = ultimoS + 1; ultimoS = t }
        val x = MediaCodec.BufferInfo().apply { set(i.offset, i.size, t, i.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME) }
        caja?.mete(if (esVideo) pista else pistaS, d, x)
        enEste += i.size
        escritos += i.size
    }
}

/**
 * Comprime lo que va llegando y lo escribe en un MP4. El video entra solo por [superficie], que la pinta la parte en C con la hora de cada cuadro;
 * el sonido se pide con [oye] (cuadros de sonido, dos lados de 16 bits; la hora en nanosegundos queda en t[0]).
 */
class Grabadora(
    private val ancho: Int,
    private val alto: Int,
    private val fps: Int,
    private val hz: Int,
    private val conSonido: Boolean,
    private val oye: (ByteBuffer, Int, LongArray) -> Int,
    private val cinta: Cinta,
    private val fallo: (Throwable) -> Unit,
) {
    private val video: MediaCodec
    private val sonido: MediaCodec?
    val superficie: Surface

    @Volatile private var fin = false
    @Volatile private var murio = false
    val escritos get() = cinta.escritos
    private val hilos = ArrayList<Thread>()

    init {
        val f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, ancho, alto).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, tasa(ancho, alto, fps))
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            setInteger(MediaFormat.KEY_PRIORITY, 0)
            setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
        }
        video = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var s: MediaCodec? = null
        try {
            video.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            superficie = video.createInputSurface()
            if (conSonido) {
                val a = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, hz, 2).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
                    setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
                }
                s = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                s.configure(a, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                s.start()
            }
            video.start()
        } catch (e: Throwable) {
            video.release()
            s?.release()
            throw e
        }
        sonido = s
    }

    fun empieza() {
        hilos += Thread({ cuida { sacaVideo() } }, "video")
        if (sonido != null) hilos += Thread({ cuida { sacaSonido(sonido) } }, "sonido")
        hilos.forEach { it.start() }
    }

    /** Termina el archivo. Antes hay que quitarle [superficie] a la parte en C. Devuelve si quedó algo guardado. */
    fun para(): Boolean {
        fin = true
        if (!murio) runCatching { video.signalEndOfInputStream() }
        hilos.forEach { it.join(4000) }
        runCatching { video.stop() }
        video.release()
        runCatching { sonido?.stop() }
        sonido?.release()
        superficie.release()
        cinta.acaba()
        return escritos > 0
    }

    private fun cuida(que: () -> Unit) {
        try { que() } catch (e: Throwable) { if (!murio) { murio = true; if (!fin) fallo(e) } }
    }

    private fun sacaVideo() {
        val i = MediaCodec.BufferInfo()
        val desde = System.nanoTime()
        while (!murio) {
            val k = video.dequeueOutputBuffer(i, 20_000)
            if (k == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) cinta.formatoVideo(video.outputFormat)
            else if (k >= 0) {
                if (i.size > 0 && i.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) cinta.escribe(video.getOutputBuffer(k)!!, i, true)
                video.releaseOutputBuffer(k, false)
                if (i.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
            }
            if (!cinta.anda && System.nanoTime() - desde > 2_000_000_000L) cinta.noEsperes()
            if (fin && k == MediaCodec.INFO_TRY_AGAIN_LATER && System.nanoTime() - finDesde() > 2_000_000_000L) return
        }
    }

    private var t0Fin = 0L
    private fun finDesde(): Long { if (t0Fin == 0L) t0Fin = System.nanoTime(); return t0Fin }

    private fun sacaSonido(c: MediaCodec) {
        val pcm = ByteBuffer.allocateDirect(1024 * 4).order(ByteOrder.nativeOrder())
        val t = LongArray(1)
        val i = MediaCodec.BufferInfo()
        while (!murio && !fin) {
            val n = oye(pcm, 1024, t)
            if (n > 0) {
                val k = c.dequeueInputBuffer(100_000)
                if (k >= 0) {
                    pcm.position(0).limit(n * 4)
                    c.getInputBuffer(k)!!.apply { clear(); put(pcm) }
                    pcm.clear()
                    c.queueInputBuffer(k, 0, n * 4, t[0] / 1000, 0)
                }
            } else Thread.sleep(8)
            while (true) {
                val k = c.dequeueOutputBuffer(i, 0)
                if (k == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) cinta.formatoSonido(c.outputFormat)
                else if (k >= 0) {
                    if (i.size > 0 && i.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) cinta.escribe(c.getOutputBuffer(k)!!, i, false)
                    c.releaseOutputBuffer(k, false)
                } else break
            }
        }
    }

    companion object {
        fun tasa(w: Int, h: Int, fps: Int) = (w.toLong() * h * fps.coerceIn(24, 60) * 22 / 100).coerceIn(4_000_000, 24_000_000).toInt()
    }
}
