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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.draw.shadow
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

internal enum class RequestScene { History, Correction }
internal enum class RequestMarker { Preview44 }
internal enum class RequestSample(val outlet: String, val draft: String, val extra: String,
    val amount: String, val note: String, val footer: String, val line: String, val credit: String) {
    A("Toko Simulasi A","Grosir Contoh A","30.000","2.550.000","15.000","50.000","11.115","5.300.385"),
    B("Toko Simulasi Cabang Timur","Grosir Contoh B Cabang Utama","24.000","2.460.000","12.000","40.000","12.400","4.250.000")
}

@Composable
private fun RequestPill(label: String, ink: Color, fill: Color, tag: String) {
    Copy(label,12,16,color = ink,modifier = Modifier.testTag(tag).background(fill,round)
        .padding(horizontal = 10.dp, vertical = 4.dp))
}

private enum class Mark { Pen, Tag, Send }

@Composable
private fun RequestButton(label: String, tag: String, mark: Mark = Mark.Pen, compact: Boolean = false) {
    val send = mark == Mark.Send
    val ink = if (send) C.Surface else C.Primary
    Row(Modifier.fillMaxWidth().heightIn(min = if (compact) 48.dp else 56.dp).testTag(tag)
        .background(if (send) C.Primary else C.Surface,panel)
        .then(if (send) Modifier else Modifier.border(1.dp,C.Border,panel)).padding(8.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),Alignment.CenterVertically) {
        Canvas(Modifier.size(20.dp)) {
            scale(density,pivot = Offset.Zero) {
                val path = Path()
                when (mark) {
                    Mark.Pen -> {
                        path.moveTo(10f,16.667f)
                        path.lineTo(17.5f,16.667f)
                        path.moveTo(13.75f,2.917f)
                        path.cubicTo(14.44f,2.226f,15.56f,2.226f,16.25f,2.917f)
                        path.cubicTo(16.94f,3.607f,16.94f,4.726f,16.25f,5.417f)
                        path.lineTo(5.833f,15.833f)
                        path.lineTo(2.5f,16.667f)
                        path.lineTo(3.333f,13.333f)
                    }
                    Mark.Tag -> {
                        path.moveTo(10f,1.667f)
                        path.lineTo(1.667f,1.667f)
                        path.lineTo(1.667f,10f)
                        path.lineTo(9.417f,17.75f)
                        path.cubicTo(9.74f,18.068f,10.26f,18.068f,10.583f,17.75f)
                        path.lineTo(17.75f,10.583f)
                        path.cubicTo(18.068f,10.26f,18.068f,9.74f,17.75f,9.417f)
                        drawCircle(ink,1f,Offset(5.833f,5.833f))
                    }
                    Mark.Send -> {
                        path.moveTo(2.5f,9.167f)
                        path.lineTo(18.333f,1.667f)
                        path.lineTo(10.833f,17.5f)
                        path.lineTo(9.167f,10.833f)
                    }
                }
                path.close()
                drawPath(path,ink,style = Stroke(2f,cap = StrokeCap.Round,join = StrokeJoin.Round))
            }
        }
        Copy(label,15,22,color = ink,centered = true)
    }
}

private fun Modifier.requestCard() = fillMaxWidth().background(C.Surface,panel).border(1.dp,C.Line,panel)

@Composable
private fun RequestHistory(sample: RequestSample, large: Boolean, emit: (RequestMarker) -> Unit) {
    val tab = RoundedCornerShape(10.dp)
    val labelWidth = androidx.compose.ui.text.rememberTextMeasurer()
        .measure("Menunggu",style(15,22,600)).size.width
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val split = labelWidth > with(LocalDensity.current) { ((maxWidth - 14.dp) / 2).roundToPx() }
        Row(Modifier.fillMaxWidth().testTag("tabs").height(IntrinsicSize.Min).background(C.NeutralBg,panel)
            .padding(horizontal = 7.dp, vertical = 6.dp)) {
            listOf("Semua","Menunggu").forEachIndexed { i,label ->
                Box(Modifier.weight(if (!split) 1f else if (i == 0) .43f else .57f).fillMaxHeight().heightIn(min = 44.dp).testTag("tab$i")
                    .semantics { selected = i == 0 }
                    .then(if (i == 0) Modifier.shadow(2.dp,tab).background(C.Surface,tab) else Modifier),
                    Alignment.Center) {
                    Copy(label,15,22,color = if (i == 0) C.Ink else C.Mute,centered = true)
                }
            }
        }
    }
    val lines = listOf("Tactical discount footer" to "SO ${sample.outlet} · Rp ${sample.footer}",
        "Tactical discount baris 1%" to "Torabikka Duo 25g · Rp ${sample.line}",
        "Limit kredit terlampaui" to "SO ${sample.outlet} · Rp ${sample.credit}",
        "Diskon extra" to "${sample.draft} · Rp ${sample.extra}")
    lines.forEachIndexed { i,(title,detail) ->
        val last = i == 3
        val status = @Composable {
            if (last) RequestPill("Ditolak",C.Bad,C.BadBg,"status$i")
            else RequestPill("Menunggu",C.Warn,C.WarnBg,"status$i")
        }
        Column(Modifier.testTag("card$i").requestCard()
            .then(if (last) Modifier.clickable(role = Role.Button) { emit(RequestMarker.Preview44) } else Modifier)
            .padding(16.dp),Arrangement.spacedBy(6.dp)) {
            if (large) Column(Modifier.testTag("head$i"),Arrangement.spacedBy(6.dp)) {
                Copy(title,15,18,700)
                status()
            } else Row(Modifier.fillMaxWidth().testTag("head$i"),
                Arrangement.spacedBy(8.dp),Alignment.CenterVertically) {
                Copy(title,15,18,700,modifier = Modifier.weight(1f))
                status()
            }
            Copy(detail,13,16,400,C.Mute)
            if (last) {
                Copy("Alasan: margin di bawah batas.",13,16,400,C.Bad)
                RequestButton("Perbaiki & kirim ulang","fix",compact = true)
            }
        }
    }
}

