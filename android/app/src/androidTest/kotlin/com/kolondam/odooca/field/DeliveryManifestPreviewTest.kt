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

class DeliveryManifestPreviewTest {
    @get:Rule val rule=createAndroidComposeRule<PenpotPilotActivity>()

    @Test fun delivery() {
        var state by mutableStateOf(listOf(49,390,100,0))
        val events=mutableListOf<DeliveryMarker>()
        rule.runOnUiThread {
            rule.activity.setContent {
                val (page,w,font,sample)=state
                CompositionLocalProvider(LocalDensity provides Density(1f,font/100f)) {
                    key(state) {
                        Box(Modifier.requiredSize(w.dp,844.dp).testTag("frame")) {
                            OdoocaTheme { DeliveryManifestExample(page,sample==1) { events.add(it) } }
                        }
                    }
                }
            }
        }
        fun node(id:String)=rule.onNodeWithTag(id,true)
        for(page in 49..52) for(w in listOf(390,360,320)) for(font in listOf(100,200)) for(sample in listOf(0,1,0)) {
            rule.runOnIdle { state=listOf(page,w,font,sample) }
            rule.waitForIdle()
            val markers=when(page) {
                49 -> mapOf("manifest0" to DeliveryMarker.Preview50)
                50 -> mapOf("footer" to DeliveryMarker.Preview51)
                51 -> mapOf("back" to DeliveryMarker.Previous,"footer" to DeliveryMarker.Preview53)
                else -> mapOf("footer" to DeliveryMarker.Preview68)
            }
            for(raw in listOf(true,false)) rule.onAllNodes(hasClickAction(),raw).assertCountEquals(markers.size)
            rule.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
            val labels=when(page) {
                49 -> listOf("DO-001 · Toko Demo Utara","DO-101 · Toko Demo Sentra Timur")
                50 -> listOf("Rp 5.300.385","Rp 4.125.000")
                51 -> listOf("Hub · Toko Demo Utara","Hub · Toko Demo Sentra Timur")
                else -> listOf("INV-A/014","INV-B/024")
            }
            labels.forEachIndexed { i,t -> rule.onAllNodesWithText(t,useUnmergedTree=true).assertCountEquals(if(i==sample) 1 else 0) }
            fun count(t:String,n:Int)=rule.onAllNodesWithText(t,useUnmergedTree=true).assertCountEquals(n)
            when(page) {
                49 -> { node("tab1").assertIsSelected();count("Berikutnya",3) }
                50 -> { count("3 SKU",1);count("Selesai",1) }
                51 -> { count("Menunggu",4);count("Saat ini",1) }
                52 -> { count("Belum dipilih",2);count("Saldo Rp250.000",2);node("method0").assertIsSelected() }
            }
            // Initial frame
            node("body").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f,10000f) }
            rule.waitForIdle()
            node(if(page==50) "outlet" else "info").assertIsDisplayed()
            // Final frame
            val passive=when(page) {
                49 -> listOf("manifest1","short","info","tab0","tab1","tab2","tab3")
                50 -> listOf("back","summary","outlet")
                51 -> listOf("steps","info")
                else -> listOf("back","bill0","method0","method1","method2","bill1","info")
            }
            events.clear()
            for(id in passive) {
                if(id!="back" && id!="footer" && !id.startsWith("tab")) node(id).performScrollTo()
                node(id).assertHasNoClickAction().assert(!isFocusable()).assertIsDisplayed().performTouchInput { click() }
            }
            rule.runOnIdle { check(events.isEmpty()) }
            for((id,target) in markers) {
                if(id=="manifest0") node(id).performScrollTo()
                node(id).assertIsDisplayed().performTouchInput { click() }
                node(id).performClick()
                rule.runOnIdle { check(events==listOf(target,target));events.clear() }
            }
        }
    }
}
