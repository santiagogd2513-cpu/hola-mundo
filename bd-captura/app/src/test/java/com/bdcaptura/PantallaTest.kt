package com.bdcaptura

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.hardware.usb.UsbManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** La pantalla del Galaxy A55 acostado, con letra grande. Con SALE=carpeta guarda fotos de cada paso. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w832dp-h384dp-land-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PantallaTest {
    @get:Rule val r = createEmptyComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val p = Falso()
    private fun pasa(ms: Long) { r.waitForIdle(); r.mainClock.advanceTimeBy(ms); r.waitForIdle() }

    private fun foto(a: ComponentActivity, n: String) {
        r.waitForIdle()
        val s = System.getenv("SALE") ?: return
        r.runOnUiThread {
            val v = a.window.decorView
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
            File(s, "$n.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) }
        }
    }

    @Test fun todasLasPantallas() {
        RuntimeEnvironment.setFontScale(1.3f)
        val m = Motor(app, p)
        var pidio = 0; var informes = 0
        val a = Robolectric.buildActivity(ComponentActivity::class.java).create().start().resume().visible().get()
        r.runOnUiThread { a.setContent { Pantalla(m, { ++pidio }) { ++informes } }; m.empieza() }
        r.onNodeWithText("Falta un permiso").assertIsDisplayed(); foto(a, "1_permiso")
        r.onNodeWithText("Dar permiso").performScrollTo().performClick(); assertEquals(1, pidio)
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        r.runOnUiThread { m.busca() }
        r.onNodeWithText("Conecta la capturadora").assertIsDisplayed(); foto(a, "2_conecta")
        shadowOf(app.getSystemService(Context.USB_SERVICE) as UsbManager).addOrUpdateUsbDevice(Aparatos.nuevo(14), true)
        p.d[0] = Estado.VIENDO.toLong(); p.d[1] = 1
        r.runOnUiThread { m.busca(); m.unaVuelta() }
        pasa(600)
        foto(a, "3_viendo")
        listOf("Llenar", "Foto", "Grabar", "Sonido", "Ajustes").forEach { n -> try { r.onNodeWithText(n).assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("$n en ${m.paso}", e) } }
        r.onNodeWithContentDescription("Llenar").performClick(); pasa(100); assertTrue(m.llena)
        r.onNodeWithContentDescription("Sonido").performClick(); pasa(100); assertEquals(0, m.volumen); r.onNodeWithText("Callada").assertIsDisplayed()
        r.onNodeWithContentDescription("Ajustes").performClick(); pasa(800)
        r.onNodeWithText("Automática").assertIsDisplayed(); foto(a, "4_ajustes")
        r.onNodeWithText("960 × 720 a 30").performScrollTo().performClick(); pasa(100); assertTrue("${p.llamo}", "modo 3" in p.llamo)
        r.onNodeWithText("Tal como llega").performScrollTo().performClick(); pasa(300); assertTrue(m.comoLlega); foto(a, "5_ajustes_abajo")
        r.onNodeWithText("Guardar informe").performScrollTo().performClick(); assertEquals(1, informes); foto(a, "6_informe")
        r.onNodeWithContentDescription("Cerrar ajustes").performClick(); pasa(800)
        p.d[0] = Estado.SIN_IMAGEN.toLong(); r.runOnUiThread { m.unaVuelta() }; pasa(600); r.onNodeWithText("No llega imagen").assertIsDisplayed(); foto(a, "7_sin_imagen")
        // al volver la imagen, los botones se esconden solos
        p.d[0] = Estado.VIENDO.toLong(); r.runOnUiThread { m.unaVuelta() }; pasa(6000); r.onNodeWithText("Grabar").assertDoesNotExist()
        r.onNodeWithContentDescription("Imagen de la consola").performClick(); pasa(600); r.onNodeWithText("Grabar").assertIsDisplayed()
        r.runOnUiThread { m.para() }
    }
}