@Composable
private fun OrderCorrection(sample: RequestSample, large: Boolean) {
    Copy("Ditolak oleh SPV. Margin di bawah batas. Kurangi diskon atau minta approval Branch Manager.",
        13,18,color = C.Bad, modifier = Modifier.fillMaxWidth().testTag("banner")
            .background(C.BadBg,RoundedCornerShape(12.dp)).padding(horizontal = 16.dp,vertical = 12.dp))
    Column(Modifier.testTag("draft").requestCard().padding(16.dp)) {
        Copy("${sample.draft} · SO draft",15,18,700)
        Spacer(Modifier.height(if (large) 8.dp else 7.dp))
        listOf("Roma Kelapa 300g · 10 krt" to "Rp ${sample.amount}",
            "Diskon extra (ditolak)" to "−Rp ${sample.extra}").forEachIndexed { i,(label,value) ->
            if (i > 0) Spacer(Modifier.height(8.dp))
            val row = Modifier.testTag("row$i").fillMaxWidth().heightIn(min = 24.dp)
            val ink = if (i == 0) C.Ink else C.Ok
            if (large) Column(row) {
                Copy(label,14,20,400,C.Mute)
                Copy(value,14,20,color = ink,modifier = Modifier.align(Alignment.End))
            } else Row(row,Arrangement.spacedBy(8.dp),Alignment.CenterVertically) {
                Copy(label,14,20,400,C.Mute,Modifier.weight(1f))
                Copy(value,14,20,color = ink)
            }
        }
    }
    RequestButton("Ubah baris order","edit")
    RequestButton("Ubah diskon","discount",Mark.Tag)
    Column(Modifier.fillMaxWidth().testTag("note"),Arrangement.spacedBy(6.dp)) {
        Copy("Catatan untuk SPV",13,18)
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("field")
            .background(C.Surface,RoundedCornerShape(10.dp)).border(1.dp,C.Border,RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp,vertical = 8.dp),Alignment.CenterStart) {
            Copy("Diskon dipotong Rp ${sample.note} sesuai plafon SPV",15,22,400,C.DisabledFg)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun OrderRequestExample(board: RequestScene, sample: RequestSample,
    emit: (RequestMarker) -> Unit = {}) = androidx.compose.runtime.key(board,sample) {
    val history = board == RequestScene.History
    val large = LocalDensity.current.fontScale > 1.3f
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().testTag("header").background(C.Surface).border(1.dp,C.Line)
            .padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Canvas(Modifier.size(24.dp).testTag("back")) {
                scale(density,pivot = Offset.Zero) {
                    drawPath(Path().apply {
                        moveTo(15f,18f)
                        lineTo(9f,12f)
                        lineTo(15f,6f)
                    },C.Ink,style = Stroke(2f,cap = StrokeCap.Round,join = StrokeJoin.Round))
                }
            }
            Copy(if (history) "Riwayat pengajuan" else "Koreksi order",18,24,700,
                modifier = Modifier.weight(1f,fill = false).padding(vertical = 16.dp))
            if (!history) RequestPill("Ditolak",C.Info,C.InfoBg,"rejected")
        }
        Column(Modifier.weight(1f).fillMaxWidth().testTag("body").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),Arrangement.spacedBy(10.dp)) {
            if (history) RequestHistory(sample,large,emit) else OrderCorrection(sample,large)
        }
        if (!history) Box(Modifier.fillMaxWidth().testTag("footer").background(C.Surface).border(1.dp,C.Line)
            .padding(start = 16.dp,end = 16.dp,top = 12.dp,bottom = 20.dp)) {
            RequestButton("Kirim ulang","send",Mark.Send)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun RequestHistoryPreview() = OdoocaTheme { OrderRequestExample(RequestScene.History, RequestSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun OrderCorrectionPreview() = OdoocaTheme { OrderRequestExample(RequestScene.Correction, RequestSample.A) }
