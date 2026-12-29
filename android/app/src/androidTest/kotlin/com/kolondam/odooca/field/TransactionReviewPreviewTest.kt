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

class TransactionReviewPreviewTest {
    @get:Rule val rule=createAndroidComposeRule<PenpotPilotActivity>()

    @Test fun transactionReview() {
        var state by mutableStateOf(listOf(71,390,100,0))
        val events=mutableListOf<ReviewMarker>()
        rule.runOnUiThread {
            rule.activity.setContent {
                val (page,w,font,sample)=state
                CompositionLocalProvider(LocalDensity provides Density(1f,font/100f)) {
                    key(state) {
                        Box(Modifier.requiredSize(w.dp,844.dp).testTag("frame")) {
                            OdoocaTheme { TransactionReviewExample(page,sample==1) { events.add(it) } }
                        }
                    }
                }
            }
        }
        fun node(id:String)=rule.onNodeWithTag(id,true)
        for(page in listOf(71,73,74,75)) for(w in listOf(390,360,320)) for(font in listOf(100,200)) for(sample in listOf(0,1,0)) {
            rule.runOnIdle { state=listOf(page,w,font,sample) }
            rule.waitForIdle()
            val markers=mutableMapOf("back" to ReviewMarker.Previous)
            when(page) {
                71 -> markers["footer"]=ReviewMarker.Preview72
                73 -> markers["footer"]=ReviewMarker.Preview74
                74 -> markers["footer"]=ReviewMarker.Preview75
            }
            for(raw in listOf(true,false)) rule.onAllNodes(hasClickAction(),raw).assertCountEquals(markers.size)
            rule.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
            val labels=when(page) {
                71 -> listOf("SO #045 (Rp 5.300.385)","SO #101 (Rp 1.575.000)")
                73 -> listOf("KTT/TEST/042","KTT/TEST/102")
                74 -> listOf("Rp 8.200.000","Rp 9.150.000")
                else -> listOf("Demo…A01","Demo…B02")
            }
            labels.forEachIndexed { i,t ->
                rule.onAllNodesWithText(t,useUnmergedTree=true).assertCountEquals(if(i==sample) 1 else 0)
            }
            if(page>=74) {
                val a=node("amount").fetchSemanticsNode()
                val p=node("pill").fetchSemanticsNode()
                check(a.positionInRoot.x+a.size.width<=p.positionInRoot.x ||
                    a.positionInRoot.y+a.size.height<=p.positionInRoot.y)
                rule.onNodeWithText(if(page==74) "Cocok" else "Valid",useUnmergedTree=true).assertExists()
            }
            if(page==73) {
                val box=node("invoice").fetchSemanticsNode()
                val pill=node("selection").fetchSemanticsNode()
                check(pill.positionInRoot.y+pill.size.height<=box.positionInRoot.y+box.size.height)
            }
            // Initial frame
            node("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
            rule.waitForIdle()
            val end=when(page) { 71->"action";75->"step2";else->"photo" }
            val last=node(end).assertIsDisplayed().fetchSemanticsNode()
            check(last.positionInRoot.y+last.size.height<=node("body").fetchSemanticsNode().boundsInRoot.bottom)
            // Final frame
            val passive=listOf("first")+when(page) {
                71 -> listOf("banner","action","cancel")
                73 -> listOf("invoice","selection","second","photo")
                74 -> listOf("second","pill","banner","photo")
                else -> listOf("step0","step1","step2","footer")
            }
            events.clear()
            for(id in passive) {
                if(id !in listOf("cancel","footer")) node(id).performScrollTo()
                node(id).assertHasNoClickAction().assert(!isFocusable()).assertIsDisplayed().performTouchInput { click() }
            }
            rule.runOnIdle { check(events.isEmpty()) }
            for((id,target) in markers) {
                node(id).assertIsDisplayed().performTouchInput { click() }
                rule.runOnIdle { check(events==listOf(target)) }
                node(id).performClick()
                rule.runOnIdle { check(events==listOf(target,target));events.clear() }
            }
        }
    }
}
