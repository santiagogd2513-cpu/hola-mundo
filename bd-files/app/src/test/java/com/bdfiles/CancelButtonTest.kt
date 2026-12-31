package com.bdfiles

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.bdfiles.core.FileItem
import com.bdfiles.core.LocalSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration

/** Tocar «Cancelar» en la ventana de verdad, con letra grande como la del celular. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w384dp-h832dp-xhdpi")
class CancelButtonTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val before = object : ExternalResource() {
        override fun before() {
            org.robolectric.shadows.ShadowEnvironment.setExternalStorageState(android.os.Environment.MEDIA_MOUNTED)
            org.robolectric.shadows.ShadowEnvironment.addExternalDir("interna")
            RuntimeEnvironment.setFontScale(1.3f)
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(before).around(compose)

    private fun frames() = repeat(5) {
        compose.mainClock.advanceTimeByFrame()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
        compose.runOnUiThread { WindowInspector.getGlobalWindowViews().forEach(::layout) }
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    private fun layout(v: View) {
        if (v is ViewRootForTest) v.measureAndLayoutForTest()
        if (v is ViewGroup) for (i in 0 until v.childCount) layout(v.getChildAt(i))
    }

    private fun waitFor(what: String, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + 15_000
        while (!ok()) { frames(); if (System.currentTimeMillis() > end) throw AssertionError("Se cansó de esperar: $what") }
    }

    private fun shows(text: String) = compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    @Test fun elBotonParaLaCopiaYLoDice() {
        compose.mainClock.autoAdvance = false
        val tmp = File.createTempFile("bdboton", "").let { it.delete(); it.mkdirs(); it }
        val f = File(tmp, "juego.iso").apply { writeBytes(ByteArray(5_000_000)) }
        val dest = File(tmp, "otra").apply { mkdirs() }
        // Tarda medio segundo en cada lectura, para alcanzar a ver el aviso.
        TaskHub.sources["cel"] = object : LocalSource("cel", "Celular", tmp.path) {
            override fun openReadAt(path: String, offset: Long) = object : java.io.FilterInputStream(super.openReadAt(path, offset)) {
                override fun read(b: ByteArray, off: Int, len: Int): Int { Thread.sleep(500); return super.read(b, off, minOf(len, 16_384)) }
            }
        }
        val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
        compose.runOnUiThread {
            vm.clipboard = Clipboard("cel", listOf(FileItem(f.name, f.path, false, f.length(), f.lastModified(), sourceId = "cel")), false, "x")
            vm.tabs[0] = Tab("cel", dest.path, "Destino", atHome = false)
            vm.screen = Screen.BROWSER
            vm.paste()
        }
        waitFor("la ventana") { shows("Cancelar") }
        val t = vm.tasks[0]
        assertTrue(t.active)
        val button = compose.onAllNodes(hasText("Cancelar") and hasClickAction()).fetchSemanticsNodes().first()
        compose.runOnUiThread { button.config[SemanticsActions.OnClick].action!!.invoke() }
        assertTrue(t.cancelled)
        waitFor("el aviso") { shows("Cancelando…") || !t.active }
        waitFor("que pare") { !t.active }
        assertEquals(TaskState.CANCELLED, t.state)
        waitFor("que se quite la ventana") { !shows("Cancelando…") }
        assertTrue(dest.list()!!.isEmpty())
        tmp.deleteRecursively()
    }
}
