package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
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

internal enum class OutletBoard { Empty, Extra }
internal enum class OutletMarker { Extra26, Empty24 }
internal enum class OutletSample(val names: List<String>, val addresses: List<String>) {
    A(listOf("Grosir Contoh Sentosa", "Grosir Melati Baru"),
        listOf("Jl. Contoh Anggrek / Taman No. 10", "Jl. Contoh Anggrek / Taman No. 12")),
    B(listOf("Grosir Simulasi Keluarga Sejahtera", "Grosir Simulasi Pasar Mandiri"),
        listOf("Jl. Simulasi Utama, Kompleks Contoh Blok A No. 110, Lantai Dua",
            "Jl. Simulasi Utama, Kompleks Contoh Blok B No. 112, Gedung Timur"))
}

private val tile = RoundedCornerShape(10.dp)
private val panel = RoundedCornerShape(14.dp)
private enum class OutletGlyph { Home, Store, User, Grid, Search, Plus, Back, Next, Pin, Clear }

@Composable
private fun Glyph(kind: OutletGlyph, dpSize: Int, color: Color) {
    Canvas(Modifier.size(dpSize.dp)) {
        val factor = size.width / 24f
        scale(factor, pivot = Offset.Zero) {
            val pen = Stroke(2.dp.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            with(p) {
                when (kind) {
                    OutletGlyph.Plus -> {
                        moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f)
                    }
                    OutletGlyph.Clear -> {
                        moveTo(18f, 6f); lineTo(6f, 18f); moveTo(6f, 6f); lineTo(18f, 18f)
                    }
                    OutletGlyph.Search -> {
                        drawCircle(color, 7f, Offset(11f, 11f), style = pen)
                        moveTo(21f, 21f); lineTo(16.7f, 16.7f)
                    }
                    OutletGlyph.Back -> { moveTo(15f, 18f); lineTo(9f, 12f); lineTo(15f, 6f) }
                    OutletGlyph.Next -> { moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f) }
                    OutletGlyph.Home -> {
                        moveTo(3f, 10f); lineTo(12f, 3.5f); lineTo(21f, 10f); lineTo(21f, 20.5f)
                        cubicTo(21f, 21.052f, 20.552f, 21.5f, 20f, 21.5f); lineTo(4f, 21.5f)
                        cubicTo(3.448f, 21.5f, 3f, 21.052f, 3f, 20.5f); lineTo(3f, 10f)
                        moveTo(9f, 21.5f); lineTo(9f, 13.5f); lineTo(15f, 13.5f); lineTo(15f, 21.5f)
                    }
                    OutletGlyph.User -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        drawCircle(color, 3f, Offset(12f, 10f), style = pen)
                        moveTo(6.2f, 18.6f)
                        cubicTo(7.5f, 16.674f, 9.675f, 15.52f, 12f, 15.52f)
                        cubicTo(14.325f, 15.52f, 16.5f, 16.674f, 17.8f, 18.6f)
                    }
                    OutletGlyph.Grid -> for (x in listOf(3f, 14f)) for (y in listOf(3.5f, 14.5f)) {
                        drawRoundRect(color, Offset(x, y), Size(7f, 7f), CornerRadius(1f), style = pen)
                    }
                    OutletGlyph.Store -> {
                        moveTo(3f, 9f); lineTo(4.5f, 4f); lineTo(19.5f, 4f); lineTo(21f, 9f)
                        moveTo(3f, 9f); lineTo(3f, 20f); lineTo(21f, 20f); lineTo(21f, 9f)
                        moveTo(3f, 9f)
                        for (x in listOf(3f, 9f, 15f)) {
                            cubicTo(x, 10.657f, x + 1.343f, 12f, x + 3f, 12f)
                            cubicTo(x + 4.657f, 12f, x + 6f, 10.657f, x + 6f, 9f)
                        }
                        moveTo(9f, 20f); lineTo(9f, 14f); lineTo(15f, 14f); lineTo(15f, 20f)
                    }
                    OutletGlyph.Pin -> {
                        moveTo(20f, 10f)
                        cubicTo(20f, 16f, 12f, 22f, 12f, 22f)
                        cubicTo(12f, 22f, 4f, 16f, 4f, 10f)
                        cubicTo(4f, 5.582f, 7.582f, 2f, 12f, 2f)
                        cubicTo(16.418f, 2f, 20f, 5.582f, 20f, 10f)
                        drawCircle(color, 3f, Offset(12f, 10f), style = pen)
                    }
                }
            }
            drawPath(p, color, style = pen)
        }
    }
}

