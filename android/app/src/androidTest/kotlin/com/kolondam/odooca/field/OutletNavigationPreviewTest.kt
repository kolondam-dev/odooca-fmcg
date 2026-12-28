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


class OutletNavigationPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun checkValues(board: RouteBoard, s: RouteSample) {
        val other = if (s == RouteSample.A) RouteSample.B else RouteSample.A
        val offline = board == RouteBoard.Offline
        val expected = if (offline) s.names + s.addresses + listOf("Semua 3", "Belum 2", "Beranda", "Sales",
            "HRIS", "Lainnya", "Offline · 2 item menunggu kirim", "Selesai", "Berikutnya", "Belum",
            "08.20", "09.15", "10.30", "0,3 km", "0,1 km", "0,2 km")
        else listOf("Navigasi", s.names[1], s.addresses[1], "0,1 km (garis lurus)", "Buka di Google Maps",
            "Saya sudah tiba · Check-in")
        expected.forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertExists() }
        (other.names + other.addresses).forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertDoesNotExist() }
        rule.onAllNodes(hasClickAction(), true).assertCountEquals(if (offline) 0 else 1)
        if (offline) {
            rule.onAllNodes(isSelected(), true).assertCountEquals(2)
        } else {
            rule.onNode(hasClickAction(), true).assert(hasTestTag("back"))
            rule.onNodeWithContentDescription("Ilustrasi posisi toko dan pengunjung").assertExists()
        }
        rule.onAllNodes(SemanticsMatcher("editable or long press") {
            SemanticsActions.SetText in it.config || SemanticsActions.OnLongClick in it.config ||
                SemanticsProperties.EditableText in it.config
        }, true).assertCountEquals(0)
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(RouteSample.A)
        val page = androidx.compose.runtime.mutableStateOf(RouteBoard.Offline)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { OutletNavigationExample(page.value, active.value) } }
        }
        for (board in RouteBoard.entries) {
            for (s in listOf(RouteSample.A, RouteSample.B, RouteSample.A)) {
                rule.runOnIdle { page.value = board; active.value = s }
                checkValues(board, s)
            }
        }
    }

    @Test fun displayMatrix() {
        for (board in RouteBoard.entries) for (sample in RouteSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<RouteMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame")) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { OutletNavigationExample(board, sample) { events.add(it) } }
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
                val offline = board == RouteBoard.Offline
                val tags = if (offline) listOf("heading", "body", "nav", "tabs", "banner", "row0", "row1", "row2",
                    "state0", "state1", "state2", "shortcut", "find")
                    else listOf("heading", "body", "footer", "arrived", "map", "info", "maps")
                fun bounds(name: String, x: Int, y: Int, width: Int, height: Int) {
                    val n = tag(name).fetchSemanticsNode()
                    val pos = n.positionInRoot - frame.topLeft
                    check(pos.x == x.toFloat() && pos.y == y.toFloat() && n.size.width == width && n.size.height == height) {
                        "$name $pos ${n.size}"
                    }
                }
                if (w == 390 && scale == 1f && sample == RouteSample.A) {
                    bounds("heading", 0, 0, 390, 56)
                    if (offline) {
                        bounds("body", 0, 98, 390, 682)
                        bounds("nav", 0, 780, 390, 64)
                        bounds("tabs", 16, 110, 358, 56)
                        bounds("banner", 0, 56, 358, 42)
                        repeat(3) { bounds("row$it", 16, 178 + 140 * it, 358, 128) }
                    } else {
                        bounds("body", 0, 56, 390, 700)
                        bounds("footer", 0, 756, 390, 88)
                        bounds("arrived", 16, 768, 358, 56)
                        bounds("map", 16, 68, 358, 300)
                        bounds("info", 16, 380, 358, 98)
                        bounds("maps", 16, 490, 358, 56)
                    }
                }
                // Start frame
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                val last = tag(if (offline) "row2" else "maps").assertIsDisplayed().fetchSemanticsNode()
                check(last.boundsInRoot.height == last.size.height.toFloat())
                check(last.boundsInRoot.bottom <= tag(if (offline) "nav" else "footer").fetchSemanticsNode().boundsInRoot.top)
                // End frame
                val fixed = if (offline) listOf("shortcut", "find", "banner", "nav") else listOf("arrived")
                fixed.forEach { tag(it).assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() } }
                val slots = if (offline) listOf("tabs", "row0", "row1", "row2") else listOf("map", "info", "maps")
                slots.forEach {
                    tag(it).performScrollTo().assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() }
                }
                rule.runOnIdle { check(events.isEmpty()) }
                if (!offline) {
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    val trigger = tag("back")
                    trigger.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    trigger.assertIsDisplayed().performTouchInput { click() }
                    rule.runOnIdle { check(events == listOf(RouteMarker.BackToOutlet)) }
                }
                checkValues(board, sample)
            }
        }
    }
}
