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


class CanvasserOutletPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun checkValues(s: RouteSample) {
        val other = if (s == RouteSample.A) RouteSample.B else RouteSample.A
        val expected = s.names + s.addresses + listOf("Semua 3", "Belum 2", "Beranda", "Sales",
            "HRIS", "Lainnya", "Delivery", "Selesai", "Berikutnya", "Belum",
            "08.20", "09.15", "10.30", "0,3 km", "0,1 km", "0,2 km")
        expected.forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertExists() }
        (other.names + other.addresses).forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertDoesNotExist() }
        rule.onNodeWithText("Offline", substring = true, useUnmergedTree = true).assertDoesNotExist()
        rule.onAllNodes(hasClickAction(), true).assertCountEquals(2)
        rule.onAllNodes(isSelected(), true).assertCountEquals(2)
        rule.onNodeWithTag("tab1", true).assertIsSelected()
        rule.onAllNodes(SemanticsMatcher("editable or long press") {
            SemanticsActions.SetText in it.config || SemanticsActions.OnLongClick in it.config ||
                SemanticsProperties.EditableText in it.config
        }, true).assertCountEquals(0)
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(RouteSample.A)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { CanvasserOutletExample(active.value) } }
        }
        for (s in listOf(RouteSample.A, RouteSample.B, RouteSample.A)) {
            rule.runOnIdle { active.value = s }
            checkValues(s)
        }
    }

    @Test fun displayMatrix() {
        for (sample in RouteSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<CanvasserMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame")) {
                                androidx.compose.runtime.key(sample, w, scale) {
                                    OdoocaTheme { CanvasserOutletExample(sample) { events.add(it) } }
                                }
                            }
                        }
                    }
                }
                rule.waitForIdle()
                fun tag(t: String) = rule.onNodeWithTag(t, true)
                val frame = tag("frame").fetchSemanticsNode().boundsInRoot
                check(frame.width == w.toFloat() && frame.height == 844f) { "Requires full mdpi frame: $frame" }
                checkValues(sample)
                fun bounds(name: String, x: Int, y: Int, width: Int, height: Int) {
                    val n = tag(name).fetchSemanticsNode()
                    val pos = n.positionInRoot - frame.topLeft
                    check(pos.x == x.toFloat() && pos.y == y.toFloat() && n.size.width == width && n.size.height == height) {
                        "$name $pos ${n.size}"
                    }
                }
                if (w == 390 && scale == 1f && sample == RouteSample.A) {
                    bounds("heading", 0, 0, 390, 56)
                    bounds("body", 0, 56, 390, 724)
                    bounds("nav", 0, 780, 390, 64)
                    bounds("tabs", 16, 68, 358, 56)
                    repeat(3) { bounds("row$it", 16, 136 + 140 * it, 358, 128) }
                    repeat(5) { bounds("tab$it", 78 * it, 780, 78, 64) }
                }
                // Start frame
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                val last = tag("row2").assertIsDisplayed().fetchSemanticsNode()
                check(last.boundsInRoot.height == last.size.height.toFloat())
                check(last.boundsInRoot.bottom <= tag("nav").fetchSemanticsNode().boundsInRoot.top)
                // End frame
                listOf("shortcut", "find", "tab1", "tab2", "tab3", "tab4").forEach {
                    tag(it).assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() }
                }
                listOf("tabs", "row0", "row2").forEach {
                    tag(it).performScrollTo().assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() }
                }
                rule.runOnIdle { check(events.isEmpty()) }
                val expected = mutableListOf<CanvasserMarker>()
                for ((id, marker) in listOf("tab0" to CanvasserMarker.PreviewCanvasserHome,
                    "row1" to CanvasserMarker.PreviewUnnumberedOrder)) {
                    val trigger = tag(id).assertHasClickAction()
                    if (id == "row1") trigger.performScrollTo()
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    trigger.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    trigger.assertIsDisplayed().performTouchInput { click() }
                    expected.add(marker)
                    rule.runOnIdle { check(events == expected) }
                }
                checkValues(sample)
            }
        }
    }
}
