package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

private val round = RoundedCornerShape(50)
private val panel = RoundedCornerShape(14.dp)
private enum class AreaArt { Home, Store, User, Grid, Lock, Refresh }

@Composable
private fun Glyph(kind: AreaArt, dpSize: Int, color: Color) {
    Canvas(Modifier.size(dpSize.dp)) {
        val factor = size.width / 24f
        scale(factor, pivot = Offset.Zero) {
            val pen = Stroke(2.dp.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            with(p) {
                when (kind) {
                    AreaArt.Lock -> {
                        addRoundRect(RoundRect(Rect(3f, 11f, 21f, 22f), CornerRadius(3f)))
                        moveTo(7f, 11f); lineTo(7f, 7f)
                        cubicTo(7f, .33f, 17f, .33f, 17f, 7f); lineTo(17f, 11f)
                    }
                    AreaArt.Refresh -> {
                        moveTo(3f, 12f); cubicTo(3f, 4f, 12f, 0f, 18.7f, 5.7f)
                        lineTo(21f, 8f); moveTo(21f, 3f); lineTo(21f, 8f); lineTo(16f, 8f)
                        moveTo(21f, 12f); cubicTo(21f, 20f, 12f, 24f, 5.3f, 18.3f)
                        lineTo(3f, 16f); moveTo(3f, 21f); lineTo(3f, 16f); lineTo(8f, 16f)
                    }
                    AreaArt.Home -> {
                        moveTo(3f, 10f); lineTo(12f, 3.5f); lineTo(21f, 10f); lineTo(21f, 20.5f)
                        cubicTo(21f, 21.052f, 20.552f, 21.5f, 20f, 21.5f); lineTo(4f, 21.5f)
                        cubicTo(3.448f, 21.5f, 3f, 21.052f, 3f, 20.5f); lineTo(3f, 10f)
                        moveTo(9f, 21.5f); lineTo(9f, 13.5f); lineTo(15f, 13.5f); lineTo(15f, 21.5f)
                    }
                    AreaArt.User -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        drawCircle(color, 3f, Offset(12f, 10f), style = pen)
                        moveTo(6.2f, 18.6f)
                        cubicTo(7.5f, 16.674f, 9.675f, 15.52f, 12f, 15.52f)
                        cubicTo(14.325f, 15.52f, 16.5f, 16.674f, 17.8f, 18.6f)
                    }
                    AreaArt.Grid -> for (x in listOf(3f, 14f)) for (y in listOf(3.5f, 14.5f)) {
                        drawRoundRect(color, Offset(x, y), Size(7f, 7f), CornerRadius(1f), style = pen)
                    }
                    AreaArt.Store -> {
                        moveTo(3f, 9f); lineTo(4.5f, 4f); lineTo(19.5f, 4f); lineTo(21f, 9f)
                        moveTo(3f, 9f); lineTo(3f, 20f); lineTo(21f, 20f); lineTo(21f, 9f)
                        moveTo(3f, 9f)
                        for (x in listOf(3f, 9f, 15f)) {
                            cubicTo(x, 10.657f, x + 1.343f, 12f, x + 3f, 12f)
                            cubicTo(x + 4.657f, 12f, x + 6f, 10.657f, x + 6f, 9f)
                        }
                        moveTo(9f, 20f); lineTo(9f, 14f); lineTo(15f, 14f); lineTo(15f, 20f)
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

internal enum class AreaBoard { Home, Inside, Outside }
internal enum class AreaMarker { PreviewArea04, PreviewRules07, PreviewHome03 }
internal enum class AreaSample(val agent: String, val office: String, val street: String) {
    A("Agen A", "Kantor Demo Utama (alamat dari GPS)", "Jl. Uji"),
    B("Agen Demo Timur", "Kantor Cabang Simulasi Timur, Kompleks Perkantoran Demo Blok B", "Jl. Tes")
}

@Composable
private fun Greeting(sample: AreaSample) {
    val person = sample.agent
    Row(Modifier.fillMaxWidth().testTag("header").background(C.Surface).border(1.dp, C.Line)
        .padding(16.dp, 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Copy("Kamis, 5 November", 12, 16, 400, C.Mute)
            Copy("Selamat pagi, $person", 18, 24, 700)
        }
        Spacer(Modifier.size(10.dp).background(C.Online, round))
        Box(Modifier.size(40.dp), Alignment.Center) {
            Glyph(AreaArt.Refresh, 24, C.Ink)
            Copy("1", 12, 16, 700, C.Surface, Modifier.align(Alignment.TopEnd).offset(y = if (LocalDensity.current.fontScale > 1.2f) (-14).dp else 2.dp)
                .background(C.Badge, round).widthIn(min = 18.dp).padding(2.dp, 1.dp), true)
        }
        Box(Modifier.size(if (LocalDensity.current.fontScale > 1.2f) 44.dp else 40.dp).background(C.InfoBg, round), Alignment.Center) {
            Copy("A", 17, 24, 700, C.Primary)
        }
    }
}

@Composable
private fun BeforeAttendance(large: Boolean) {
    Column(Modifier.fillMaxWidth().testTag("work").heightIn(min = 221.dp)
        .background(C.Surface, panel).border(1.dp, C.Line, panel).padding(16.dp)) {
        Copy("Mulai hari kerja", 17, 21, 700)
        val notes = listOf("Selfie + lokasi di area kantor", "Outlet, produk, harga, tagihan", "Terbuka setelah sync selesai")
        listOf("Absen masuk", "Sinkron data harian", "Mulai kunjungan").forEachIndexed { i, title ->
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().testTag("step$i"), Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(if (large && i == 0) 44.dp else 28.dp)
                    .background(if (i == 0) C.Primary else C.NeutralBg, round), Alignment.Center) {
                    if (i == 0) Copy("1", 14, 20, 700, C.Surface)
                    else Glyph(AreaArt.Lock, 16, C.Neutral)
                }
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Copy(title, 15, 22, color = if (i == 0) C.Ink else C.Mute)
                    Copy(notes[i], 13, 18, 400, C.Mute)
                    if (i == 0 && large) RequiredBadge()
                }
                if (i == 0 && !large) RequiredBadge()
            }
        }
    }
    Row(Modifier.fillMaxWidth().testTag("stats").height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        listOf("Outlet hari ini", "Order", "Order terkonfirmasi").forEachIndexed { i, label ->
            Column(Modifier.weight(1f).heightIn(min = 108.dp).fillMaxHeight().background(C.Surface, panel)
                .border(1.dp, C.Line, panel).padding(start = if (large) 6.dp else 16.dp, top = 16.dp,
                    bottom = 16.dp, end = if (large || i == 2) 6.dp else 16.dp), Arrangement.spacedBy(4.dp)) {
                Copy("–", 24, 32, 700)
                Copy(label, 14, 20, 400, C.Mute)
            }
        }
    }
}

@Composable
private fun RequiredBadge() {
    Copy("Wajib", 12, 16, 600, C.Warn, Modifier.background(C.WarnBg, round).padding(10.dp, 4.dp))
}

@Composable
private fun AreaTabs() {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).testTag("nav").background(C.Nav)) {
        listOf("Beranda", "Sales", "HRIS", "Lainnya").forEachIndexed { i, label ->
            val fg = if (i == 0) C.Nav else C.NavFg
            Column(Modifier.weight(1f).testTag("tab$i").heightIn(min = 64.dp).fillMaxHeight()
                .semantics { selected = i == 0 }.background(if (i == 0) C.Surface else C.Nav),
                Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Glyph(listOf(AreaArt.Home, AreaArt.Store, AreaArt.User, AreaArt.Grid)[i], 24, fg)
                Copy(label, 12, 15, color = fg, centered = true)
            }
        }
    }
}

private enum class AreaGlyph(val side: Int, val tint: Color) {
    Back(24, C.Ink), Info(24, C.Ink), Camera(20, C.Surface),
    Pin(20, C.Primary)
}

@Composable
private fun AreaIcon(icon: AreaGlyph, ink: Color = icon.tint) {
    Canvas(Modifier.size(icon.side.dp)) {
        scale(if (icon == AreaGlyph.Camera) density * 20f / 28f else density, pivot = Offset.Zero) {
            val pen = Stroke(if (icon == AreaGlyph.Camera) 2.8f else 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()

            when (icon) {
                AreaGlyph.Back -> { p.moveTo(15f, 18f); p.lineTo(9f, 12f); p.lineTo(15f, 6f) }
                AreaGlyph.Info -> {
                    drawCircle(ink, 10f, Offset(12f, 12f), style = pen)
                    drawCircle(ink, 1f, Offset(12f, 8f))
                    p.moveTo(12f, 12f)
                    p.lineTo(12f, 16f)
                }
                AreaGlyph.Pin -> {
                    drawCircle(ink, 2.5f, Offset(10f, 8.333f), style = pen)
                    p.moveTo(16.667f, 8.333f)
                    p.cubicTo(16.667f, 13.333f, 10f, 18.333f, 10f, 18.333f)
                    p.cubicTo(10f, 18.333f, 3.333f, 13.333f, 3.333f, 8.333f)
                    p.cubicTo(3.333f, 4.651f, 6.318f, 1.667f, 10f, 1.667f)
                    p.cubicTo(13.682f, 1.667f, 16.667f, 4.651f, 16.667f, 8.333f)
                }
                AreaGlyph.Camera -> {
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

// Local illustration in a 358 x 300 drawing space. No location provider or map service.
@Composable
private fun AreaMap(outside: Boolean, sample: AreaSample) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(if (outside) 200.dp else 300.dp).testTag("map").clip(panel)
        .background(Color(0xFFF2EFE9)).semantics(mergeDescendants = true) {
            contentDescription = "Ilustrasi titik absen dan posisi contoh"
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
            }
            scale(size.width / 358f, 1f, Offset.Zero) {
                val ring = if (outside) C.Badge else C.Primary
                val center = Offset(if (outside) 115f else 179f, 100f)
                drawCircle(ring.copy(alpha = .14f), 75f, center)
                drawCircle(ring, 75f, center, style = Stroke(2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))))
                val user = if (outside) Offset(308f, 88f) else Offset(196f, 114f)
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
                    if (outside) translate(Offset(-64f, 0f))
                }, Color(0xFFEA4335))
                drawCircle(C.Surface, 5f, Offset(center.x, 79f))
            }
        }
        val ink = Color(0xFF5F6368)
        Text(sample.street, Modifier.offset(maxWidth * (12f / 358f), 82.dp), color = ink, style = style(10, 12, 500))
        Text("Demo", Modifier.offset(maxWidth * (126f / 358f), 22.dp), color = ink, style = style(10, 12, 500))
    }
}

