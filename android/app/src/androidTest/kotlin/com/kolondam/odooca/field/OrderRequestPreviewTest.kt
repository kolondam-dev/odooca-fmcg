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


class OrderRequestPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(board: RequestScene, sample: RequestSample) {
        val history = board == RequestScene.History
        rule.onAllNodes(hasClickAction()).assertCountEquals(if (history) 1 else 0)
        rule.onAllNodes(hasClickAction(),useUnmergedTree = true).assertCountEquals(if (history) 1 else 0)
        rule.onAllNodes(hasSetTextAction(),useUnmergedTree = true).assertCountEquals(0)
        val old = RequestSample.entries.first { it != sample }
        fun labels(s: RequestSample) = if (history) listOf(
            "SO ${s.outlet} · Rp ${s.footer}","Torabikka Duo 25g · Rp ${s.line}",
            "SO ${s.outlet} · Rp ${s.credit}","${s.draft} · Rp ${s.extra}")
        else listOf("${s.draft} · SO draft","Rp ${s.amount}","−Rp ${s.extra}",
            "Diskon dipotong Rp ${s.note} sesuai plafon SPV")
        labels(sample).forEach { rule.onNodeWithText(it,useUnmergedTree = true).assertExists() }
        labels(old).forEach { rule.onNodeWithText(it,useUnmergedTree = true).assertDoesNotExist() }
        rule.onAllNodesWithText("Ditolak",useUnmergedTree = true).assertCountEquals(1)
        rule.onAllNodesWithText("Menunggu",useUnmergedTree = true).assertCountEquals(if (history) 4 else 0)
        if (history) {
            rule.onNodeWithTag("tab0").assertIsSelected()
            rule.onNodeWithTag("tab1").assertIsNotSelected()
            rule.onNodeWithTag("fix",true).assertHasNoClickAction()
        }
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(RequestSample.A)
        val page = androidx.compose.runtime.mutableStateOf(RequestScene.History)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { OrderRequestExample(page.value, active.value) } }
        }
        for (board in RequestScene.entries) for (sample in listOf(RequestSample.A, RequestSample.B, RequestSample.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in RequestScene.entries) for (sample in RequestSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<RequestMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { OrderRequestExample(board, sample) { events.add(it) } }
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
                val history = board == RequestScene.History
                val tags = listOf("header","back","body") + if (history)
                    listOf("tabs","tab0","tab1","card0","head0","status0","card1","head1","status1",
                        "card2","head2","status2","card3","head3","status3","fix")
                else listOf("rejected","banner","draft","row0","row1","edit","discount","note","field","footer","send")
                if (w == 390 && scale == 1f) {
                    check(tag("header").fetchSemanticsNode().size.height == 56)
                    check(tag("body").fetchSemanticsNode().size.height == if (history) 788 else 700)
                }
                // Initial frame
                fun passive(id: String) {
                    tag(id).assertHasNoClickAction().assert(!isFocusable()).performTouchInput { click() }
                }
                passive("back")
                val ids = if (history) listOf("tab0","tab1","card0","card1","card2")
                    else listOf("banner","row0","row1","edit","discount","field")
                for (id in ids) {
                    tag(id).performScrollTo()
                    rule.waitForIdle()
                    passive(id)
                }
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
                rule.waitForIdle()
                if (!history) {
                    passive("rejected")
                    passive("send")
                    tag("field").assertIsDisplayed()
                }
                rule.runOnIdle { check(events.isEmpty()) }
                // Final frame
                if (history) {
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    tag("card3").performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    for (id in listOf("head3","fix")) {
                        tag(id).performScrollTo().assertIsDisplayed().performTouchInput { click() }
                        rule.runOnIdle {
                            check(events == listOf(RequestMarker.Preview44))
                            events.clear()
                        }
                    }
                    rule.runOnIdle { input.requestInputMode(InputMode.Touch) }
                }
                verify(board,sample)
            }
        }
    }
}
