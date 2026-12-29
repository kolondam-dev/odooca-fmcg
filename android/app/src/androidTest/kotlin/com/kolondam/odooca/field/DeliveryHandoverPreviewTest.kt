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

class DeliveryHandoverPreviewTest {
    @get:Rule val rule=createAndroidComposeRule<PenpotPilotActivity>()

    @Test fun handover() {
        var state by mutableStateOf(listOf(53,390,100,0))
        val events=mutableListOf<HandoverMarker>()
        rule.runOnUiThread {
            rule.activity.setContent {
                val (page,w,font,sample)=state
                CompositionLocalProvider(LocalDensity provides Density(1f,font/100f)) {
                    key(state) {
                        Box(Modifier.requiredSize(w.dp,844.dp).testTag("frame")) {
                            OdoocaTheme { DeliveryHandoverExample(page,sample==1) { events.add(it) } }
                        }
                    }
                }
            }
        }
        fun node(id:String)=rule.onNodeWithTag(id,true)
        for(page in 53..56) for(w in listOf(390,360,320)) for(font in listOf(100,200)) for(sample in listOf(0,1,0)) {
            rule.runOnIdle { state=listOf(page,w,font,sample) }
            rule.waitForIdle()
            val markers=when(page) {
                53 -> mapOf("outcome" to HandoverMarker.Preview54,"footer" to HandoverMarker.Preview56)
                54 -> mapOf("outcome" to HandoverMarker.Preview55,"footer" to HandoverMarker.Preview56)
                55 -> mapOf("footer" to HandoverMarker.Preview56)
                else -> mapOf("back" to HandoverMarker.Previous)
            }
            for(raw in listOf(true,false)) rule.onAllNodes(hasClickAction(),raw).assertCountEquals(markers.size)
            rule.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
            val labels=if(page==56) listOf("Agen A (Toko Demo)","Agen B (Toko Demo Timur)")
                else listOf("Muatan DO-001 (Toko Demo Utara)","Muatan DO-101 (Toko Demo Sentra Timur)")
            labels.forEachIndexed { i,t ->
                rule.onAllNodesWithText(t,useUnmergedTree=true).assertCountEquals(if(i!=sample) 0 else if(page==56) 2 else 1)
            }
            if(page!=56) {
                for (label in listOf("Terima semua", "Sebagian", "Tolak")) {
                    val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                    rule.onNodeWithText(label, useUnmergedTree = true)
                        .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
                    val layout = results.single()
                    val lines = (0 until layout.lineCount).map {
                        check(!layout.isLineEllipsized(it))
                        label.substring(layout.getLineStart(it), layout.getLineEnd(it)).trim()
                    }
                    check(lines == listOf(label) || lines == label.split(' '))
                    check(!layout.multiParagraph.didExceedMaxLines)
                }
                node("option0").assertIsSelected()
                node("option1").assertIsNotSelected()
                node("option2").assertIsNotSelected()
                for(id in listOf("save","option0","option1","option2"))
                    node(id).assertHasNoClickAction().assert(!isFocusable())
            }
            when(page) {
                54 -> rule.onNodeWithText("10",useUnmergedTree=true).assertExists()
                55 -> {
                    node("date").assertIsNotEnabled()
                    for(i in 0..6) node("week$i").assertHasNoClickAction()
                }
                56 -> {
                    node("store").assertIsNotEnabled()
                    rule.onAllNodesWithText("Subtotal",useUnmergedTree=true).assertCountEquals(2)
                }
            }
            // Initial frame
            node("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
            rule.waitForIdle()
            node(when(page){53->"info";54->"photo";55->"date";else->"time"}).assertIsDisplayed()
            if(page==55) {
                val top=node("footer").fetchSemanticsNode().boundsInRoot.top
                val button=node("date").fetchSemanticsNode()
                check(button.positionInRoot.y+button.size.height<=top)
            }
            // Final frame
            if(page==55 && font==200) {
                node("days").performSemanticsAction(SemanticsActions.ScrollBy) { it(1000f,0f) }
                rule.waitForIdle()
                rule.onNodeWithText("Min",useUnmergedTree=true).assertIsDisplayed()
                rule.onNodeWithText("01",useUnmergedTree=true).assertIsDisplayed()
                // Sunday frame
                node("days").performSemanticsAction(SemanticsActions.ScrollBy) { it(-1000f,0f) }
                rule.waitForIdle()
                rule.onNodeWithText("Sen",useUnmergedTree=true).assertIsDisplayed()
                rule.onNodeWithText("30",useUnmergedTree=true).assertIsDisplayed()
            }
            val passive=when(page) {
                53 -> listOf("back","photo","info")
                54 -> listOf("back","minus","plus","photo")
                55 -> listOf("back","outcome","save","option1","field","week1","week6","date")
                else -> listOf("recipient","pad","store","person","time","footer")
            }
            events.clear()
            for(id in passive) {
                if(id.startsWith("week")) {
                    node("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
                    rule.waitForIdle()
                } else if(id!="back" && id!="footer") node(id).performScrollTo()
                node(id).assertHasNoClickAction().assert(!isFocusable()).assertIsDisplayed().performTouchInput { click() }
            }
            rule.runOnIdle { check(events.isEmpty()) }
            for((id,target) in markers) {
                if(id=="outcome") node(id).performScrollTo()
                node(id).assertIsDisplayed().performTouchInput { click() }
                rule.runOnIdle { check(events==listOf(target)) }
                node(id).performClick()
                rule.runOnIdle { check(events==listOf(target,target));events.clear() }
            }
        }
    }
}