@Composable
private fun AreaHeader(inside: Boolean, emit: (AreaMarker) -> Unit) {
    Row(Modifier.fillMaxWidth().testTag("header").background(C.Surface).border(1.dp, C.Line)
        .padding(start = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).testTag("back").then(if (inside) Modifier.clickable(role = Role.Button) {
            emit(AreaMarker.PreviewHome03)
        }.semantics { contentDescription = "Kembali" } else Modifier), Alignment.Center) {
            AreaIcon(AreaGlyph.Back)
        }
        Copy("Absen masuk", 18, 24, 700, modifier = Modifier.weight(1f).padding(vertical = 16.dp))
        Box(Modifier.testTag("info")) { AreaIcon(AreaGlyph.Info) }
    }
}

@Composable
private fun LocationSample(outside: Boolean, sample: AreaSample) {
    AreaMap(outside, sample)
    Copy(if (outside) "Di luar area · 340 m dari batas" else "Di dalam area · 12 m dari titik absen",
        12, 16, 600, if (outside) C.Warn else C.Ok, Modifier.testTag("status")
            .background(if (outside) C.WarnBg else C.OkBg, round).padding(10.dp, 4.dp))
    if (outside) {
        Column(Modifier.fillMaxWidth().testTag("notice").heightIn(min = 80.dp)
            .background(C.Surface, panel).border(1.dp, C.Line, panel).padding(16.dp), Arrangement.spacedBy(4.dp)) {
            Copy("Absen hanya bisa di dalam area kantor.", 15, 18, 700)
            Copy("Dekati titik absen, lalu perbarui lokasi.", 14, 17, 400, C.Mute)
        }
    }
    Column(Modifier.fillMaxWidth().testTag("address"), Arrangement.spacedBy(6.dp)) {
        Copy(if (outside) "Alamat (dari GPS)" else "Alamat (terisi otomatis dari lokasi)", 13, 18)
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("field")
            .background(C.Surface, RoundedCornerShape(10.dp)).border(1.dp, C.Border, RoundedCornerShape(10.dp))
            .padding(14.dp, 8.dp), Alignment.CenterStart) {
            Copy(if (outside) "Di luar area absen" else sample.office, 15, 22, 400)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AreaFooter(board: AreaBoard, emit: (AreaMarker) -> Unit) {
    val home = board == AreaBoard.Home
    val outside = board == AreaBoard.Outside
    Column(Modifier.fillMaxWidth().testTag("bar").background(C.Surface).border(1.dp, C.Line)
        .then(if (board == AreaBoard.Inside) Modifier.clickable { emit(AreaMarker.PreviewRules07) } else Modifier)
        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp), Arrangement.spacedBy(12.dp)) {
        if (outside) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("refresh")
                .background(C.Surface, panel).border(1.dp, C.Border, panel),
                Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                AreaIcon(AreaGlyph.Pin)
                Copy("Perbarui lokasi", 15, 22, color = C.Primary)
            }
        }
        val ink = if (outside) C.DisabledFg else C.Surface
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("cta")
            .background(if (outside) C.Disabled else C.Primary, panel)
            .then(when {
                home -> Modifier.clickable { emit(AreaMarker.PreviewArea04) }
                outside -> Modifier.semantics { disabled() }
                else -> Modifier
            }), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            AreaIcon(AreaGlyph.Camera, ink)
            Copy(if (home) "Absen masuk" else "Ambil selfie", 15, 22, color = ink)
        }
    }
}

@Composable
internal fun AttendanceAreaExample(board: AreaBoard, sample: AreaSample, emit: (AreaMarker) -> Unit = {}) {
    val home = board == AreaBoard.Home
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        if (home) Greeting(sample) else AreaHeader(board == AreaBoard.Inside, emit)
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp)) {
            if (home) BeforeAttendance(LocalDensity.current.fontScale > 1.2f)
            else LocationSample(board == AreaBoard.Outside, sample)
        }
        AreaFooter(board, emit)
        if (home) AreaTabs()
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun AttendanceHomePreview() = OdoocaTheme { AttendanceAreaExample(AreaBoard.Home, AreaSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun AttendanceInsidePreview() = OdoocaTheme { AttendanceAreaExample(AreaBoard.Inside, AreaSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun AttendanceOutsidePreview() = OdoocaTheme { AttendanceAreaExample(AreaBoard.Outside, AreaSample.A) }
