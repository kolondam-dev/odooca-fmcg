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
import com.kolondam.odooca.field.designsystem.StockBadgePresentation
import org.junit.Rule
import org.junit.Test


class CanvasserOrderPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(sample: RouteSample) {
        rule.onAllNodes(hasClickAction()).assertCountEquals(1)
        rule.onAllNodes(hasClickAction(),true).assertCountEquals(1)
        rule.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
        rule.onNodeWithText("Order · "+sample.names[1]).assertExists()
        rule.onNodeWithText("Order · "+RouteSample.entries.first { it != sample }.names[1]).assertDoesNotExist()
        rule.onAllNodesWithContentDescription("Stok sistem belum diketahui",useUnmergedTree = true)
            .assertCountEquals(if (sample == RouteSample.B) 2 else 0)
        for (label in listOf("Stok sistem: 84 karton, 0 pcs","Stok sistem: 15 karton, 4 pak, 12 pcs")) {
            rule.onAllNodesWithContentDescription(label,useUnmergedTree = true)
                .assertCountEquals(if (sample == RouteSample.A) 1 else 0)
        }
        for (label in listOf("Rp 2.550.000","Rp 1.700.000","3 SKU · Rp 5.300.385   Lihat",
            "Diskon footer · −Rp 50.000")) rule.onNodeWithText(label).assertExists()
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(RouteSample.A)
        val variant = androidx.compose.runtime.mutableStateOf(StockBadgePresentation.B)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { CanvasserOrderExample(active.value, variant.value) } }
        }
        for (choice in StockBadgePresentation.entries) {
            for (sample in listOf(RouteSample.A, RouteSample.B, RouteSample.A)) {
                rule.runOnIdle { active.value = sample; variant.value = choice }
                verify(sample)
            }
        }
    }

    @Test fun displayMatrix() {
        for (sample in RouteSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<OrderPosMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(sample, w, scale) {
                                    OdoocaTheme { CanvasserOrderExample(sample) { events.add(it) } }
                                }
                            }
                        }
                    }
                }
                rule.waitForIdle()
                fun tag(t: String) = rule.onNodeWithTag(t, true)
                val frame = tag("frame").fetchSemanticsNode().boundsInRoot
                check(frame.width == w.toFloat() && frame.height == 844f) { "Requires full mdpi frame: $frame" }
                verify(sample)
                val first = "MYR-RMA-01"
                val second = "MYR-BNG-02"
                val passive = listOf("search","banner",first,"stock-"+first,"subtotal-"+first,
                    second,"stock-"+second,"subtotal-"+second)
                val tags = listOf("header","back","body") + passive + listOf("footer","discount","view")
                if (sample == RouteSample.A && w == 390 && scale == 1f) {
                    for ((id,height) in mapOf("header" to 56,"body" to 628,"footer" to 160,
                        first to 236,second to 288)) check(tag(id).fetchSemanticsNode().size.height == height) { id }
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
                for (id in listOf("discount","view")) inactive(id)
                val subtotal = tag("subtotal-"+second).fetchSemanticsNode()
                check(subtotal.boundsInRoot.height == subtotal.size.height.toFloat())
                check(subtotal.boundsInRoot.bottom <= tag("footer").fetchSemanticsNode().boundsInRoot.top)
                rule.runOnIdle { check(events.isEmpty()) }
                // Final frame
                rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                tag("back").performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                tag("back").performTouchInput { click() }
                rule.runOnIdle {
                    check(events == listOf(OrderPosMarker.PreviewUnnumberedOutlet))
                    input.requestInputMode(InputMode.Touch)
                }
                verify(sample)
            }
        }
    }
}
