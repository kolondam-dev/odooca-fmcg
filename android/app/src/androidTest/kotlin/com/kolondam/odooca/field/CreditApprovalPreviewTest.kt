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


class CreditApprovalPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(board: CreditScene, sample: CreditSample) {
        val count = if (board == CreditScene.Order) 0 else 2
        rule.onAllNodes(hasClickAction()).assertCountEquals(count)
        rule.onAllNodes(hasClickAction(),true).assertCountEquals(count)
        rule.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
        fun labels(s: CreditSample) = when (board) {
            CreditScene.Order -> listOf(s.invoice,s.outlet,"Total Rp "+s.overdue)
            CreditScene.Request -> listOf(s.overdue,s.reason)
            CreditScene.Tiers -> listOf(s.discount)
            CreditScene.Audit -> listOf(s.order,s.time)
        }
        for (s in CreditSample.entries) for (label in labels(s)) {
            val found = rule.onAllNodesWithText(label,substring = true,useUnmergedTree = true).fetchSemanticsNodes()
            check(found.isNotEmpty() == (s == sample)) { label }
        }
        if (board == CreditScene.Order) {
            check(lockedOrderReference == CreditMarker.Preview64)
            rule.onNodeWithTag("locked").assertIsNotEnabled()
        }
        if (board == CreditScene.Audit) {
            rule.onNodeWithText("Ditolak BM").assertExists()
            rule.onNodeWithText("Tier 1: Disetujui",substring = true).assertExists()
        }
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(CreditSample.A)
        val page = androidx.compose.runtime.mutableStateOf(CreditScene.Order)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { CreditExample(page.value, active.value) } }
        }
        for (board in CreditScene.entries) for (sample in listOf(CreditSample.A, CreditSample.B, CreditSample.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in CreditScene.entries) for (sample in CreditSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<CreditMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { CreditExample(board, sample) { events.add(it) } }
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
                val passive = when (board) {
                    CreditScene.Order -> listOf("banner","summary","credit")
                    CreditScene.Request -> listOf("summary","field","calendar","photo")
                    CreditScene.Tiers -> listOf("banner","summary","tier2","field")
                    CreditScene.Audit -> listOf("summary","approved","rejected")
                }
                val tags = listOf("header","back","body","valuesummary") + passive + when (board) {
                    CreditScene.Order -> listOf("footer","ask","locked")
                    CreditScene.Request -> listOf("pill","footer","next")
                    CreditScene.Tiers -> listOf("next")
                    CreditScene.Audit -> listOf("approvedIcon","rejectedIcon","pill","footer","next")
                }
                if (w == 390 && scale == 1f && sample == CreditSample.A) {
                    check(tag("header").fetchSemanticsNode().size.height == 56)
                    check(tag("summary").fetchSemanticsNode().size.height == 108)
                    if (board == CreditScene.Request) {
                        check(tag("calendar").fetchSemanticsNode().size.height == 260)
                        check(tag("photo").fetchSemanticsNode().size.height == 80)
                    }
                    if (board == CreditScene.Audit) for (id in listOf("approved","rejected"))
                        check(tag(id).fetchSemanticsNode().size.height == 42)
                }
                // Initial frame
                fun inactive(id: String) {
                    tag(id).assertHasNoClickAction().assert(!isFocusable()).assertIsDisplayed().performTouchInput { click() }
                }
                for (id in passive) {
                    tag(id).performScrollTo()
                    rule.waitForIdle()
                    inactive(id)
                }
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
                rule.waitForIdle()
                if (board == CreditScene.Order) listOf("back","ask","locked").forEach { inactive(it) }
                rule.runOnIdle { check(events.isEmpty()) }
                if (board == CreditScene.Request && scale == 2f) {
                    tag("weekGrid").performSemanticsAction(SemanticsActions.ScrollBy) { it(1000f,0f) }
                    rule.waitForIdle()
                    rule.onNodeWithText("Min",useUnmergedTree = true).assertIsDisplayed()
                }
                // Final frame
                if (board != CreditScene.Order) {
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    for (id in listOf("back","next")) {
                        tag(id).performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                        tag(id).assertIsDisplayed().performTouchInput { click() }
                        rule.runOnIdle {
                            val expected = if (id == "back") CreditMarker.Previous else when (board) {
                                CreditScene.Request -> CreditMarker.Preview65
                                CreditScene.Tiers -> CreditMarker.Preview66
                                CreditScene.Audit -> CreditMarker.Preview67
                                else -> error("Locked")
                            }
                            check(events == listOf(expected))
                            events.clear()
                            input.requestInputMode(InputMode.Keyboard)
                        }
                    }
                    rule.runOnIdle { input.requestInputMode(InputMode.Touch) }
                }
                verify(board,sample)
            }
        }
    }
}
