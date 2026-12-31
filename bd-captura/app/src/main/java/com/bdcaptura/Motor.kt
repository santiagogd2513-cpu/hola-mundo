package com.bdcaptura

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaCodec
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.StatFs
import android.provider.MediaStore
import android.view.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import java.io.File
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Paso { PERMISOS, CONECTA, PIDE_USB, ABRIENDO, VIENDO, SIN_IMAGEN, OTRA_COSA, FALLO }

/** Todo lo que pasa por detrás de la pantalla: encontrar la capturadora, abrirla, grabar y contar cómo va. */
class Motor(private val c: Context, private val puente: Puente = Nativo) {
    private val usb = c.getSystemService(Context.USB_SERVICE) as UsbManager
    private val mano = Handler(Looper.getMainLooper())
    private val hilo = HandlerThread("captura").apply { start() }
    private val atras = Handler(hilo.looper)
    private val guardado = c.getSharedPreferences("bd", Context.MODE_PRIVATE)

    // ---- lo que mira la pantalla
    var paso by mutableStateOf(Paso.CONECTA); private set
    var modos by mutableStateOf(emptyList<Modo>()); private set
    var puesto by mutableStateOf<Modo?>(null); private set
    var automatico by mutableStateOf(true); private set
    var fps by mutableIntStateOf(0); private set
    var demora by mutableIntStateOf(0); private set
    var hayRotos by mutableStateOf(false); private set
    var sonido by mutableIntStateOf(Estado.S_NADA); private set
    var suena by mutableStateOf(false); private set
    var grabando by mutableStateOf(false); private set
    var guardando by mutableStateOf(false); private set
    var tiempo by mutableLongStateOf(0L); private set
    var aviso by mutableStateOf<String?>(null); private set
    var llena by mutableStateOf(guardado.getBoolean("llena", false)); private set
    var comoLlega by mutableStateOf(guardado.getBoolean("comoLlega", false)); private set
    var negros by mutableStateOf(guardado.getBoolean("negros", false)); private set
    var volumen by mutableIntStateOf(guardado.getInt("volumen", 100)); private set

    // ---- lo de adentro. h y conexion solo se tocan con el candado
    private val LISTO = 9999
    private val candado = Any()
    private var h = 0L
    private var conexion: UsbDeviceConnection? = null
    private var aparato: UsbDevice? = null
    private var pantalla: Surface? = null
    private var visible = false
    private var pidiendo: String? = null
    private var negado: String? = null
    private var grabadora: Grabadora? = null
    private var empezo = 0L
    private var caido = false
    private val diario = File(c.filesDir, "bitacora.txt")
    /** Queda guardada: así el informe cuenta lo que pasó aunque la app se haya cerrado */
    val bitacora = ArrayDeque<String>().apply { runCatching { if (diario.exists()) addAll(diario.readLines().takeLast(300)) } }
    private var sinElla = 0L
    private var ultimaBusca = 0L
    private val e = Estado()
    private var antes = LongArray(Estado.CUANTOS)
    private var antesT = 0L
    private var viendoDesde = 0L
    private var pasoSonido = 0          // 0: por revisar; de 1 a 32: buscándolo por Android; LISTO: ya quedó
    private var ultimaClase = -1

