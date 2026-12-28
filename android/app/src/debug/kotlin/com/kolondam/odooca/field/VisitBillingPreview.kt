package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

@Preview(widthDp = 390, heightDp = 844, name = "29 · Simulasi")
@Composable
internal fun VisitBillingPreview() = OdoocaTheme { VisitBillingExample(BillingSample.A) }

internal enum class BillingMarker { BackToCheckIn28 }

internal enum class BillingSample(val invoices: List<String>, val total: String) {
    A(listOf("INV-TEST-03156 · Rp 19.428.980", "INV-TEST-03390 · Rp 12.519.027",
        "INV-TEST-03480 · Rp 9.536.786"), "Rp 41.484.793"),
    B(listOf("INV-SIMULASI-2026-000031 · Rp 21.300.000",
        "INV-SIMULASI-2026-000072 · Rp 10.200.000"), "Rp 31.500.000")
}

private val cardShape = RoundedCornerShape(14.dp)
private val tileShape = RoundedCornerShape(10.dp)
private enum class BillingIcon(val side: Int, val tint: Color = C.Neutral) {
    Back(24, C.Ink), Next(20, C.Mute), Done(18, C.Surface),
    Cart(20), Camera(20)
}

@Composable
private fun BillingGlyph(icon: BillingIcon) {
    Canvas(Modifier.size(icon.side.dp)) {
        scale(density, pivot = Offset.Zero) {
            val pen = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            val ink = icon.tint
            when (icon) {
                BillingIcon.Back -> { p.moveTo(15f, 18f); p.lineTo(9f, 12f); p.lineTo(15f, 6f) }
                BillingIcon.Next -> { p.moveTo(7.5f, 15f); p.lineTo(12.5f, 10f); p.lineTo(7.5f, 5f) }
                BillingIcon.Done -> { p.moveTo(15f, 4.5f); p.lineTo(6.75f, 12.75f); p.lineTo(3f, 9f) }
                BillingIcon.Cart -> {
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
                BillingIcon.Camera -> {
                    drawCircle(ink, 2.5f, Offset(10f, 10.833f), style = pen)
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
                    p.transform(Matrix().apply { scale(20f / 28f, 20f / 28f) })
                }
            }
            drawPath(p, ink, style = pen)
        }
    }
}

@Composable
private fun BillingProgress() {
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("steps29").padding(horizontal = 8.dp).padding(bottom = 12.dp)) {
        val slot = minOf(80.dp, (maxWidth - 18.dp) / 4)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("Check-in", "Tagihan", "Order", "Selesai").forEachIndexed { i, label ->
                val active = i == 1
                Column(Modifier.width(slot).semantics(mergeDescendants = true) { selected = active },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.defaultMinSize(32.dp, 32.dp)
                        .background(when (i) { 0 -> C.Ok; 1 -> C.Primary; else -> C.NeutralBg }, RoundedCornerShape(50)), Alignment.Center) {
                        if (i == 0) BillingGlyph(BillingIcon.Done) else Text((i + 1).toString(),
                            color = if (active) C.Surface else C.Neutral, style = style(14, 20, 700))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(label, color = if (i < 2) C.Ink else C.Mute, style = style(12, 16, if (active) 700 else 500), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun BillingStep(icon: BillingIcon, title: String, detail: String, badge: String) {
    val large = LocalDensity.current.fontScale > 1.3f
    @Composable fun Pill() {
        Text(badge, Modifier.background(C.WarnBg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp), color = C.Warn, style = style(12, 15, 600))
    }
    Row(Modifier.fillMaxWidth().testTag("row29-$badge").semantics(mergeDescendants = true) {}, Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(C.NeutralBg, tileShape), Alignment.Center) { BillingGlyph(icon) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            val textWidth = if (large) Modifier else Modifier.widthIn(max = if (icon == BillingIcon.Camera) 170.dp else 156.dp)
            Text(title, textWidth, color = C.Ink, style = style(15, 18, 600))
            Text(detail, textWidth, color = C.Mute, style = style(13, 16, 400))
            if (large) Pill()
        }
        if (!large) Pill()
        BillingGlyph(BillingIcon.Next)
    }
}

@Composable
private fun BillingPair(stacked: Boolean, first: @Composable () -> Unit, second: @Composable () -> Unit) {
    val separated = Modifier.fillMaxWidth().drawBehind {
        // Use the existing gap above the total without moving either row.
        drawRect(C.Line, Offset(0f, -5.dp.toPx()), Size(size.width, 1.dp.toPx()))
    }
    if (stacked) Column(separated, verticalArrangement = Arrangement.spacedBy(4.dp)) { first(); second() }
    else Row(separated, Arrangement.SpaceBetween, Alignment.CenterVertically) { first(); second() }
}

@Composable
private fun BillingPill(text: String, alert: Boolean) {
    if (!alert) {
        Text(text, Modifier.background(C.InfoBg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp), color = C.Info, style = style(12, 16, 600))
        return
    }
    val large = LocalDensity.current.fontScale > 1.3f
    val shape = RoundedCornerShape(50)
    Row(Modifier.background(C.BadBg, shape).border(1.dp, C.Bad.copy(alpha = .18f), shape)
        .padding(horizontal = if (large) 6.dp else 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(if (large) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(if (large) 5.dp else 6.dp).background(C.Bad, RoundedCornerShape(50)))
        Text(text, color = C.Bad, style = style(12, 16, 600))
    }
}

@Composable
internal fun VisitBillingExample(sample: BillingSample, marker: (BillingMarker) -> Unit = {}) {
    val large = LocalDensity.current.fontScale > 1.3f
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().testTag("header29").background(C.Surface).border(1.dp, C.Line)
            .padding(start = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).testTag("prev29").clickable(role = Role.Button) {
                marker(BillingMarker.BackToCheckIn28)
            }.semantics { contentDescription = "Kembali" }, Alignment.Center) { BillingGlyph(BillingIcon.Back) }
            BoxWithConstraints(Modifier.weight(1f).padding(vertical = 16.dp)) {
                val title = @Composable { Text("Toko Simulasi Melati", color = C.Ink, style = style(18, 24, 700)) }
                if (large || maxWidth < 270.dp) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    title()
                    BillingPill("Berjalan", false)
                } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    title()
                    BillingPill("Berjalan", false)
                }
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body29").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BillingProgress()
            Column(Modifier.fillMaxWidth().testTag("bills29").background(C.Surface, cardShape)
                .border(1.dp, C.Line, cardShape).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val label = @Composable { Text("Tagihan jatuh tempo", color = C.Ink, style = style(15, 18, 700)) }
                    if (large || maxWidth < 310.dp) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        label()
                        Box(Modifier.align(Alignment.End)) { BillingPill("Wajib ditagih hari ini", true) }
                    } else Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        label()
                        BillingPill("Wajib ditagih hari ini", true)
                    }
                }
                sample.invoices.forEach { Text(it, color = C.Ink, style = style(14, 17, 600)) }
                BillingPair(large, { Text("Total tagihan", color = C.Ink, style = style(16, 24, 700)) },
                    { Text(sample.total, color = C.Ink, style = style(18, 24, 700)) })
            }
            Text("Melebihi limit kredit Rp 25.000.000 (TOP 7 hari).",
                Modifier.fillMaxWidth().testTag("banner29").background(C.BadBg, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp), color = C.Bad, style = style(13, 18, 600))
            Column(Modifier.fillMaxWidth().testTag("next29").background(C.Surface, cardShape)
                .border(1.dp, C.Line, cardShape).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BillingStep(BillingIcon.Camera, "Foto display & stok toko", "Update stok toko + foto display", "Belum")
                BillingStep(BillingIcon.Cart, "Order", "Terbuka setelah penagihan atau pencatatan alasan tidak tertagih.", "Terkunci")
            }
        }
        Box(Modifier.fillMaxWidth().testTag("bar29").background(C.Surface).border(1.dp, C.Line)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp)) {
            Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("start29").background(C.Primary, cardShape),
                Alignment.Center) {
                Text("Mulai penagihan", color = C.Surface, style = style(15, 22, 600), textAlign = TextAlign.Center)
            }
        }
    }
}