@Composable
private fun Copy(value: String, size: Int, line: Int, weight: Int = 600, color: Color = C.Ink,
                 modifier: Modifier = Modifier, centered: Boolean = false) {
    Text(value, modifier, color = color, style = style(size, line, weight),
        textAlign = if (centered) TextAlign.Center else TextAlign.Start)
}

@Composable
private fun OutletHeader(empty: Boolean, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().testTag("heading").background(C.Surface).border(1.dp, C.Line)
        .heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        if (empty) {
            Copy("Outlet", 18, 24, 700, modifier = Modifier.weight(1f))
            Box(Modifier.testTag("find")) { Glyph(OutletGlyph.Search, 24, C.Ink) }
            Spacer(Modifier.width(12.dp))
            Row(Modifier.testTag("shortcut").width(if (LocalDensity.current.fontScale > 1.1f) 146.dp else 115.dp)
                .heightIn(min = 40.dp).border(1.dp, C.Border, tile).padding(vertical = 4.dp),
                Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                Glyph(OutletGlyph.Plus, 18, C.Primary)
                Copy("Extra call", 14, 20, color = C.Primary, centered = true)
            }
        } else {
            Box(Modifier.offset(x = (-12).dp).size(48.dp).testTag("back").clickable(onClick = back)
                .semantics { contentDescription = "Kembali" }, Alignment.Center) {
                Glyph(OutletGlyph.Back, 24, C.Ink)
            }
            Copy("Extra call", 18, 24, 700, modifier = Modifier.offset(x = (-12).dp))
        }
    }
}

@Composable
private fun EmptyOutlets(open: () -> Unit) {
    Row(Modifier.fillMaxWidth().testTag("tabs").height(IntrinsicSize.Min).background(C.NeutralBg, panel)
        .padding(horizontal = 7.dp, vertical = 6.dp)) {
        listOf("Semua 0", "Belum 0").forEachIndexed { i, label ->
            Box(Modifier.weight(1f).heightIn(min = 44.dp).fillMaxHeight().semantics { selected = i == 0 }
                .then(if (i == 0) Modifier.dropShadow(tile, Shadow(2.dp, C.Ink.copy(alpha = .15f),
                    offset = DpOffset(0.dp, 1.dp))) else Modifier)
                .background(if (i == 0) C.Surface else Color.Transparent, tile), Alignment.Center) {
                Copy(label, 15, 22, color = if (i == 0) C.Ink else C.Mute, centered = true)
            }
        }
    }
    Column(Modifier.fillMaxWidth().testTag("empty"), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).background(C.NeutralBg, RoundedCornerShape(50)), Alignment.Center) {
            Glyph(OutletGlyph.Store, 32, C.Neutral)
        }
        Copy("Belum ada outlet hari ini", 17, 24, 700, centered = true)
        Copy("PJP hari ini kosong atau belum disinkron. Tambahkan kunjungan di luar rencana lewat Extra call.",
            14, 20, 400, C.Mute, Modifier.widthIn(max = 294.dp), true)
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add").background(C.Surface, panel)
            .border(1.dp, C.Border, panel).clickable(onClick = open), Alignment.Center) {
            Copy("Tambah Extra call", 15, 22, color = C.Primary, centered = true)
        }
    }
}

@Composable
private fun SalesNav() {
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("nav").background(C.Nav)) {
        val cellWidth = (maxWidth.value / 4).toInt().dp
        Row(Modifier.height(IntrinsicSize.Min)) {
            listOf("Beranda", "Sales", "HRIS", "Lainnya").forEachIndexed { i, label ->
                val active = i == 1
                Column(Modifier.width(cellWidth).heightIn(min = 64.dp).fillMaxHeight().semantics { selected = active }
                    .background(if (active) C.Surface else C.Nav),
                    Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    Glyph(listOf(OutletGlyph.Home, OutletGlyph.Store, OutletGlyph.User, OutletGlyph.Grid)[i],
                        24, if (active) C.Ink else C.NavFg)
                    Copy(label, 12, 15, color = if (active) C.Nav else C.NavFg, centered = true)
                }
            }
        }
    }
}

