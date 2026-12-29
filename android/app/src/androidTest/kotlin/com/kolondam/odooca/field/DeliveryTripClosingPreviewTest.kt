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

class DeliveryTripClosingPreviewTest {
    @get:Rule val rule=createAndroidComposeRule<PenpotPilotActivity>()

    @Test fun tripClosing() {
        var state by mutableStateOf(listOf(57,390,100,0))
        val events=mutableListOf<TripMarker>()
        rule.runOnUiThread {
            rule.activity.setContent {
                val (page,w,font,sample)=state
                CompositionLocalProvider(LocalDensity provides Density(1f,font/100f)) {
                    key(state) {
                        Box(Modifier.requiredSize(w.dp,844.dp).testTag("frame")) {
                            OdoocaTheme { DeliveryTripClosingExample(page,sample==1) { events.add(it) } }
                        }
                    }
                }
            }
        }
        fun node(id:String)=rule.onNodeWithTag(id,true)
        for(page in 57..59) for(w in listOf(390,360,320)) for(font in listOf(100,200)) for(sample in listOf(0,1,0)) {
            rule.runOnIdle { state=listOf(page,w,font,sample) }
            rule.waitForIdle()
            val markers=mutableMapOf("back" to TripMarker.Previous)
            if(page!=59) markers["footer"]=if(page==57) TripMarker.Preview58 else TripMarker.Preview59
            for(raw in listOf(true,false)) rule.onAllNodes(hasClickAction(),raw).assertCountEquals(markers.size)
            rule.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
            val labels=when(page) {
                57 -> listOf("Rp 15.000","Rp 25.000")
                58 -> listOf("Rp 8.200.000","Rp 9.150.000")
                else -> listOf("3 Toko","4 Toko")
            }
            labels.forEachIndexed { i,t ->
                rule.onAllNodesWithText(t,useUnmergedTree=true).assertCountEquals(if(i!=sample) 0 else 1)
            }
            if(page!=57) {
                val a=node("amount").fetchSemanticsNode()
                val p=node("pill").fetchSemanticsNode()
                check(a.positionInRoot.x+a.size.width<=p.positionInRoot.x ||
                    a.positionInRoot.y+a.size.height<=p.positionInRoot.y)
                rule.onNodeWithText(if(page==58) "Cocok" else "Selesai 100%",useUnmergedTree=true).assertExists()
            }
            // Initial frame
            node("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
            rule.waitForIdle()
            val slot=node("photo").assertIsDisplayed().fetchSemanticsNode()
            check(slot.positionInRoot.y+slot.size.height<=node("footer").fetchSemanticsNode().boundsInRoot.top)
            // Final frame
            val passive=listOf("photo")+when(page) {
                57 -> listOf("expense","reason")
                58 -> listOf("receipt","draft","summary")
                else -> listOf("summary","footer")
            }
            events.clear()
            for(id in passive) {
                if(id!="footer") node(id).performScrollTo()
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
