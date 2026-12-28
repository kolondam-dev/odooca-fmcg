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


class DailySyncPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun verify(board: DailyBoard, sample: RouteSample) {
        val running = board == DailyBoard.Running
        val locked = board == DailyBoard.Locked
        rule.onAllNodes(hasClickAction(), true).assertCountEquals(if (locked) 1 else 2)
        check(sample.names.size == 3)
        sample.names.forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertDoesNotExist() }
        listOf("Sinkron data harian", "Outlet & PJP hari ini", "Produk, harga & stok sistem",
            "Tagihan (AR) outlet", "SKU riwayat order per toko", "Program diskon & budget",
            "3 outlet", "150 SKU", if (running) "Mengunduh…" else "Selesai diunduh",
            if (running) "Mengunduh tagihan outlet · 3/5" else "Koneksi terputus · coba lagi",
            if (running) "Mulai kunjungan" else "Ulangi sinkron").forEach {
            rule.onNodeWithText(it, useUnmergedTree = true).assertExists()
        }
        rule.onAllNodesWithText("Menunggu", useUnmergedTree = true).assertCountEquals(if (running) 2 else 1)
        rule.onAllNodesWithText("Wajib", useUnmergedTree = true).assertCountEquals(if (running) 1 else 0)
        rule.onAllNodesWithText("Lanjut offline", useUnmergedTree = true).assertCountEquals(if (running) 0 else 1)
        if (locked) rule.onNodeWithTag("offline", true).assertIsNotEnabled().assertHasNoClickAction().assert(!isFocusable())
        if (!running) rule.onNodeWithText(if (locked) "Lanjut offline tersedia setelah tagihan (AR) selesai diunduh."
            else "Memakai data terakhir: SKU riwayat dan budget diskon bisa tidak terbaru.").assertExists()
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(RouteSample.A)
        val page = androidx.compose.runtime.mutableStateOf(DailyBoard.Running)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { DailySyncExample(page.value, active.value) } }
        }
        for (board in DailyBoard.entries) for (sample in listOf(RouteSample.A, RouteSample.B, RouteSample.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in DailyBoard.entries) for (sample in RouteSample.entries) {
            val running = board == DailyBoard.Running
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<DailyMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { DailySyncExample(board, sample) { events.add(it) } }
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
                fun bounds(name: String, x: Int, y: Int, width: Int, height: Int) {
                    val n = tag(name).fetchSemanticsNode()
                    val pos = n.positionInRoot - frame.topLeft
                    check(pos.x == x.toFloat() && pos.y == y.toFloat() && n.size.width == width && n.size.height == height) {
                        "$name $pos ${n.size}"
                    }
                }
                if (w == 390 && scale == 1f && sample == RouteSample.A) {
                    val footer = if (running) 756 else 644
                    bounds("header", 0, 0, 390, 56)
                    bounds("syncBody", 0, 56, 390, footer - 56)
                    bounds("syncProgress", 16, 68, 358, 110)
                    bounds("track", 32, 116, 326, 8)
                    bounds("fill", 32, 116, if (running) 196 else 114, 8)
                    bounds("steps", 16, 190, 358, 298)
                    repeat(5) { bounds("stage$it", 32, 206 + 56 * it, 326, 42) }
                    bounds("actionBar", 0, footer, 390, 844 - footer)
                    if (running) bounds("startVisit", 16, 768, 358, 56) else {
                        bounds("retry", 16, 656, 358, 56)
                        bounds("offline", 16, 724, 358, 56)
                        bounds("note", 16, 792, 358, 32)
                    }
                }
                // Initial frame
                tag("syncBody").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                val last = tag("stage4").assertIsDisplayed().fetchSemanticsNode()
                check(last.boundsInRoot.bottom <= tag("actionBar").fetchSemanticsNode().boundsInRoot.top)
                check(last.boundsInRoot.height == last.size.height.toFloat())
                // Final frame
                tag("chevron").assertHasNoClickAction().performTouchInput { click() }
                repeat(5) {
                    tag("stage$it").performScrollTo().assertHasNoClickAction().performTouchInput { click() }
                }
                tag("syncProgress").performScrollTo()
                if (!running) {
                    tag("syncProgress").assertHasNoClickAction().performTouchInput { click() }
                    tag("note").assertHasNoClickAction().performTouchInput { click() }
                }
                if (board == DailyBoard.Locked) tag("offline").performTouchInput { click() }
                rule.runOnIdle { check(events.isEmpty()) }
                val actions = when (board) {
                    DailyBoard.Running -> listOf("syncProgress" to DailyMarker.PreviewFailure18,
                        "actionBar" to DailyMarker.PreviewHome21)
                    DailyBoard.Failed -> listOf("retry" to DailyMarker.PreviewRunning17,
                        "offline" to DailyMarker.PreviewLocked19)
                    DailyBoard.Locked -> listOf("retry" to DailyMarker.PreviewRunning17)
                }
                val expected = mutableListOf<DailyMarker>()
                for ((id, marker) in actions) {
                    rule.runOnIdle { check(input.requestInputMode(InputMode.Keyboard)) }
                    tag(id).performSemanticsAction(SemanticsActions.RequestFocus).assertIsFocused()
                    tag(id).assertIsDisplayed().performTouchInput { click() }
                    expected.add(marker)
                    rule.runOnIdle { check(events == expected) }
                }
                rule.runOnIdle { input.requestInputMode(InputMode.Touch) }
                verify(board, sample)
            }
        }
    }
}
