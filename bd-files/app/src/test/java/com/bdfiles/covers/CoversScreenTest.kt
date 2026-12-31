package com.bdfiles.covers

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.lifecycle.ViewModelProvider
import com.bdfiles.AppViewModel
import com.bdfiles.MainActivity
import com.bdfiles.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
import java.time.Duration

/** La pantalla con letra grande: la lista, el juego, y que nada se salga de los lados. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w384dp-h832dp-xhdpi")
class CoversScreenTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val antes = object : ExternalResource() {
        override fun before() {
            org.robolectric.shadows.ShadowEnvironment.setExternalStorageState(android.os.Environment.MEDIA_MOUNTED)
            org.robolectric.shadows.ShadowEnvironment.addExternalDir("interna")
            RuntimeEnvironment.setFontScale(1.5f)
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(antes).around(compose)

    private fun settle() = repeat(12) {
        compose.mainClock.advanceTimeByFrame()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
        compose.runOnUiThread { WindowInspector.getGlobalWindowViews().forEach(::layOut) }
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    private fun layOut(v: View) {
        if (v is ViewRootForTest) v.measureAndLayoutForTest()
        if (v is ViewGroup) for (i in 0 until v.childCount) layOut(v.getChildAt(i))
    }

    private fun has(t: String) = compose.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun laListaYElJuego() {
        val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
        val game = FreestyleGame(0x65, "XenonCast", "/apps/XC/xenoncast.xex", "584E4331")
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread {
            vm.coverLibrary = AppViewModel.CoverLibrary("ftp:x", "/Hdd1/apps/Freestyle", listOf(game, FreestyleGame(2, "GTA V", "/GAMES/x", "545408A7")))
            vm.screen = Screen.COVERS
        }
        settle()
        assertTrue(has("XenonCast") && has("GTA V") && has("Buscar"))

        val e = AppViewModel.CoverEditor(game, null, mapOf(CoverSlot.ICON to samplePicture(64, 64)), emptyList())
        compose.runOnUiThread { vm.coverEditor = e }
        settle()
        val save = { compose.onAllNodes(hasText("Guardar en la consola") and hasClickAction()).fetchSemanticsNodes().single() }
        assertTrue(androidx.compose.ui.semantics.SemanticsProperties.Disabled in save().config)
        assertTrue(has("La que tiene ahora. Toca para cambiarla"))
        compose.runOnUiThread { e.chosen = mapOf(CoverSlot.FULL to samplePicture(900, 600)) }
        settle()
        assertFalse(androidx.compose.ui.semantics.SemanticsProperties.Disabled in save().config)
        assertTrue(has("Nueva, sin guardar todavía") && has("Nueva: sacada de la carátula completa"))
        val full = compose.onAllNodes(hasContentDescription("Carátula completa"), useUnmergedTree = true).fetchSemanticsNodes().single().size
        assertEquals(1.5, full.width.toDouble() / full.height, 0.02)
        val front = compose.onAllNodes(hasContentDescription("Frente"), useUnmergedTree = true).fetchSemanticsNodes().single().size
        assertEquals(400, front.height); assertEquals(220.0 / 300, front.width.toDouble() / front.height, 0.02)
        assertTrue("$full", full.width in 500..768)

        val undo = compose.onAllNodes(hasText("Quitar esta y dejar la de antes") and hasClickAction()).fetchSemanticsNodes().single()
        compose.runOnUiThread { undo.config[SemanticsActions.OnClick].action!!.invoke() }
        settle()
        assertTrue(e.chosen.isEmpty())
        // Atrás: del juego a la lista, y de la lista a la carpeta.
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertNull(vm.coverEditor); assertEquals(Screen.COVERS, vm.screen)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(Screen.BROWSER, vm.screen)
    }
}
