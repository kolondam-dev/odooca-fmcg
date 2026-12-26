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

class CloseVisitPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verifyFixture(cart: PilotCart) {
        val a = "3 SKU · Rp 5.300.385"
        val b = "2 SKU · Rp 1.575.000"
        val expected = if (cart == PilotCart.A) a else b
        val stale = if (cart == PilotCart.A) b else a
        rule.onNodeWithText(stale, useUnmergedTree = true).assertDoesNotExist()
        for (label in listOf(expected, "2 lunas · 1 parsial", "Sisa Rp 7,5 jt", "Foto + stok tercatat",
            "Menunggu", "Lengkap", "Catatan (wajib min. 5 karakter bila tanpa order)")) {
            rule.onAllNodesWithText(label, useUnmergedTree = true).assertCountEquals(1)
        }
    }

    private fun verifyPassiveControls() {
        rule.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
        rule.onNode(hasClickAction(), useUnmergedTree = true).assert(hasTestTag("prev42"))
        val editableOrLongClick = SemanticsMatcher("Editing or long press") { node ->
            val config = node.config
            SemanticsActions.OnLongClick in config || SemanticsActions.SetText in config ||
                SemanticsActions.InsertTextAtCursor in config || SemanticsActions.PasteText in config ||
                SemanticsActions.SetSelection in config || SemanticsProperties.EditableText in config
        }
        rule.onAllNodes(editableOrLongClick, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun switchFixtures() {
        val state = androidx.compose.runtime.mutableStateOf(PilotCart.A)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { CloseVisitExample(state.value) } }
        }
        for (cart in listOf(PilotCart.A, PilotCart.B, PilotCart.A)) {
            rule.runOnIdle { state.value = cart }
            verifyFixture(cart)
            verifyPassiveControls()
        }
    }

    @Test fun closeMatrix() {
        for (cart in PilotCart.entries) for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
            var previous = 0
            lateinit var input: InputModeManager
            rule.runOnUiThread {
                rule.activity.setContent {
                    input = LocalInputModeManager.current
                    CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                        Box(Modifier.size(w.dp, 844.dp).testTag("frame42")) {
                            androidx.compose.runtime.key(cart, w, scale) {
                                OdoocaTheme { CloseVisitExample(cart) { previous++ } }
                            }
                        }
                    }
                }
            }
            rule.waitForIdle()
            fun tag(t: String) = rule.onNodeWithTag(t)
            val frame = tag("frame42").fetchSemanticsNode().boundsInRoot
            check(frame.width == w.toFloat() && frame.height == 844f) { "Requires full mdpi frame: $frame" }
            val tags = listOf("header42", "steps42", "tabs42", "summary42", "notes42", "photo42", "bar42", "finish42")
            if (w == 390 && scale == 1f) {
                val boxes = listOf(0 to 56, 68 to 64, 142 to 56, 208 to 172, 390 to 94, 494 to 128, 756 to 88)
                boxes.forEachIndexed { i, (y, h) ->
                    val n = tag(tags[i]).fetchSemanticsNode()
                    val x = if (i == 0 || i == 6) 0 else 16
                    check(n.positionInRoot.y - frame.top == y.toFloat() && n.positionInRoot.x - frame.left == x.toFloat()
                        && n.size.height == h && n.size.width == 390 - 2 * x) { tags[i] + n.boundsInRoot }
                }
            }
            verifyFixture(cart)
            verifyPassiveControls()
            rule.onAllNodes(hasClickAction()).assertCountEquals(1)
            val back = tag("prev42").assertHasClickAction().assertContentDescriptionEquals("Kembali")
            tag("finish42").assertIsDisplayed().assertHasNoClickAction()
            rule.onNodeWithText("Ada order").assertIsDisplayed()
            rule.onNode(isSelected() and hasAnyDescendant(hasText("Ada order"))).assertExists()
            rule.onNode(isNotSelected() and hasAnyDescendant(hasText("Tanpa order"))).assertExists()
            // Start frame
            rule.onNodeWithText("Tanpa order").assertHasNoClickAction().performTouchInput { click() }
            for (label in listOf("Sisa Rp 7,5 jt",
                "Menunggu", "Lengkap", "Foto penutup")) {
                rule.onNodeWithText(label).assertHasNoClickAction().performScrollTo().performTouchInput { click() }
            }
            tag("body42").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
            rule.waitForIdle()
            val photo = tag("photo42").assertIsDisplayed().fetchSemanticsNode()
            check(photo.boundsInRoot.bottom <= tag("bar42").fetchSemanticsNode().boundsInRoot.top)
            check(photo.size.height.toFloat() == photo.boundsInRoot.height)
            // End frame
            val notes = tag("notes42").performScrollTo().assertIsDisplayed()
            val bounds = notes.fetchSemanticsNode().boundsInRoot
            // 22 px below the empty field, then 24 px to its center in this mdpi frame.
            val point = androidx.compose.ui.geometry.Offset(bounds.center.x, bounds.bottom - 46f)
            check(bounds.contains(point) && bounds.height == notes.fetchSemanticsNode().size.height.toFloat())
            tag("frame42").performTouchInput { click(point - frame.topLeft) }
            rule.waitForIdle()
            verifyPassiveControls()
            rule.runOnIdle { check(previous == 0) }
            tag("finish42").performTouchInput { click() }
            verifyFixture(cart)
            verifyPassiveControls()
            rule.runOnIdle { check(previous == 0 && input.requestInputMode(InputMode.Keyboard)) }
            back.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
            back.performTouchInput { click() }
            rule.runOnIdle { check(previous == 1) }
        }
    }
}
