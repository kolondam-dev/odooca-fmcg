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
        val tags = if (board.startsWith("overlay-")) listOf("sheet","outside","sheet-cta")
            else listOf("MYR-RMA-01", "MYR-BNG-02", "stock-MYR-RMA-01", "stock-MYR-BNG-02", "footer")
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

    private fun discount(sku: String) = rule.onNode(
        hasContentDescription("Diskon baris") and hasAnyAncestor(hasTestTag(sku)),
        useUnmergedTree = true,
    )

    @Test fun selectionAndSimulation() {
        val skus = listOf("MYR-RMA-01", "MYR-BNG-02", "MYR-RMA-01")
        val before = rule.onNodeWithTag("35").captureToImage().asAndroidBitmap()
        for ((i, sku) in skus.withIndex()) {
            val first = sku == "MYR-RMA-01"
            val name = if (first) "Roma Kelapa 300g" else "Benn-Beng Reguler 20g"
            rule.onNodeWithTag(sku).performClick()
            rule.waitForIdle()
            fun inside(value: String) = rule.onNode(
                hasText(value) and hasAnyAncestor(hasTestTag("sheet")), useUnmergedTree = true
            ).assertExists()
            inside(name)
            inside(sku)
            inside(if (first) "1 karton = 30 pcs" else "1 karton = 8 pak = 160 pcs")
            inside(if (first) "84 krt · 0 pcs" else "15 krt · 4 pak · 12 pcs")
            inside(if (first) "Rp 255.000 / krt · Rp 8.500 / pcs"
                else "Rp 400.000 / krt · Rp 50.000 / pak · Rp 2.500 / pcs")
            rule.onNodeWithText("Tutup").performClick()
            rule.onNodeWithTag("35").assertIsDisplayed()
            discount(sku).performClick()
            inside("$name · $sku")
            rule.onNodeWithText("Terapkan diskon baris").performClick()
            rule.runOnIdle { assertEquals(skus.take(i + 1), rule.activity.simulatedSkus.toList()) }
            rule.onNodeWithTag("outside").performClick()
            rule.waitForIdle()
            assertTrue(before.sameAs(rule.onNodeWithTag("35").captureToImage().asAndroidBitmap()))
        }
        rule.runOnUiThread { rule.activity.unknown = true }
        rule.onNodeWithTag("MYR-BNG-02").performClick()
        rule.onNodeWithText("Belum diketahui", useUnmergedTree = true).assertExists()
    }

    @Test fun sourceActions() {
        capture("35")
        rule.onNodeWithTag("MYR-RMA-01").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Tutup").assertHasClickAction()
        capture("overlay-37")
        rule.onNodeWithTag("outside").performClick()
        rule.onNodeWithTag("35").assertIsDisplayed()
        discount("MYR-RMA-01").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Terapkan diskon baris").assertHasClickAction()
        capture("overlay-38")
        rule.onNodeWithTag("outside").performClick()
        rule.onNodeWithTag("35").assertIsDisplayed()
        rule.runOnIdle { assertEquals(listOf(37, 38), rule.activity.events.toList()) }
        rule.onNodeWithTag("advance").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Rp 22.950.000", useUnmergedTree = true).assertExists()
        rule.onNodeWithContentDescription("Kembali").assertDoesNotExist()
        rule.onNodeWithTag("footer").assertHasNoClickAction()
        rule.onNodeWithTag("footer").performTouchInput { click() }
        rule.waitForIdle()
        rule.onNodeWithTag("summary-40").assertDoesNotExist()
        rule.runOnIdle { assertEquals(listOf(37, 38), rule.activity.events.toList()) }
        capture("36")
    }

    @Test fun stackSelectionAndDismissal() {
        val host = rule.activity
        val applied = mutableListOf<PilotCart>()
        val routes = mutableListOf<Int>()
        fun tag(id: String) = rule.onNodeWithTag(id, useUnmergedTree = true)
        fun tap(point: androidx.compose.ui.geometry.Offset) {
            rule.onRoot().performTouchInput { click(point) }
            rule.waitForIdle()
        }
        for ((index, cart) in listOf(PilotCart.A, PilotCart.B, PilotCart.A).withIndex()) {
            rule.runOnIdle { host.cart = cart }
            rule.waitForIdle()
            val snapshot = cart.rows.toList()
            val back = rule.onNodeWithContentDescription("Kembali").fetchSemanticsNode().boundsInRoot.center
            tag("footer").performTouchInput { doubleClick() }
            rule.waitForIdle()
            routes.addAll(listOf(40, 39))
            assertEquals(routes, host.events.toList())
            val summary = tag("summary-40").fetchSemanticsNode().id
            tag("discount-39").assertIsFocused()
            rule.onNodeWithContentDescription("Kembali").assertDoesNotExist()
            val sheet = tag("discount-39").fetchSemanticsNode().boundsInRoot
            assertTrue(back.y < sheet.top)
            tap(sheet.topCenter + androidx.compose.ui.geometry.Offset(0f, 10f))
            tag("discount-39").assertIsDisplayed()
            if (index == 1) {
                rule.onNodeWithText("Terapkan diskon footer").performTouchInput { click() }
                applied.add(cart)
            } else tap(back)
            rule.waitForIdle()
            tag("discount-39").assertDoesNotExist()
            tag("summary-40").assertIsFocused()
            assertEquals(summary, tag("summary-40").fetchSemanticsNode().id)
            assertEquals(applied, host.footerSimulations.toList())
            assertEquals(snapshot, host.cart.rows)
            assertEquals(cart, host.cart)
            cart.rows.forEach { row ->
                rule.onNodeWithText("${row.product} · ${row.quantity}", useUnmergedTree = true).assertExists()
            }
            rule.onNodeWithText("Kirim order", useUnmergedTree = true).assertExists()
            rule.onNodeWithTag("preview-cta").assertHasNoClickAction().assertIsNotEnabled()
            assertTrue(!host.isFinishing)
        }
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
