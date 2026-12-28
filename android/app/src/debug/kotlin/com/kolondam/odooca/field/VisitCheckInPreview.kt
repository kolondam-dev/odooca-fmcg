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
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

@Preview(widthDp = 390, heightDp = 844, name = "28 · Simulasi")
@Composable
internal fun VisitCheckInPreview() = OdoocaTheme { VisitCheckInExample(CheckInSample.A) }

internal enum class CheckInMarker { BackToNavigation27 }

internal enum class CheckInSample(val store: String, val address: String) {
    A("Toko Contoh Melati", "Jl. Contoh / Melati No. 8"),
    B("Toko Simulasi Keluarga Sejahtera",
        "Jl. Simulasi Perdagangan No. 108, Blok Melati, Kompleks Pasar Contoh, Gedung Timur")
}

private val checkInShape = RoundedCornerShape(14.dp)
private enum class CheckGlyph(val side: Int, val tint: Color) {
    Back(24, C.Ink), Info(24, C.Ink), Photo(28, C.Neutral), Camera(28, C.Primary),
    Done(14, C.Ok), Pin(20, C.Primary)
}

@Composable
private fun CheckIcon(icon: CheckGlyph) {
    Canvas(Modifier.size(icon.side.dp)) {
        scale(density, pivot = Offset.Zero) {
            val pen = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            val ink = icon.tint
            when (icon) {
                CheckGlyph.Back -> { p.moveTo(15f, 18f); p.lineTo(9f, 12f); p.lineTo(15f, 6f) }
                CheckGlyph.Info -> {
                    drawCircle(ink, 10f, Offset(12f, 12f), style = pen)
                    drawCircle(ink, 1f, Offset(12f, 8f))
                    p.moveTo(12f, 12f)
                    p.lineTo(12f, 16f)
                }
                CheckGlyph.Photo -> {
                    drawRoundRect(ink, Offset(3.5f, 3.5f), Size(21f, 21f), CornerRadius(2f), style = pen)
                    drawCircle(ink, 2.333f, Offset(10.5f, 10.5f), style = pen)
                    p.moveTo(24.5f, 17.5f)
                    p.lineTo(20.883f, 13.883f)
                    p.cubicTo(19.976f, 12.994f, 18.524f, 12.994f, 17.617f, 13.883f)
                    p.lineTo(7f, 24.5f)
                }
                CheckGlyph.Done -> {
                    p.moveTo(11.667f, 3.5f)
                    p.lineTo(5.25f, 9.917f)
                    p.lineTo(2.333f, 7f)
                }
                CheckGlyph.Pin -> {
                    drawCircle(ink, 2.5f, Offset(10f, 8.333f), style = pen)
                    p.moveTo(16.667f, 8.333f)
                    p.cubicTo(16.667f, 13.333f, 10f, 18.333f, 10f, 18.333f)
                    p.cubicTo(10f, 18.333f, 3.333f, 13.333f, 3.333f, 8.333f)
                    p.cubicTo(3.333f, 4.651f, 6.318f, 1.667f, 10f, 1.667f)
                    p.cubicTo(13.682f, 1.667f, 16.667f, 4.651f, 16.667f, 8.333f)
                }
                CheckGlyph.Camera -> {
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
private fun CheckInMap() {
    BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp).testTag("map28").clip(checkInShape)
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

@Composable
private fun PhotoExamples() {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        val slot = Modifier.weight(1f).heightIn(min = 128.dp).fillMaxHeight()
        val centered = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        Column(slot.testTag("location28").background(Color(0xFFC9D6EE), checkInShape)
            .semantics(mergeDescendants = true) { stateDescription = "Terisi" }.padding(4.dp),
            centered, Alignment.CenterHorizontally) {
            CheckIcon(CheckGlyph.Photo)
            Row(Modifier.background(C.OkBg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
                Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                CheckIcon(CheckGlyph.Done)
                Text("Foto lokasi toko", color = C.Ok, style = style(12, 16, 600), textAlign = TextAlign.Center)
            }
        }
        Column(slot.testTag("shop28").semantics(mergeDescendants = true) { stateDescription = "Kosong" }
            .drawBehind {
                val inset = 1.dp.toPx()
                drawRoundRect(C.Border, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
                    CornerRadius(13.dp.toPx()), style = Stroke(2 * inset,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12 * inset, 12 * inset))))
            }.padding(4.dp), centered, Alignment.CenterHorizontally) {
            CheckIcon(CheckGlyph.Camera)
            Text("Foto toko", color = C.Primary, style = style(14, 20, 600), textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun VisitCheckInExample(sample: CheckInSample, marker: (CheckInMarker) -> Unit = {}) {
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().testTag("header28").background(C.Surface).border(1.dp, C.Line)
            .padding(start = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).testTag("prev28").clickable(role = Role.Button) {
                marker(CheckInMarker.BackToNavigation27)
            }.semantics { contentDescription = "Kembali" }, Alignment.Center) { CheckIcon(CheckGlyph.Back) }
            Text("Check-in · ${sample.store}", Modifier.weight(1f).padding(vertical = 16.dp),
                style = style(18, 24, 700), color = C.Ink)
            Spacer(Modifier.width(12.dp))
            Box(Modifier.testTag("info28")) { CheckIcon(CheckGlyph.Info) }
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body28").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CheckInMap()
            Text("Di dalam area toko · 14 m", Modifier.testTag("status28").background(C.OkBg, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 4.dp), style = style(12, 16, 600), color = C.Ok)
            Column(Modifier.fillMaxWidth().testTag("address28"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Alamat (otomatis, geotag tersimpan)", style = style(13, 18, 600), color = C.Ink)
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("field28")
                    .background(C.Surface, RoundedCornerShape(10.dp)).border(1.dp, C.Border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp), Alignment.CenterStart) {
                    Text(sample.address, style = style(15, 22, 400), color = C.Ink)
                }
                Spacer(Modifier.height(16.dp))
            }
            PhotoExamples()
        }
        Column(Modifier.fillMaxWidth().testTag("bar28").background(C.Surface).border(1.dp, C.Line)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("check28").background(C.Disabled, checkInShape)
                .semantics(mergeDescendants = true) { disabled() }, Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                Alignment.CenterVertically) {
                CheckIcon(CheckGlyph.Pin)
                Text("Check-in", style = style(15, 22, 600), color = C.DisabledFg)
            }
            Text("Foto toko wajib sebelum check-in.", style = style(13, 16, 400), color = C.Mute,
                textAlign = TextAlign.Center)
        }
    }
}
