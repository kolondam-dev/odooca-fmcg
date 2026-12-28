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


class VisitCollectionPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun checkValues(board: CollectionBoard, s: CollectionSample) {
        val other = if (s == CollectionSample.A) CollectionSample.B else CollectionSample.A
        val expected = when (board) {
            CollectionBoard.Allocation -> s.billing.invoices.map { it.substringBefore(" · ") } +
                s.allocations + listOf(s.billing.total, s.paid, s.remainder, "Transfer")
            CollectionBoard.Proof -> s.proof + listOf(s.billing.total, s.paid, s.remainder, "Screenshot terlampir")
            CollectionBoard.Reason -> listOf(s.invoice + " · Sisa " + s.remainder, "9 November 2026", "Dipilih")
            CollectionBoard.Calendar -> listOf("November 2026", "Pilih 9 Nov 2026") + (1..30).map { it.toString() }
        }
        expected.forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertExists() }
        for (v in other.proof + listOf(other.invoice, other.paid, other.remainder, other.billing.total)) {
            rule.onNodeWithText(v, substring = true, useUnmergedTree = true).assertDoesNotExist()
        }
        val target = when (board) {
            CollectionBoard.Allocation -> "footer"
            CollectionBoard.Reason -> "sheet"
            else -> null
        }
        rule.onAllNodes(hasClickAction(), true).assertCountEquals(if (target == null) 0 else 1)
        if (target != null) rule.onNode(hasClickAction(), true).assert(hasTestTag(target))
        rule.onAllNodes(SemanticsMatcher("editable or long press") {
            SemanticsActions.SetText in it.config || SemanticsActions.OnLongClick in it.config ||
                SemanticsProperties.EditableText in it.config
        }, true).assertCountEquals(0)
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(CollectionSample.A)
        val page = androidx.compose.runtime.mutableStateOf(CollectionBoard.Allocation)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { VisitCollectionExample(page.value, active.value) } }
        }
        for (board in CollectionBoard.entries) {
            for (s in listOf(CollectionSample.A, CollectionSample.B, CollectionSample.A)) {
                rule.runOnIdle { page.value = board; active.value = s }
                checkValues(board, s)
            }
        }
    }

    @Test fun displayMatrix() {
        for (board in CollectionBoard.entries) for (sample in CollectionSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<CollectionMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame")) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { VisitCollectionExample(board, sample) { events.add(it) } }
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
                val sheet = board == CollectionBoard.Reason || board == CollectionBoard.Calendar
                val tags = when (board) {
                    CollectionBoard.Allocation -> listOf("heading", "body", "footer", "method", "invoice0", "invoice1",
                        "summary", "unpaid", "save") + if (sample == CollectionSample.A) listOf("invoice2") else emptyList()
                    CollectionBoard.Proof -> listOf("heading", "body", "footer", "summary", "detail", "field0", "field1",
                        "field2", "attached", "change", "save")
                    CollectionBoard.Reason -> listOf("scrim", "sheet", "reason", "reasonSave")
                    CollectionBoard.Calendar -> listOf("scrim", "sheet", "calendar", "day5", "day9", "cancel", "pick")
                }
                fun bounds(name: String, x: Int, y: Int, width: Int, height: Int) {
                    val n = tag(name).fetchSemanticsNode()
                    val pos = n.positionInRoot - frame.topLeft
                    check(pos.x == x.toFloat() && pos.y == y.toFloat() && n.size.width == width && n.size.height == height) {
                        "$name $pos ${n.size}"
                    }
                }
                if (w == 390 && scale == 1f && sample == CollectionSample.A) {
                    if (sheet) bounds("scrim", 0, 0, 390, 844) else bounds("heading", 0, 0, 390, 56)
                    when (board) {
                        CollectionBoard.Allocation -> {
                            bounds("body", 0, 56, 390, 632)
                            bounds("footer", 0, 688, 390, 156)
                            bounds("method", 16, 68, 358, 108)
                            repeat(3) { bounds("invoice$it", 16, 186 + it * 158, 358, 148) }
                            bounds("summary", 16, 660, 358, 116)
                        }
                        CollectionBoard.Proof -> {
                            bounds("body", 0, 56, 390, 700)
                            bounds("footer", 0, 756, 390, 88)
                            bounds("summary", 16, 68, 358, 116)
                            bounds("detail", 16, 196, 358, 502)
                            bounds("attached", 32, 554, 157, 128)
                            bounds("change", 201, 554, 157, 128)
                        }
                        CollectionBoard.Reason -> {
                            bounds("sheet", 0, 494, 390, 350)
                            bounds("reason", 16, 552, 358, 268)
                        }
                        CollectionBoard.Calendar -> {
                            bounds("sheet", 0, 318, 390, 526)
                            bounds("calendar", 16, 376, 358, 380)
                            bounds("day5", 173, 516, 44, 44)
                            bounds("day9", 20, 564, 44, 44)
                            bounds("pick", 148, 764, 226, 56)
                        }
                    }
                }
                // Start frame
                if (sheet) tag("scrim").performTouchInput { click(androidx.compose.ui.geometry.Offset(24f, 18f)) }
                else tag("heading").performTouchInput { click() }
                val scroll = tag(if (sheet) "sheet" else "body")
                scroll.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                val last = when (board) {
                    CollectionBoard.Allocation -> "summary"
                    CollectionBoard.Proof -> "change"
                    CollectionBoard.Reason -> "reasonSave"
                    CollectionBoard.Calendar -> "pick"
                }
                val node = tag(last).assertIsDisplayed().fetchSemanticsNode()
                check(node.boundsInRoot.height == node.size.height.toFloat())
                // End frame
                if (board == CollectionBoard.Proof) {
                    listOf("attached", "change", "save", "field2").forEach { tag(it).performTouchInput { click() } }
                }
                if (board == CollectionBoard.Calendar) {
                    tag("day9").assertIsSelected()
                    listOf("pick", "cancel", "day5", "day9").forEach {
                        tag(it).performScrollTo().assertIsDisplayed().performTouchInput { click() }
                    }
                }
                if (board == CollectionBoard.Allocation) {
                    tag("method").performScrollTo().performTouchInput { click() }
                    tag("invoice0").performScrollTo().performTouchInput { click() }
                }
                rule.runOnIdle { check(events.isEmpty()) }
                val expected = when (board) {
                    CollectionBoard.Allocation -> listOf(CollectionMarker.Preview31, CollectionMarker.Overlay32)
                    CollectionBoard.Reason -> listOf(CollectionMarker.Overlay33)
                    else -> emptyList()
                }
                if (expected.isNotEmpty()) {
                    val parent = tag(if (sheet) "sheet" else "footer")
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    parent.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    parent.performTouchInput { click() }
                }
                rule.runOnIdle { check(events == expected) }
                checkValues(board, sample)
            }
        }
    }
}
