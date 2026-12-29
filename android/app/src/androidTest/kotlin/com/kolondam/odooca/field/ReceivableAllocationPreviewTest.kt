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


class ReceivableAllocationPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(board: AllocationPage, sample: AllocationSample) {
        val allocation = board == AllocationPage.Allocation
        rule.onAllNodes(hasClickAction()).assertCountEquals(2)
        rule.onAllNodes(hasClickAction(),true).assertCountEquals(2)
        rule.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
        check(sample.outlet.isNotBlank())
        for (s in AllocationSample.entries) {
            for (value in listOf(s.first,s.second,"Rp "+s.paid,"Rp "+s.remaining,"Saldo Rp"+s.balance)) {
                val nodes = rule.onAllNodesWithText(value,substring = true,useUnmergedTree = true).fetchSemanticsNodes()
                check(nodes.isNotEmpty() == (s == sample)) { value }
            }
        }
        rule.onNodeWithText("Rp "+if (allocation) sample.paid else sample.total).assertExists()
        rule.onAllNodesWithText("Belum dipilih").assertCountEquals(2)
        if (allocation) {
            rule.onNodeWithText("Lunas").assertExists()
            rule.onNodeWithText("Alokasi Rp 0",substring = true).assertExists()
            rule.onNodeWithTag("Tunai").assertIsSelected()
            for (id in listOf("Giro","Transfer")) rule.onNodeWithTag(id).assertIsNotSelected()
        }
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(AllocationSample.A)
        val page = androidx.compose.runtime.mutableStateOf(AllocationPage.Aging)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { AllocationExample(page.value, active.value) } }
        }
        for (board in AllocationPage.entries) for (sample in listOf(AllocationSample.A, AllocationSample.B, AllocationSample.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in AllocationPage.entries) for (sample in AllocationSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<AllocationMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { AllocationExample(board, sample) { events.add(it) } }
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
                val allocation = board == AllocationPage.Allocation
                val passive = listOf("summary","invoice0","status0","invoice1","status1") +
                    if (allocation) listOf("method","Tunai","Giro","Transfer") else emptyList()
                val tags = listOf("header","back","body","summary","amount","invoice0","status0","balance0",
                    "title0","invoice1","status1","balance1","title1","footer","next") +
                    if (allocation) listOf("method","options","Tunai","Giro","Transfer","paid") else emptyList()
                if (w == 390 && scale == 1f) {
                    check(tag("header").fetchSemanticsNode().size.height == 56)
                    for (id in listOf("summary","invoice0","invoice1") + if (allocation) listOf("method") else emptyList())
                        check(tag(id).fetchSemanticsNode().size.height == 108) { id }
                    check(tag("next").fetchSemanticsNode().size.height == 48)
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
                rule.runOnIdle { check(events.isEmpty()) }
                // Final frame
                rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                for (id in listOf("back","next")) {
                    tag(id).performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    val expected = if (id == "back") AllocationMarker.Previous
                        else if (allocation) AllocationMarker.Preview73 else AllocationMarker.Preview68
                    tag(id).assertIsDisplayed().performTouchInput { click() }
                    rule.runOnIdle {
                        check(events == listOf(expected))
                        events.clear()
                        input.requestInputMode(InputMode.Keyboard)
                    }
                    tag(id).performClick()
                    rule.runOnIdle {
                        check(events == listOf(expected))
                        events.clear()
                    }
                }
                rule.runOnIdle { input.requestInputMode(InputMode.Touch) }
                verify(board,sample)
            }
        }
    }
}
