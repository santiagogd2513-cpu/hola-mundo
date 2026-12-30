package com.bdcaptura

import android.Manifest
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbConfiguration
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Looper
import android.view.Surface
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter.from
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit

/** La parte en C, de mentiras: solo contesta lo que se le diga */
class Falso : Puente {
    val d = LongArray(Estado.CUANTOS)
    val llamo = ArrayList<String>()
    var modosQueDa = intArrayOf(1920, 1080, 30, 0, 1, 0, 1280, 720, 60, 0, 1, 1, 1280, 720, 10, 1, 1, 2, 960, 720, 30, 0, 1, 3)
    override fun abre(fd: Int, descriptores: ByteArray, modo: Int, sonido: Boolean): Long { llamo += "abre $modo"; return 7 }
    override fun cierra(h: Long) { llamo += "cierra" }
    override fun pantalla(h: Long, s: Surface?) { llamo += if (s == null) "sin pantalla" else "pantalla" }
    override fun graba(h: Long, s: Surface?): Boolean { llamo += if (s == null) "no graba" else "graba"; return true }
    override fun modo(h: Long, m: Int) { llamo += "modo $m" }
    override fun imagen(h: Long, llena: Boolean, comoLlega: Boolean, negros: Boolean) { llamo += "imagen $llena $comoLlega $negros" }
    override fun volumen(h: Long, v: Int) { llamo += "volumen $v" }
    override fun tamano(h: Long) = 1280 shl 16 or 720
    override fun foto(h: Long): ByteArray? { llamo += "foto"; return null }
    override fun oye(h: Long, d: ByteBuffer, n: Int, t: LongArray) = 0
    override fun revive(h: Long) { llamo += "revive"; d[18] = 0 }
    override fun android(h: Long, aparato: Int): Boolean { llamo += "android $aparato"; return true }
    override fun estado(h: Long, d: LongArray) = this.d.copyInto(d).let { }
    override fun modos(descriptores: ByteArray) = modosQueDa
}

