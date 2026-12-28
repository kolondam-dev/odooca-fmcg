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


class AttendanceAreaPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun actions(board: AreaBoard) = when (board) {
        AreaBoard.Home -> listOf("cta" to AreaMarker.PreviewArea04)
        AreaBoard.Inside -> listOf("bar" to AreaMarker.PreviewRules07, "back" to AreaMarker.PreviewHome03)
        AreaBoard.Outside -> emptyList()
    }

    private fun verify(board: AreaBoard, sample: AreaSample) {
        rule.onAllNodes(hasClickAction(), true).assertCountEquals(actions(board).size)
        rule.onAllNodes(hasSetTextAction(), true).assertCountEquals(0)
        fun text(value: String) = rule.onNodeWithText(value, useUnmergedTree = true)
        val other = if (sample == AreaSample.A) AreaSample.B else AreaSample.A
        if (board == AreaBoard.Home) {
            text("Selamat pagi, ${sample.agent}").assertExists()
            text("Selamat pagi, ${other.agent}").assertDoesNotExist()
            text("Wajib").assertExists()
            rule.onAllNodesWithText("–", useUnmergedTree = true).assertCountEquals(3)
            repeat(4) {
                val tab = rule.onNodeWithTag("tab$it", true)
                if (it == 0) tab.assertIsSelected() else tab.assertIsNotSelected()
            }
        } else {
            text(sample.street).assertExists()
            text(other.street).assertDoesNotExist()
            text("Ambil selfie").assertExists()
            if (board == AreaBoard.Outside) {
                text("Di luar area · 340 m dari batas").assertExists()
                text("Di luar area absen").assertExists()
                text("Perbarui lokasi").assertExists()
                rule.onNodeWithTag("cta", true).assertIsNotEnabled()
                text(sample.office).assertDoesNotExist()
            } else {
                text("Di dalam area · 12 m dari titik absen").assertExists()
                text(sample.office).assertExists()
                text(other.office).assertDoesNotExist()
            }
        }
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(AreaSample.A)
        val page = androidx.compose.runtime.mutableStateOf(AreaBoard.Home)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { AttendanceAreaExample(page.value, active.value) } }
        }
        for (board in AreaBoard.entries) for (sample in listOf(AreaSample.A, AreaSample.B, AreaSample.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in AreaBoard.entries) for (sample in AreaSample.entries) {
            val home = board == AreaBoard.Home
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<AreaMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { AttendanceAreaExample(board, sample) { events.add(it) } }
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
                if (w == 390 && scale == 1f && sample == AreaSample.A) {
                    val outside = board == AreaBoard.Outside
                    val top = if (home) 64 else 56
                    val bottom = if (home) 692 else if (outside) 688 else 756
                    bounds("header", 0, 0, 390, top)
                    bounds("body", 0, top, 390, bottom - top)
                    bounds("bar", 0, bottom, 390, if (outside) 156 else 88)
                    bounds("cta", 16, if (home) 704 else 768, 358, 56)
                    if (home) {
                        bounds("work", 16, 76, 358, 221)
                        repeat(3) { bounds("step$it", 32, 127 + it * 56, 326, 42) }
                        bounds("stats", 16, 309, 358, 108)
                        bounds("nav", 0, 780, 390, 64)
                    } else {
                        bounds("map", 16, 68, 358, if (outside) 200 else 300)
                        bounds("status", 16, if (outside) 280 else 380, if (outside) 194 else 224, 24)
                        bounds("address", 16, if (outside) 408 else 416, 358, 94)
                        bounds("field", 16, if (outside) 432 else 440, 358, 48)
                        if (outside) {
                            bounds("notice", 16, 316, 358, 80)
                            bounds("refresh", 16, 700, 358, 56)
                        }
                    }
                }
                val cards = when (board) {
                    AreaBoard.Home -> listOf("work", "step0", "step1", "step2", "stats")
                    AreaBoard.Inside -> listOf("map", "status", "field", "address")
                    AreaBoard.Outside -> listOf("map", "status", "notice", "field", "address")
                }
                // Initial frame
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                val last = tag(cards.last()).assertIsDisplayed().fetchSemanticsNode()
                check(last.boundsInRoot.bottom <= tag("bar").fetchSemanticsNode().boundsInRoot.top)
                // Final frame
                val actions = actions(board)
                for (id in cards) {
                    tag(id).performScrollTo().assertHasNoClickAction().performTouchInput { click() }
                }
                val controls = when (board) {
                    AreaBoard.Home -> listOf("header", "tab0", "tab1", "tab2", "tab3")
                    AreaBoard.Inside -> listOf("info")
                    AreaBoard.Outside -> listOf("back", "info", "refresh", "cta", "bar")
                }
                for (id in controls) {
                    val target = tag(id).assertHasNoClickAction().assertIsDisplayed()
                    check(!target.fetchSemanticsNode().config.contains(SemanticsActions.RequestFocus))
                    target.performTouchInput { click() }
                }
                rule.runOnIdle { check(events.isEmpty()) }
                val expected = mutableListOf<AreaMarker>()
                for ((id, marker) in actions) {
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    tag(id).performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    tag(id).assertIsDisplayed().performTouchInput { click() }
                    expected.add(marker)
                    rule.runOnIdle { check(events == expected) }
                }
                rule.runOnIdle { input.requestInputMode(InputMode.Touch) }
                verify(board, sample)
            }
        }
    }
}
