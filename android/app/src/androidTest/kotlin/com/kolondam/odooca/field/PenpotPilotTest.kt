package com.kolondam.odooca.field

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import com.kolondam.odooca.field.designsystem.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PenpotPilotTest {
    @get:Rule val rule = createAndroidComposeRule<PenpotPilotActivity>()

    private fun capture(board: String, reference: Boolean = false) {
        val node = rule.onNodeWithTag(board).assertIsDisplayed()
        val bitmap = node.captureToImage().asAndroidBitmap()
        val metrics = rule.activity.resources
        val name = "pilot-$board-${bitmap.width}x${bitmap.height}-${metrics.configuration.fontScale}.png"
        File(rule.activity.filesDir, name).outputStream().use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        val tags = listOf("MYR-RMA-01", "MYR-BNG-02", "stock-MYR-RMA-01", "stock-MYR-BNG-02", "footer")
        File(rule.activity.filesDir, "$name.bounds.txt").printWriter().use { report ->
            report.println("density=${metrics.displayMetrics.density} scale=${metrics.configuration.fontScale}")
            for (tag in tags) {
                val bounds = rule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
                report.println("$tag $bounds")
            }
        }
        if (!reference) return
        assertEquals("Reference density must be mdpi", 1f, metrics.displayMetrics.density, 0f)
        assertEquals("Reference font scale", 1f, metrics.configuration.fontScale, 0f)
        assertEquals("Reference content width", 390, bitmap.width)
        assertEquals("Reference content height", 844, bitmap.height)
        val root = node.getUnclippedBoundsInRoot()
        for ((sku, y, h) in listOf(Triple("MYR-RMA-01", 178, 236),
            Triple("MYR-BNG-02", if (board == "35") 424 else 494, 288))) {
            val card = rule.onNodeWithTag(sku, useUnmergedTree = true)
            val bounds = card.getUnclippedBoundsInRoot()
            assertEquals(16.dp, bounds.left - root.left)
            assertEquals(y.dp, bounds.top - root.top)
            card.assertWidthIsEqualTo(358.dp).assertHeightIsEqualTo(h.dp)
        }
    }

    @Test fun referenceGeometry() {
        capture("35", true)
        rule.onNodeWithTag("advance").performClick()
        rule.waitForIdle()
        capture("36", true)
    }

    private fun verifySubtotal() {
        rule.onNodeWithTag("products").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) { it(0f, 10000f) }
        rule.waitForIdle()
        val subtotal = rule.onNodeWithTag("subtotal-MYR-BNG-02", useUnmergedTree = true)
        val box = subtotal.assertIsDisplayed().getUnclippedBoundsInRoot()
        val footer = rule.onNodeWithTag("footer").getUnclippedBoundsInRoot()
        assertTrue("Subtotal under footer: $box vs $footer", box.bottom <= footer.top)
        assertEquals(subtotal.fetchSemanticsNode().size.height.toFloat(), subtotal.fetchSemanticsNode().boundsInRoot.height, 1f)
    }

    @Test fun scrollBothBoards() {
        verifySubtotal()
        rule.onNodeWithTag("advance").performScrollTo().performClick()
        rule.waitForIdle()
        verifySubtotal()
    }

    @Test fun pairedSlots() {
        val report = File(rule.activity.filesDir, "paired-bounds.txt")
        report.printWriter().use { log ->
            for (unknown in listOf(false, true)) {
                for (base in fixtures(false, unknown, StockBadgePresentation.B)) {
                    val state = base.copy(labels = StockBadgeLabels(
                        StockUnitLabel("Karton besar", "karton besar"),
                        StockUnitLabel("Pak isi ulang", "pak isi ulang"),
                        StockUnitLabel("Satuan eceran", "satuan eceran"),
                    ))
                    rule.runOnUiThread {
                        rule.activity.setContent {
                            OdoocaTheme {
                                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
                                    StockQuantityBadge(state.stock, Modifier.testTag("neutral"), labels = state.labels)
                                    ProductCard(state)
                                }
                            }
                        }
                    }
                    rule.waitForIdle()
                    val sku = state.sku
                    fun tagged(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true)
                    val neutral = tagged("neutral")
                    val badge = tagged("stock-$sku")
                    val title = tagged("title-$sku").getUnclippedBoundsInRoot()
                    val actual = badge.getUnclippedBoundsInRoot()
                    val spoken = SemanticsProperties.ContentDescription
                    val description = neutral.fetchSemanticsNode().config[spoken]
                    assertEquals(description, badge.fetchSemanticsNode().config[spoken])
                    log.println("$sku unknown=$unknown neutral=${neutral.getUnclippedBoundsInRoot()} title=$title card=$actual spoken=$description")
                    log.println(rule.onRoot().printToString())
                    assertTrue("Badge outside title", actual.right <= title.right && actual.bottom <= title.bottom)
                    assertEquals(badge.fetchSemanticsNode().size.width.toFloat(), badge.fetchSemanticsNode().boundsInRoot.width, 1f)
                    assertEquals(badge.fetchSemanticsNode().size.height.toFloat(), badge.fetchSemanticsNode().boundsInRoot.height, 1f)
                }
            }
        }
    }

    @Test fun sourceActions() {
        capture("35")
        rule.onNodeWithTag("MYR-RMA-01").performClick()
        rule.onNodeWithContentDescription("Diskon baris").performClick()
        rule.onNodeWithTag("footer").performClick()
        rule.runOnIdle { assertEquals(listOf(37, 38, 40, 39), rule.activity.events.toList()) }
        rule.onNodeWithTag("advance").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Rp 22.950.000", useUnmergedTree = true).assertExists()
        rule.onNodeWithContentDescription("Kembali").assertDoesNotExist()
        rule.onNodeWithTag("footer").assertHasNoClickAction()
        capture("36")
    }

    @Test fun previousExitsPilot() {
        val host = rule.activity
        rule.onNodeWithContentDescription("Kembali").performClick()
        rule.waitUntil(timeoutMillis = 5_000) { host.isFinishing || host.isDestroyed }
    }

    @Test fun tierSemantics() {
        for (variant in StockBadgePresentation.entries) {
            rule.runOnIdle { rule.activity.presentation = variant }
            rule.onNodeWithContentDescription("Stok sistem: 84 karton, 0 pcs", useUnmergedTree = true)
                .assertExists()
            rule.onNodeWithContentDescription("Stok sistem: 15 karton, 4 pak, 12 pcs", useUnmergedTree = true)
                .assertExists()
        }
        rule.runOnIdle { rule.activity.unknown = true }
        rule.onAllNodesWithContentDescription("Stok sistem belum diketahui", useUnmergedTree = true)
            .assertCountEquals(2)
    }
}
