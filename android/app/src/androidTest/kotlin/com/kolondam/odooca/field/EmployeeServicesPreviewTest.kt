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

class EmployeeServicesPreviewTest {
    @get:Rule val rule=createAndroidComposeRule<PenpotPilotActivity>()

    @Test fun services() {
        var state by mutableStateOf(listOf(45,390,100,0))
        val events=mutableListOf<ServiceMarker>()
        rule.runOnUiThread {
            rule.activity.setContent {
                val (page,w,font,sample)=state
                CompositionLocalProvider(LocalDensity provides Density(1f,font/100f)) {
                    key(state) {
                        Box(Modifier.requiredSize(w.dp,844.dp).testTag("frame")) {
                            OdoocaTheme { EmployeeServicesExample(page,sample==1) { events.add(it) } }
                        }
                    }
                }
            }
        }
        fun node(id:String)=rule.onNodeWithTag(id,true)
        for(page in 45..48) for(w in listOf(390,360,320)) for(font in listOf(100,200)) for(sample in listOf(0,1,0)) {
            rule.runOnIdle { state=listOf(page,w,font,sample) }
            rule.waitForIdle()
            val markers=when(page) {
                45 -> mapOf("add" to ServiceMarker.Preview46)
                46 -> mapOf("back" to ServiceMarker.Previous)
                47 -> mapOf("calendar" to ServiceMarker.Preview48,"wallet" to ServiceMarker.Preview45)
                else -> emptyMap()
            }
            for(raw in listOf(true,false)) rule.onAllNodes(hasClickAction(),raw).assertCountEquals(markers.size)
            rule.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
            val labels=when(page) {
                45 -> listOf("Rp 350.000","Rp 425.000")
                47 -> listOf("08.02 WITA","08.05 WITA")
                48 -> listOf("23 November","25 November")
                else -> emptyList()
            }
            labels.forEachIndexed { i,t -> rule.onAllNodesWithText(t,useUnmergedTree=true).assertCountEquals(if(i==sample) 1 else 0) }
            if(page==46) node("send").assertIsNotEnabled()
            if(page==47) node("tab2").assertIsSelected()
            // Initial frame
            node("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
            rule.waitForIdle()
            node(when(page){45->"row3";46->"info";47->"wallet";else->"note"}).assertIsDisplayed()
            // Final frame
            val passive=when(page) {
                45 -> listOf("back","row0","row3")
                46 -> listOf("choices","amount","photo","send","footer")
                47 -> listOf("summary","tab0","tab1","tab2","tab3")
                else -> listOf("back","start","end","send","photo","footer")
            }
            events.clear()
            for(id in passive) {
                if(id!="back" && id!="footer" && !id.startsWith("tab")) node(id).performScrollTo()
                node(id).assertHasNoClickAction().assert(!isFocusable()).assertIsDisplayed().performTouchInput { click() }
            }
            rule.runOnIdle { check(events.isEmpty()) }
            for((id,target) in markers) {
                if(id!="back") node(id).performScrollTo()
                node(id).assertIsDisplayed().performTouchInput { click() }
                node(id).performClick()
                rule.runOnIdle { check(events==listOf(target,target));events.clear() }
            }
        }
    }
}
