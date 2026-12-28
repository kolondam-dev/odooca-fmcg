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


class WorkHomePreviewTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun actions(board: HomeBoard) = when (board) {
        HomeBoard.Start -> listOf("nav" to HomeMarker.Sync17)
        HomeBoard.Sales -> listOf("header" to HomeMarker.Session16, "clockOut" to HomeMarker.ClockOut08,
            "cta" to HomeMarker.Visit28)
        HomeBoard.Delivery -> emptyList()
        HomeBoard.Canvasser -> listOf("tab1" to HomeMarker.Outlet, "cta" to HomeMarker.Outlet)
    }

    private fun verify(board: HomeBoard, sample: RouteSample) {
        rule.onAllNodes(hasClickAction(), true).assertCountEquals(actions(board).size)
        val five = board == HomeBoard.Canvasser
        repeat(if (five) 5 else 4) {
            val tab = rule.onNodeWithTag("tab$it", true)
            if (it == 0) tab.assertIsSelected() else tab.assertIsNotSelected()
            if (five && it == 1) tab.assertHasClickAction() else tab.assertHasNoClickAction()
        }
        if (board != HomeBoard.Start) {
            rule.onNodeWithText(sample.destination, useUnmergedTree = true).assertExists()
            rule.onNodeWithText(sample.addresses[1], substring = true, useUnmergedTree = true).assertExists()
            val old = if (sample == RouteSample.A) RouteSample.B else RouteSample.A
            rule.onNodeWithText(old.destination, substring = true, useUnmergedTree = true).assertDoesNotExist()
        } else rule.onAllNodesWithText("–", useUnmergedTree = true).assertCountEquals(3)
        val labels = when (board) {
            HomeBoard.Start -> listOf("Wajib", "Belum disinkron", "Sinkronkan data harian")
            HomeBoard.Sales -> listOf("Sesi aktif", "1/3", "2", "Absen pulang")
            HomeBoard.Delivery -> listOf("2", "5", "0/5", "DO-001", "20 krt 8 pak · 1.760 pcs")
            HomeBoard.Canvasser -> listOf("Absen 08.02", "Data tersinkron", "1/3", "0/2", "3", "Belum mulai")
        }
        for (label in labels) rule.onNodeWithText(label, useUnmergedTree = true).assertExists()
    }

    @Test fun switchSamples() {
        val active = androidx.compose.runtime.mutableStateOf(RouteSample.A)
        val page = androidx.compose.runtime.mutableStateOf(HomeBoard.Start)
        rule.runOnUiThread {
            rule.activity.setContent { OdoocaTheme { WorkHomeExample(page.value, active.value) } }
        }
        for (board in HomeBoard.entries) for (sample in listOf(RouteSample.A, RouteSample.B, RouteSample.A)) {
            rule.runOnIdle { page.value = board; active.value = sample }
            verify(board, sample)
        }
    }

    @Test fun displayMatrix() {
        for (board in HomeBoard.entries) for (sample in RouteSample.entries) {
            val five = board == HomeBoard.Canvasser
            for (w in listOf(390, 360, 320)) for (scale in listOf(1f, 2f)) {
                val events = mutableListOf<HomeMarker>()
                lateinit var input: InputModeManager
                rule.runOnUiThread {
                    rule.activity.setContent {
                        input = LocalInputModeManager.current
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            Box(Modifier.size(w.dp, 844.dp).testTag("frame").focusable()) {
                                androidx.compose.runtime.key(board, sample, w, scale) {
                                    OdoocaTheme { WorkHomeExample(board, sample) { events.add(it) } }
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
                    bounds("header", 0, 0, 390, 64)
                    bounds("nav", 0, 780, 390, 64)
                    bounds("bar", 0, if (five) 684 else 692, 390, if (five) 96 else 88)
                    bounds("body", 0, 64, 390, if (five) 620 else 628)
                    bounds("stats", 16, listOf(437, 207, 76, 112)[board.ordinal], 358, 108)
                    when (board) {
                        HomeBoard.Start -> {
                            bounds("work", 16, 76, 358, 239)
                            bounds("data", 16, 327, 358, 98)
                        }
                        HomeBoard.Sales -> {
                            bounds("session", 16, 76, 358, 119)
                            bounds("next", 16, 356, 358, 138)
                        }
                        HomeBoard.Delivery -> bounds("next", 16, 225, 358, 162)
                        HomeBoard.Canvasser -> {
                            check(tag("status").fetchSemanticsNode().size.height == 24)
                            bounds("task0", 16, 261, 358, 100)
                            bounds("task1", 16, 373, 358, 100)
                        }
                    }
                }
                val cards = when (board) {
                    HomeBoard.Start -> listOf("work", "data", "stats")
                    HomeBoard.Sales -> listOf("session", "stats", "next")
                    HomeBoard.Delivery -> listOf("stats", "next")
                    HomeBoard.Canvasser -> listOf("status", "stats", "task0", "task1")
                }
                // Initial frame
                tag("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10000f) }
                rule.waitForIdle()
                val last = tag(cards.last()).assertIsDisplayed().fetchSemanticsNode()
                check(last.boundsInRoot.bottom <= tag("bar").fetchSemanticsNode().boundsInRoot.top)
                check(tag("body").fetchSemanticsNode().size.height > 0)
                // Final frame
                val actions = actions(board)
                val controls = mutableListOf("header", "cta")
                if (five) controls.add("send")
                if (board == HomeBoard.Sales || board == HomeBoard.Delivery) controls.add("directions")
                if (board != HomeBoard.Start) repeat(if (five) 5 else 4) { controls.add("tab$it") }
                for (id in controls.filter { name -> actions.none { it.first == name } }) {
                    if (id == "directions") tag(id).performScrollTo()
                    tag(id).assertHasNoClickAction().assertIsDisplayed().performTouchInput { click() }
                }
                rule.runOnIdle { check(events.isEmpty()) }
                val expected = mutableListOf<HomeMarker>()
                for ((id, marker) in actions) {
                    if (id == "clockOut") tag(id).performScrollTo()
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
