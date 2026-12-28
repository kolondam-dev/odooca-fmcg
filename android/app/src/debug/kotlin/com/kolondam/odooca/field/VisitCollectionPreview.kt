package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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

private val panelShape = RoundedCornerShape(14.dp)
private enum class CollectionGlyph(val side: Int, val tint: Color) {
    Back(24, C.Ink), Photo(28, C.Neutral), Camera(28, C.Primary),
    Done(14, C.Ok), Save(20, C.Surface)
}

@Composable
private fun CollectionIcon(icon: CollectionGlyph) {
    Canvas(Modifier.size(icon.side.dp)) {
        scale(density, pivot = Offset.Zero) {
            val pen = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            val ink = icon.tint
            when (icon) {
                CollectionGlyph.Back -> { p.moveTo(15f, 18f); p.lineTo(9f, 12f); p.lineTo(15f, 6f) }
                CollectionGlyph.Save -> { p.moveTo(16.67f, 5f); p.lineTo(7.5f, 14.17f); p.lineTo(3.33f, 10f) }
                CollectionGlyph.Photo -> {
                    drawRoundRect(ink, Offset(3.5f, 3.5f), Size(21f, 21f), CornerRadius(2f), style = pen)
                    drawCircle(ink, 2.333f, Offset(10.5f, 10.5f), style = pen)
                    p.moveTo(24.5f, 17.5f)
                    p.lineTo(20.883f, 13.883f)
                    p.cubicTo(19.976f, 12.994f, 18.524f, 12.994f, 17.617f, 13.883f)
                    p.lineTo(7f, 24.5f)
                }
                CollectionGlyph.Done -> {
                    p.moveTo(11.667f, 3.5f)
                    p.lineTo(5.25f, 9.917f)
                    p.lineTo(2.333f, 7f)
                }
                CollectionGlyph.Camera -> {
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
private fun ProofSlots() {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        val slot = Modifier.weight(1f).heightIn(min = 128.dp).fillMaxHeight()
        val centered = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        Column(slot.testTag("attached").background(Color(0xFFC9D6EE), panelShape)
            .semantics(mergeDescendants = true) { stateDescription = "Terisi" }.padding(vertical = 4.dp),
            centered, Alignment.CenterHorizontally) {
            CollectionIcon(CollectionGlyph.Photo)
            Row(Modifier.background(C.OkBg, RoundedCornerShape(12.dp)).padding(horizontal = 7.dp, vertical = 4.dp),
                Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                CollectionIcon(CollectionGlyph.Done)
                Text("Screenshot terlampir", color = C.Ok, style = style(12, 16, 600), textAlign = TextAlign.Center)
            }
        }
        Column(slot.testTag("change").background(C.Bg, panelShape)
            .drawBehind {
                val inset = 1.dp.toPx()
                drawRoundRect(C.Border, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
                    CornerRadius(13.dp.toPx()), style = Stroke(2 * inset,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12 * inset, 12 * inset))))
            }.padding(4.dp), centered, Alignment.CenterHorizontally) {
            CollectionIcon(CollectionGlyph.Camera)
            Text("Ganti", color = C.Primary, style = style(14, 20, 600), textAlign = TextAlign.Center)
        }
    }
}

internal enum class CollectionBoard { Allocation, Proof, Reason, Calendar }
internal enum class CollectionMarker { Preview31, Overlay32, Overlay33 }

// Prequoted examples only. No balances or transfers are computed here.
internal enum class CollectionSample(
    val billing: BillingSample, val paid: String, val remainder: String,
    val allocations: List<String>, val proof: List<String>
) {
    A(BillingSample.A, "Rp 33.948.007", "Rp 7.536.786",
        listOf("Rp 19.428.980", "Rp 12.519.027", "Rp 2.000.000"),
        listOf("Pembayar Uji A", "TRF-DEMO-A-0001", "TT-UJI-A")),
    B(BillingSample.B, "Rp 27.000.000", "Rp 4.500.000",
        listOf("Rp 21.300.000", "Rp 5.700.000"),
        listOf("Pembayar Simulasi B", "TRF-SIMULASI-B-000002", "TT-UJI-B"));

    val invoice get() = billing.invoices.last().substringBefore(" · ")
}

@Composable
private fun Label(value: String, size: Int = 16, line: Int = 20, weight: Int = 600,
                  tint: Color = C.Ink, mod: Modifier = Modifier, center: Boolean = false) {
    Text(value, mod, color = tint, style = style(size, line, weight),
        textAlign = if (center) TextAlign.Center else TextAlign.Start)
}

@Composable
private fun Panel(tag: String, outlined: Boolean = false, gap: Int = 8, content: @Composable ColumnScope.() -> Unit) {
    val edge = if (outlined) Modifier.border(1.dp, C.Line, panelShape) else Modifier
    Column(Modifier.fillMaxWidth().testTag(tag).background(C.Surface, panelShape).then(edge).padding(16.dp),
        Arrangement.spacedBy(gap.dp), content = content)
}

@Composable
private fun PairLine(key: String, value: String, summary: Boolean = false, warn: Boolean = false) {
    val first = @Composable { Label(key, 14, if (summary) 20 else 17, if (summary) 400 else 500,
        if (summary) C.Mute else C.Ink) }
    val second = @Composable { Label(value, 14, if (summary) 20 else 17, if (warn) 700 else 600,
        if (warn) C.Warn else if (summary) C.Ink else C.Mute) }
    if (LocalDensity.current.fontScale > 1.1f) Column { first(); second() }
    else Row(Modifier.fillMaxWidth().heightIn(min = if (summary) 24.dp else 32.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically) { first(); second() }
}

@Composable
private fun SummaryPanel(s: CollectionSample) {
    Panel("summary", true, 6) {
        PairLine("Total tagihan", s.billing.total, true)
        PairLine("Dibayar sekarang", s.paid, true)
        PairLine("Sisa tagihan", s.remainder, true, true)
    }
}

@Composable
private fun Choices(vararg options: String) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(C.Bg, RoundedCornerShape(10.dp))
        .padding(4.dp), Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, name ->
            val active = i == options.lastIndex
            Box(Modifier.weight(1f).heightIn(min = 40.dp).fillMaxHeight()
                .background(if (active) C.InfoBg else C.Bg, RoundedCornerShape(8.dp))
                .semantics { selected = active }, Alignment.Center) {
                Label(name, 13, 16, if (active) 600 else 400, if (active) C.Info else C.Ink, center = true)
            }
        }
    }
}