    private val oidos = object : BroadcastReceiver() {
        override fun onReceive(x: Context, i: Intent) {
            when (i.action) {
                PERMISO -> {
                    val d = de(i) ?: aparato
                    pidiendo = null
                    if (d != null && !usb.hasPermission(d)) { negado = d.deviceName; anota("Android no prestó la capturadora"); paso = Paso.PIDE_USB } else busca()
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> { anota("se conectó algo por USB"); busca() }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> if (de(i)?.deviceName == aparato?.deviceName) { anota("Android avisa que se desconectó"); seFue() }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun de(i: Intent): UsbDevice? = i.getParcelableExtra(UsbManager.EXTRA_DEVICE)

    fun anota(t: String) = synchronized(bitacora) {
        val l = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date()) + "  " + t
        bitacora += l
        while (bitacora.size > 300) bitacora.removeFirst()
        runCatching { if (diario.length() > 60_000) diario.writeText(bitacora.joinToString("\n", postfix = "\n")) else diario.appendText(l + "\n") }
        Unit
    }

    fun di(t: String) { aviso = t; mano.removeCallbacks(borraAviso); mano.postDelayed(borraAviso, 4500) }
    private val borraAviso = Runnable { aviso = null }

    fun faltan(): Array<String> = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        .filter { ContextCompat.checkSelfPermission(c, it) != PackageManager.PERMISSION_GRANTED }.toTypedArray()

    // ---------------------------------------------------------------- vida de la pantalla

    fun empieza() {
        if (visible) return
        visible = true
        pidiendo = null
        anota("— abre la app ${BuildConfig.VERSION_NAME} —")
        ContextCompat.registerReceiver(c, oidos, IntentFilter().apply {
            addAction(PERMISO)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        busca()
        mano.post(mira)
    }

    /** Al salir de la app se guarda lo grabado y se suelta la capturadora */
    fun para() {
        if (!visible) return
        visible = false
        mano.removeCallbacks(mira)
        runCatching { c.unregisterReceiver(oidos) }
        if (h != 0L) anota("sale de la app. " + resumen())
        sinElla = 0
        suelta(false)
    }

    fun superficie(s: Surface?) = synchronized(candado) {
        pantalla = s
        if (h != 0L) puente.pantalla(h, s)
    }

    // ---------------------------------------------------------------- encontrarla y abrirla

    private fun esDeVideo(d: UsbDevice) = (0 until d.interfaceCount).any { d.getInterface(it).interfaceClass == UsbConstants.USB_CLASS_VIDEO }

    fun busca() {
        if (!visible || h != 0L || paso == Paso.ABRIENDO && caido) return
        val todos = usb.deviceList.values.toList()
        val d = todos.firstOrNull { esDeVideo(it) }
        aparato = d
        if (d == null) {
            // algo hay conectado, pero no dice que sea de video (ni disco, ni teclado, ni concentrador)
            val raro = todos.firstOrNull { x -> x.deviceClass != UsbConstants.USB_CLASS_HUB && (0 until x.interfaceCount).any { x.getInterface(it).interfaceClass == UsbConstants.USB_CLASS_VENDOR_SPEC } }
            if (raro != null && ultimaClase != raro.productId) { ultimaClase = raro.productId; anota("hay un aparato que no es de video normal: ${nombre(raro)}") }
            paso = if (faltan().isNotEmpty()) Paso.PERMISOS else if (raro != null) Paso.OTRA_COSA else Paso.CONECTA
            return
        }
        if (faltan().isNotEmpty()) { paso = Paso.PERMISOS; return }
        if (!usb.hasPermission(d)) {
            paso = Paso.PIDE_USB
            if (negado != d.deviceName) pideUsb()
            return
        }
        abre(d)
    }

    fun pideUsb() {
        val d = aparato ?: return
        if (pidiendo == d.deviceName) return
        pidiendo = d.deviceName
        negado = null
        val i = Intent(PERMISO).setPackage(c.packageName)
        val f = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        usb.requestPermission(d, PendingIntent.getBroadcast(c, 1, i, f))
    }

    private fun nombre(d: UsbDevice) = "%04x:%04x".format(d.vendorId, d.productId)
    private fun recordado(d: UsbDevice) = guardado.getString("modo-" + nombre(d), null)

    private fun abre(d: UsbDevice) {
        paso = Paso.ABRIENDO
        val con = runCatching { usb.openDevice(d) }.getOrNull()
        if (con == null) { if (noAbrio != d.deviceName) { noAbrio = d.deviceName; anota("no se pudo abrir ${nombre(d)}") }; paso = Paso.FALLO; return }
        noAbrio = null
        val x = con.rawDescriptors ?: ByteArray(0)
        modos = Modo.lista(puente.modos(x))
        val quiere = recordado(d)?.let { k -> modos.firstOrNull { it.clave == k } }
        automatico = quiere == null
        anota("abre ${nombre(d)} con ${modos.size} calidades; pide ${quiere?.clave ?: "automático"}")
        synchronized(candado) {
            h = puente.abre(con.fileDescriptor, x, quiere?.indice ?: -1, true)
            conexion = con
            if (h != 0L) {
                puente.imagen(h, llena, comoLlega, negros)
                puente.volumen(h, volumen)
                pantalla?.let { puente.pantalla(h, it) }
            }
        }
        if (h == 0L) { con.close(); conexion = null; paso = Paso.FALLO }
        pasoSonido = 0
        viendoDesde = 0
        antes = LongArray(Estado.CUANTOS)
        antesT = 0
    }

    private var noAbrio: String? = null

    private fun resumen() = "calidad ${e.modo}, buenos ${e.buenos}, rotos ${e.rotos}, paquetes malos ${e.malos}, cambios ${e.cambios}, error ${e.error}"

    /** Con qué batería y temperatura estaba el celular: es él quien alimenta la capturadora */
    private fun corriente() = runCatching {
        val b = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))!!
        "batería ${b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)} %, ${b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10} grados, cargando ${b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0}"
    }.getOrDefault("")

    private fun seFue() {
        if (h != 0L) {
            sinElla = System.nanoTime()
            anota("se soltó. ${resumen()}. ${corriente()}. Android la ve todavía: ${usb.deviceList.values.any { it.deviceName == aparato?.deviceName }}")
        }
        suelta(true)
    }

    private fun suelta(sigue: Boolean) {
        paraDeGrabar()
        val g: Pair<Long, UsbDeviceConnection?> = synchronized(candado) { val r = h to conexion; if (r.first != 0L) puente.pantalla(r.first, null); h = 0; conexion = null; r }
        puesto = null; fps = 0; sonido = 0; suena = false; hayRotos = false
        if (g.first != 0L) {
            caido = true
            paso = Paso.ABRIENDO
            atras.post {
                puente.cierra(g.first)
                g.second?.close()
                mano.post { caido = false; paso = Paso.CONECTA; busca() }
            }
        } else if (sigue) busca()
    }

    // ---------------------------------------------------------------- cómo va, cuatro veces por segundo

    private val mira = object : Runnable {
        override fun run() {
            if (!visible) return
            unaVuelta()
            // si se soltó, se busca cada segundo: el aviso de Android a veces llega tarde o antes de que ella esté lista
            val n = System.nanoTime()
            if (h == 0L && !caido && paso != Paso.PIDE_USB && n - ultimaBusca > 1_000_000_000L) { ultimaBusca = n; busca() }
            mano.postDelayed(this, 250)
        }
    }

    fun unaVuelta() {
        val n = System.nanoTime()
        synchronized(candado) { if (h == 0L) return; puente.estado(h, e.d) }
        if (e.murio) { anota("cambió la salida del sonido"); synchronized(candado) { if (h != 0L) puente.revive(h) } }
        val nuevo = when (e.estado) {
            Estado.VIENDO -> Paso.VIENDO
            Estado.SIN_IMAGEN -> Paso.SIN_IMAGEN
            Estado.NO_SIRVE -> Paso.FALLO
            Estado.SE_FUE -> { anota("la capturadora dejó de contestar"); seFue(); return }
            else -> if (paso == Paso.SIN_IMAGEN) paso else Paso.ABRIENDO
        }
        if (nuevo != paso) anota("$paso → $nuevo  modo ${e.modo} error ${e.error} buenos ${e.buenos} rotos ${e.rotos} malos ${e.malos}")
        paso = nuevo
        if (nuevo == Paso.VIENDO && sinElla != 0L) {
            anota("volvió a los ${(n - sinElla) / 1_000_000} ms")
            if (n - sinElla < 30_000_000_000L) di("La capturadora se soltó y volvió sola")
            sinElla = 0
        }
        puesto = modos.firstOrNull { it.indice == e.modo }
        if (n - antesT >= 1_000_000_000L) {
            if (antesT != 0L) {
                fps = Math.round((e.buenos - antes[3]) * 1e9 / (n - antesT)).toInt()
                hayRotos = e.rotos - antes[4] > 2
                suena = e.sonaron > antes[12]
            }
            antes = e.d.clone()
            antesT = n
        }
        demora = (e.demoraUs / 1000).toInt()
        sonido = e.fuente
        if (paso == Paso.VIENDO) { if (viendoDesde == 0L) viendoDesde = n; cuidaSonido(n - viendoDesde) }
        if (grabando) {
            tiempo = (n - empezo) / 1_000_000_000L
            if (libre() < 400_000_000L) { di("Ya casi no hay espacio: guardé el video"); paraDeGrabar() }
        }
    }

    /** Si la capturadora no entrega el sonido directo, se le deja a Android y se toma por su camino */
    private fun cuidaSonido(viendo: Long) {
        if (pasoSonido == 0 && viendo > 3_000_000_000L) {
            if (e.sonaron > 0) { pasoSonido = LISTO; anota("sonido directo a ${e.hz}"); return }
            pasoSonido = 1
            anota("no llega sonido directo; se prueba por Android")
            synchronized(candado) { if (h != 0L) puente.android(h, -1) }
        } else if (pasoSonido in 1..32) {
            ++pasoSonido
            if (pasoSonido < 5 || pasoSonido % 4 != 0) return
            val a = (c.getSystemService(Context.AUDIO_SERVICE) as AudioManager).getDevices(AudioManager.GET_DEVICES_INPUTS)
                .firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
            if (a != null && synchronized(candado) { h != 0L && puente.android(h, a.id) }) { pasoSonido = LISTO; anota("sonido por Android") }
            else if (pasoSonido >= 32) { pasoSonido = LISTO; anota("no se encontró el sonido") }
        }
    }

    // ---------------------------------------------------------------- lo que toca el usuario

    fun escoge(m: Modo?) {
        if (grabando) { di("Primero para la grabación"); return }
        val d = aparato ?: return
        automatico = m == null
        guardado.edit().apply { if (m == null) remove("modo-" + nombre(d)) else putString("modo-" + nombre(d), m.clave) }.apply()
        anota("escoge ${m?.clave ?: "automático"}")
        paso = Paso.ABRIENDO
        synchronized(candado) { if (h != 0L) puente.modo(h, m?.indice ?: -1) }
    }

    private fun imagen() {
        guardado.edit().putBoolean("llena", llena).putBoolean("comoLlega", comoLlega).putBoolean("negros", negros).apply()
        synchronized(candado) { if (h != 0L) puente.imagen(h, llena, comoLlega, negros) }
    }
    fun ponLlena(v: Boolean) { llena = v; imagen() }
    fun ponComoLlega(v: Boolean) { if (grabando) di("Primero para la grabación") else { comoLlega = v; imagen() } }
    fun ponNegros(v: Boolean) { negros = v; imagen() }
    fun ponVolumen(v: Int) {
        volumen = v
        guardado.edit().putInt("volumen", v).apply()
        synchronized(candado) { if (h != 0L) puente.volumen(h, v) }
    }

    private fun libre() = runCatching { StatFs(Environment.getExternalStorageDirectory().path).availableBytes }.getOrDefault(Long.MAX_VALUE)
    private fun fecha() = SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.US).format(Date())

    fun foto() {
        if (paso != Paso.VIENDO) return
        atras.post {
            val f = synchronized(candado) { if (h != 0L) puente.foto(h) else null }
            val bien = f != null && runCatching {
                val u = crea(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "BD ${fecha()}.jpg", "image/jpeg", Environment.DIRECTORY_PICTURES)
                c.contentResolver.openOutputStream(u)!!.use { it.write(f) }
                publica(u)
            }.onFailure { anota("foto: $it") }.isSuccess
            mano.post { di(if (bien) "Foto guardada en la galería" else "No se pudo guardar la foto") }
        }
    }

    private fun crea(donde: Uri, nombre: String, tipo: String, carpeta: String): Uri = c.contentResolver.insert(donde, ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, nombre)
        put(MediaStore.MediaColumns.MIME_TYPE, tipo)
        put(MediaStore.MediaColumns.RELATIVE_PATH, "$carpeta/BD Captura")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }) ?: error("Android no dejó crear el archivo")

