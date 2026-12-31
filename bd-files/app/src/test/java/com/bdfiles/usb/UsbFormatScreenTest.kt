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
import java.time.Duration

/** Android de mentira que anota cuándo la app le pide el permiso del USB y contesta lo que diga la prueba. */
@Implements(UsbManager::class)
class FakeUsbManager : ShadowUsbManager() {
    @Implementation
    fun requestPermission(device: UsbDevice, pi: PendingIntent) {
        asked += device.deviceName
        failure?.let { throw it }
        pi.send(RuntimeEnvironment.getApplication(), 0, Intent().putExtra(UsbManager.EXTRA_DEVICE, device).putExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false))
    }
    companion object { val asked = ArrayList<String>(); var failure: RuntimeException? = null }
}

/** La app se cerraba al tocar «Formatear…», antes de pedirle el permiso a Android. */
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

    @Before fun limpia() { FakeUsbManager.asked.clear(); FakeUsbManager.failure = null }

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
        compose.onNodeWithText("Tamaño de cluster").assertExists()
    }

    private fun confirma() {
        val n = compose.onNode(hasSetTextAction() and hasText("Escribe FORMATEAR para confirmar")).fetchSemanticsNode()
        compose.runOnUiThread { n.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("FORMATEAR")) }
        pasa()
        toca("Formatear")
    }

    private fun existe(texto: String, si: Boolean = true) = compose.onAllNodesWithText(texto).assertCountEquals(if (si) 1 else 0)

    @Test
    fun formatearAbreYPideElPermiso() {
        abreVentana()
        for (t in listOf("4 KB", "64 KB", "Auto")) toca(t)
        assertEquals(emptyList<String>(), FakeUsbManager.asked)
        confirma()
        assertEquals(listOf("/dev/bus/usb/001/002"), FakeUsbManager.asked)
        existe("Sin el permiso del USB no se puede formatear.")
        toca("Cerrar")
        existe("Tamaño de cluster", false)
        existe("Formatear…")
    }

    /** Si Android se niega de una vez, la app avisa en vez de cerrarse. */
    @Test
    fun siAndroidSeNiegaAvisa() {
        FakeUsbManager.failure = SecurityException("no")
        abreVentana()
        confirma()
        existe("Sin el permiso del USB no se puede formatear.")
    }
}
