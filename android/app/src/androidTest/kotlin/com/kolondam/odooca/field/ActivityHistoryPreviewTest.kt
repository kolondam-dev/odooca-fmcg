package com.kolondam.odooca.field

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import com.kolondam.odooca.field.designsystem.OdoocaTheme
import org.junit.Rule
import org.junit.Test

class ActivityHistoryPreviewTest {
    @get:Rule val rule=createAndroidComposeRule<PenpotPilotActivity>()

    @Test fun activityHistory() {
        var state by mutableStateOf(listOf(60,390,100,0))
        val events=mutableListOf<ActivityMarker>()
        rule.runOnUiThread {
            rule.activity.setContent {
                val (page,w,font,sample)=state
                CompositionLocalProvider(LocalDensity provides Density(1f,font/100f)) {
                    key(state) {
                        Box(Modifier.requiredSize(w.dp,844.dp).testTag("frame")) {
                            OdoocaTheme { ActivityHistoryExample(page,sample==1) { events.add(it) } }
                        }
                    }
                }
            }
        }
        fun node(id:String)=rule.onNodeWithTag(id,true)
        for(page in 60..62) for(w in listOf(390,360,320)) for(font in listOf(100,200)) for(sample in listOf(0,1,0)) {
            rule.runOnIdle { state=listOf(page,w,font,sample) }
            rule.waitForIdle()
            val markers=when(page) {
                60 -> mapOf("row0" to ActivityMarker.Preview61,"row1" to ActivityMarker.Preview62,
                    "row2" to ActivityMarker.Preview43,"row3" to ActivityMarker.Preview45)
                61 -> mapOf("back" to ActivityMarker.Previous,"footer" to ActivityMarker.Preview71)
                else -> emptyMap()
            }
            for(raw in listOf(true,false)) rule.onAllNodes(hasClickAction(),raw).assertCountEquals(markers.size)
            rule.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
            val labels=when(page) {
                60 -> listOf("Demo A · Salesman Canvass","Demo B · Salesman Canvass")
                61 -> listOf("Order · Toko Demo (Rp 5.300.385)","Order · Toko Demo Timur (Rp 1.575.000)")
                else -> listOf("Rp 5.300.385 · Toko Demo","Rp 1.575.000 · Toko Demo Timur")
            }
            labels.forEachIndexed { i,t ->
                rule.onAllNodesWithText(t,useUnmergedTree=true).assertCountEquals(if(i==sample) 1 else 0)
            }
            if(page==61) {
                val message=node("message").fetchSemanticsNode()
                val first=node("row0").fetchSemanticsNode()
                check(first.positionInRoot.y-message.positionInRoot.y-message.size.height>=6f)
                rule.onAllNodesWithText("Draf tersimpan",useUnmergedTree=true).assertCountEquals(2)
            }
            if(page==62) {
                rule.onAllNodesWithText("Draf di perangkat",useUnmergedTree=true).assertCountEquals(3)
                rule.onAllNodesWithText("Terverifikasi",useUnmergedTree=true).assertCountEquals(3)
            }
            // Initial frame
            node("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
            rule.waitForIdle()
            val last=node(if(page==61) "row1" else "row5").assertIsDisplayed().fetchSemanticsNode()
            check(last.positionInRoot.y+last.size.height<=node("body").fetchSemanticsNode().boundsInRoot.bottom)
            // Final frame
            val passive=when(page) {
                60 -> listOf("row4","row5","footer","nav")
                61 -> listOf("banner","row0","row1","resume0","resume1")
                else -> listOf("back")+(0..5).map { "row$it" }
            }
            events.clear()
            for(id in passive) {
                if(id !in listOf("back","nav","footer")) node(id).performScrollTo()
                node(id).assertHasNoClickAction().assert(!isFocusable()).assertIsDisplayed().performTouchInput { click() }
            }
            rule.runOnIdle { check(events.isEmpty()) }
            for((id,target) in markers) {
                if(page==60) node(id).performScrollTo()
                node(id).assertIsDisplayed().performTouchInput { click() }
                rule.runOnIdle { check(events==listOf(target)) }
                node(id).performClick()
                rule.runOnIdle { check(events==listOf(target,target));events.clear() }
            }
        }
    }
}
