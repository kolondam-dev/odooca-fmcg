package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme
import com.kolondam.odooca.field.designsystem.StockBadgePresentation

// Independent static fixtures. No navigation, order state or submission.
@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 360, heightDp = 844)
@Preview(widthDp = 320, heightDp = 844)
@Preview(widthDp = 390, heightDp = 844, fontScale = 2f)
@Preview(widthDp = 360, heightDp = 844, fontScale = 2f)
@Preview(widthDp = 320, heightDp = 844, fontScale = 2f)
@Composable
internal fun Pilot39() = OrderSheetPreview("Diskon footer") { FooterDiscount() }

@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 360, heightDp = 844)
@Preview(widthDp = 320, heightDp = 844)
@Preview(widthDp = 390, heightDp = 844, fontScale = 2f)
@Preview(widthDp = 360, heightDp = 844, fontScale = 2f)
@Preview(widthDp = 320, heightDp = 844, fontScale = 2f)
@Composable
internal fun Pilot40() = OrderSheetPreview("Ringkasan order") { OrderSummary() }

@Composable
private fun OrderSheetPreview(title: String, content: @Composable () -> Unit) = OdoocaTheme {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().clearAndSetSemantics {}) {
            Board(true, StockBadgePresentation.B, false, {}, {}, advance = {})
        }
        SheetSurface(title, content = content)
    }
}

@Composable
internal fun OrderStack(cart: PilotCart, apply: (PilotCart) -> Unit) {
    var discount by remember { mutableStateOf(true) }
    val summaryFocus = remember { FocusRequester() }
    val discountFocus = remember { FocusRequester() }
    val slide = slideInVertically(tween(360, easing = CubicBezierEasing(0f, 0f, .58f, 1f))) { it }
    val entered = remember { MutableTransitionState(false).apply { targetState = true } }
    fun close(simulated: Boolean) {
        if (!discount) return
        discount = false
        if (simulated) apply(cart)
    }
    // A stationary shield also covers the interval before the sliding surfaces settle.
    Box(Modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent().changes.forEach { it.consume() }
            }
        })
        AnimatedVisibility(entered, enter = slide) {
            Box(if (discount) Modifier.clearAndSetSemantics {} else Modifier) {
                SheetSurface("Ringkasan order", "summary-40", summaryFocus, !discount) {
                    OrderSummary(cart)
                }
            }
        }
        if (discount) {
            val shown = remember { MutableTransitionState(false).apply { targetState = true } }
            AnimatedVisibility(shown, enter = slide) {
                SheetSurface("Diskon footer", "discount-39", discountFocus, true, { close(false) }) {
                    FooterDiscount(cart) { close(true) }
                }
            }
        }
    }
}

@Composable
private fun SheetSurface(
    title: String, tag: String = "preview-sheet", focus: FocusRequester? = null,
    active: Boolean = false, dismiss: (() -> Unit)? = null, content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val focusTarget = if (focus == null) Modifier else Modifier.focusRequester(focus).focusable(active)
    LaunchedEffect(active) { if (active) focus?.requestFocus() }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Spacer(Modifier.fillMaxSize().background(Color(0xFF070B1A).copy(alpha = .52f)))
        if (dismiss != null) {
            // Only the exposed area can dismiss. The sheet is a separate pointer target.
            Spacer(Modifier.fillMaxSize().testTag("dismiss-39")
                .semantics { contentDescription = "Tutup diskon footer" }
                .clickable(onClick = dismiss))
        }
        Column(Modifier.fillMaxWidth().testTag(tag).then(focusTarget).semantics { paneTitle = title }
            .dropShadow(shape, Shadow(16.dp, C.Ink.copy(alpha = .16f), offset = DpOffset(0.dp, (-4).dp)))
            .background(C.Surface, shape).verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.Center) {
                Spacer(Modifier.size(40.dp, 4.dp).background(C.Border, RoundedCornerShape(50)))
            }
            content()
        }
    }
}

@Composable
private fun PreviewLabel(label: String, height: Dp, action: (() -> Unit)? = null) {
    val behavior = if (action == null) Modifier.semantics { role = Role.Button; disabled() }
        else Modifier.clickable(role = Role.Button, onClick = action)
    Box(Modifier.fillMaxWidth().heightIn(min = height).testTag("preview-cta")
        .background(C.Primary, RoundedCornerShape(14.dp)).then(behavior),
        contentAlignment = Alignment.Center) {
        Text(label, style = style(15, 22, 600), color = C.Surface, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FooterDiscount(cart: PilotCart = PilotCart.A, apply: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().testTag("preview-editor").padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Diskon footer", style = style(16, 20, 600), color = C.Ink)
        Text("Setelah diskon baris: ${cart.afterLines}", style = style(13, 16, 400), color = C.Mute)
        Row(Modifier.fillMaxWidth().background(C.Bg, RoundedCornerShape(10.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Program", Modifier.weight(1f).background(C.InfoBg, RoundedCornerShape(8.dp))
                .padding(vertical = 12.dp).semantics { selected = true },
                style = style(13, 16, 600), color = C.Info, textAlign = TextAlign.Center)
            Text("Tactical Discount", Modifier.weight(1f), style = style(13, 16, 400), color = C.Ink)
        }
        for ((label, value) in listOf("Nilai" to cart.footerDiscount, "Alasan" to "Pembeli minta potongan ongkos")) {
            Row(Modifier.fillMaxWidth().heightIn(min = 32.dp).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = style(14, 17, 500), color = C.Ink)
                Spacer(Modifier.width(8.dp))
                Text(value, Modifier.weight(1f), style = style(14, 17, 600), color = C.Mute,
                    textAlign = TextAlign.End)
            }
        }
        PreviewLabel("Terapkan diskon footer", 48.dp, apply)
    }
}

@Composable
private fun SummaryLine(label: String, value: String, discount: Boolean = false, total: Boolean = false) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = 24.dp).semantics(mergeDescendants = true) {}
    val labelStyle = if (total) style(16, 24, 700) else style(14, 20, 400)
    val valueStyle = if (total) style(18, 24, 700) else style(14, 20, 600)
    val tone = if (total) C.Ink else C.Mute
    val amount = if (discount) C.Ok else C.Ink
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(modifier) {
            Text(label, style = labelStyle, color = tone)
            Text(value, Modifier.align(Alignment.End), style = valueStyle, color = amount)
        }
    } else {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = labelStyle, color = tone)
            Spacer(Modifier.width(8.dp))
            Text(value, style = valueStyle, color = amount)
        }
    }
}

@Composable
private fun OrderSummary(cart: PilotCart = PilotCart.A) {
    Text("Ringkasan order", style = style(18, 22, 700), color = C.Ink)
    Column(Modifier.testTag("preview-lines"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        cart.rows.forEach { row -> SummaryLine("${row.product} · ${row.quantity}", row.price) }
        SummaryLine("Subtotal", cart.subtotal)
        SummaryLine("Diskon baris", "−${cart.lineDiscount}", discount = true)
        SummaryLine("Diskon footer", "−${cart.footerDiscount}", discount = true)
        SummaryLine("Total", cart.total, total = true)
    }
    Warning(cart.status, Modifier.testTag("preview-warning"))
    Column(Modifier.fillMaxWidth().testTag("preview-note").padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Catatan / No. PO (opsional)", style = style(13, 18, 600), color = C.Ink)
        Spacer(Modifier.fillMaxWidth().height(48.dp).border(1.dp, C.Border, RoundedCornerShape(10.dp)))
    }
    PreviewLabel("Kirim order", 56.dp)
}
