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


class VisitCheckInPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun values(sample: CheckInSample) {
        val other = if (sample == CheckInSample.A) CheckInSample.B else CheckInSample.A
        for (label in listOf("Check-in · ${sample.store}", sample.address, "Di dalam area toko · 14 m",
            "Alamat (otomatis, geotag tersimpan)", "Foto lokasi toko", "Foto toko", "Check-in",
            "Foto toko wajib sebelum check-in.")) {
            rule.onNodeWithText(label, useUnmergedTree = true).assertExists()
        }
        rule.onNodeWithText("Check-in · ${other.store}", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText(other.address, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("location28").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Terisi"))
        rule.onNodeWithTag("shop28").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Kosong"))
        rule.onNodeWithTag("check28").assertIsNotEnabled().assertHasNoClickAction()
        rule.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
        rule.onNode(hasClickAction(), useUnmergedTree = true).assert(hasTestTag("prev28"))
        rule.onAllNodes(SemanticsMatcher("editable or long press") {
            SemanticsActions.SetText in it.config || SemanticsActions.OnLongClick in it.config ||
                SemanticsActions.InsertTextAtCursor in it.config || SemanticsProperties.EditableText in it.config
        }, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun switchSamplesWithoutChangingSteps() {
        val active = androidx.compose.runtime.mutableStateOf(CheckInSample.A)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { VisitCheckInExample(active.value) } }
        }
        for (sample in listOf(CheckInSample.A, CheckInSample.B, CheckInSample.A)) {
            rule.runOnIdle { active.value = sample }
            values(sample)
        }
    }

    @Test fun displayMatrix() {
        for (sample in CheckInSample.entries) for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
            val events = mutableListOf<CheckInMarker>()
            lateinit var input: InputModeManager
            rule.runOnUiThread {
                rule.activity.setContent {
                    input = LocalInputModeManager.current
                    CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                        Box(Modifier.size(w.dp, 844.dp).testTag("frame28")) {
                            androidx.compose.runtime.key(sample, w, scale) {
                                OdoocaTheme { VisitCheckInExample(sample) { events.add(it) } }
                            }
                        }
                    }
                }
            }
            rule.waitForIdle()
            fun tag(t: String) = rule.onNodeWithTag(t)
            val frame = tag("frame28").fetchSemanticsNode().boundsInRoot
            check(frame.width == w.toFloat() && frame.height == 844f) { "Requires full mdpi frame: $frame" }
            val tags = listOf("header28", "body28", "map28", "status28", "address28", "location28", "shop28",
                "bar28", "check28", "field28", "prev28", "info28")
            if (w == 390 && scale == 1f && sample == CheckInSample.A) {
                val boxes = listOf(
                    listOf(0, 0, 390, 56), listOf(0, 56, 390, 672), listOf(16, 68, 358, 300),
                    listOf(16, 380, 164, 24), listOf(16, 416, 358, 94), listOf(16, 522, 173, 128),
                    listOf(201, 522, 173, 128), listOf(0, 728, 390, 116), listOf(16, 740, 358, 56),
                )
                boxes.forEachIndexed { i, (x, y, width, height) ->
                    val n = tag(tags[i]).fetchSemanticsNode()
                    check(n.positionInRoot.y - frame.top == y.toFloat() && n.positionInRoot.x - frame.left == x.toFloat()
                        && n.size.height == height && n.size.width == width) { tags[i] + n.boundsInRoot }
                }
            }
            values(sample)
            // Start frame
            for (slot in listOf("map28", "status28", "address28", "field28", "location28", "shop28")) {
                tag(slot).assertHasNoClickAction().performScrollTo().assertIsDisplayed().performTouchInput { click() }
            }
            for (fixed in listOf("info28", "check28")) {
                tag(fixed).assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() }
            }
            tag("body28").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
            rule.waitForIdle()
            for (slot in listOf("location28", "shop28")) {
                val last = tag(slot).assertIsDisplayed().fetchSemanticsNode()
                check(last.boundsInRoot.bottom <= tag("bar28").fetchSemanticsNode().boundsInRoot.top)
                check(last.boundsInRoot.height == last.size.height.toFloat())
            }
            // End frame
            val back = tag("prev28").assertIsDisplayed().assertHasClickAction()
            rule.runOnIdle { check(events.isEmpty() && input.requestInputMode(InputMode.Keyboard)) }
            back.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
            back.performTouchInput { click() }
            rule.runOnIdle { check(events == listOf(CheckInMarker.BackToNavigation27)) }
            values(sample)
        }
    }
}
