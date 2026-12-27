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


class DisplayStockPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun values(sample: DisplaySample) {
        val a = sample == DisplaySample.A
        fun value(tag: String, expected: String) {
            rule.onNodeWithTag(tag, useUnmergedTree = true).assertTextEquals(expected)
        }
        value("roma34-system", if (a) "84 krt" else "0 krt")
        value("benn34-system", if (a) "41 krt · 6 pak" else "—")
        value("tora34-system", "66 krt")
        for ((tag, quantities) in listOf(
            "roma34" to listOf("Karton" to 2, "Pcs" to 12),
            "benn34" to listOf("Karton" to 1, "Pak" to 3, "Pcs" to 0),
            "tora34" to listOf("Karton" to 0, "Pak" to 5, "Pcs" to 4),
        )) {
            for ((unit, quantity) in quantities) {
                rule.onNodeWithTag("$tag-$unit").assertTextEquals(unit, quantity.toString()).assertHasNoClickAction()
            }
        }
        rule.onNodeWithTag("roma34-Pak").assertDoesNotExist()
        rule.onNodeWithText("Daftar SKU dari riwayat order toko ini. Data mengikuti sinkronisasi terakhir. Periksa kembali stok aktual di toko.").assertExists()
        for (tag in listOf("upper34", "lower34")) rule.onNodeWithTag(tag, useUnmergedTree = true).assertDoesNotExist()
        rule.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
        rule.onNode(hasClickAction(), useUnmergedTree = true).assert(hasTestTag("save34"))
        rule.onAllNodes(SemanticsMatcher("editable or long press") {
            SemanticsActions.SetText in it.config || SemanticsActions.OnLongClick in it.config ||
                SemanticsActions.InsertTextAtCursor in it.config || SemanticsProperties.EditableText in it.config
        }, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun compareWithoutChangingPhysicalCounts() {
        val active = androidx.compose.runtime.mutableStateOf(DisplaySample.A)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { DisplayStockExample(active.value) } }
        }
        for (sample in listOf(DisplaySample.A, DisplaySample.B, DisplaySample.A)) {
            rule.runOnIdle { active.value = sample }
            values(sample)
        }
    }

    @Test fun displayMatrix() {
        for (sample in DisplaySample.entries) for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
            val events = mutableListOf<DisplayMarker>()
            lateinit var input: InputModeManager
            rule.runOnUiThread {
                rule.activity.setContent {
                    input = LocalInputModeManager.current
                    CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                        Box(Modifier.size(w.dp, 844.dp).testTag("frame34")) {
                            androidx.compose.runtime.key(sample, w, scale) {
                                OdoocaTheme { DisplayStockExample(sample) { events.add(it) } }
                            }
                        }
                    }
                }
            }
            rule.waitForIdle()
            fun tag(t: String) = rule.onNodeWithTag(t)
            val frame = tag("frame34").fetchSemanticsNode().boundsInRoot
            check(frame.width == w.toFloat() && frame.height == 844f) { "Requires full mdpi frame: $frame" }
            val tags = listOf("header34", "photo34", "info34", "title34", "roma34", "benn34", "tora34",
                "bar34", "save34", "roma34-Pcs")
            if (w == 390 && scale == 1f) {
                val boxes = listOf(
                    listOf(0, 0, 390, 56), listOf(16, 68, 358, 128), listOf(16, 208, 358, 80),
                    listOf(16, 300, 125, 17), listOf(16, 329, 358, 121), listOf(16, 462, 358, 121),
                    listOf(16, 595, 358, 121), listOf(0, 756, 390, 88), listOf(16, 768, 358, 56),
                )
                boxes.forEachIndexed { i, (x, y, width, height) ->
                    val n = tag(tags[i]).fetchSemanticsNode()
                    check(n.positionInRoot.y - frame.top == y.toFloat() && n.positionInRoot.x - frame.left == x.toFloat()
                        && n.size.height == height && n.size.width == width) { tags[i] + n.boundsInRoot }
                }
            }
            values(sample)
            // Start frame
            tag("header34").performTouchInput { click(androidx.compose.ui.geometry.Offset(28f, 28f)) }
            tag("photo34").performTouchInput { click() }
            for (slot in listOf("roma34-Pcs", "benn34-Pak", "tora34-Karton")) {
                tag(slot).performScrollTo().performTouchInput { click() }
            }
            tag("body34").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
            rule.waitForIdle()
            val last = tag("tora34").assertIsDisplayed().fetchSemanticsNode()
            check(last.boundsInRoot.bottom <= tag("bar34").fetchSemanticsNode().boundsInRoot.top)
            check(last.boundsInRoot.height == last.size.height.toFloat())
            // End frame
            val save = tag("save34").assertIsDisplayed().assertHasClickAction()
            rule.runOnIdle { check(events.isEmpty() && input.requestInputMode(InputMode.Keyboard)) }
            save.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
            save.performTouchInput { click() }
            rule.runOnIdle { check(events == listOf(DisplayMarker.Continue35)) }
            values(sample)
        }
    }
}
