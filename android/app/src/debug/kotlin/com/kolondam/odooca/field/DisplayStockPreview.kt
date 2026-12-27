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

@Preview(widthDp = 390, heightDp = 844, name = "34 · Simulasi")
@Composable
internal fun DisplayStockPreview() = OdoocaTheme { DisplayStockExample() }

internal enum class DisplaySample { A, B }
internal enum class DisplayMarker { Continue35 }

private val displayShape = RoundedCornerShape(14.dp)
private enum class DisplayIcon(val side: Int, val tint: Color) {
    Back(24, C.Ink), Finish(20, C.Surface), Camera(28, C.Primary)
}

@Composable
private fun DisplayGlyph(icon: DisplayIcon) {
    Canvas(Modifier.size(icon.side.dp)) {
        scale(density, pivot = Offset.Zero) {
            val pen = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            val ink = icon.tint
            when (icon) {
                DisplayIcon.Back -> { p.moveTo(15f, 18f); p.lineTo(9f, 12f); p.lineTo(15f, 6f) }
                DisplayIcon.Finish -> { p.moveTo(16.667f, 5f); p.lineTo(7.5f, 14.167f); p.lineTo(3.333f, 10f) }
                DisplayIcon.Camera -> {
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

private fun Modifier.displayPanel(tag: String) = fillMaxWidth().testTag(tag)
    .background(C.Surface, displayShape).border(1.dp, C.Line, displayShape).padding(16.dp)

@Composable
private fun StoreCount(tag: String, name: String, system: String, physical: List<Pair<String, Int>>) {
    // Inter occupies 19px at mdpi. Keep the input row 26dp below the heading origin.
    Column(Modifier.heightIn(min = 121.dp).displayPanel(tag), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        @Composable fun Name(modifier: Modifier) {
            Text(name, modifier, style = style(15, 18, 700), color = C.Ink)
        }
        @Composable fun SystemValue() {
            Text(system, Modifier.testTag("$tag-system"), style = style(13, 16, 400), color = C.Mute)
        }
        if (LocalDensity.current.fontScale > 1.3f) {
            Name(Modifier)
            SystemValue()
        } else {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Name(Modifier.weight(1f))
                SystemValue()
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            physical.forEach { (unit, count) ->
                Column(Modifier.weight(1f).testTag("$tag-$unit").semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(unit, style = style(12, 15, 400), color = C.Mute)
                    Box(Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        .border(1.dp, C.Border, RoundedCornerShape(10.dp)), Alignment.Center) {
                        Text(count.toString(), style = style(15, 18, 600), color = C.Ink)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DisplayStockExample(
    sample: DisplaySample = DisplaySample.A,
    marker: (DisplayMarker) -> Unit = {},
) {
    val source = sample == DisplaySample.A
    Box(Modifier.fillMaxSize().background(C.Bg), contentAlignment = Alignment.TopEnd) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().testTag("header34").background(C.Surface).border(1.dp, C.Line)
                .padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                DisplayGlyph(DisplayIcon.Back)
                Text("Display & stok toko", style = style(18, 24, 700), color = C.Ink)
            }
            Column(Modifier.fillMaxWidth().weight(1f).testTag("body34").verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.fillMaxWidth().heightIn(min = 128.dp).testTag("photo34").drawBehind {
                    val one = 1.dp.toPx()
                    val dash = 12.dp.toPx()
                    drawRoundRect(C.Border, Offset(one, one), Size(size.width - 2 * one, size.height - 2 * one),
                        CornerRadius(13.dp.toPx()), style = Stroke(2 * one,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
                }, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    DisplayGlyph(DisplayIcon.Camera)
                    Spacer(Modifier.height(8.dp))
                    Text("Foto display toko", style = style(14, 20, 600), color = C.Primary, textAlign = TextAlign.Center)
                }
                Box(Modifier.displayPanel("info34")) {
                    Text("Daftar SKU dari riwayat order toko ini. Data mengikuti sinkronisasi terakhir. Periksa kembali stok aktual di toko.",
                        color = C.Mute, style = style(13, 16, 400))
                }
                Text("Stok aktual di toko", Modifier.testTag("title34"), color = C.Mute, style = style(14, 17, 600))
                StoreCount("roma34", "Roma Kelapa 300g", if (source) "84 krt" else "0 krt",
                    listOf("Karton" to 2, "Pcs" to 12))
                StoreCount("benn34", "Benn-Beng Reguler 20g", if (source) "41 krt · 6 pak" else "—",
                    listOf("Karton" to 1, "Pak" to 3, "Pcs" to 0))
                StoreCount("tora34", "Torabikka Duo 25g", "66 krt",
                    listOf("Karton" to 0, "Pak" to 5, "Pcs" to 4))
            }
            Box(Modifier.fillMaxWidth().testTag("bar34").background(C.Surface).border(1.dp, C.Line)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("save34")
                    .background(C.Primary, displayShape).clickable(role = Role.Button) { marker(DisplayMarker.Continue35) }
                    .padding(12.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    DisplayGlyph(DisplayIcon.Finish)
                    Text("Simpan display & stok", color = C.Surface, style = style(15, 22, 600), textAlign = TextAlign.Center)
                }
            }
        }
    }
}
