package com.kolondam.odooca.field

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.kolondam.odooca.field.designsystem.OdoocaColors as C

@Composable
internal fun PilotSheet(selected: PilotSelection, simulate: (String) -> Unit, dismiss: () -> Unit) {
    val board = selected.board
    val detail = board == 37
    val corners = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(state, enter = slideInVertically(
        tween(360, easing = CubicBezierEasing(0f, 0f, .58f, 1f))) { it }) {
        BoxWithConstraints {
            val sheetLimit = maxHeight - 48.dp
            Column(Modifier.fillMaxSize().testTag("overlay-$board")
                .background(Color(0xFF070B1A).copy(alpha = .52f))) {
                Spacer(Modifier.fillMaxWidth().weight(1f).testTag("outside")
                    .semantics { contentDescription = "Tutup lapisan" }.clickable(onClick = dismiss))
                Column(Modifier.fillMaxWidth().heightIn(max = sheetLimit).testTag("sheet")
                    .semantics { paneTitle = if (detail) "Detail SKU" else "Diskon baris" }
                    .dropShadow(corners, Shadow(16.dp, C.Ink.copy(alpha = .16f), offset = DpOffset(0.dp, (-4).dp)))
                    .background(C.Surface, corners).verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.Center) {
                        Spacer(Modifier.size(40.dp, 4.dp).background(C.Border, RoundedCornerShape(50)))
                    }
                    if (detail) Detail(selected, dismiss) else Discount(selected, simulate)
                }
            }
        }
    }
}

@Composable
private fun Detail(selected: PilotSelection, dismiss: () -> Unit) {
    Text(selected.card.name, style = style(18, 22, 700), color = C.Ink)
    Column(Modifier.fillMaxWidth().heightIn(min = 150.dp).testTag("photo")
        .background(C.NeutralBg, RoundedCornerShape(14.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
        Canvas(Modifier.size(32.dp)) {
            val u = size.width / 24
            val stroke = Stroke(2.dp.toPx())
            drawRoundRect(C.Neutral, Offset(3*u, 3*u), Size(18*u, 18*u), CornerRadius(2.dp.toPx()), stroke)
            drawCircle(C.Neutral, 2*u, Offset(9*u, 9*u), style = stroke)
            drawPath(Path().apply {
                moveTo(21*u, 15*u)
                lineTo(17.9f*u, 11.9f*u)
                cubicTo(17.12f*u, 11.14f*u, 15.88f*u, 11.14f*u, 15.1f*u, 11.9f*u)
                lineTo(6*u, 21*u)
            }, C.Neutral, style = stroke)
        }
        Text("Foto SKU belum tersedia", style = style(13, 16, 400), color = C.Mute)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for ((label, value) in listOf(
            "SKU" to selected.card.sku,
            "Isi kemasan" to selected.contents,
            "Harga" to selected.prices,
            "Stok sistem" to selected.available,
        )) {
            Column(Modifier.semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = style(14, 17, 700), color = C.Ink)
                Text(value, style = style(14, 17, 400), color = C.Mute)
            }
        }
    }
    SheetLabel(true, dismiss)
}

@Composable
private fun Discount(selected: PilotSelection, simulate: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().testTag("editor").padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Diskon baris", style = style(16, 20, 600), color = C.Ink)
        Text("${selected.card.name} · ${selected.card.sku}", style = style(13, 16, 400), color = C.Mute)
        Row(Modifier.fillMaxWidth().background(C.Bg, RoundedCornerShape(10.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Program", Modifier.weight(1f).background(C.InfoBg, RoundedCornerShape(8.dp))
                .padding(vertical = 12.dp).semantics { this.selected = true },
                style = style(13, 16, 600), color = C.Info, textAlign = TextAlign.Center)
            // Preserve the source break opportunity after Q3- without forcing a line at narrow widths.
            val promo = "Gebyar Promo Sulut Q3-Q4"
            Text(promo.replace("-", "-\u200B"), Modifier.weight(1f)
                .clearAndSetSemantics { contentDescription = promo },
                style = style(13, 16, 400), color = C.Ink, textAlign = TextAlign.Start)
        }
        for ((label, value) in listOf("Nilai" to "5%", "Alasan" to "Kompetitor lebih murah")) {
            Row(Modifier.fillMaxWidth().heightIn(min = 32.dp).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = style(14, 17, 500), color = C.Ink)
                Spacer(Modifier.width(8.dp))
                Text(value, Modifier.weight(1f), style = style(14, 17, 600), color = C.Mute,
                    textAlign = TextAlign.End)
            }
        }
        SheetLabel(false) { simulate(selected.card.sku) }
    }
}

// Simulation only. The discount sheet stays open and the cart is unchanged.
@Composable
private fun SheetLabel(detail: Boolean, action: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(Modifier.fillMaxWidth().heightIn(min = if (detail) 56.dp else 48.dp).testTag("sheet-cta")
        .clickable(role = Role.Button, onClick = action)
        .then(if (detail) Modifier.border(1.dp, C.Border, shape) else Modifier.background(C.Primary, shape)),
        contentAlignment = Alignment.Center) {
        Text(if (detail) "Tutup" else "Terapkan diskon baris", style = style(15, 22, 600),
            color = if (detail) C.Primary else C.Surface, textAlign = TextAlign.Center)
    }
}
