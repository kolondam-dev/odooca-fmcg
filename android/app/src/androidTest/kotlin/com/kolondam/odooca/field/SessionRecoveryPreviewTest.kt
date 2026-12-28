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


class SessionRecoveryPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(board: RecoveryBoard, sample: RouteSample) {
        val sheet = board == RecoveryBoard.Sheet
        rule.onAllNodes(hasClickAction()).assertCountEquals(if (sheet) 0 else 2)
        rule.onAllNodes(SemanticsMatcher("editable") {
            SemanticsActions.SetText in it.config || SemanticsProperties.EditableText in it.config
        }, true).assertCountEquals(0)
        rule.onNodeWithTag("row1").assertDoesNotExist()
        rule.onNodeWithTag("tab0").assertDoesNotExist()
        rule.onNodeWithText("Beranda").assertDoesNotExist()
        if (sheet) {
            rule.onNodeWithText("Sesi berakhir").assertExists()
            rule.onNodeWithText("Masuk kembali dengan akun asal untuk membuka antrean yang tersimpan.").assertExists()
            rule.onNodeWithText("Masuk lagi").assertHasNoClickAction()
            rule.onNodeWithText(sample.names[1], useUnmergedTree = true).assertExists()
        } else {
            rule.onNodeWithText(sample.exampleAccount).assertExists()
            rule.onNodeWithText("•••••••••••• (PIN Sesi Odoo)").assertHasNoClickAction()
            rule.onNodeWithText("Aman: Seluruh 3 item transaksi offline di perangkat tidak akan terhapus.").assertExists()
            rule.onNodeWithTag("mask").assert(!isFocusable())
        }
        val other = if (sample == RouteSample.A) RouteSample.B else RouteSample.A
        rule.onNodeWithText(other.exampleAccount, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText(other.names[1], useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(RouteSample.A)
        val page = androidx.compose.runtime.mutableStateOf(RecoveryBoard.Sheet)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { SessionRecoveryExample(page.value, active.value) } }
        }
        for (board in RecoveryBoard.entries) for (sample in listOf(RouteSample.A, RouteSample.B, RouteSample.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in RecoveryBoard.entries) for (sample in RouteSample.entries) {
            val sheet = board == RecoveryBoard.Sheet
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<RecoveryMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { SessionRecoveryExample(board, sample) { events.add(it) } }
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
                if (w == 390 && scale == 1f && sample == RouteSample.A) {
                    if (sheet) {
                        bounds("scrim", 0, 0, 390, 844)
                        bounds("sheet", 0, 644, 390, 200)
                        bounds("recovery", 16, 672, 358, 148)
                        bounds("recoveryButton", 32, 756, 326, 48)
                    } else {
                        bounds("titleBar", 0, 0, 390, 56)
                        bounds("notice", 16, 68, 358, 42)
                        bounds("summary", 16, 124, 358, 108)
                        bounds("mask", 16, 244, 358, 94)
                        bounds("offlineSample", 16, 350, 358, 42)
                        bounds("recoveryButton", 16, 768, 358, 48)
                    }
                }
                // Initial frame
                tag(if (sheet) "sheet" else "content").performSemanticsAction(SemanticsActions.ScrollBy) {
                    it(0f, 10000f)
                }
                rule.waitForIdle()
                tag("recoveryButton").assertIsDisplayed()
                // Final frame
                if (sheet) {
                    val background = tag("tabs").fetchSemanticsNode().positionInRoot
                    for (id in listOf("row1", "tab0")) {
                        val point = tag(id).fetchSemanticsNode().positionInRoot - frame.topLeft
                        tag("frame").performTouchInput { click(point + androidx.compose.ui.geometry.Offset(20f, 20f)) }
                    }
                    tag("frame").performTouchInput { swipeUp() }
                    tag("recoveryButton").assertHasNoClickAction().performTouchInput { click() }
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    for (id in listOf("row1", "tab0")) {
                        val node = tag(id)
                        if (SemanticsActions.RequestFocus in node.fetchSemanticsNode().config) {
                            node.performSemanticsAction(SemanticsActions.RequestFocus)
                        }
                        node.assert(!isFocused())
                    }
                    check(background == tag("tabs").fetchSemanticsNode().positionInRoot)
                    rule.runOnIdle { check(events.isEmpty()) }
                } else {
                    for (id in listOf("notice", "summary", "mask", "offlineSample")) {
                        tag(id).performScrollTo().assertIsDisplayed().assertHasNoClickAction().performTouchInput { click() }
                    }
                    rule.runOnIdle { check(events.isEmpty()) }
                    for (id in listOf("previous", "recoveryButton")) {
                        rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                        tag(id).performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                        tag(id).performTouchInput { click() }
                    }
                    rule.runOnIdle { check(events == listOf(RecoveryMarker.Previous, RecoveryMarker.PreviewSyncQueue61)) }
                }
                rule.runOnIdle { input.requestInputMode(InputMode.Touch) }
                verify(board, sample)
            }
        }
    }
}
