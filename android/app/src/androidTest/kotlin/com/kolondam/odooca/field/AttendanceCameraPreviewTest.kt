package com.kolondam.odooca.field

import androidx.compose.foundation.focusable
import androidx.activity.compose.setContent
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kolondam.odooca.field.designsystem.OdoocaTheme
import org.junit.Rule
import org.junit.Test


class AttendanceCameraPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(board: CameraScene, sample: CameraDemo) {
        rule.onAllNodes(hasClickAction()).assertCountEquals(listOf(1,0,2,1)[board.ordinal])
        rule.onNodeWithText(sample.place).assertExists()
        rule.onNodeWithText(CameraDemo.entries.first { it != sample }.place).assertDoesNotExist()
        rule.onNodeWithText("Foto toko").assertExists()
        rule.onNodeWithText("SHA-256 contoh…uji").assertExists()
        rule.onNodeWithText(if (board == CameraScene.Outside) "Di luar area · 340 m dari batas"
            else "05/11/2026 09:17:32 · ±8 m").assertExists()
        rule.onNodeWithText(listOf("Kamera belakang · ketuk ikon untuk ganti",
            "Di luar area: foto tidak bisa diambil","Ulangi","Ambil ulang")[board.ordinal]).assertExists()
        rule.onAllNodesWithTag("banner").assertCountEquals(if (board == CameraScene.Expired) 1 else 0)
    }
    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(CameraDemo.A)
        val page = androidx.compose.runtime.mutableStateOf(CameraScene.Ready)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { AttendanceCameraExample(page.value, active.value) } }
        }
        for (board in CameraScene.entries) for (sample in listOf(CameraDemo.A, CameraDemo.B, CameraDemo.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in CameraScene.entries) for (sample in CameraDemo.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<CameraEvent>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { AttendanceCameraExample(board, sample) { events.add(it) } }
                                }
                            }
                        }
                    }
                }
                rule.waitForIdle()
                fun tag(t: String) = rule.onNodeWithTag(t, true)
                val frame = tag("frame").fetchSemanticsNode().boundsInRoot
                check(frame.width == w.toFloat() && frame.height == 844f) { "Requires full mdpi frame: $frame" }
                verify(board, sample)
                val capture = board == CameraScene.Ready || board == CameraScene.Outside
                val expired = board == CameraScene.Expired
                val tags = listOf("header","close","body","view","store","meta","controls") +
                    (if (capture) listOf("ring","disc","pill") else listOf("actions","again","use")) +
                    (if (expired) listOf("banner") else emptyList())
                for ((id,y,h) in listOf(Triple("header",0,56),Triple("body",56,588),Triple("controls",644,200))) {
                    val n = tag(id).fetchSemanticsNode()
                    check(n.size.width == w && n.size.height == h && n.positionInRoot.y - frame.top == y.toFloat())
                }
                // Initial frame
                fun passive(id: String) {
                    tag(id).assertHasNoClickAction().assert(!isFocusable()).performTouchInput { click() }
                }
                passive("close")
                passive("store")
                if (capture) passive("pill")
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                passive("meta")
                if (expired) passive("banner")
                for (id in tags - listOf("view","store")) {
                    val n = tag(id).assertIsDisplayed().fetchSemanticsNode()
                    check(n.boundsInRoot.height == n.size.height.toFloat()) { "$board $w $scale $id" }
                }
                val blocked = when (board) {
                    CameraScene.Outside -> "ring"
                    CameraScene.Expired -> "use"
                    else -> null
                }
                if (blocked != null) {
                    tag(blocked).assertIsNotEnabled()
                    passive(blocked)
                }
                rule.runOnIdle { check(events.isEmpty()) }
                // Final frame
                val targets = when (board) {
                    CameraScene.Ready -> listOf("ring" to CameraEvent.Preview11)
                    CameraScene.Outside -> emptyList()
                    CameraScene.Review -> listOf("again" to CameraEvent.Preview09, "use" to CameraEvent.Preview06)
                    CameraScene.Expired -> listOf("again" to CameraEvent.Preview09)
                }
                for ((id,event) in targets) {
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    tag(id).performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    tag(id).performTouchInput { click() }
                    rule.runOnIdle {
                        check(events == listOf(event))
                        events.clear()
                        input.requestInputMode(InputMode.Touch)
                    }
                    verify(board, sample)
                }
            }
        }
    }
}
