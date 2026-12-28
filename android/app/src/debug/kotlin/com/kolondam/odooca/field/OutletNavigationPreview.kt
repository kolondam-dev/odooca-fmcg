package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
private enum class RouteGlyph { Home, Store, User, Grid, Search, Plus, Back, Clock, Pin, Direction }

@Composable
private fun Glyph(kind: RouteGlyph, dpSize: Int, color: Color) {
    Canvas(Modifier.size(dpSize.dp)) {
        val factor = size.width / 24f
        scale(factor, pivot = Offset.Zero) {
            val pen = Stroke(2.dp.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            with(p) {
                when (kind) {
                    RouteGlyph.Plus -> {
                        moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f)
                    }
                    RouteGlyph.Direction -> {
                        moveTo(3f, 12f); lineTo(22f, 3f); lineTo(13f, 22f)
                        lineTo(11f, 14f); close()
                    }
                    RouteGlyph.Search -> {
                        drawCircle(color, 7f, Offset(11f, 11f), style = pen)
                        moveTo(21f, 21f); lineTo(16.7f, 16.7f)
                    }
                    RouteGlyph.Back -> { moveTo(15f, 18f); lineTo(9f, 12f); lineTo(15f, 6f) }
                    RouteGlyph.Clock -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        moveTo(12f, 6f); lineTo(12f, 12f); lineTo(16f, 14f)
                    }
                    RouteGlyph.Home -> {
                        moveTo(3f, 10f); lineTo(12f, 3.5f); lineTo(21f, 10f); lineTo(21f, 20.5f)
                        cubicTo(21f, 21.052f, 20.552f, 21.5f, 20f, 21.5f); lineTo(4f, 21.5f)
                        cubicTo(3.448f, 21.5f, 3f, 21.052f, 3f, 20.5f); lineTo(3f, 10f)
                        moveTo(9f, 21.5f); lineTo(9f, 13.5f); lineTo(15f, 13.5f); lineTo(15f, 21.5f)
                    }
                    RouteGlyph.User -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        drawCircle(color, 3f, Offset(12f, 10f), style = pen)
                        moveTo(6.2f, 18.6f)
                        cubicTo(7.5f, 16.674f, 9.675f, 15.52f, 12f, 15.52f)
                        cubicTo(14.325f, 15.52f, 16.5f, 16.674f, 17.8f, 18.6f)
                    }
                    RouteGlyph.Grid -> for (x in listOf(3f, 14f)) for (y in listOf(3.5f, 14.5f)) {
                        drawRoundRect(color, Offset(x, y), Size(7f, 7f), CornerRadius(1f), style = pen)
                    }
                    RouteGlyph.Store -> {
                        moveTo(3f, 9f); lineTo(4.5f, 4f); lineTo(19.5f, 4f); lineTo(21f, 9f)
                        moveTo(3f, 9f); lineTo(3f, 20f); lineTo(21f, 20f); lineTo(21f, 9f)
                        moveTo(3f, 9f)
                        for (x in listOf(3f, 9f, 15f)) {
                            cubicTo(x, 10.657f, x + 1.343f, 12f, x + 3f, 12f)
                            cubicTo(x + 4.657f, 12f, x + 6f, 10.657f, x + 6f, 9f)
                        }
                        moveTo(9f, 20f); lineTo(9f, 14f); lineTo(15f, 14f); lineTo(15f, 20f)
                    }
                    RouteGlyph.Pin -> {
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
private fun RouteHeader(offline: Boolean, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().testTag("heading").background(C.Surface).border(1.dp, C.Line)
        .heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        if (offline) {
            Copy("Outlet", 18, 24, 700, modifier = Modifier.weight(1f))
            Box(Modifier.testTag("find")) { Glyph(RouteGlyph.Search, 24, C.Ink) }
            Spacer(Modifier.width(12.dp))
            Row(Modifier.testTag("shortcut").width(if (LocalDensity.current.fontScale > 1.1f) 146.dp else 115.dp)
                .heightIn(min = 40.dp).border(1.dp, C.Border, tile).padding(vertical = 4.dp),
                Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                Glyph(RouteGlyph.Plus, 18, C.Primary)
                Copy("Extra call", 14, 20, color = C.Primary, centered = true)
            }
        } else {
            Box(Modifier.offset(x = (-12).dp).size(48.dp).testTag("back").clickable(onClick = back)
                .semantics { contentDescription = "Kembali" }, Alignment.Center) {
                Glyph(RouteGlyph.Back, 24, C.Ink)
            }
            Copy("Navigasi", 18, 24, 700, modifier = Modifier.offset(x = (-12).dp))
        }
    }
}

@Composable
private fun OfflineTabs() {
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
private fun SalesNav() {
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("nav").background(C.Nav)) {
        val cellWidth = (maxWidth.value / 4).toInt().dp
        Row(Modifier.height(IntrinsicSize.Min)) {
            listOf("Beranda", "Sales", "HRIS", "Lainnya").forEachIndexed { i, label ->
                val active = i == 1
                Column(Modifier.width(cellWidth).heightIn(min = 64.dp).fillMaxHeight().semantics { selected = active }
                    .background(if (active) C.Surface else C.Nav),
                    Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    Glyph(listOf(RouteGlyph.Home, RouteGlyph.Store, RouteGlyph.User, RouteGlyph.Grid)[i],
                        24, if (active) C.Ink else C.NavFg)
                    Copy(label, 12, 15, color = if (active) C.Nav else C.NavFg, centered = true)
                }
            }
        }
    }
}

// Local illustration in a 358 x 300 drawing space. No location provider or map service.
@Composable
private fun RouteMap() {
    BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp).testTag("map").clip(panel)
        .background(Color(0xFFF2EFE9)).semantics(mergeDescendants = true) {
            contentDescription = "Ilustrasi posisi toko dan pengunjung"
        }) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / 358f, size.height / 300f, Offset.Zero) {
                drawRoundRect(Color(0xFFCBE6C1), Offset(228f, 18f), Size(112f, 90f), CornerRadius(8f))
                fun tree(x: Float, y: Float, width: Float) =
                    drawOval(Color(0xFFB5D9A8), Offset(x, y), Size(width, width * 1.5f))
                tree(245f, 43.5f, 10f)
                tree(270f, 63f, 12f)
                tree(305f, 37.5f, 10f)
                tree(296f, 78f, 8f)
                drawPath(Path().apply {
                    moveTo(0f, 222f)
                    cubicTo(36f, 207f, 64f, 252f, 118f, 237f)
                    lineTo(118f, 300f)
                    lineTo(0f, 300f)
                    close()
                }, Color(0xFFAADAFF))
                fun block(x: Float, y: Float, w: Float, h: Float) =
                    drawRoundRect(Color(0xFFE8E4DB), Offset(x, y), Size(w, h), CornerRadius(3f))
                block(14f, 78f, 82f, 45f)
                block(124f, 78f, 74f, 45f)
                block(124f, 168f, 74f, 39f)
                block(228f, 168f, 104f, 45f)
                block(224f, 225f, 60f, 57f)
                block(296f, 228f, 48f, 54f)
                block(14f, 12f, 84f, 39f)
                block(124f, 12f, 74f, 39f)
                for (edge in listOf(true, false)) {
                    val street = if (edge) Color(0xFFD9D5CC) else C.Surface
                    val width = if (edge) 10f else 8f
                    drawLine(street, Offset(0f, 60f), Offset(358f, 60f), width)
                    for (x in listOf(110f, 212f)) drawLine(street, Offset(x, 0f), Offset(x, 300f), width)
                    drawLine(if (edge) Color(0xFFE6C25A) else Color(0xFFFCE9A8),
                        Offset(0f, 150f), Offset(358f, 150f), if (edge) 15f else 12f)
                    drawLine(street, Offset(0f, 276f), Offset(358f, 105f), width, StrokeCap.Round)
                }
                val center = Offset(179f, 100f)
                drawCircle(C.Primary.copy(alpha = .14f), 75f, center)
                drawCircle(C.Primary, 75f, center, style = Stroke(2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))))
                val user = Offset(196f, 114f)
                val blue = Color(0xFF4285F4)
                drawCircle(blue.copy(alpha = .2f), 18f, user)
                drawCircle(blue, 8f, user)
                drawCircle(C.Surface, 8f, user, style = Stroke(3f))
                drawPath(Path().apply {
                    moveTo(179f, 66f)
                    cubicTo(171.8f, 66f, 166f, 71.8f, 166f, 79f)
                    cubicTo(166f, 88.6f, 179f, 100f, 179f, 100f)
                    cubicTo(179f, 100f, 192f, 88.6f, 192f, 79f)
                    cubicTo(192f, 71.8f, 186.2f, 66f, 179f, 66f)
                    close()
                }, Color(0xFFEA4335))
                drawCircle(C.Surface, 5f, Offset(179f, 79f))
            }
        }
        val ink = Color(0xFF5F6368)
        Text("Jl. Uji", Modifier.offset(maxWidth * (12f / 358f), 82.dp), color = ink, style = style(10, 12, 500))
        Text("Demo", Modifier.offset(maxWidth * (126f / 358f), 22.dp), color = ink, style = style(10, 12, 500))
    }
}

