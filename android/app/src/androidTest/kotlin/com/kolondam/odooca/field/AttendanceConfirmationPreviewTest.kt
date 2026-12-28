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


class AttendanceConfirmationPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(board: ConfirmationScene, sample: ConfirmationDemo) {
        val selfie = board == ConfirmationScene.Selfie
        rule.onAllNodes(hasClickAction()).assertCountEquals(if (selfie) 2 else 1)
        val other = ConfirmationDemo.entries.first { it != sample }
        rule.onNodeWithText(if (selfie) sample.address else sample.street, useUnmergedTree = true).assertExists()
        rule.onNodeWithText(if (selfie) other.address else other.street, useUnmergedTree = true).assertDoesNotExist()
        val labels = if (selfie) listOf("Selfie tersimpan","Lokasi","Di dalam area","Waktu",
            "05/11/2026 08:02:14","Selesai","Ulangi foto")
        else listOf("Absen pulang","Ambil selfie pulang","Di dalam area · 9 m dari titik absen",
            "Ringkasan hari ini","08.02 WITA","3 dari 3","2",
            "1 item masih menunggu kirim. Absen pulang tetap bisa; item dikirim saat online.")
        labels.forEach { rule.onNodeWithText(it).assertExists() }
        rule.onAllNodesWithText("Absen masuk").assertCountEquals(if (selfie) 2 else 0)
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(ConfirmationDemo.A)
        val page = androidx.compose.runtime.mutableStateOf(ConfirmationScene.Selfie)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { AttendanceConfirmationExample(page.value, active.value) } }
        }
        for (board in ConfirmationScene.entries) for (sample in listOf(ConfirmationDemo.A, ConfirmationDemo.B, ConfirmationDemo.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in ConfirmationScene.entries) for (sample in ConfirmationDemo.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<ConfirmationEvent>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { AttendanceConfirmationExample(board, sample) { events.add(it) } }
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
                val selfie = board == ConfirmationScene.Selfie
                val tags = listOf("header","back","info","body","footer","primary") +
                    if (selfie) listOf("selfie","avatar","meta","place","time","retake")
                    else listOf("map","status","summary","row0","row1","row2","banner")
                if (w == 390 && scale == 1f) {
                    for ((id,y,h) in listOf(Triple("header",0,56),Triple("body",56,700),Triple("footer",756,88))) {
                        val n = tag(id).fetchSemanticsNode()
                        check(n.size.width == w && n.size.height == h && n.positionInRoot.y - frame.top == y.toFloat())
                    }
                }
                // Initial frame
                fun passive(id: String) {
                    tag(id).assertHasNoClickAction().assert(!isFocusable()).performTouchInput { click() }
                }
                passive("back")
                passive("info")
                passive(if (selfie) "selfie" else "map")
                val footer = tag("footer").fetchSemanticsNode().boundsInRoot
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
                rule.waitForIdle()
                check(footer == tag("footer").fetchSemanticsNode().boundsInRoot)
                for (id in if (selfie) listOf("place","time") else listOf("row0","row1","row2","banner")) {
                    tag(id).performScrollTo()
                    passive(id)
                }
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
                rule.waitForIdle()
                rule.runOnIdle { check(events.isEmpty()) }
                // Final frame
                val targets = if (selfie) listOf("retake" to ConfirmationEvent.Preview09,
                    "primary" to ConfirmationEvent.Preview21) else listOf("primary" to ConfirmationEvent.Preview09)
                for ((id,event) in targets) {
                    val n = tag(id).assertIsDisplayed().fetchSemanticsNode()
                    check(n.size.height.toFloat() == n.boundsInRoot.height)
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    tag(id).performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    tag(id).performTouchInput { click() }
                    rule.runOnIdle {
                        check(events == listOf(event))
                        events.clear()
                        input.requestInputMode(InputMode.Touch)
                    }
                    verify(board, sample)
                }
            }
        }
    }
}
