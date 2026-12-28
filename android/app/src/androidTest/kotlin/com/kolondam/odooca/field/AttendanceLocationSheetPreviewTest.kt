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


class AttendanceLocationSheetPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(board: LocationOverlay, sample: AreaSample) {
        val rules = board == LocationOverlay.Rules
        rule.onAllNodes(hasClickAction()).assertCountEquals(if (rules) 1 else 0)
        rule.onNodeWithTag("underButton").assertDoesNotExist()
        rule.onNodeWithTag("back").assertDoesNotExist()
        rule.onNodeWithTag("bar").assertDoesNotExist()
        rule.onNodeWithText(sample.street, useUnmergedTree = true).assertExists()
        rule.onNodeWithText(sample.office, useUnmergedTree = true).assertExists()
        rule.onNodeWithText(sample.office).assertDoesNotExist()
        val other = if (sample == AreaSample.A) AreaSample.B else AreaSample.A
        rule.onNodeWithText(other.office, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText(listOf("Aturan geofence", "Akurasi lokasi rendah",
            "Akses lokasi ditolak")[board.ordinal]).assertExists()
        rule.onNodeWithText(listOf("Mengerti", "Ukur ulang", "Buka Pengaturan")[board.ordinal]).assertExists()
        rule.onAllNodesWithText("Selesai").assertCountEquals(if (rules) 3 else 0)
    }

    @Test fun isolatedTargets() {
        for (board in LocationOverlay.entries) {
            val events = mutableListOf<LocationMarker>()
            rule.runOnUiThread {
                rule.activity.setContent { OdoocaTheme { LocationUnderlay(board, AreaSample.A) { events.add(it) } } }
            }
            rule.onNodeWithTag("underButton").performTouchInput { click() }
            val target = if (board == LocationOverlay.Rules) LocationMarker.PreviewCamera09
                else LocationMarker.PreviewCamera10
            rule.runOnIdle { check(events == listOf(target)) }
        }
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(AreaSample.A)
        val page = androidx.compose.runtime.mutableStateOf(LocationOverlay.Rules)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { AttendanceLocationSheetExample(page.value, active.value) } }
        }
        for (board in LocationOverlay.entries) for (sample in listOf(AreaSample.A, AreaSample.B, AreaSample.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in LocationOverlay.entries) for (sample in AreaSample.entries) {
            val rules = board == LocationOverlay.Rules
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<LocationMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { AttendanceLocationSheetExample(board, sample) { events.add(it) } }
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
                fun bounds(name: String, x: Int, y: Int, width: Int, height: Int) {
                    val n = tag(name).fetchSemanticsNode()
                    val pos = n.positionInRoot - frame.topLeft
                    check(pos.x == x.toFloat() && pos.y == y.toFloat() && n.size.width == width && n.size.height == height) {
                        "$name $pos ${n.size}"
                    }
                }
                val top = if (rules) 424 else 604
                bounds("scrim", 0, 0, w, 844)
                bounds("sheet", 0, top, w, 844 - top)
                if (w == 390 && scale == 1f && sample == AreaSample.A) {
                    bounds("handle", 175, top + 12, 40, 4)
                    if (rules) {
                        bounds("rules", 16, 490, 358, 212)
                        repeat(3) { bounds("rule$it", 32, 506 + 64 * it, 326, 52) }
                        bounds("primary", 16, 714, 358, 56)
                    } else {
                        bounds("recovery", 16, 632, 358, 132)
                        bounds("primary", 32, 700, 326, 48)
                    }
                }
                val tags = listOf("scrim", "sheet", "handle", "title", "primary") +
                    if (rules) listOf("rules", "rule0", "rule1", "rule2") else listOf("recovery", "detail")
                // Initial frame
                val map = tag("map").fetchSemanticsNode().positionInRoot
                val behind = tag("underButton").fetchSemanticsNode().boundsInRoot
                val point = behind.center - frame.topLeft
                check(point.y > top)
                tag("frame").performTouchInput {
                    click(androidx.compose.ui.geometry.Offset(28f, 28f))
                    swipe(androidx.compose.ui.geometry.Offset(center.x, top - 20f),
                        androidx.compose.ui.geometry.Offset(center.x, 80f), 400)
                }
                tag("title").assertHasNoClickAction().performTouchInput { click() }
                val primary = tag("primary").fetchSemanticsNode().boundsInRoot
                val probe = if (primary.contains(behind.center)) point.copy(y = behind.bottom - frame.top - 2f) else point
                check(!primary.contains(probe + frame.topLeft))
                tag("frame").performTouchInput { click(probe) }
                rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                for (id in listOf("back", "bar", "body", "underButton")) {
                    val node = tag(id)
                    if (SemanticsActions.RequestFocus in node.fetchSemanticsNode().config) {
                        node.performSemanticsAction(SemanticsActions.RequestFocus)
                    }
                    node.assert(!isFocused())
                }
                check(map == tag("map").fetchSemanticsNode().positionInRoot)
                rule.runOnIdle { check(events.isEmpty()); input.requestInputMode(InputMode.Touch) }
                tag("sheet").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                val action = tag("primary").assertIsDisplayed().fetchSemanticsNode()
                check(action.boundsInRoot.height == action.size.height.toFloat())
                // Final frame
                if (rules) {
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    tag("primary").performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    tag("primary").performTouchInput { click() }
                    rule.onNodeWithTag("sheet").assertDoesNotExist()
                    rule.runOnIdle { check(events == listOf(LocationMarker.CloseOverlay)) }
                    rule.onNodeWithTag("underButton").performTouchInput { click() }
                    rule.runOnIdle {
                        check(events == listOf(LocationMarker.CloseOverlay, LocationMarker.PreviewCamera09))
                        input.requestInputMode(InputMode.Touch)
                    }
                } else {
                    tag("primary").assertHasNoClickAction().assert(!isFocusable()).performTouchInput { click() }
                    verify(board, sample)
                    rule.runOnIdle { check(events.isEmpty()) }
                }
            }
        }
    }
}