internal enum class RouteBoard { Offline, Navigation }
internal enum class RouteMarker { BackToOutlet }
internal enum class RouteSample(val names: List<String>, val addresses: List<String>) {
    A(listOf("Toko Sembako Contoh Utama", "Toko Melati Demo Raya", "Grosir Cahaya Contoh Baru"),
        listOf("Jl. Uji / Taman Demo No. 2", "Jl. Uji / Taman Demo No. 8", "Jl. Uji / Taman Demo No. 6")),
    B(listOf("Toko Simulasi Grosir Keluarga Sejahtera", "Toko Simulasi Mandiri Cabang Timur",
        "Grosir Simulasi Pasar Induk Barat"),
        listOf("Jl. Uji, Kompleks Perdagangan Demo Blok A Nomor 102",
            "Jl. Uji, Kompleks Perdagangan Demo Blok B Nomor 108, Gedung Timur",
            "Jl. Uji, Kompleks Perdagangan Demo Blok C Nomor 106"));

    val destination get() = names[1]
    val address get() = addresses[1]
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
private fun MetaEntry(icon: RouteGlyph, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, 16, C.Neutral)
        Copy(value, 14, 20, 400)
    }
}

@Composable
private fun OfflineRow(sample: RouteSample, i: Int) {
    val large = LocalDensity.current.fontScale > 1.1f
    val edge = if (i == 1) Modifier.border(2.dp, C.Primary, panel) else Modifier.border(1.dp, C.Line, panel)
    Row(Modifier.fillMaxWidth().testTag("row$i").background(C.Surface, panel).then(edge).padding(16.dp),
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
                MetaEntry(RouteGlyph.Clock, time)
                MetaEntry(RouteGlyph.Pin, distance)
            }
        }
    }
}

