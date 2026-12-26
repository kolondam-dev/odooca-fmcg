package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

@Preview(widthDp = 390, heightDp = 844, name = "42 · Ada order")
@Composable
internal fun CloseVisitPreview() = OdoocaTheme { CloseVisitExample(PilotCart.A) }

private val cardShape = RoundedCornerShape(14.dp)
private val tileShape = RoundedCornerShape(10.dp)
private enum class VisitIcon(val side: Int, val tint: Color = C.Neutral) {
    Back(24, C.Ink), Next(20, C.Mute), Done(18, C.Surface), Finish(20, C.Surface),
    Bill(20), Cart(20), Photo(20), Camera(28, C.Primary)
}

@Composable
private fun VisitGlyph(icon: VisitIcon) {
    Canvas(Modifier.size(icon.side.dp)) {
        scale(density, pivot = Offset.Zero) {
            val pen = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            val ink = icon.tint
            when (icon) {
                VisitIcon.Back -> { p.moveTo(15f, 18f); p.lineTo(9f, 12f); p.lineTo(15f, 6f) }
                VisitIcon.Next -> { p.moveTo(7.5f, 15f); p.lineTo(12.5f, 10f); p.lineTo(7.5f, 5f) }
                VisitIcon.Done -> { p.moveTo(15f, 4.5f); p.lineTo(6.75f, 12.75f); p.lineTo(3f, 9f) }
                VisitIcon.Finish -> { p.moveTo(16.667f, 5f); p.lineTo(7.5f, 14.167f); p.lineTo(3.333f, 10f) }
                VisitIcon.Bill -> {
                    drawRoundRect(ink, Offset(1.667f, 5f), Size(16.666f, 10f), CornerRadius(2f), style = pen)
                    drawCircle(ink, 1.667f, Offset(10f, 10f), style = pen)
                    for (x in listOf(5f, 15f)) drawCircle(ink, 1f, Offset(x, 10f))
                }
                VisitIcon.Cart -> {
                    for (x in listOf(6.667f, 15.833f)) drawCircle(ink, .833f, Offset(x, 17.5f), style = pen)
                    p.moveTo(1.708f, 1.708f)
                    p.lineTo(3.375f, 1.708f)
                    p.lineTo(5.592f, 12.058f)
                    p.cubicTo(5.759f, 12.84f, 6.459f, 13.393f, 7.258f, 13.375f)
                    p.lineTo(15.408f, 13.375f)
                    p.cubicTo(16.19f, 13.374f, 16.865f, 12.83f, 17.033f, 12.067f)
                    p.lineTo(18.408f, 5.875f)
                    p.lineTo(4.267f, 5.875f)
                }
                VisitIcon.Photo -> {
                    drawRoundRect(ink, Offset(2.5f, 2.5f), Size(15f, 15f), CornerRadius(2f), style = pen)
                    drawCircle(ink, 1.667f, Offset(7.5f, 7.5f), style = pen)
                    p.moveTo(17.5f, 12.5f)
                    p.lineTo(14.917f, 9.917f)
                    p.cubicTo(14.269f, 9.281f, 13.231f, 9.281f, 12.583f, 9.917f)
                    p.lineTo(5f, 17.5f)
                }
                VisitIcon.Camera -> {
                    drawCircle(ink, 3.5f, Offset(14f, 15.167f), style = pen)
                    p.moveTo(16.917f, 4.667f)
                    p.lineTo(11.083f, 4.667f)
                    p.lineTo(8.167f, 8.167f)
                    p.lineTo(4.667f, 8.167f)
                    p.cubicTo(3.378f, 8.167f, 2.333f, 9.211f, 2.333f, 10.5f)
                    p.lineTo(2.333f, 21f)
                    p.cubicTo(2.333f, 22.289f, 3.378f, 23.333f, 4.667f, 23.333f)
                    p.lineTo(23.333f, 23.333f)
                    p.cubicTo(24.622f, 23.333f, 25.667f, 22.289f, 25.667f, 21f)
                    p.lineTo(25.667f, 10.5f)
                    p.cubicTo(25.667f, 9.211f, 24.622f, 8.167f, 23.333f, 8.167f)
                    p.lineTo(19.833f, 8.167f)
                    p.close()
                }
            }
            drawPath(p, ink, style = pen)
        }
    }
}

