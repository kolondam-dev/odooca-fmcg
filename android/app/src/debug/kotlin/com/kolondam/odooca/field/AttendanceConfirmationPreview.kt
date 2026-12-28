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
@Composable
private fun Copy(value: String, size: Int, line: Int, weight: Int = 600, color: Color = C.Ink,
                 modifier: Modifier = Modifier, centered: Boolean = false) {
    Text(value, modifier, color = color, style = style(size, line, weight),
        textAlign = if (centered) TextAlign.Center else TextAlign.Start)
}
private enum class ConfirmationGlyph(val side: Int, val tint: Color) {
    Back(24, C.Ink), Info(24, C.Ink), Camera(20, C.Surface),
    Pin(20, C.Neutral), Check(20, C.Surface), Clock(20, C.Neutral), Next(20, C.Mute)
}

@Composable
private fun ConfirmationIcon(icon: ConfirmationGlyph, ink: Color = icon.tint) {
    Canvas(Modifier.size(icon.side.dp)) {
        scale(if (icon == ConfirmationGlyph.Camera) density * 20f / 28f else density, pivot = Offset.Zero) {
            val pen = Stroke(if (icon == ConfirmationGlyph.Camera) 2.8f else 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()

            when (icon) {
                ConfirmationGlyph.Check -> { p.moveTo(3.3f,10f); p.lineTo(8.3f,15f); p.lineTo(16.7f,6.7f) }
                ConfirmationGlyph.Clock -> {
                    drawCircle(ink,8.33f,Offset(10f,10f),style = pen)
                    p.moveTo(10f,5f); p.lineTo(10f,10f); p.lineTo(13.3f,11.7f)
                }
                ConfirmationGlyph.Next -> { p.moveTo(7.5f,5f); p.lineTo(12.5f,10f); p.lineTo(7.5f,15f) }
                ConfirmationGlyph.Back -> { p.moveTo(15f, 18f); p.lineTo(9f, 12f); p.lineTo(15f, 6f) }
                ConfirmationGlyph.Info -> {
                    drawCircle(ink, 10f, Offset(12f, 12f), style = pen)
                    drawCircle(ink, 1f, Offset(12f, 8f))
                    p.moveTo(12f, 12f)
                    p.lineTo(12f, 16f)
                }
                ConfirmationGlyph.Pin -> {
                    drawCircle(ink, 2.5f, Offset(10f, 8.333f), style = pen)
                    p.moveTo(16.667f, 8.333f)
                    p.cubicTo(16.667f, 13.333f, 10f, 18.333f, 10f, 18.333f)
                    p.cubicTo(10f, 18.333f, 3.333f, 13.333f, 3.333f, 8.333f)
                    p.cubicTo(3.333f, 4.651f, 6.318f, 1.667f, 10f, 1.667f)
                    p.cubicTo(13.682f, 1.667f, 16.667f, 4.651f, 16.667f, 8.333f)
                }
                ConfirmationGlyph.Camera -> {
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
private fun ConfirmationMap(sample: ConfirmationDemo) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp).testTag("map").clip(panel)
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
                val ring = C.Primary
                val center = Offset(179f, 100f)
                drawCircle(ring.copy(alpha = .14f), 75f, center)
                drawCircle(ring, 75f, center, style = Stroke(2f,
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
                drawCircle(C.Surface, 5f, Offset(center.x, 79f))
            }
        }
        val ink = Color(0xFF5F6368)
        Text(sample.street, Modifier.offset(maxWidth * (12f / 358f), 82.dp), color = ink, style = style(10, 12, 500))
        Text("Demo", Modifier.offset(maxWidth * (126f / 358f), 22.dp), color = ink, style = style(10, 12, 500))
    }
}


internal enum class ConfirmationDemo(val street: String, val address: String) {
    A("Jl. Uji", "Jl. Simulasi Utama Blok A"),
    B("Jl. Tes", "Kantor Cabang Contoh Timur, Kompleks Perkantoran Simulasi Blok B")
}
internal enum class ConfirmationScene { Selfie, Return }
internal enum class ConfirmationEvent { Preview09, Preview21 }

@Composable
private fun ConfirmationButton(label: String, tag: String, check: Boolean = false,
                               onClick: () -> Unit) {
    val secondary = tag == "retake"
    val ink = if (secondary) C.Primary else C.Surface
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag)
        .background(if (secondary) C.Surface else C.Primary, panel)
        .then(if (secondary) Modifier.border(1.dp, C.Border, panel) else Modifier)
        .clickable(role = Role.Button, onClick = onClick).padding(8.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        ConfirmationIcon(if (check) ConfirmationGlyph.Check else ConfirmationGlyph.Camera, ink)
        Copy(label, 15, 22, color = ink, centered = true)
    }
}

@Composable
private fun SummaryLine(location: Boolean, address: String, large: Boolean) {
    val badge = @Composable {
        Copy(if (location) "Di dalam area" else "Selesai", 12, if (location) 15 else 16,
            color = if (location) C.Warn else C.Ok,
            modifier = Modifier.background(if (location) C.WarnBg else C.OkBg, round)
                .padding(horizontal = 10.dp, vertical = 4.dp))
    }
    Row(Modifier.fillMaxWidth().testTag(if (location) "place" else "time"),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(C.NeutralBg, RoundedCornerShape(10.dp)), Alignment.Center) {
            ConfirmationIcon(if (location) ConfirmationGlyph.Pin else ConfirmationGlyph.Clock)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(if (location && !large) 1.dp else 2.dp)) {
            Copy(if (location) "Lokasi" else "Waktu", 15, 18)
            Copy(if (location) address else "05/11/2026 08:02:14", 13, 16, 400, C.Mute)
            if (large) badge()
        }
        if (!large) badge()
        if (location) ConfirmationIcon(ConfirmationGlyph.Next)
    }
}

@Composable
private fun SelfieBody(sample: ConfirmationDemo, large: Boolean, emit: (ConfirmationEvent) -> Unit) {
    Column(Modifier.fillMaxWidth().height(260.dp).testTag("selfie").background(C.Nav, RoundedCornerShape(20.dp)),
        Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Canvas(Modifier.size(56.dp).testTag("avatar")) {
            scale(density, pivot = Offset.Zero) {
                val pen = Stroke(2f, cap = StrokeCap.Round)
                drawCircle(C.NavFg, 23.33f, Offset(28f,28f), style = pen)
                drawCircle(C.NavFg, 7f, Offset(28f,23.33f), style = pen)
                drawPath(Path().apply {
                    moveTo(14.5f,43.5f)
                    cubicTo(21f,34f,35f,34f,41.5f,43.5f)
                }, C.NavFg, style = pen)
            }
        }
        Copy("Selfie tersimpan", 14, 17, color = C.Surface)
    }
    Column(Modifier.fillMaxWidth().testTag("meta").background(C.Surface,panel)
        .border(1.dp,C.Line,panel).padding(16.dp), Arrangement.spacedBy(12.dp)) {
        SummaryLine(true,sample.address,large)
        SummaryLine(false,sample.address,large)
    }
    ConfirmationButton("Ulangi foto","retake") { emit(ConfirmationEvent.Preview09) }
}

@Composable
private fun ReturnBody(sample: ConfirmationDemo, large: Boolean) {
    ConfirmationMap(sample)
    Copy("Di dalam area · 9 m dari titik absen", 12, 16, color = C.Ok,
        modifier = Modifier.testTag("status").background(C.OkBg,round)
            .padding(horizontal = 10.dp,vertical = 4.dp))
    Column(Modifier.fillMaxWidth().testTag("summary").background(C.Surface,panel)
        .border(1.dp,C.Line,panel).padding(16.dp), Arrangement.spacedBy(8.dp)) {
        Copy("Ringkasan hari ini", 16, 20, 700)
        listOf("Masuk" to "08.02 WITA", "Outlet selesai" to "3 dari 3", "Order terkirim" to "2")
            .forEachIndexed { i, (label,value) ->
                val row = Modifier.fillMaxWidth().heightIn(min = 24.dp).testTag("row$i")
                if (large) Column(row) {
                    Copy(label,14,20,400,C.Mute)
                    Copy(value,14,20,modifier = Modifier.align(Alignment.End))
                } else Row(row, Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Copy(label,14,20,400,C.Mute)
                    Copy(value,14,20)
                }
            }
    }
    Copy("1 item masih menunggu kirim. Absen pulang tetap bisa; item dikirim saat online.",13,18,
        color = C.Warn, modifier = Modifier.fillMaxWidth().testTag("banner")
            .background(C.WarnBg,RoundedCornerShape(12.dp)).padding(start=16.dp,end=32.dp,top=12.dp,bottom=12.dp))
}

@Composable
internal fun AttendanceConfirmationExample(board: ConfirmationScene, sample: ConfirmationDemo,
    emit: (ConfirmationEvent) -> Unit = {}) = androidx.compose.runtime.key(board,sample) {
    val selfie = board == ConfirmationScene.Selfie
    val large = LocalDensity.current.fontScale > 1.3f
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().testTag("header").background(C.Surface).border(1.dp,C.Line)
            .padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.testTag("back")) { ConfirmationIcon(ConfirmationGlyph.Back) }
            Copy(if (selfie) "Absen masuk" else "Absen pulang",18,24,700,
                modifier = Modifier.weight(1f).padding(vertical = 16.dp))
            Box(Modifier.testTag("info")) { ConfirmationIcon(ConfirmationGlyph.Info) }
        }
        Column(Modifier.weight(1f).fillMaxWidth().testTag("body").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp,vertical = 12.dp),Arrangement.spacedBy(12.dp)) {
            if (selfie) SelfieBody(sample,large,emit) else ReturnBody(sample,large)
        }
        Box(Modifier.fillMaxWidth().testTag("footer").background(C.Surface).border(1.dp,C.Line)
            .padding(start = 16.dp,end = 16.dp,top = 12.dp,bottom = 20.dp)) {
            ConfirmationButton(if (selfie) "Absen masuk" else "Ambil selfie pulang","primary",selfie) {
                emit(if (selfie) ConfirmationEvent.Preview21 else ConfirmationEvent.Preview09)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun SelfieConfirmationPreview() = OdoocaTheme {
    AttendanceConfirmationExample(ConfirmationScene.Selfie, ConfirmationDemo.A)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun ReturnConfirmationPreview() = OdoocaTheme {
    AttendanceConfirmationExample(ConfirmationScene.Return, ConfirmationDemo.A)
}