@Composable
private fun Allocations(s: CollectionSample) {
    Panel("method") { Label("Metode bayar"); Choices("Tunai", "Giro", "Transfer") }
    s.billing.invoices.forEachIndexed { i, invoice ->
        Panel("invoice$i") {
            Label(invoice.substringBefore(" · "))
            Label("Saldo " + invoice.substringAfter(" · "), 13, 16, 400, C.Mute)
            PairLine("Dialokasikan", s.allocations[i])
            val last = i == s.billing.invoices.lastIndex
            Label(if (last) "Sisa " + s.remainder else "Dialokasikan penuh", 12, 16, 600,
                if (last) C.Warn else C.Info, Modifier.background(if (last) C.WarnBg else C.InfoBg,
                    RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp))
        }
    }
    SummaryPanel(s)
}

@Composable
private fun Proof(s: CollectionSample) {
    SummaryPanel(s)
    Panel("detail", true, 10) {
        Label("Detail pembayaran", weight = 700)
        listOf("Nama pembayar", "Referensi transfer (wajib)", "No. tanda terima").forEachIndexed { i, title ->
            Column(Modifier.fillMaxWidth().testTag("field$i").padding(bottom = 22.dp),
                Arrangement.spacedBy(6.dp)) {
                Label(title, 13, 18)
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).border(1.dp, C.Border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp), Alignment.CenterStart) {
                    Label(s.proof[i], 15, 22, 400)
                }
            }
        }
        ProofSlots()
    }
}