    private fun publica(u: Uri) { c.contentResolver.update(u, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null) }

    /** Los archivos de una grabación: casi siempre uno, o varios si pasa de los 3,6 GB */
    private inner class Guarda(private val cuando: String) {
        private var u: Uri? = null
        private var fd: ParcelFileDescriptor? = null
        private var parte = 0
        fun nuevo(): Caja {
            ++parte
            val x = crea(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "BD $cuando" + (if (parte > 1) " parte $parte" else "") + ".mp4", "video/mp4", Environment.DIRECTORY_MOVIES)
            u = x
            val f = c.contentResolver.openFileDescriptor(x, "rw") ?: error("Android no dejó abrir el archivo")
            fd = f
            val m = MediaMuxer(f.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            return object : Caja {
                override fun pista(f: MediaFormat) = m.addTrack(f)
                override fun empieza() = m.start()
                override fun mete(pista: Int, d: ByteBuffer, i: MediaCodec.BufferInfo) = m.writeSampleData(pista, d, i)
                override fun cierra() { try { m.stop() } finally { m.release() } }
            }
        }
        fun listo(bien: Boolean) {
            runCatching { fd?.close() }
            u?.let { runCatching { if (bien) publica(it) else c.contentResolver.delete(it, null, null) } }
            fd = null
            u = null
        }
    }

    fun graba() {
        if (guardando) return
        if (grabando) { paraDeGrabar(); return }
        if (paso != Paso.VIENDO) return
        if (libre() < 1_000_000_000L) { di("Queda menos de 1 GB libre en el celular: borra algo para poder grabar"); return }
        val r = runCatching {
            val t = synchronized(candado) { if (h == 0L) error("no hay capturadora"); puente.tamano(h) }
            val cajas = Guarda(fecha())
            val conSonido = sonido != Estado.S_NADA && e.sonaron > 0
            val g = Grabadora(t ushr 16, t and 0xffff, puesto?.fps ?: 30, e.hz.toInt(), conSonido,
                { d, n, x -> synchronized(candado) { if (h != 0L) puente.oye(h, d, n, x) else 0 } }, Cinta(conSonido, cajas::nuevo, cajas::listo),
                { x -> anota("grabando: $x"); mano.post { if (grabando) { di("La grabación se detuvo por un problema"); paraDeGrabar() } } })
            val bien = synchronized(candado) { h != 0L && puente.graba(h, g.superficie) }
            g.empieza()
            if (!bien) { synchronized(candado) { if (h != 0L) puente.graba(h, null) }; g.para(); error("el celular no dejó preparar el video") }
            grabadora = g
            anota("graba ${t ushr 16}x${t and 0xffff}")
        }
        r.onFailure { anota("no grabó: $it"); di("No se pudo empezar a grabar") }
        if (r.isSuccess) { empezo = System.nanoTime(); tiempo = 0; grabando = true }
    }

    private fun paraDeGrabar() {
        val g = grabadora ?: return
        grabadora = null
        grabando = false
        guardando = true
        synchronized(candado) { if (h != 0L) puente.graba(h, null) }
        atras.post {
            val bien = runCatching { g.para() }.onFailure { anota("al guardar: $it") }.getOrDefault(false)
            anota("video guardado: $bien, ${g.escritos / 1000} KB")
            mano.post { guardando = false; di(if (bien) "Video guardado en la galería" else "El video no quedó guardado") }
        }
    }

    // ---------------------------------------------------------------- el informe

    fun informe(): String = buildString {
        appendLine("BD Captura ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Celular: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (${Build.VERSION.SDK_INT})")
        appendLine("Paso: $paso   permisos que faltan: ${faltan().joinToString().ifEmpty { "ninguno" }}")
        val nombres = listOf("estado", "modo", "pintados", "buenos", "rotos", "saltados", "demora_us", "sonido", "hz", "colchon", "vacios", "brincos", "sonaron", "grabados", "error",
            "paquete", "cabe", "cambios", "murio", "malos", "ancho", "alto")
        appendLine(nombres.mapIndexed { i, n -> "$n=${e.d[i]}" }.joinToString("  "))
        appendLine("por segundo: $fps   llena=$llena comoLlega=$comoLlega negros=$negros volumen=$volumen automatico=$automatico")
        appendLine("\nCalidades:")
        modos.forEach { appendLine("  ${it.indice}: ${it.clave}") }
        appendLine("\nAparatos USB:")
        usb.deviceList.values.forEach { d ->
            appendLine("  ${nombre(d)} clase ${d.deviceClass}: " + (0 until d.interfaceCount).joinToString { d.getInterface(it).let { i -> "${i.id}.${i.alternateSetting}=${i.interfaceClass}/${i.interfaceSubclass}" } })
        }
        val x = synchronized(candado) { conexion?.rawDescriptors }
        if (x != null) { appendLine("\nDescriptores (${x.size}):"); x.toList().chunked(32).forEach { l -> appendLine(l.joinToString("") { "%02x".format(it) }) } }
        appendLine("\nBitácora:")
        synchronized(bitacora) { bitacora.forEach { appendLine(it) } }
        if (Build.VERSION.SDK_INT >= 30) runCatching {
            val a = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            appendLine("\nCierres anteriores:")
            a.getHistoricalProcessExitReasons(c.packageName, 0, 5).forEach { appendLine("  ${Date(it.timestamp)} motivo ${it.reason} estado ${it.status} ${it.description ?: ""}") }
        }
    }

    fun guardaInforme(a: Activity) {
        val texto = informe()
        atras.post {
            val u = runCatching {
                val v = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "BD-Captura-informe ${fecha()}.txt")
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)!!.also { u -> c.contentResolver.openOutputStream(u)!!.use { it.write(texto.toByteArray()) } }
            }.getOrNull()
            mano.post {
                di(if (u != null) "Informe guardado en Descargas" else "No se pudo guardar el informe")
                if (u != null) runCatching {
                    a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Enviar informe"))
                }
            }
        }
    }

    companion object { const val PERMISO = "com.bdcaptura.USB" }
}
