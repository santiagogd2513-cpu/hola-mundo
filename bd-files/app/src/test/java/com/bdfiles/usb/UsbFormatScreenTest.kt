package com.bdfiles.usb

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbConfiguration
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.ViewModelProvider
import com.bdfiles.AppViewModel
import com.bdfiles.MainActivity
import com.bdfiles.Screen
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowUsbManager
import org.robolectric.util.ReflectionHelpers
import java.io.File
import java.io.RandomAccessFile
import java.time.Duration

/** Android de mentira que anota cuándo la app le pide el permiso del USB y contesta lo que diga la prueba. */
@Implements(UsbManager::class)
class FakeUsbManager : ShadowUsbManager() {
    @Implementation
    fun requestPermission(device: UsbDevice, pi: PendingIntent) {
        asked += device.deviceName
        failure?.let { throw it }
        if (grants) grantPermission(device)
        if (answers) pi.send(RuntimeEnvironment.getApplication(), 0, Intent().putExtra(UsbManager.EXTRA_DEVICE, device).putExtra(UsbManager.EXTRA_PERMISSION_GRANTED, grants))
    }
    companion object { val asked = ArrayList<String>(); var failure: RuntimeException? = null; var grants = true; var answers = true }
}

/** La ventana de formatear, de pedir el permiso a dejar la memoria lista. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [FakeUsbManager::class], qualifiers = "w384dp-h832dp-xhdpi")
class UsbFormatScreenTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val antes = object : ExternalResource() {
        override fun before() {
            org.robolectric.shadows.ShadowEnvironment.setExternalStorageState(android.os.Environment.MEDIA_MOUNTED)
            org.robolectric.shadows.ShadowEnvironment.addExternalDir("interna")
            RuntimeEnvironment.setFontScale(1.3f)                     // letra grande
            val usb = RuntimeEnvironment.getApplication().getSystemService(Context.USB_SERVICE) as UsbManager
            (Shadow.extract<ShadowUsbManager>(usb)).addOrUpdateUsbDevice(memoria(), false)
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(antes).around(compose)

    @Before fun limpia() { FakeUsbManager.asked.clear(); FakeUsbManager.failure = null; FakeUsbManager.grants = true; FakeUsbManager.answers = true
        image.deleteOnExit()
        RandomAccessFile(image, "rw").use { it.setLength(1L shl 30) }
        UsbHost.opener = { _, _ -> FileBlockDevice(RandomAccessFile(image, "rw")).also { opened++ } }
    }
    private val image = File.createTempFile("usb", ".img")
    private var opened = 0


    private fun memoria(): UsbDevice {
        val i = Shadow.newInstanceOf(UsbInterface::class.java)
        ReflectionHelpers.setField(i, "mClass", 8)
        ReflectionHelpers.setField(i, "mSubclass", 6)
        ReflectionHelpers.setField(i, "mProtocol", 0x50)
        val c = Shadow.newInstanceOf(UsbConfiguration::class.java)
        ReflectionHelpers.setField(c, "mInterfaces", arrayOf(i))
        val d = Shadow.newInstanceOf(UsbDevice::class.java)
        ReflectionHelpers.setField(d, "mName", "/dev/bus/usb/001/002")
        ReflectionHelpers.setField(d, "mVendorId", 0x0951)
        ReflectionHelpers.setField(d, "mProductId", 0x1666)
        ReflectionHelpers.setField(d, "mConfigurations", arrayOf(c))
        return d
    }

    /** Deja pasar un ratico. El Android simulado no dibuja, y es al dibujar cuando las ventanas se acomodan: aquí se les pide a mano. */
    private fun pasa() = repeat(20) {
        compose.mainClock.advanceTimeByFrame()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
        compose.runOnUiThread { WindowInspector.getGlobalWindowViews().forEach(::acomoda) }
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    private fun acomoda(v: View) {
        if (v is ViewRootForTest) v.measureAndLayoutForTest()
        if (v is ViewGroup) for (i in 0 until v.childCount) acomoda(v.getChildAt(i))
    }

    private fun toca(texto: String) {
        val n = compose.onAllNodes(hasText(texto) and hasClickAction()).fetchSemanticsNodes().first()
        compose.runOnUiThread { n.config[SemanticsActions.OnClick].action!!.invoke() }
        pasa()
    }

    private fun abreVentana() {
        compose.runOnUiThread { ViewModelProvider(compose.activity)[AppViewModel::class.java].screen = Screen.USB_TOOLS }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        toca("Formatear…")
    }

    /** La memoria se lee y se escribe en otro hilo. */
    private fun espera(texto: String) {
        for (i in 0 until 200) {
            pasa()
            if (compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(20)
        }
        throw AssertionError("no salió «$texto»")
    }

    private fun confirma() {
        val n = compose.onNode(hasSetTextAction() and hasText("Escribe FORMATEAR para confirmar")).fetchSemanticsNode()
        compose.runOnUiThread { n.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("FORMATEAR")) }
        pasa()
        toca("Formatear")
    }

    private fun existe(texto: String, si: Boolean = true) = compose.onAllNodesWithText(texto).assertCountEquals(if (si) 1 else 0)

    /** Primero el permiso, después las opciones, y se formatea con lo que se escogió. */
    @Test
    fun pideElPermisoApenasSeAbreYFormatea() {
        abreVentana()
        assertEquals(listOf("/dev/bus/usb/001/002"), FakeUsbManager.asked)
        espera("sin tabla de particiones")
        toca("GPT (computadores nuevos)")
        espera("para la Xbox 360 tiene que ser MBR")
        toca("8 KB")
        confirma()
        espera("Listo: GPT, FAT32")
        assertEquals(1, FakeUsbManager.asked.size)
        FileBlockDevice(RandomAccessFile(image, "r")).use { d ->
            val t = PartitionTable.read(d)
            assertEquals(TableKind.GPT, t.table)
            val boot = ByteArray(512).also { d.read(t.parts.single().start, 1, it) }
            assertEquals("el cluster escogido", 16, boot[13].toInt())
        }
        toca("Cerrar")
        existe("Lo que tiene ahora", false)
        existe("Formatear…")
    }

    /** El permiso quedó dado pero el aviso de Android nunca llegó: antes se quedaba esperando para siempre. */
    @Test
    fun sigueAunqueNoLlegueElAviso() {
        FakeUsbManager.answers = false
        abreVentana()
        espera("Lo que tiene ahora")
    }

    @Test
    fun siAndroidDiceQueNoSePideAlConectar() {
        FakeUsbManager.grants = false
        abreVentana()
        espera("Android dijo que no sin preguntarte")
        assertEquals(0, opened)
        toca("Pedirlo al conectar")
        espera("Vuelve a conectarla")
        val app = RuntimeEnvironment.getApplication()
        val puerta = android.content.ComponentName(app, UsbAttachActivity::class.java)
        assertEquals(android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED, app.packageManager.getComponentEnabledSetting(puerta))
        // La persona la conecta y acepta: Android da el permiso
        val usb = app.getSystemService(Context.USB_SERVICE) as UsbManager
        Shadow.extract<ShadowUsbManager>(usb).addOrUpdateUsbDevice(usb.deviceList.values.single(), true)
        espera("Lo que tiene ahora")
        assertEquals(android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, app.packageManager.getComponentEnabledSetting(puerta))
        assertEquals("no se vuelve a preguntar", 1, FakeUsbManager.asked.size)
    }

    /** Si Android se niega de una vez, la app avisa en vez de cerrarse. */
    @Test
    fun siAndroidSeNiegaAvisa() {
        FakeUsbManager.failure = SecurityException("no")
        abreVentana()
        espera("Android dijo que no sin preguntarte")
    }
}
