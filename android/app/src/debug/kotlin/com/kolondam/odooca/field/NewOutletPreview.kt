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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

internal enum class NewOutletBoard { Registration, Verification }
internal enum class NewOutletMarker { PreviewVerification70, Previous }
internal enum class NewOutletSample(val shop: String, val contact: String) {
    A("Kios Contoh Melati", "Pemilik Uji A · WA XXXX-XXXX"),
    B("Kios Simulasi Keluarga Cabang Timur", "Pemilik Simulasi B · WhatsApp XXXX-XXXX-XXXX");

    val proposal = "Rp 2.500.000"
}

private val outletPanel = RoundedCornerShape(14.dp)
private enum class NooIcon(val side: Int, val tint: Color) {
    Back(24, C.Ink), Check(20, C.Surface), Clock(24, C.Warn), Camera(28, C.Primary)
}

@Composable
private fun NooGlyph(icon: NooIcon) {
    Canvas(Modifier.size(icon.side.dp)) {
        scale(density, pivot = Offset.Zero) {
            val pen = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            val ink = icon.tint
            when (icon) {
                NooIcon.Back -> { p.moveTo(15f, 18f); p.lineTo(9f, 12f); p.lineTo(15f, 6f) }
                NooIcon.Check -> { p.moveTo(16.667f, 5f); p.lineTo(7.5f, 14.167f); p.lineTo(3.333f, 10f) }
                NooIcon.Clock -> {
                    drawCircle(ink, 9f, Offset(12f, 12f), style = pen)
                    p.moveTo(12f, 6f); p.lineTo(12f, 12f); p.lineTo(16f, 14f)
                }
                NooIcon.Camera -> {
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
private fun SampleField(tag: String, title: String, example: String) {
    val shape = RoundedCornerShape(10.dp)
    Column(Modifier.fillMaxWidth().testTag(tag), Arrangement.spacedBy(6.dp)) {
        Text(title, color = C.Ink, style = style(13, 18, 600))
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(C.Surface, shape)
            .border(1.dp, C.Border, shape).padding(horizontal = 14.dp, vertical = 4.dp), Alignment.CenterStart) {
            Text(example, color = C.DisabledFg, style = style(15, 22, 400))
        }
        Text("Teks bantuan", color = C.Mute, style = style(12, 16, 400))
    }
}

@Composable
private fun SamplePhoto(tag: String, label: String) {
    Column(Modifier.fillMaxWidth().testTag(tag).heightIn(min = 80.dp).drawBehind {
        val inset = 1.dp.toPx()
        drawRoundRect(C.Border, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
            CornerRadius(13.dp.toPx()), style = Stroke(2 * inset,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12 * inset, 12 * inset))))
    }.padding(horizontal = 12.dp, vertical = 12.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        NooGlyph(NooIcon.Camera)
        Text(label, color = C.Primary, style = style(14, 20, 600), textAlign = TextAlign.Center)
    }
}

@Composable
private fun VerificationStep(tag: String, label: String, icon: NooIcon, background: Color) {
    Row(Modifier.fillMaxWidth().testTag(tag), Arrangement.spacedBy(12.dp)) {
        // Decorative symbol. The text carries the example status.
        Box(Modifier.size(28.dp).background(background, RoundedCornerShape(50)), Alignment.Center) {
            NooGlyph(icon)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(label, color = C.Ink, style = style(15, 22, 600))
            Text("Masuk 08.02 WITA", color = C.Mute, style = style(13, 18, 400))
        }
    }
}

@Composable
private fun VerificationBody(sample: NewOutletSample) {
    Text("Menunggu verifikasi & persetujuan Branch Manager",
        Modifier.fillMaxWidth().testTag("pending").background(C.WarnBg, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp), color = C.Warn, style = style(13, 18, 600))
    Spacer(Modifier.height(14.dp))
    Column(Modifier.fillMaxWidth().testTag("proposal").heightIn(min = 108.dp)
        .background(C.Surface, outletPanel).border(1.dp, C.Line, outletPanel).padding(16.dp),
        Arrangement.spacedBy(4.dp)) {
        Text(sample.proposal, color = C.Ink, style = style(24, 32, 700))
        Text("Usulan Plafon Kredit Toko Baru", color = C.Mute, style = style(14, 20, 400))
    }
    Spacer(Modifier.height(12.dp))
    VerificationStep("geotag", "Geotag & Foto: Valid (12m)", NooIcon.Check, C.Ok)
    Spacer(Modifier.height(12.dp))
    VerificationStep("review", "Plafon BM: Menunggu Review", NooIcon.Clock, C.WarnBg)
}

@Composable
internal fun NewOutletExample(board: NewOutletBoard, sample: NewOutletSample, emit: (NewOutletMarker) -> Unit = {}) {
    val registration = board == NewOutletBoard.Registration
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().testTag("heading").background(C.Surface).border(1.dp, C.Line)
            .heightIn(min = 56.dp).padding(start = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            val back = if (registration) Modifier else Modifier.clickable { emit(NewOutletMarker.Previous) }
                .semantics { contentDescription = "Kembali" }
            Box(Modifier.size(48.dp).testTag("back").then(back), Alignment.Center) { NooGlyph(NooIcon.Back) }
            Text(if (registration) "Registrasi toko baru (NOO)" else "Status verifikasi NOO",
                color = C.Ink, style = style(18, 24, 700))
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(if (registration) 8.dp else 0.dp)) {
            if (registration) {
                SampleField("shop", "Nama Toko: " + sample.shop, sample.shop)
                SampleField("contact", "Nama Pemilik & No WhatsApp", sample.contact)
                SamplePhoto("front", "Foto tampak depan toko + geotag GPS (wajib)")
                SamplePhoto("document", "Foto KTP pemilik / NPWP toko")
            } else VerificationBody(sample)
        }
        val action = if (registration) Modifier.clickable { emit(NewOutletMarker.PreviewVerification70) } else Modifier
        Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().testTag("cta").heightIn(min = 56.dp)
            .background(C.Primary, outletPanel).then(action).padding(horizontal = 8.dp, vertical = 6.dp),
            Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            if (registration) NooGlyph(NooIcon.Check)
            Text(if (registration) "Kirim registrasi NOO ke Branch Manager" else "Kembali ke daftar outlet",
                color = C.Surface, style = style(15, 22, 600), textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun RegistrationPreview() = OdoocaTheme { NewOutletExample(NewOutletBoard.Registration, NewOutletSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun VerificationPreview() = OdoocaTheme { NewOutletExample(NewOutletBoard.Verification, NewOutletSample.A) }