object Aparatos {
    fun nuevo(clase: Int, nombre: String = "/dev/bus/usb/001/002"): UsbDevice {
        val i = ReflectionHelpers.callConstructor(UsbInterface::class.java, from(Int::class.javaPrimitiveType, 1), from(Int::class.javaPrimitiveType, 0), from(String::class.java, ""), from(Int::class.javaPrimitiveType, clase), from(Int::class.javaPrimitiveType, 2), from(Int::class.javaPrimitiveType, 0)).apply { ReflectionHelpers.callInstanceMethod<Any>(this, "setEndpoints", from(Array<android.os.Parcelable>::class.java, emptyArray<android.os.Parcelable>())) }
        val k = ReflectionHelpers.callConstructor(UsbConfiguration::class.java, from(Int::class.javaPrimitiveType, 1), from(String::class.java, ""), from(Int::class.javaPrimitiveType, 0), from(Int::class.javaPrimitiveType, 50)).apply { ReflectionHelpers.callInstanceMethod<Any>(this, "setInterfaces", from(Array<android.os.Parcelable>::class.java, arrayOf<android.os.Parcelable>(i))) }
        return org.robolectric.shadow.api.Shadow.newInstanceOf(UsbDevice::class.java).apply {
            mapOf("mName" to nombre, "mVendorId" to 0x534d, "mProductId" to 0x2109, "mClass" to 239, "mConfigurations" to arrayOf(k)).forEach { (n, v) -> ReflectionHelpers.setField(this, n, v) }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MotorTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val usb get() = shadowOf(app.getSystemService(Context.USB_SERVICE) as UsbManager)
    private val p = Falso()
    private lateinit var m: Motor

    @Before fun antes() { m = Motor(app, p) }
    @After fun despues() { m.para(); corre(500) }
    private fun corre(ms: Long) { repeat((ms / 50).toInt().coerceAtLeast(1)) { shadowOf(Looper.getMainLooper()).idleFor(50, TimeUnit.MILLISECONDS); Thread.sleep(2) } }
    private fun permisos() = shadowOf(app).grantPermissions(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
    private fun conecta(d: UsbDevice, permiso: Boolean) { usb.addOrUpdateUsbDevice(d, permiso) }
    private fun avisa(que: String, d: UsbDevice) { app.sendBroadcast(Intent(que).putExtra(UsbManager.EXTRA_DEVICE, d)); corre(100) }

    @Test fun pasoAPaso() {
        m.empieza(); assertEquals("sin permisos, eso es lo primero que se dice", Paso.PERMISOS, m.paso)
        permisos(); m.busca(); assertEquals(Paso.CONECTA, m.paso)
        val d = Aparatos.nuevo(14)
        conecta(d, true); avisa(UsbManager.ACTION_USB_DEVICE_ATTACHED, d)
        assertEquals(Paso.ABRIENDO, m.paso); assertTrue("${p.llamo}", "abre -1" in p.llamo)
        assertEquals(listOf("1920x1080@30/0", "1280x720@60/0", "1280x720@10/1", "960x720@30/0"), m.modos.map { it.clave })
        p.d[0] = Estado.VIENDO.toLong(); p.d[1] = 1; p.d[12] = 5; corre(300)
        assertEquals(Paso.VIENDO, m.paso); assertEquals(60, m.puesto!!.fps)
        // se arranca el cable
        usb.removeUsbDevice(d); avisa(UsbManager.ACTION_USB_DEVICE_DETACHED, d); corre(300)
        assertEquals(Paso.CONECTA, m.paso); assertTrue("cierra" in p.llamo)
        assertTrue("antes de cerrar se quita la pantalla", p.llamo.indexOf("sin pantalla") in 0 until p.llamo.indexOf("cierra"))
        // y se vuelve a conectar
        p.llamo.clear(); p.d.fill(0); conecta(d, true); avisa(UsbManager.ACTION_USB_DEVICE_ATTACHED, d); assertTrue("abre -1" in p.llamo)
    }

    @Test fun recuerdaLaCalidadYLosAjustes() {
        permisos(); val d = Aparatos.nuevo(14); conecta(d, true); m.empieza(); corre(100)
        m.escoge(m.modos[0]); assertTrue("modo 0" in p.llamo); assertFalse(m.automatico)
        m.ponLlena(true); m.ponVolumen(150); assertTrue("imagen true false false" in p.llamo && "volumen 150" in p.llamo)
        m.para(); corre(500); p.llamo.clear()
        val otro = Motor(app, p); m = otro; otro.empieza(); corre(100)
        assertTrue("${p.llamo}", "abre 0" in p.llamo); assertTrue(otro.llena); assertEquals(150, otro.volumen); assertTrue("volumen 150" in p.llamo)
        otro.escoge(null); assertTrue("modo -1" in p.llamo && otro.automatico)
    }

    @Test fun salirYVolverRapido() {
        permisos(); conecta(Aparatos.nuevo(14), true); m.empieza(); corre(100)
        repeat(6) { m.para(); m.empieza() }; corre(800)
        assertEquals("ni una abierta de más: ${p.llamo}", p.llamo.count { it.startsWith("abre") }, p.llamo.count { it == "cierra" } + 1)
        var abiertas = 0; p.llamo.forEach { if (it.startsWith("abre")) ++abiertas else if (it == "cierra") --abiertas; assertTrue(abiertas in 0..1) }
    }

    @Test fun sinPermisoDeUsb() {
        permisos(); val d = Aparatos.nuevo(14); conecta(d, false); m.empieza(); corre(100)
        assertEquals(Paso.PIDE_USB, m.paso); assertTrue(p.llamo.isEmpty())
        app.sendBroadcast(Intent(Motor.PERMISO).setPackage(app.packageName).putExtra(UsbManager.EXTRA_DEVICE, d)); corre(100); assertEquals(Paso.PIDE_USB, m.paso)
        usb.addOrUpdateUsbDevice(d, true); app.sendBroadcast(Intent(Motor.PERMISO).setPackage(app.packageName).putExtra(UsbManager.EXTRA_DEVICE, d)); corre(100); assertTrue("abre -1" in p.llamo)
    }

    @Test fun siSeSueltaVuelveSolaYQuedaAnotado() {
        permisos(); val d = Aparatos.nuevo(14); conecta(d, true); m.empieza(); p.d[0] = Estado.VIENDO.toLong(); p.d[1] = 1; p.d[12] = 5; corre(300)
        @Suppress("DEPRECATION") app.sendStickyBroadcast(Intent(Intent.ACTION_BATTERY_CHANGED).putExtra("level", 80).putExtra("temperature", 310))
        // se suelta y Android no manda ningún aviso, ni al irse ni al volver
        usb.removeUsbDevice(d); p.d[0] = Estado.SE_FUE.toLong(); corre(300); p.d[0] = 0; corre(400); assertEquals(Paso.CONECTA, m.paso)
        conecta(Aparatos.nuevo(14, "/dev/bus/usb/001/003"), true); Thread.sleep(1050); corre(300)
        assertEquals(2, p.llamo.count { it.startsWith("abre") })
        p.d[0] = Estado.VIENDO.toLong(); corre(300); assertEquals(Paso.VIENDO, m.paso); assertEquals("La capturadora se soltó y volvió sola", m.aviso)
        // y el informe lo cuenta aunque la app se haya cerrado
        m.para(); corre(300); m = Motor(app, p); val t = m.informe()
        assertTrue(t, "se soltó. calidad 1" in t && "batería" in t && "volvió a los" in t && "sale de la app" in t)
    }

    @Test fun aparatoRaro() { permisos(); conecta(Aparatos.nuevo(255), true); m.empieza(); corre(100); assertEquals(Paso.OTRA_COSA, m.paso) }

    /** Lo que pasó con la 1.0: a los tres segundos abría también el camino de Android y el sonido salía picado */
    @Test fun conSonidoDirectoNuncaAbreElDeAndroid() {
        val a = org.robolectric.shadows.AudioDeviceInfoBuilder.newBuilder().setType(android.media.AudioDeviceInfo.TYPE_USB_DEVICE).build()
        shadowOf(app.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager).setInputDevices(listOf(a))
        permisos(); conecta(Aparatos.nuevo(14), true); m.empieza(); p.d[0] = Estado.VIENDO.toLong(); p.d[1] = 1; p.d[12] = 5000; corre(300)
        Thread.sleep(3100); corre(12_000)
        assertTrue(m.informe(), "sonido directo" in m.informe()); assertTrue("${p.llamo}", p.llamo.none { it.startsWith("android") })
    }

    @Test fun sinSonidoDirectoVaPorAndroidYElInformeSale() {
        permisos(); conecta(Aparatos.nuevo(14), true); m.empieza(); p.d[0] = Estado.VIENDO.toLong(); p.d[1] = 1; corre(300)
        // el reloj de verdad cuenta los tres segundos
        Thread.sleep(3100); corre(300); assertTrue("${p.llamo}", "android -1" in p.llamo)
        p.d[18] = 1; corre(300); assertTrue("revive" in p.llamo)
        val t = m.informe(); assertTrue(t, "534d:2109" in t && "1280x720@60/0" in t && "abre 534d:2109" in t)
        p.d[0] = Estado.SE_FUE.toLong(); corre(100); p.d[0] = 0; corre(500); assertEquals("si se cae sola, se abre otra vez", 2, p.llamo.count { it.startsWith("abre") })
    }
}
