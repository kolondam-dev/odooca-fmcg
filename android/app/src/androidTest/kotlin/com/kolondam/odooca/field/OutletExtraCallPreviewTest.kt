package com.kolondam.odooca.field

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


class OutletExtraCallPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun checkValues(board: OutletBoard, s: OutletSample) {
        val other = if (s == OutletSample.A) OutletSample.B else OutletSample.A
        val empty = board == OutletBoard.Empty
        val expected = if (empty) listOf("Semua 0", "Belum 0", "Tambah Extra call", "Belum ada outlet hari ini",
            "Sales", "Outlet") else s.names + s.addresses + listOf("Grosir", "Selesai", "Dipilih", "Permintaan toko",
            "Catatan (opsional)", "Contoh: toko minta kirim stok tambahan", "Tambahkan ke daftar hari ini")
        expected.forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertExists() }
        val absent = other.names + other.addresses + if (empty) s.names + s.addresses else listOf("Semua 0", "Belum 0")
        absent.forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertDoesNotExist() }
        rule.onAllNodes(hasClickAction(), true).assertCountEquals(1)
        rule.onNode(hasClickAction(), true).assert(hasTestTag(if (empty) "add" else "back"))
        rule.onAllNodes(SemanticsMatcher("editable or long press") {
            SemanticsActions.SetText in it.config || SemanticsActions.OnLongClick in it.config ||
                SemanticsProperties.EditableText in it.config
        }, true).assertCountEquals(0)
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(OutletSample.A)
        val page = androidx.compose.runtime.mutableStateOf(OutletBoard.Empty)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { OutletExtraCallExample(page.value, active.value) } }
        }
        for (board in OutletBoard.entries) {
            for (s in listOf(OutletSample.A, OutletSample.B, OutletSample.A)) {
                rule.runOnIdle { page.value = board; active.value = s }
                checkValues(board, s)
            }
        }
    }

    @Test fun displayMatrix() {
        for (board in OutletBoard.entries) for (sample in OutletSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<OutletMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame")) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { OutletExtraCallExample(board, sample) { events.add(it) } }
                                }
                            }
                        }
                    }
                }
                rule.waitForIdle()
                fun tag(t: String) = rule.onNodeWithTag(t, true)
                val frame = tag("frame").fetchSemanticsNode().boundsInRoot
                check(frame.width == w.toFloat() && frame.height == 844f) { "Requires full mdpi frame: $frame" }
                checkValues(board, sample)
                val empty = board == OutletBoard.Empty
                val tags = if (empty) listOf("heading", "body", "nav", "tabs", "empty", "add", "shortcut", "find")
                    else listOf("heading", "body", "footer", "submit", "banner", "query", "results", "result0",
                        "result1", "reason", "note", "state0", "state1")
                fun bounds(name: String, x: Int, y: Int, width: Int, height: Int) {
                    val n = tag(name).fetchSemanticsNode()
                    val pos = n.positionInRoot - frame.topLeft
                    check(pos.x == x.toFloat() && pos.y == y.toFloat() && n.size.width == width && n.size.height == height) {
                        "$name $pos ${n.size}"
                    }
                }
                if (w == 390 && scale == 1f && sample == OutletSample.A) {
                    bounds("heading", 0, 0, 390, 56)
                    if (empty) {
                        bounds("body", 0, 56, 390, 724)
                        bounds("nav", 0, 780, 390, 64)
                        bounds("tabs", 16, 68, 358, 56)
                        bounds("empty", 16, 136, 358, 240)
                        bounds("add", 16, 328, 358, 48)
                        bounds("shortcut", 259, 8, 115, 40)
                        bounds("find", 223, 16, 24, 24)
                    } else {
                        bounds("body", 0, 56, 390, 700)
                        bounds("footer", 0, 756, 390, 88)
                        bounds("submit", 16, 768, 358, 56)
                        bounds("banner", 16, 68, 358, 60)
                        bounds("query", 16, 140, 358, 48)
                        bounds("results", 16, 200, 358, 144)
                        bounds("result0", 32, 216, 326, 52)
                        bounds("result1", 32, 276, 326, 52)
                        bounds("reason", 16, 356, 358, 94)
                        bounds("note", 16, 462, 358, 94)
                    }
                }
                // Start frame
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                val last = tag(if (empty) "add" else "note").assertIsDisplayed().fetchSemanticsNode()
                check(last.boundsInRoot.height == last.size.height.toFloat())
                check(last.boundsInRoot.bottom <= tag(if (empty) "nav" else "footer").fetchSemanticsNode().boundsInRoot.top)
                // End frame
                val fixed = if (empty) listOf("shortcut", "find", "nav") else listOf("submit")
                fixed.forEach { tag(it).assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() } }
                val slots = if (empty) listOf("tabs") else listOf("query", "result0", "result1", "reason", "note")
                slots.forEach {
                    tag(it).performScrollTo().assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() }
                }
                rule.runOnIdle { check(events.isEmpty() && input.requestInputMode(InputMode.Keyboard)) }
                val trigger = if (empty) tag("add").performScrollTo() else tag("back")
                trigger.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                trigger.assertIsDisplayed().performTouchInput { click() }
                val expected = if (empty) OutletMarker.Extra26 else OutletMarker.Empty24
                rule.runOnIdle { check(events == listOf(expected)) }
                checkValues(board, sample)
            }
        }
    }
}
