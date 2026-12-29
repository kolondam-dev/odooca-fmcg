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

private val panel = RoundedCornerShape(14.dp)
private enum class ReviewArt { Store, Camera, Check, Back, Refresh }

@Composable
private fun Glyph(kind: ReviewArt, dpSize: Int, color: Color) {
    Canvas(Modifier.size(dpSize.dp)) {
        val factor = size.width / 24f
        scale(factor, pivot = Offset.Zero) {
            val pen = Stroke(2.dp.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            with(p) {
                when (kind) {
                    ReviewArt.Check -> {moveTo(4f,12f);lineTo(9f,17f);lineTo(20f,6f)}
                    ReviewArt.Camera -> {
                        addRoundRect(RoundRect(Rect(2f,6f,22f,21f),CornerRadius(2f)))
                        moveTo(7f,6f);lineTo(9f,3f);lineTo(15f,3f);lineTo(17f,6f)
                        drawCircle(color,3.5f,Offset(12f,13f),style=pen)
                    }
                    ReviewArt.Back -> {moveTo(15f,6f);lineTo(9f,12f);lineTo(15f,18f)}
                    ReviewArt.Refresh -> {
                        moveTo(3f, 12f); cubicTo(3f, 4f, 12f, 0f, 18.7f, 5.7f)
                        lineTo(21f, 8f); moveTo(21f, 3f); lineTo(21f, 8f); lineTo(16f, 8f)
                        moveTo(21f, 12f); cubicTo(21f, 20f, 12f, 24f, 5.3f, 18.3f)
                        lineTo(3f, 16f); moveTo(3f, 21f); lineTo(3f, 16f); lineTo(8f, 16f)
                    }
                    ReviewArt.Store -> {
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

private val wide = Modifier.fillMaxWidth()
private fun Modifier.event(marker:ReviewMarker?, emit:(ReviewMarker)->Unit) =
    if(marker==null) this else clickable { emit(marker) }

internal enum class ReviewMarker { Previous, Preview72, Preview74, Preview75 }

@Composable private fun Photo(label:String) {
    Column(wide.heightIn(min=80.dp).testTag("photo").drawBehind {
        drawRoundRect(C.Border,cornerRadius=CornerRadius(12.dp.toPx()),
            style=Stroke(2.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(),12.dp.toPx()))))
    }.padding(8.dp),Arrangement.spacedBy(8.dp,Alignment.CenterVertically),Alignment.CenterHorizontally) {
        Glyph(ReviewArt.Camera,28,C.Primary)
        Copy(label,14,20,color=C.Primary,centered=true)
    }
}

@Composable private fun Summary(id:String,value:String,label:String,status:String?=null) {
    Column(wide.testTag(id).heightIn(min=108.dp).background(C.Surface,panel)
        .border(1.dp,C.Line,panel).padding(16.dp),Arrangement.spacedBy(4.dp)) {
        if(status==null) Copy(value,24,32,700)
        else BoxWithConstraints(wide) {
            val measure=androidx.compose.ui.text.rememberTextMeasurer()
            val needed=measure.measure(value,style(24,32,700)).size.width+
                measure.measure(status,style(12,16,600)).size.width+with(LocalDensity.current){26.dp.roundToPx()}
            val amount=@Composable { Copy(value,24,32,700,modifier=Modifier.testTag("amount")) }
            val pill=@Composable {
                Copy(status,12,16,600,C.Ok,Modifier.testTag("pill").background(C.OkBg,RoundedCornerShape(50))
                    .padding(11.dp,4.dp))
            }
            if(needed<=constraints.maxWidth) Row(wide,Arrangement.SpaceBetween) { amount();pill() }
            else Column(verticalArrangement=Arrangement.spacedBy(4.dp)) { amount();pill() }
        }
        Copy(label,14,20,400,C.Mute)
    }
}

@Composable private fun Banner(message:String,ok:Boolean) {
    Box(wide.testTag("banner").heightIn(min=42.dp).background(if(ok) C.OkBg else C.WarnBg,panel)
        .padding(16.dp,3.dp),Alignment.CenterStart) {
        Copy(message,13,18,600,if(ok) C.Ok else C.Warn)
    }
}

@Composable private fun Ambiguous(b:Boolean) {
    Banner("Koneksi terputus saat kirim. Server belum mengembalikan tanda terima sah.",false)
    Spacer(Modifier.height(14.dp))
    Summary("first",if(b) "SO #101 (Rp 1.575.000)" else "SO #045 (Rp 5.300.385)",
        "Transaksi Gantung (NEEDS_REVIEW)")
    Spacer(Modifier.height(12.dp))
    Column(wide.testTag("action").heightIn(min=100.dp).background(C.Surface,panel).border(1.dp,C.Line,panel)
        .padding(16.dp,16.dp,16.dp,4.dp),Arrangement.spacedBy(6.dp)) {
        if(LocalDensity.current.fontScale>1.3f) {
            Row(wide,Arrangement.spacedBy(8.dp)) {
                Glyph(ReviewArt.Store,20,C.Primary)
                Copy("Pengecekan Server Odoo",15,22,600,C.Primary)
            }
            Copy("09.15",14,20,400,C.Mute)
        } else
        Row(wide.heightIn(min=24.dp),Arrangement.spacedBy(8.dp),Alignment.CenterVertically) {
            Glyph(ReviewArt.Store,20,C.Primary)
            Copy("Pengecekan Server Odoo",15,22,600,C.Primary,Modifier.weight(1f))
            Copy("09.15",14,20,400,C.Mute)
        }
        Copy("Status Ambigu (Timeout)",18,24,700)
        Copy("Belum terbentuk di backend · Periksa log",14,20,400,C.Mute)
    }
}

@Composable private fun Temporary(b:Boolean) {
    Column(wide,Arrangement.spacedBy(12.dp)) {
        Summary("first",if(b) "KTT/TEST/102" else "KTT/TEST/042","No. Tanda Terima Titipan Sementara")
        Column(wide.testTag("invoice").heightIn(min=108.dp).background(C.Surface,panel)
            .padding(16.dp,12.dp,16.dp,6.dp),Arrangement.spacedBy(5.dp)) {
            Copy(if(b) "Faktur DO-101 (Toko Demo Timur): Rp 1.575.000 (Tunai)"
                else "Faktur DO-001 (Toko Demo): Rp 5.300.385 (Tunai)",16,20)
            Copy("Saldo Rp250.000",13,16,400,C.Mute)
            Copy("Belum dipilih",12,16,600,C.Neutral,Modifier.testTag("selection")
                .background(C.NeutralBg,RoundedCornerShape(50)).padding(10.dp,4.dp))
        }
        Summary("second",if(b) "Demo B (Driver)" else "Demo A (Driver)","Penerima Titipan Kas Lapangan")
        Photo("Foto paraf / stempel titipan toko")
    }
}

@Composable private fun Balance(b:Boolean) {
    val amount=if(b) "Rp 9.150.000" else "Rp 8.200.000"
    Summary("first",amount,"Total Tagihan Tunai Lapangan")
    Spacer(Modifier.height(12.dp))
    Summary("second","$amount (Cocok)","Fisik Kas Dihitung Kasir Depo","Cocok")
    Spacer(Modifier.height(12.dp))
    Banner("Status Rekonsiliasi Kas: SEIMBANG · Selisih Rp 0",true)
    Spacer(Modifier.height(14.dp))
    Photo("Foto bukti slip serah terima kasir bermaterai")
}

@Composable private fun AuditSample(b:Boolean) {
    val titles=listOf("Waktu: 09.31.14 WITA (NTP)","GPS: Demo "+if(b) "B" else "A","TTD Digital Terverifikasi")
    val notes=listOf("Sinkronisasi jam server NTP terverifikasi","Lokasi GPS terkunci · Akurasi 8m",
        "Kunci privat perangkat sah · Tervalidasi")
    Column(wide,Arrangement.spacedBy(12.dp)) {
        Summary("first",if(b) "Demo…B02" else "Demo…A01","Payload Hash SHA-256 Integritas","Valid")
        titles.forEachIndexed { i,title ->
            Row(wide.testTag("step$i").heightIn(min=42.dp),Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(28.dp).testTag("icon$i").background(C.Ok,RoundedCornerShape(50)),Alignment.Center) {
                    Glyph(ReviewArt.Check,24,C.Surface)
                }
                Column(Modifier.weight(1f),Arrangement.spacedBy(2.dp)) {
                    Copy(title,15,22)
                    Copy(notes[i],13,18,400,C.Mute)
                }
            }
        }
    }
}

@Composable internal fun TransactionReviewExample(page:Int,b:Boolean,emit:(ReviewMarker)->Unit={}) {
    val title=when(page) {
        71 -> "Resolusi transaksi ambigu"
        73 -> "Kuitansi sementara COD"
        74 -> "Rekonsiliasi kas kasir"
        else -> "Audit log & kriptografi"
    }
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(wide.testTag("header").heightIn(min=56.dp).background(C.Surface).border(1.dp,C.Line)
            .padding(horizontal=16.dp),Arrangement.spacedBy(12.dp),Alignment.CenterVertically) {
            Box(Modifier.size(24.dp).testTag("back").event(ReviewMarker.Previous,emit)) { Glyph(ReviewArt.Back,24,C.Ink) }
            Copy(title,18,24,700)
        }
        Column(wide.weight(1f).testTag("body").verticalScroll(rememberScrollState()).padding(16.dp,12.dp)) {
            when(page) {
                71 -> Ambiguous(b)
                73 -> Temporary(b)
                74 -> Balance(b)
                75 -> AuditSample(b)
            }
        }
        val label=when(page) {
            71 -> "Kirim ulang sekarang (Idempoten aman)"
            73 -> "Kirim salinan kuitansi ke WhatsApp toko"
            74 -> "Cetak & kirim berita acara kasir"
            else -> "Tutup & kembali ke antrean"
        }
        val marker=when(page) {
            71 -> ReviewMarker.Preview72
            73 -> ReviewMarker.Preview74
            74 -> ReviewMarker.Preview75
            else -> null
        }
        Row(wide.padding(horizontal=16.dp).heightIn(min=if(page==75) 56.dp else 48.dp).testTag("footer")
            .background(C.Primary,panel).event(marker,emit).padding(8.dp),
            Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),Alignment.CenterVertically) {
            if(page==71 || page==74) Glyph(if(page==71) ReviewArt.Refresh else ReviewArt.Check,20,C.Surface)
            Copy(label,15,22,700,C.Surface,centered=true)
        }
        if(page==71) {
            Spacer(Modifier.height(8.dp))
            Box(wide.padding(horizontal=16.dp).heightIn(min=48.dp).testTag("cancel")
                .background(C.Surface,panel).padding(8.dp),Alignment.Center) {
                Copy("Batalkan & simpan sebagai draf",15,22,color=C.Bad,centered=true)
            }
        }
        Spacer(Modifier.height(if(page==75) 8.dp else 28.dp))
    }
}
@Preview(widthDp=390,heightDp=844) @Composable private fun Review71() = OdoocaTheme { TransactionReviewExample(71,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Review73() = OdoocaTheme { TransactionReviewExample(73,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Review74() = OdoocaTheme { TransactionReviewExample(74,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Review75() = OdoocaTheme { TransactionReviewExample(75,false) }