@Composable
private fun ActionLabel(value: String, tag: String, outline: Boolean = false, check: Boolean = false,
                        height: Int = 56, modifier: Modifier = Modifier.fillMaxWidth()) {
    Row(modifier.testTag(tag).heightIn(min = height.dp)
        .background(if (outline) C.Surface else C.Primary, panelShape)
        .then(if (outline) Modifier.border(1.dp, C.Border, panelShape) else Modifier)
        .padding(horizontal = 6.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        Alignment.CenterVertically) {
        if (check) CollectionIcon(CollectionGlyph.Save)
        Label(value, 15, 22, 600, if (outline) C.Primary else C.Surface, center = true)
    }
}

@Composable
private fun BillingBase(s: CollectionSample, proof: Boolean, covered: Boolean, emit: (CollectionMarker) -> Unit) {
    val interaction = when {
        covered -> Modifier.clipToBounds().wrapContentHeight(Alignment.Top, unbounded = true)
        else -> Modifier.verticalScroll(rememberScrollState())
    }
    Column(Modifier.fillMaxSize().background(C.Bg).then(if (covered) Modifier.clearAndSetSemantics { } else Modifier)) {
        Row(Modifier.fillMaxWidth().testTag("heading").background(C.Surface).border(1.dp, C.Line)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            CollectionIcon(CollectionGlyph.Back)
            Label(if (proof) "Penagihan · bukti" else "Penagihan", 18, 24, 700)
        }
        Column(Modifier.weight(1f).fillMaxWidth().testTag("body").then(interaction)
            .padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(if (proof) 12.dp else 10.dp)) {
            if (proof) Proof(s) else Allocations(s)
        }
        val trigger = if (!proof && !covered) Modifier.clickable {
            emit(CollectionMarker.Preview31)
            emit(CollectionMarker.Overlay32)
        } else Modifier
        Column(Modifier.fillMaxWidth().testTag("footer").background(C.Surface).border(1.dp, C.Line)
            .then(trigger).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            Arrangement.spacedBy(12.dp)) {
            if (!proof) ActionLabel("Sisa tidak tertagih: " + s.invoice, "unpaid", true)
            ActionLabel("Simpan penagihan · " + s.paid, "save", check = proof)
        }
    }
}

@Composable
private fun CalendarGrid() {
    val large = LocalDensity.current.fontScale > 1.1f
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("calendar").padding(4.dp)) {
        val fixedCells = maxWidth >= 308.dp && !large
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                CollectionIcon(CollectionGlyph.Back)
                Label("November 2026", 16, 24, 700, mod = Modifier.weight(1f), center = true)
                Box(Modifier.graphicsLayer { scaleX = -1f }) { CollectionIcon(CollectionGlyph.Back) }
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.SpaceBetween) {
                listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach {
                    Box((if (fixedCells) Modifier.width(44.dp) else Modifier.weight(1f)).heightIn(min = 32.dp).fillMaxHeight(), Alignment.Center) {
                        Label(it, 12, 16, 600, C.Mute, center = true)
                    }
                }
            }
            repeat(6) { week ->
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    repeat(7) { column ->
                        val day = week * 7 + column - 5
                        val shape = RoundedCornerShape(50)
                        val face = when (day) {
                            5 -> Modifier.border(2.dp, C.Primary, shape)
                            9 -> Modifier.background(C.Primary, shape).semantics { selected = true }
                            else -> Modifier
                        }
                        Box((if (fixedCells) Modifier.width(44.dp) else Modifier.weight(1f)).height(if (large) 52.dp else 44.dp), Alignment.Center) {
                            if (day in 1..30) Box(Modifier.size(if (large) 52.dp else 44.dp).testTag("day$day")
                                .then(face), Alignment.Center) {
                                Label(day.toString(), 15, 22, if (day == 9 || day == 5) 700 else 400,
                                    if (day == 9) C.Surface else if (day < 5) C.DisabledFg else C.Ink, center = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Overlay(s: CollectionSample, reason: Boolean, emit: (CollectionMarker) -> Unit) {
    val trigger = if (reason) Modifier.clickable { emit(CollectionMarker.Overlay33) } else Modifier
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    Column(Modifier.fillMaxWidth().heightIn(max = 800.dp).testTag("sheet").clip(shape).background(C.Surface)
        .then(trigger).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().height(12.dp), Alignment.Center) {
            Spacer(Modifier.size(40.dp, 4.dp).background(C.Border, RoundedCornerShape(50)))
        }
        Label(if (reason) "Sisa tidak tertagih · " + s.invoice else "Pilih tanggal janji bayar", 18, 22, 700)
        if (reason) {
            Panel("reason") {
                Label("Alasan tidak tertagih")
                Label(s.invoice + " · Sisa " + s.remainder, 13, 16, 400, C.Mute)
                Choices("Belum dipilih", "Dipilih")
                PairLine("Alasan", "Toko tidak punya uang")
                PairLine("Janji bayar", "9 November 2026")
                ActionLabel("Simpan alasan", "reasonSave", height = 48)
            }
        } else {
            CalendarGrid()
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
                ActionLabel("Batal", "cancel", true, modifier = Modifier.weight(120f).fillMaxHeight())
                ActionLabel("Pilih 9 Nov 2026", "pick", check = true, modifier = Modifier.weight(226f).fillMaxHeight())
            }
        }
    }
}

@Composable
internal fun VisitCollectionExample(board: CollectionBoard, sample: CollectionSample,
                                    emit: (CollectionMarker) -> Unit = {}) {
    val covered = board == CollectionBoard.Reason || board == CollectionBoard.Calendar
    Box(Modifier.fillMaxSize(), Alignment.BottomCenter) {
        BillingBase(sample, board == CollectionBoard.Proof, covered, emit)
        if (covered) {
            Box(Modifier.fillMaxSize().testTag("scrim").background(C.Ink.copy(alpha = .52f)))
            Overlay(sample, board == CollectionBoard.Reason, emit)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun AllocationCollectionPreview() = OdoocaTheme {
    VisitCollectionExample(CollectionBoard.Allocation, CollectionSample.A)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun ProofCollectionPreview() = OdoocaTheme {
    VisitCollectionExample(CollectionBoard.Proof, CollectionSample.A)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun ReasonCollectionPreview() = OdoocaTheme {
    VisitCollectionExample(CollectionBoard.Reason, CollectionSample.A)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun CalendarCollectionPreview() = OdoocaTheme {
    VisitCollectionExample(CollectionBoard.Calendar, CollectionSample.A)
}
