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


class NewOutletPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun checkValues(board: NewOutletBoard, s: NewOutletSample) {
        val other = if (s == NewOutletSample.A) NewOutletSample.B else NewOutletSample.A
        val registration = board == NewOutletBoard.Registration
        val expected = if (registration) listOf("Registrasi toko baru (NOO)", "Nama Toko: " + s.shop, s.shop,
            "Nama Pemilik & No WhatsApp", s.contact, "Foto tampak depan toko + geotag GPS (wajib)",
            "Foto KTP pemilik / NPWP toko", "Kirim registrasi NOO ke Branch Manager")
        else listOf("Status verifikasi NOO", "Menunggu verifikasi & persetujuan Branch Manager",
            "Rp 2.500.000", "Usulan Plafon Kredit Toko Baru", "Geotag & Foto: Valid (12m)",
            "Plafon BM: Menunggu Review", "Kembali ke daftar outlet")
        expected.forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertExists() }
        val absent = listOf(other.shop, other.contact) + if (registration) listOf(s.proposal) else listOf(s.shop, s.contact)
        absent.forEach { rule.onNodeWithText(it, substring = true, useUnmergedTree = true).assertDoesNotExist() }
        rule.onAllNodesWithText(if (registration) "Teks bantuan" else "Masuk 08.02 WITA",
            useUnmergedTree = true).assertCountEquals(2)
        rule.onAllNodes(hasClickAction(), true).assertCountEquals(1)
        rule.onNode(hasClickAction(), true).assert(hasTestTag(if (registration) "cta" else "back"))
        rule.onAllNodes(SemanticsMatcher("editable or long press") {
            SemanticsActions.SetText in it.config || SemanticsActions.OnLongClick in it.config ||
                SemanticsProperties.EditableText in it.config
        }, true).assertCountEquals(0)
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(NewOutletSample.A)
        val page = androidx.compose.runtime.mutableStateOf(NewOutletBoard.Registration)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { NewOutletExample(page.value, active.value) } }
        }
        for (board in NewOutletBoard.entries) {
            for (s in listOf(NewOutletSample.A, NewOutletSample.B, NewOutletSample.A)) {
                rule.runOnIdle { page.value = board; active.value = s }
                checkValues(board, s)
            }
        }
    }

    @Test fun displayMatrix() {
        for (board in NewOutletBoard.entries) for (sample in NewOutletSample.entries) {
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<NewOutletMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame")) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { NewOutletExample(board, sample) { events.add(it) } }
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
                val registration = board == NewOutletBoard.Registration
                val slots = if (registration) listOf("shop", "contact", "front", "document")
                    else listOf("pending", "proposal", "geotag", "review")
                fun bounds(name: String, x: Int, y: Int, width: Int, height: Int) {
                    val n = tag(name).fetchSemanticsNode()
                    val pos = n.positionInRoot - frame.topLeft
                    check(pos.x == x.toFloat() && pos.y == y.toFloat() && n.size.width == width && n.size.height == height) {
                        "$name $pos ${n.size}"
                    }
                }
                if (w == 390 && scale == 1f && sample == NewOutletSample.A) {
                    bounds("heading", 0, 0, 390, 56)
                    bounds("cta", 16, 780, 358, 56)
                    if (registration) {
                        bounds("shop", 16, 68, 358, 94)
                        bounds("contact", 16, 170, 358, 94)
                        bounds("front", 16, 272, 358, 80)
                        bounds("document", 16, 360, 358, 80)
                    } else {
                        bounds("pending", 16, 68, 358, 42)
                        bounds("proposal", 16, 124, 358, 108)
                        bounds("geotag", 16, 244, 358, 42)
                        bounds("review", 16, 298, 358, 42)
                    }
                }
                // Start frame
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                val last = tag(slots.last()).assertIsDisplayed().fetchSemanticsNode()
                check(last.boundsInRoot.height == last.size.height.toFloat())
                check(last.boundsInRoot.bottom <= tag("cta").fetchSemanticsNode().boundsInRoot.top)
                // End frame
                tag(if (registration) "back" else "cta").assertHasNoClickAction()
                    .assertIsDisplayed().performTouchInput { click() }
                slots.forEach {
                    tag(it).performScrollTo().assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() }
                }
                rule.runOnIdle { check(events.isEmpty() && input.requestInputMode(InputMode.Keyboard)) }
                val trigger = tag(if (registration) "cta" else "back")
                trigger.performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                trigger.assertIsDisplayed().performTouchInput { click() }
                val expected = if (registration) NewOutletMarker.PreviewVerification70 else NewOutletMarker.Previous
                rule.runOnIdle { check(events == listOf(expected)) }
                checkValues(board, sample)
            }
        }
    }
}
