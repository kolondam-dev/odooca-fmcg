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

private val tile = RoundedCornerShape(10.dp)
private val panel = RoundedCornerShape(14.dp)
private enum class CanvasserGlyph { Home, Store, User, Grid, Search, Plus, Truck, Clock, Pin }

@Composable
private fun Glyph(kind: CanvasserGlyph, dpSize: Int, color: Color) {
    Canvas(Modifier.size(dpSize.dp)) {
        val factor = size.width / 24f
        scale(factor, pivot = Offset.Zero) {
            val pen = Stroke(2.dp.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            with(p) {
                when (kind) {
                    CanvasserGlyph.Plus -> {
                        moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f)
                    }
                    CanvasserGlyph.Truck -> {
                        addRect(Rect(2f, 6f, 14f, 16f))
                        moveTo(14f, 9f); lineTo(18f, 9f); lineTo(22f, 13f)
                        lineTo(22f, 16f); lineTo(14f, 16f)
                        for (x in listOf(7f, 17f)) drawCircle(color, 2f, Offset(x, 18f), style = pen)
                    }
                    CanvasserGlyph.Search -> {
                        drawCircle(color, 7f, Offset(11f, 11f), style = pen)
                        moveTo(21f, 21f); lineTo(16.7f, 16.7f)
                    }
                    CanvasserGlyph.Clock -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        moveTo(12f, 6f); lineTo(12f, 12f); lineTo(16f, 14f)
                    }
                    CanvasserGlyph.Home -> {
                        moveTo(3f, 10f); lineTo(12f, 3.5f); lineTo(21f, 10f); lineTo(21f, 20.5f)
                        cubicTo(21f, 21.052f, 20.552f, 21.5f, 20f, 21.5f); lineTo(4f, 21.5f)
                        cubicTo(3.448f, 21.5f, 3f, 21.052f, 3f, 20.5f); lineTo(3f, 10f)
                        moveTo(9f, 21.5f); lineTo(9f, 13.5f); lineTo(15f, 13.5f); lineTo(15f, 21.5f)
                    }
                    CanvasserGlyph.User -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        drawCircle(color, 3f, Offset(12f, 10f), style = pen)
                        moveTo(6.2f, 18.6f)
                        cubicTo(7.5f, 16.674f, 9.675f, 15.52f, 12f, 15.52f)
                        cubicTo(14.325f, 15.52f, 16.5f, 16.674f, 17.8f, 18.6f)
                    }
                    CanvasserGlyph.Grid -> for (x in listOf(3f, 14f)) for (y in listOf(3.5f, 14.5f)) {
                        drawRoundRect(color, Offset(x, y), Size(7f, 7f), CornerRadius(1f), style = pen)
                    }
                    CanvasserGlyph.Store -> {
                        moveTo(3f, 9f); lineTo(4.5f, 4f); lineTo(19.5f, 4f); lineTo(21f, 9f)
                        moveTo(3f, 9f); lineTo(3f, 20f); lineTo(21f, 20f); lineTo(21f, 9f)
                        moveTo(3f, 9f)
                        for (x in listOf(3f, 9f, 15f)) {
                            cubicTo(x, 10.657f, x + 1.343f, 12f, x + 3f, 12f)
                            cubicTo(x + 4.657f, 12f, x + 6f, 10.657f, x + 6f, 9f)
                        }
                        moveTo(9f, 20f); lineTo(9f, 14f); lineTo(15f, 14f); lineTo(15f, 20f)
                    }
                    CanvasserGlyph.Pin -> {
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
private fun OutletHeader() {
    Row(Modifier.fillMaxWidth().testTag("heading").background(C.Surface).border(1.dp, C.Line)
        .heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Copy("Outlet", 18, 24, 700, modifier = Modifier.weight(1f))
        Box(Modifier.testTag("find")) { Glyph(CanvasserGlyph.Search, 24, C.Ink) }
        Spacer(Modifier.width(12.dp))
        Row(Modifier.testTag("shortcut").width(if (LocalDensity.current.fontScale > 1.1f) 146.dp else 115.dp)
            .heightIn(min = 40.dp).border(1.dp, C.Border, tile).padding(vertical = 4.dp),
            Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            Glyph(CanvasserGlyph.Plus, 18, C.Primary)
            Copy("Extra call", 14, 20, color = C.Primary, centered = true)
        }
    }
}

@Composable
private fun OutletTabs() {
    Row(Modifier.fillMaxWidth().testTag("tabs").height(IntrinsicSize.Min).background(C.NeutralBg, panel)
        .padding(horizontal = 7.dp, vertical = 6.dp)) {
        listOf("Semua 3", "Belum 2").forEachIndexed { i, label ->
            Box(Modifier.weight(1f).heightIn(min = 44.dp).fillMaxHeight().semantics { selected = i == 0 }
                .then(if (i == 0) Modifier.dropShadow(tile, Shadow(2.dp, C.Ink.copy(alpha = .15f),
                    offset = DpOffset(0.dp, 1.dp))) else Modifier)
                .background(if (i == 0) C.Surface else Color.Transparent, tile), Alignment.Center) {
                Copy(label, 15, 22, color = if (i == 0) C.Ink else C.Mute, centered = true)
            }
        }
    }
}

@Composable
private fun SalesNav(home: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("nav").background(C.Nav)) {
        val cellWidth = (maxWidth.value / 5).toInt().dp
        Row(Modifier.height(IntrinsicSize.Min)) {
            listOf("Beranda", "Sales", "Delivery", "HRIS", "Lainnya").forEachIndexed { i, label ->
                val active = i == 1
                Column(Modifier.testTag("tab$i").width(cellWidth)
                    .then(if (i == 0) Modifier.clickable(onClick = home) else Modifier).heightIn(min = 64.dp).fillMaxHeight().semantics { selected = active }
                    .background(if (active) C.Surface else C.Nav),
                    Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    Glyph(listOf(CanvasserGlyph.Home, CanvasserGlyph.Store, CanvasserGlyph.Truck, CanvasserGlyph.User, CanvasserGlyph.Grid)[i],
                        24, if (active) C.Ink else C.NavFg)
                    Copy(label, 12, 15, color = if (active) C.Nav else C.NavFg, centered = true)
                }
            }
        }
    }
}


@Composable
private fun Status(index: Int) {
    val fg = listOf(C.Ok, C.Info, C.Neutral)[index]
    val bg = listOf(C.OkBg, C.InfoBg, C.NeutralBg)[index]
    Copy(listOf("Selesai", "Berikutnya", "Belum")[index], 12, 16, 600, fg,
        Modifier.testTag("state$index").background(bg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp))
}

@Composable
private fun MetaEntry(icon: CanvasserGlyph, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, 16, C.Neutral)
        Copy(value, 14, 20, 400)
    }
}

@Composable
private fun OutletRow(sample: RouteSample, i: Int, order: () -> Unit) {
    val large = LocalDensity.current.fontScale > 1.1f
    val edge = if (i == 1) Modifier.border(2.dp, C.Primary, panel) else Modifier.border(1.dp, C.Line, panel)
    Row(Modifier.fillMaxWidth().testTag("row$i").background(C.Surface, panel).then(edge)
        .then(if (i == 1) Modifier.clickable(onClick = order) else Modifier).padding(16.dp),
        Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(if (large) 48.dp else 36.dp).background(C.NeutralBg, RoundedCornerShape(50)),
            Alignment.Center) { Copy((i + 1).toString(), 15, 22, 700, C.Neutral) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            if (large) {
                Copy(sample.names[i], 17, 24, 700)
                Status(i)
            } else {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(8.dp)) {
                    Copy(sample.names[i], 17, 24, 700, modifier = Modifier.weight(1f))
                    Status(i)
                }
            }
            Copy(sample.addresses[i], 14, 20, 400, C.Mute)
            val time = listOf("08.20", "09.15", "10.30")[i]
            val distance = listOf("0,3 km", "0,1 km", "0,2 km")[i]
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetaEntry(CanvasserGlyph.Clock, time)
                MetaEntry(CanvasserGlyph.Pin, distance)
            }
        }
    }
}

internal enum class CanvasserMarker { PreviewCanvasserHome, PreviewUnnumberedOrder }

@Composable
internal fun CanvasserOutletExample(sample: RouteSample, emit: (CanvasserMarker) -> Unit = {}) {
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        OutletHeader()
        Column(Modifier.weight(1f).fillMaxWidth().testTag("body").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
            OutletTabs()
            repeat(3) { OutletRow(sample, it) { emit(CanvasserMarker.PreviewUnnumberedOrder) } }
        }
        SalesNav { emit(CanvasserMarker.PreviewCanvasserHome) }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun CanvasserOutletPreview() = OdoocaTheme { CanvasserOutletExample(RouteSample.A) }