@Composable
private fun VisitProgress() {
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("steps42").padding(horizontal = 8.dp).padding(bottom = 12.dp)) {
        val slot = minOf(80.dp, (maxWidth - 18.dp) / 4)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("Check-in", "Tagihan", "Order", "Selesai").forEachIndexed { i, label ->
                val last = i == 3
                Column(Modifier.width(slot).semantics(mergeDescendants = true) { selected = last },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.defaultMinSize(32.dp, 32.dp)
                        .background(if (last) C.Primary else C.Ok, RoundedCornerShape(50)), Alignment.Center) {
                        if (last) Text("4", color = C.Surface, style = style(14, 20, 700)) else VisitGlyph(VisitIcon.Done)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(label, color = C.Ink, style = style(12, 16, if (last) 700 else 500), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun VisitTabs() {
    Row(Modifier.fillMaxWidth().testTag("tabs42").background(C.NeutralBg, cardShape)
        .padding(horizontal = 7.dp, vertical = 6.dp).height(IntrinsicSize.Min)) {
        for (active in listOf(true, false)) {
            val tab = Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp).semantics { selected = active }
            Box(if (active) tab.dropShadow(tileShape, Shadow(2.dp, C.Ink.copy(alpha = .15f),
                offset = DpOffset(0.dp, 1.dp))).background(C.Surface, tileShape) else tab, Alignment.Center) {
                Text(if (active) "Ada order" else "Tanpa order", Modifier.padding(vertical = 11.dp),
                    color = if (active) C.Ink else C.Mute, style = style(15, 22, 600), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun SummaryItem(icon: VisitIcon, title: String, detail: String, badge: String) {
    val ok = icon == VisitIcon.Photo
    val large = LocalDensity.current.fontScale > 1.3f
    @Composable fun Pill() {
        Text(badge, Modifier.background(if (ok) C.OkBg else C.WarnBg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp), color = if (ok) C.Ok else C.Warn, style = style(12, 15, 600))
    }
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(C.NeutralBg, tileShape), Alignment.Center) { VisitGlyph(icon) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = C.Ink, style = style(15, 18, 600))
            Text(detail, color = C.Mute, style = style(13, 16, 400))
            if (large) Pill()
        }
        if (!large) Pill()
        VisitGlyph(VisitIcon.Next)
    }
}

@Composable
internal fun CloseVisitExample(cart: PilotCart, previous: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().testTag("header42").background(C.Surface).border(1.dp, C.Line)
            .padding(start = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).testTag("prev42").clickable(role = Role.Button, onClick = previous)
                .semantics { contentDescription = "Kembali" }, Alignment.Center) { VisitGlyph(VisitIcon.Back) }
            Text("Selesai kunjungan", Modifier.padding(vertical = 16.dp), color = C.Ink, style = style(18, 24, 700))
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body42").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VisitProgress()
            VisitTabs()
            Column(Modifier.fillMaxWidth().testTag("summary42").background(C.Surface, cardShape)
                .border(1.dp, C.Line, cardShape).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryItem(VisitIcon.Bill, "Tagihan", "2 lunas · 1 parsial",
                    "Sisa Rp 7,5 jt")
                SummaryItem(VisitIcon.Cart, "Order", "${cart.rows.size} SKU · ${cart.total}", "Menunggu")
                SummaryItem(VisitIcon.Photo, "Display & stok", "Foto + stok tercatat", "Lengkap")
            }
            Column(Modifier.fillMaxWidth().testTag("notes42")) {
                Text("Catatan (wajib min. 5 karakter bila tanpa order)", color = C.Ink, style = style(13, 18, 600))
                Spacer(Modifier.height(6.dp))
                Spacer(Modifier.fillMaxWidth().height(48.dp).background(C.Surface, tileShape).border(1.dp, C.Border, tileShape))
                Spacer(Modifier.height(22.dp))
            }
            Column(Modifier.fillMaxWidth().heightIn(min = 128.dp).testTag("photo42").drawBehind {
                val one = 1.dp.toPx()
                val dash = 12.dp.toPx()
                drawRoundRect(C.Border, Offset(one, one), Size(size.width - 2 * one, size.height - 2 * one),
                    CornerRadius(13.dp.toPx()), style = Stroke(2 * one, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
            }, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                VisitGlyph(VisitIcon.Camera)
                Spacer(Modifier.height(8.dp))
                Text("Foto penutup", style = style(14, 20, 600), color = C.Primary, textAlign = TextAlign.Center)
            }
        }
        Box(Modifier.fillMaxWidth().testTag("bar42").background(C.Surface).border(1.dp, C.Line)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("finish42").background(C.Primary, cardShape)
                .padding(12.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                VisitGlyph(VisitIcon.Finish)
                Text("Selesai kunjungan", color = C.Surface, style = style(15, 22, 600), textAlign = TextAlign.Center)
            }
        }
    }
}
