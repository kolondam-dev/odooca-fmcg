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


class VisitBillingPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun values(sample: BillingSample) {
        val other = if (sample == BillingSample.A) BillingSample.B else BillingSample.A
        for (label in sample.invoices + sample.total + listOf("Berjalan", "Wajib ditagih hari ini",
            "Melebihi limit kredit Rp 25.000.000 (TOP 7 hari).", "Belum", "Terkunci",
            "Terbuka setelah penagihan atau pencatatan alasan tidak tertagih.", "Mulai penagihan")) {
            rule.onNodeWithText(label, useUnmergedTree = true).assertExists()
        }
        for (label in other.invoices + other.total) rule.onNodeWithText(label, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText("Tagihan").assertIsSelected()
        for (label in listOf("Check-in", "Order", "Selesai")) {
            rule.onNode(hasText(label) and hasAnyAncestor(hasTestTag("steps29"))).assertIsNotSelected()
        }
        rule.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
        rule.onNode(hasClickAction(), useUnmergedTree = true).assert(hasTestTag("prev29"))
        rule.onAllNodes(SemanticsMatcher("editable or long press") {
            SemanticsActions.SetText in it.config || SemanticsActions.OnLongClick in it.config ||
                SemanticsActions.InsertTextAtCursor in it.config || SemanticsProperties.EditableText in it.config
        }, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun switchSamplesWithoutChangingSteps() {
        val active = androidx.compose.runtime.mutableStateOf(BillingSample.A)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { VisitBillingExample(active.value) } }
        }
        for (sample in listOf(BillingSample.A, BillingSample.B, BillingSample.A)) {
            rule.runOnIdle { active.value = sample }
            values(sample)
        }
    }

    @Test fun displayMatrix() {
        for (sample in BillingSample.entries) for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
            val events = mutableListOf<BillingMarker>()
            lateinit var input: InputModeManager
            rule.runOnUiThread {
                rule.activity.setContent {
                    input = LocalInputModeManager.current
                    CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                        Box(Modifier.size(w.dp, 844.dp).testTag("frame29")) {
                            androidx.compose.runtime.key(sample, w, scale) {
                                OdoocaTheme { VisitBillingExample(sample) { events.add(it) } }
                            }
                        }
                    }
                }
            }
            rule.waitForIdle()
            fun tag(t: String) = rule.onNodeWithTag(t)
            val frame = tag("frame29").fetchSemanticsNode().boundsInRoot
            check(frame.width == w.toFloat() && frame.height == 844f) { "Requires full mdpi frame: $frame" }
            val tags = listOf("header29", "steps29", "bills29", "banner29", "next29", "bar29", "start29")
            if (w == 390 && scale == 1f && sample == BillingSample.A) {
                val boxes = listOf(
                    listOf(0, 0, 390, 56), listOf(16, 68, 358, 64), listOf(16, 144, 358, 171),
                    listOf(16, 327, 358, 42), listOf(16, 381, 358, 198),
                    listOf(0, 756, 390, 88), listOf(16, 768, 358, 56),
                )
                boxes.forEachIndexed { i, (x, y, width, height) ->
                    val n = tag(tags[i]).fetchSemanticsNode()
                    check(n.positionInRoot.y - frame.top == y.toFloat() && n.positionInRoot.x - frame.left == x.toFloat()
                        && n.size.height == height && n.size.width == width) { tags[i] + n.boundsInRoot }
                }
            }
            values(sample)
            // Start frame
            for (slot in listOf("row29-Belum", "row29-Terkunci")) {
                tag(slot).assertHasNoClickAction().performScrollTo().assertIsDisplayed().performTouchInput { click() }
            }
            tag("start29").assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() }
            tag("body29").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
            rule.waitForIdle()
            val last = tag("row29-Terkunci").assertIsDisplayed().fetchSemanticsNode()
            check(last.boundsInRoot.bottom <= tag("bar29").fetchSemanticsNode().boundsInRoot.top)
            check(last.boundsInRoot.height == last.size.height.toFloat())
            // End frame
            val back = tag("prev29").assertIsDisplayed().assertHasClickAction()
            rule.runOnIdle { check(events.isEmpty() && input.requestInputMode(InputMode.Keyboard)) }
            back.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
            back.performTouchInput { click() }
            rule.runOnIdle { check(events == listOf(BillingMarker.BackToCheckIn28)) }
            values(sample)
        }
    }
}
