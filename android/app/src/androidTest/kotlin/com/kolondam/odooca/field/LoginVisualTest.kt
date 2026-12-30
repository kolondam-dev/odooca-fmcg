package com.kolondam.odooca.field

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import kotlin.math.abs
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.kolondam.odooca.field.designsystem.OdoocaTheme
import com.kolondam.odooca.field.ui.login.LoginContent
import com.kolondam.odooca.field.ui.login.LoginUiState
import org.junit.Rule
import org.junit.Test

class LoginVisualTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val state = mutableStateOf(LoginUiState())
    private var clicks = 0
    private lateinit var inputMode: InputModeManager

    private fun show(width: Int, scale: Float, height: Int = 844) {
        rule.runOnUiThread {
            rule.activity.setContent {
                OdoocaTheme {
                    inputMode = LocalInputModeManager.current
                    CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                        Box(Modifier.size(width.dp, height.dp).testTag("viewport")) {
                            check(LocalDensity.current.fontScale == scale)
                            LoginContent(
                                state.value,
                                { state.value = state.value.copy(login = it, error = null) },
                                { state.value = state.value.copy(password = it, error = null) },
                            ) { clicks++ }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        val frame = rule.onNodeWithTag("viewport").fetchSemanticsNode()
        check(frame.size.width == width && frame.size.height == height)
        check(fullyVisible(rule.onNodeWithTag("viewport")))
    }

    private fun fullyVisible(node: SemanticsNodeInteraction): Boolean {
        val frame = rule.onNodeWithTag("viewport").fetchSemanticsNode().boundsInRoot
        val target = node.fetchSemanticsNode()
        val full = Rect(target.positionInRoot, target.size.toSize())
        val visible = target.boundsInRoot.intersect(frame)
        return !visible.isEmpty && abs(full.left - visible.left) <= 1f &&
            abs(full.top - visible.top) <= 1f && abs(full.right - visible.right) <= 1f &&
            abs(full.bottom - visible.bottom) <= 1f
    }

    private fun SemanticsNodeInteraction.reveal(): SemanticsNodeInteraction {
        performScrollTo().assertIsDisplayed()
        check(fullyVisible(this)) { "Clipped after scroll: " + fetchSemanticsNode().boundsInRoot }
        return this
    }

    private fun verifyClippingControl() {
        rule.runOnUiThread {
            rule.activity.setContent {
                Box(Modifier.size(80.dp).clipToBounds().testTag("viewport")) {
                    Box(Modifier.offset(x = 40.dp).size(64.dp).testTag("partial"))
                }
            }
        }
        val partial = rule.onNodeWithTag("partial").assertIsDisplayed()
        check(!fullyVisible(partial))
    }

    private fun checkText(text: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText(text, useUnmergedTree = true).reveal()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        check(layouts.isNotEmpty())
        for (layout in layouts) {
            // A paragraph can use a wider measurement constraint than the final text node.
            check(!layout.didOverflowHeight)
            for (line in 0 until layout.lineCount) {
                check(!layout.isLineEllipsized(line))
                check(layout.getLineRight(line) - layout.getLineLeft(line) <= layout.size.width + 1f)
            }
        }
    }

    @Test
    fun layoutAndErrorAcrossWidthsAndScales() {
        verifyClippingControl()
        show(320, 2f, 200)
        val belowFold = rule.onNodeWithTag("login_submit")
        check(!fullyVisible(belowFold))
        belowFold.reveal()
        for (width in listOf(320, 360, 390)) for (scale in listOf(1f, 2f)) {
            for (height in listOf(844, 420)) for (error in listOf(null, "Login gagal")) {
                state.value = LoginUiState(error = error)
                show(width, scale, height)
                checkText("Odooca Field")
                checkText("Masuk dengan akun Odoo Anda")
                if (error != null) {
                    checkText(error)
                    rule.onNodeWithText(error).assert(
                        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
                    )
                }
                checkText("Pengguna")
                checkText("Kata sandi")
                checkText("Masuk")
                val controls = listOf("login_user", "login_password", "login_submit")
                val bounds = controls.map { rule.onNodeWithTag(it).fetchSemanticsNode() }
                check(bounds.all { it.size.height >= 48 && it.size.width >= 48 })
                check(bounds.zipWithNext().all { (a, b) -> a.positionInRoot.y + a.size.height <= b.positionInRoot.y })
                controls.forEach { rule.onNodeWithTag(it).reveal() }
            }
        }
    }

    @Test
    fun editableMaskedFocusAndSubmitGates() {
        show(320, 2f, 420)
        val user = rule.onNodeWithTag("login_user").assert(hasText("Pengguna"))
        val password = rule.onNodeWithTag("login_password").assert(hasText("Kata sandi"))
        val submit = rule.onNodeWithTag("login_submit").assertIsNotEnabled()
        user.reveal().performClick().assertIsFocused().performTextInput("a")
        submit.assertIsNotEnabled()
        user.performImeAction()
        password.assertIsFocused().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        password.reveal().performTextInput("b")
        val masked = password.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        check(masked.isNotEmpty() && !masked.contains("b"))
        rule.runOnIdle { check(inputMode.requestInputMode(InputMode.Keyboard)) }
        password.performKeyInput { pressKey(Key.Tab) }
        submit.assertIsFocused()
        submit.reveal().assertIsEnabled().performClick()
        rule.runOnIdle { check(clicks == 1); state.value = state.value.copy(loading = true) }
        submit.reveal().assertIsNotEnabled().assert(hasText("Memproses…"))
        checkText("Memproses…")
        val message = "Nama pengguna atau kata sandi salah. ".repeat(3).trim()
        state.value = state.value.copy(loading = false, error = message)
        checkText(message)
        password.reveal().performTextReplacement("c")
        rule.onNodeWithText(message).assertDoesNotExist()
        submit.reveal().assertIsEnabled().performClick()
        rule.runOnIdle { check(clicks == 2); state.value = state.value.copy(configured = false) }
        rule.onNodeWithText("Alamat backend", substring = true).reveal()
        submit.reveal().assertIsNotEnabled()
    }
}
