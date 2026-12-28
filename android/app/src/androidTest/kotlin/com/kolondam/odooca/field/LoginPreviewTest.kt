package com.kolondam.odooca.field

import androidx.activity.compose.setContent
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

class LoginPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(failed: Boolean, sample: LoginSample) {
        val hint = !failed && sample == LoginSample.A
        rule.onAllNodes(hasClickAction(), true).assertCountEquals(0)
        rule.onAllNodes(hasSetTextAction(), true).assertCountEquals(0)
        rule.onAllNodes(isFocused(), true).assertCountEquals(0)
        for (candidate in LoginSample.entries) {
            val text = rule.onNodeWithText(candidate.identifier, useUnmergedTree = true)
            if (candidate == sample && !hint) text.assertExists() else text.assertDoesNotExist()
        }
        rule.onNodeWithText(if (hint) "Nama pengguna" else "••••••••", useUnmergedTree = true).assertExists()
        for (id in listOf("error", "sso", "help", "or")) {
            if (failed) rule.onNodeWithTag(id).assertExists() else rule.onNodeWithTag(id).assertDoesNotExist()
        }
        if (failed) rule.onNodeWithText("Pengguna atau kata sandi salah. Coba lagi.").assertExists()
        else rule.onNodeWithText("Versi 1.0").assertExists()
    }

    @Test fun switchFixtures() {
        val active = androidx.compose.runtime.mutableStateOf(LoginSample.A)
        val state = androidx.compose.runtime.mutableStateOf(false)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { LoginExample(state.value, active.value) } }
        }
        for (failed in listOf(false, true, false)) for (sample in listOf(LoginSample.A, LoginSample.B, LoginSample.A)) {
            rule.runOnIdle { active.value = sample; state.value = failed }
            verify(failed, sample)
        }
    }

    @Test fun displayMatrix() {
        for (failed in listOf(false, true)) for (sample in LoginSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                rule.runOnUiThread {
                    rule.activity.setContent {
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame")) {
                                androidx.compose.runtime.key(failed, sample, w, scale) {
                                    OdoocaTheme { LoginExample(failed, sample) }
                                }
                            }
                        }
                    }
                }
                rule.waitForIdle()
                fun tag(t: String) = rule.onNodeWithTag(t, true)
                val frame = tag("frame").fetchSemanticsNode().boundsInRoot
                check(frame.width == w.toFloat() && frame.height == 844f) { "Requires full mdpi frame: $frame" }
                verify(failed, sample)
                val tags = listOf("body", "hero", "brand", "tagline", "user", "userBox", "mask", "maskBox", "enter") +
                    if (failed) listOf("error", "or", "sso", "help") else listOf("version")
                fun bounds(id: String, x: Float, y: Float, width: Int, height: Int) {
                    val node = tag(id).fetchSemanticsNode()
                    val pos = node.positionInRoot - frame.topLeft
                    check(kotlin.math.abs(pos.x - x) <= .5f && kotlin.math.abs(pos.y - y) <= .5f &&
                        node.size.width == width && node.size.height == height) { "$id $pos ${node.size}" }
                }
                if (w == 390 && scale == 1f && sample == LoginSample.A) {
                    bounds("body", 0f, 0f, 390, 844)
                    bounds("brand", 72.5f, if (failed) 24f else 200.5f, 245, 90)
                    val top = if (failed) 209f else 532f
                    bounds("user", 16f, top, 358, 94)
                    bounds("userBox", 16f, top + 24, 358, 48)
                    bounds("mask", 16f, top + 106, 358, 94)
                    bounds("maskBox", 16f, top + 130, 358, 48)
                    bounds("enter", 16f, top + 212, 358, 56)
                    if (failed) {
                        bounds("error", 16f, 155f, 358, 42)
                        bounds("sso", 16f, 517f, 358, 56)
                    } else bounds("hero", 16f, 0f, 358, 520)
                }
                // Initial frame
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                tag(tags.last()).assertIsDisplayed()
                // Final frame
                for (id in tags.drop(1)) {
                    val target = tag(id).performScrollTo().assertHasNoClickAction().assertIsDisplayed()
                    val config = target.fetchSemanticsNode().config
                    check(!config.contains(SemanticsActions.RequestFocus))
                    check(!config.contains(SemanticsProperties.EditableText))
                    target.performTouchInput { click() }
                }
                verify(failed, sample)
            }
        }
    }
}