@Composable
private fun OutletResult(sample: OutletSample, index: Int) {
    val chosen = index == 1
    val large = LocalDensity.current.fontScale > 1.1f
    val status = @Composable {
        Copy(if (chosen) "Dipilih" else "Selesai", 12, if (chosen) 15 else 16,
            color = if (chosen) C.Warn else C.Ok,
            modifier = Modifier.testTag("state$index")
                .background(if (chosen) C.WarnBg else C.OkBg, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 4.dp))
    }
    Row(Modifier.fillMaxWidth().testTag("result$index").heightIn(min = 52.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(C.NeutralBg, tile), Alignment.Center) {
            Glyph(OutletGlyph.Pin, 20, C.Neutral)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(if (large) 2.dp else 1.dp)) {
            Copy(sample.names[index], 15, 18)
            Copy(sample.addresses[index], 13, 16, 400, C.Mute)
            if (large) status()
        }
        if (!large) status()
        if (chosen) Glyph(OutletGlyph.Next, 20, C.Mute)
    }
}

@Composable
private fun ReadOnlyExample(tag: String, title: String, value: String, placeholder: Boolean) {
    Column(Modifier.fillMaxWidth().testTag(tag).padding(bottom = 22.dp), Arrangement.spacedBy(6.dp)) {
        Copy(title, 13, 18)
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(C.Surface, tile)
            .border(1.dp, C.Border, tile).padding(horizontal = 14.dp, vertical = 4.dp), Alignment.CenterStart) {
            Copy(value, 15, 22, 400, if (placeholder) C.DisabledFg else C.Ink)
        }
    }
}

@Composable
private fun ExtraCall(sample: OutletSample) {
    Copy("Extra call adalah kunjungan di luar PJP. Tercatat terpisah di laporan harian.",
        13, 18, color = C.Info, modifier = Modifier.fillMaxWidth().testTag("banner")
            .background(C.InfoBg, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 12.dp))
    Row(Modifier.fillMaxWidth().testTag("query").heightIn(min = 48.dp).background(C.Surface, tile)
        .border(1.dp, C.Border, tile).padding(horizontal = 14.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Glyph(OutletGlyph.Search, 20, C.Mute)
        Copy("Grosir", 15, 22, 400, modifier = Modifier.weight(1f))
        Glyph(OutletGlyph.Clear, 20, C.Mute)
    }
    Column(Modifier.fillMaxWidth().testTag("results").background(C.Surface, panel)
        .border(1.dp, C.Line, panel).padding(16.dp), Arrangement.spacedBy(8.dp)) {
        repeat(2) { OutletResult(sample, it) }
    }
    ReadOnlyExample("reason", "Alasan", "Permintaan toko", false)
    ReadOnlyExample("note", "Catatan (opsional)", "Contoh: toko minta kirim stok tambahan", true)
}

@Composable
internal fun OutletExtraCallExample(board: OutletBoard, sample: OutletSample, emit: (OutletMarker) -> Unit = {}) {
    val empty = board == OutletBoard.Empty
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        OutletHeader(empty) { emit(OutletMarker.Empty24) }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
            if (empty) EmptyOutlets { emit(OutletMarker.Extra26) } else ExtraCall(sample)
        }
        if (empty) SalesNav() else Box(Modifier.fillMaxWidth().testTag("footer").background(C.Surface)
            .border(1.dp, C.Line).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp)) {
            Row(Modifier.fillMaxWidth().testTag("submit").heightIn(min = 56.dp)
                .background(C.Primary, panel).padding(horizontal = 8.dp, vertical = 6.dp),
                Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                Glyph(OutletGlyph.Plus, 20, C.Surface)
                Copy("Tambahkan ke daftar hari ini", 15, 22, color = C.Surface, centered = true)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun EmptyOutletPreview() = OdoocaTheme { OutletExtraCallExample(OutletBoard.Empty, OutletSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun ExtraCallPreview() = OdoocaTheme { OutletExtraCallExample(OutletBoard.Extra, OutletSample.A) }