@Composable
private fun DirectionLabel(arrived: Boolean) {
    val ink = if (arrived) C.Surface else C.Primary
    Row(Modifier.fillMaxWidth().testTag(if (arrived) "arrived" else "maps")
        .heightIn(min = 56.dp).background(if (arrived) C.Primary else C.Surface, panel)
        .then(if (arrived) Modifier else Modifier.border(1.dp, C.Border, panel))
        .padding(horizontal = 8.dp, vertical = 6.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Glyph(if (arrived) RouteGlyph.Pin else RouteGlyph.Direction, 20, ink)
        Copy(if (arrived) "Saya sudah tiba · Check-in" else "Buka di Google Maps",
            15, 22, color = ink, centered = true)
    }
}

@Composable
internal fun OutletNavigationExample(board: RouteBoard, sample: RouteSample, emit: (RouteMarker) -> Unit = {}) {
    val offline = board == RouteBoard.Offline
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        RouteHeader(offline) { emit(RouteMarker.BackToOutlet) }
        if (offline) Copy("Offline · 2 item menunggu kirim", 13, 18, 600, C.Warn,
            Modifier.widthIn(max = 358.dp).fillMaxWidth().testTag("banner").background(C.WarnBg)
                .padding(horizontal = 16.dp, vertical = 12.dp))
        Column(Modifier.weight(1f).fillMaxWidth().testTag("body").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
            if (offline) {
                OfflineTabs()
                repeat(3) { OfflineRow(sample, it) }
            } else {
                RouteMap()
                Column(Modifier.fillMaxWidth().testTag("info").background(C.Surface, panel)
                    .border(1.dp, C.Line, panel).padding(16.dp), Arrangement.spacedBy(6.dp)) {
                    Copy(sample.destination, 17, 21, 700)
                    Copy(sample.address, 14, 17, 400, C.Mute)
                    Copy("0,1 km (garis lurus)", 13, 16, 400, C.Mute)
                }
                DirectionLabel(false)
            }
        }
        if (offline) SalesNav() else Box(Modifier.fillMaxWidth().testTag("footer").background(C.Surface)
            .border(1.dp, C.Line).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp)) {
            DirectionLabel(true)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun OfflineOutletPreview() = OdoocaTheme { OutletNavigationExample(RouteBoard.Offline, RouteSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun NavigationOutletPreview() = OdoocaTheme { OutletNavigationExample(RouteBoard.Navigation, RouteSample.A) }
