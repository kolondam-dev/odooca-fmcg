package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

// Isolated illustration. The hidden previous glyph has no hit target.
internal enum class SavedMarker { Previous, Continue42 }

@Preview(widthDp = 390, heightDp = 844, name = "41 · Simulasi")
@Composable
internal fun OrderSavedPreview() = OdoocaTheme { SavedExample(PilotCart.A) }

private enum class Glyph { Check, CompletedCheck, Lock, User, Next }

@Composable
private fun Symbol(glyph: Glyph, side: Int) {
    Canvas(Modifier.size(side.dp)) {
        scale(density, pivot = Offset.Zero) {
            val stroke = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val path = Path()
            val color = when (glyph) {
                Glyph.Check -> {
                    path.moveTo(33.3333f, 10f)
                    path.lineTo(15f, 28.333f)
                    path.lineTo(6.6667f, 20f)
                    C.Ok
                }
                Glyph.CompletedCheck -> {
                    path.moveTo(20f, 6f)
                    path.lineTo(9f, 17f)
                    path.lineTo(4f, 12f)
                    C.Surface
                }
                Glyph.Lock -> {
                    drawRoundRect(C.Neutral, Offset(2f, 7.3333f), Size(12f, 7.3333f), CornerRadius(2f), style = stroke)
                    path.moveTo(4.6667f, 7.3333f)
                    path.lineTo(4.6667f, 4.6665f)
                    path.cubicTo(4.6667f, 2.8257f, 6.159f, 1.3335f, 8f, 1.3335f)
                    path.cubicTo(9.841f, 1.3335f, 11.3333f, 2.8257f, 11.3333f, 4.6665f)
                    path.lineTo(11.3333f, 7.3333f)
                    C.Neutral
                }
                Glyph.User -> {
                    drawCircle(C.Neutral, 8.3333f, Offset(10f, 10f), style = stroke)
                    drawCircle(C.Neutral, 2.5f, Offset(10f, 8.3333f), style = stroke)
                    path.moveTo(5.1666f, 15.5f)
                    path.cubicTo(6.2515f, 13.8945f, 8.0625f, 12.9326f, 10f, 12.9326f)
                    path.cubicTo(11.9375f, 12.9326f, 13.7485f, 13.8945f, 14.8334f, 15.5f)
                    C.Neutral
                }
                Glyph.Next -> {
                    path.moveTo(7.5f, 5f)
                    path.lineTo(12.5f, 10f)
                    path.lineTo(7.5f, 15f)
                    C.Mute
                }
            }
            drawPath(path, color, style = stroke)
        }
    }
}

private val rounded = RoundedCornerShape(14.dp)
private fun Modifier.panel(tag: String) = testTag(tag).fillMaxWidth()
    .background(C.Surface, rounded).border(1.dp, C.Line, rounded).padding(16.dp)

@Composable
private fun Stage(index: Int, title: String, detail: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val color = when (index) { 2 -> C.Primary; 3 -> C.NeutralBg; else -> C.Ok }
        Box(Modifier.defaultMinSize(28.dp, 28.dp).background(color, RoundedCornerShape(50)), Alignment.Center) {
            when (index) {
                2 -> Text("2", color = C.Surface, style = style(14, 20, 700))
                3 -> Symbol(Glyph.Lock, 16)
                else -> Symbol(Glyph.CompletedCheck, 24)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = if (index == 3) C.Mute else C.Ink, style = style(15, 22, 600))
            Text(detail, color = C.Mute, style = style(13, 18, 400))
        }
        if (index == 2) Text("Wajib", Modifier.background(C.WarnBg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp), color = C.Warn, style = style(12, 16, 600))
    }
}

@Composable
internal fun SavedExample(cart: PilotCart, marker: (SavedMarker) -> Unit = {}) {
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Text("Order tersimpan", Modifier.fillMaxWidth().testTag("header41").background(C.Surface)
            .border(1.dp, C.Line).padding(16.dp), style = style(18, 24, 700), color = C.Ink)
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body41").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.fillMaxWidth().testTag("hero41").padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(80.dp).background(C.OkBg, RoundedCornerShape(50)), Alignment.Center) {
                    Symbol(Glyph.Check, 40)
                }
                Spacer(Modifier.height(8.dp))
                Text("Order tersimpan", style = style(24, 32, 700), color = C.Ink, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text("${cart.total} · ${cart.rows.size} SKU · Pinaesaan Calaca", style = style(14, 20, 400),
                    color = C.Mute, textAlign = TextAlign.Center)
            }
            Column(Modifier.panel("stages41"), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Stage(0, "Tersimpan di perangkat", "09.31 WITA")
                Stage(1, "Terkirim ke server", "09.31 WITA")
                Stage(2, "Approval SPV", if (cart == PilotCart.A) "Tactical discount + limit kredit" else "Tactical discount")
                Stage(3, "Dikonfirmasi admin", "Setelah approval")
            }
            Row(Modifier.panel("follow41"), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(C.NeutralBg, RoundedCornerShape(10.dp)), Alignment.Center) {
                    Symbol(Glyph.User, 20)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Follow-up manual", color = C.Ink, style = style(15, 18, 600))
                    Text("Hubungi Demo Contoh (SPV)", color = C.Mute, style = style(13, 16, 400))
                }
                Symbol(Glyph.Next, 20)
            }
        }
        Column(Modifier.testTag("bar41").fillMaxWidth().background(C.Surface).border(1.dp, C.Line)
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).background(C.Primary, rounded)
                .testTag("continue41").clickable(role = Role.Button) { marker(SavedMarker.Continue42) }
                .padding(12.dp), Alignment.Center) {
                Text("Lanjut ke selesai kunjungan", color = C.Surface, style = style(15, 22, 600), textAlign = TextAlign.Center)
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).border(1.dp, C.Border, rounded)
                .testTag("view41").padding(12.dp), Alignment.Center) {
                Text("Lihat order", color = C.Primary, style = style(15, 22, 600))
            }
        }
    }
}
