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
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kolondam.odooca.field.designsystem.OdoocaTheme
import org.junit.Rule
import org.junit.Test

class OrderSavedPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    @Test fun savedPreviewMatrix() {
        for (cart in PilotCart.entries) for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
            val events = mutableListOf<SavedMarker>()
            lateinit var input: InputModeManager
            rule.runOnUiThread {
                rule.activity.setContent {
                    input = LocalInputModeManager.current
                    CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                        Box(Modifier.size(w.dp, 844.dp).testTag("frame41")) {
                            androidx.compose.runtime.key(cart, w, scale) {
                                OdoocaTheme { SavedExample(cart) { events.add(it) } }
                            }
                        }
                    }
                }
            }
            rule.waitForIdle()
            fun tag(t: String) = rule.onNodeWithTag(t)
            val frame = tag("frame41").fetchSemanticsNode().boundsInRoot
            check(frame.width == w.toFloat() && frame.height == 844f) { "Requires a full mdpi test frame: $frame" }
            val tags = listOf("header41", "hero41", "stages41", "follow41", "bar41", "continue41", "view41")
            if (w == 390 && scale == 1f) {
                val sizes = listOf(0 to 56, 68 to 196, 276 to 242, 530 to 72, 688 to 156)
                sizes.forEachIndexed { i, (y, h) ->
                    val node = tag(tags[i]).fetchSemanticsNode()
                    check(node.positionInRoot.y - frame.top == y.toFloat() && node.size.height == h &&
                        node.size.width == if (i == 0 || i == 4) 390 else 358) { tags[i] + node.boundsInRoot }
                }
            }
            rule.onNodeWithText("${cart.total} · ${cart.rows.size} SKU · Pinaesaan Calaca").assertExists()
            rule.onAllNodes(hasClickAction()).assertCountEquals(1)
            tag("view41").assertHasNoClickAction().performTouchInput { click() }
            tag("header41").performTouchInput { click() }
            val button = tag("continue41").assertHasClickAction().assertIsDisplayed()
            // Capture start
            tag("body41").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
            rule.waitForIdle()
            val follow = tag("follow41").assertIsDisplayed().assertHasNoClickAction().fetchSemanticsNode()
            check(follow.boundsInRoot.bottom <= tag("bar41").fetchSemanticsNode().boundsInRoot.top)
            check(follow.size.height.toFloat() == follow.boundsInRoot.height)
            // Capture end
            rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
            button.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
            tag("follow41").performTouchInput { click() }
            rule.runOnIdle { check(events.isEmpty()) }
            button.performTouchInput { click() }
            rule.runOnIdle { check(events == listOf(SavedMarker.Continue42)) }
        }
    }
}
