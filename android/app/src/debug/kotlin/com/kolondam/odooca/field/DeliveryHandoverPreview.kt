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
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import androidx.compose.ui.text.rememberTextMeasurer
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

internal enum class HandoverMarker { Preview54, Preview55, Preview56, Previous }

private val wide = Modifier.fillMaxWidth()
private val rounded = RoundedCornerShape(14.dp)
private val large @Composable get() = LocalDensity.current.fontScale > 1.3f

@Composable private fun Copy(value:String, size:Int=14, line:Int=17, color:Color=C.Ink, bold:Boolean=false) {
    Text(value,style=style(size,line,if(bold) 600 else 400),color=color)
}

@Composable private fun Symbol(name:String, color:Color, side:Int=20) {
    Canvas(Modifier.size(side.dp)) {
        scale(size.width/24f,pivot=Offset.Zero) {
            val pen=Stroke(2f,cap=StrokeCap.Round,join=StrokeJoin.Round)
            val p=Path()
            with(p) {
                when(name) {
                    "back" -> { moveTo(15f,6f);lineTo(9f,12f);lineTo(15f,18f) }
                    "pen" -> {
                        moveTo(3f,21f);lineTo(4f,17f);lineTo(17f,4f)
                        cubicTo(20f,1f,23f,5f,20f,8f)
                        lineTo(7f,21f);close();moveTo(12f,21f);lineTo(21f,21f)
                    }
                    "camera" -> {
                        addRoundRect(RoundRect(Rect(2f,6f,22f,21f),CornerRadius(2f)))
                        moveTo(7f,6f);lineTo(9f,3f);lineTo(15f,3f);lineTo(17f,6f)
                        drawCircle(color,3.5f,Offset(12f,13f),style=pen)
                    }
                    "minus","plus" -> {
                        moveTo(5f,12f);lineTo(19f,12f)
                        if(name=="plus") { moveTo(12f,5f);lineTo(12f,19f) }
                    }
                    else -> { moveTo(4f,12f);lineTo(9f,17f);lineTo(20f,6f) }
                }
            }
            drawPath(p,color,style=pen)
        }
    }
}

@Composable private fun SampleButton(id:String,label:String,icon:String?=null,inactive:Boolean=false,
                                     action:(()->Unit)?=null) {
    var m=wide.testTag(id).heightIn(min=48.dp).background(if(inactive) C.Disabled else C.Primary,rounded)
    if(inactive) m=m.semantics { disabled() }
    if(action!=null) m=m.clickable(onClick=action)
    Row(m.padding(8.dp),Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),Alignment.CenterVertically) {
        if(icon!=null) Symbol(icon,Color.White)
        Copy(label,if(inactive) 15 else 16,22,if(inactive) C.Mute else C.Surface,true)
    }
}

@Composable private fun OutcomeChoices() {
    val choices = listOf("Terima semua", "Sebagian", "Tolak")
    val measure = rememberTextMeasurer()
    val minimum = choices.mapIndexed { index, text ->
        text.split(' ').maxOf { word ->
            measure.measure(word, style(13, 16, if (index == 0) 600 else 400), softWrap = false).size.width
        }
    }
    @Composable fun Choice(i: Int, modifier: Modifier) {
        // The source keeps the first option highlighted on all three examples.
        Box(modifier.testTag("option$i").heightIn(min = 40.dp)
            .background(if (i == 0) C.InfoBg else Color.Transparent, RoundedCornerShape(8.dp))
            .semantics { selected = i == 0 }, Alignment.Center) {
            Copy(choices[i], 13, 16, if (i == 0) C.Primary else C.Ink, i == 0)
        }
    }
    BoxWithConstraints(wide.testTag("options").background(C.Bg, rounded).padding(4.dp)) {
        val gap = 4.dp
        val gapPx = with(LocalDensity.current) { gap.roundToPx() }
        val available = constraints.maxWidth - 2 * gapPx
        val extra = available - minimum.sum()
        when {
            minimum.all { it <= available / 3 } -> Row(wide, Arrangement.spacedBy(gap)) {
                choices.indices.forEach { Choice(it, Modifier.weight(1f)) }
            }
            extra >= 0 -> Row(wide, Arrangement.spacedBy(gap)) {
                choices.indices.forEach {
                    Choice(it, Modifier.weight(minimum[it] + extra / 3f))
                }
            }
            else -> Column(wide, Arrangement.spacedBy(gap)) {
                Choice(0, wide)
                if (minimum.drop(1).all { it <= (available + gapPx) / 2 }) {
                    Row(wide, Arrangement.spacedBy(gap)) {
                        Choice(1, Modifier.weight(1f))
                        Choice(2, Modifier.weight(1f))
                    }
                } else {
                    Choice(1, wide)
                    Choice(2, wide)
                }
            }
        }
    }
}

@Composable private fun Outcome(page:Int,b:Boolean,emit:(HandoverMarker)->Unit) {
    var m=wide.testTag("outcome").heightIn(min=188.dp).background(C.Surface,rounded)
    if(page!=55) m=m.clickable { emit(if(page==53) HandoverMarker.Preview54 else HandoverMarker.Preview55) }
    Column(m.padding(16.dp),Arrangement.spacedBy(8.dp)) {
        Copy("Hasil serah terima",16,20,bold=true)
        Copy(if(b) "Muatan DO-101 (Toko Demo Sentra Timur)" else "Muatan DO-001 (Toko Demo Utara)",13,16,C.Mute)
        OutcomeChoices()
        SampleButton("save","Simpan hasil")
    }
}

@Composable private fun Photo(partial:Boolean) {
    Column(wide.heightIn(min=80.dp).testTag("photo").drawBehind {
        drawRoundRect(C.Border,cornerRadius=CornerRadius(12.dp.toPx()),
            style=Stroke(2.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(),12.dp.toPx()))))
    }.padding(8.dp),Arrangement.spacedBy(8.dp,Alignment.CenterVertically),Alignment.CenterHorizontally) {
        Symbol("camera",C.Primary,28)
        Copy(if(partial) "Foto barang rusak/kurang (wajib)" else "Foto serah terima barang (wajib)",14,20,C.Primary,true)
    }
}

@Composable private fun Stepper() {
    Row(Modifier.testTag("quantity"),Arrangement.spacedBy(8.dp),Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).testTag("minus").background(C.Surface,rounded).border(1.dp,C.Border,rounded),Alignment.Center) {
            Symbol("minus",C.Ink)
        }
        Box(Modifier.sizeIn(minWidth=44.dp,minHeight=40.dp),Alignment.Center) { Copy("10",16,20,bold=true) }
        Box(Modifier.size(40.dp).testTag("plus").background(C.Primary,rounded),Alignment.Center) {
            Symbol("plus",C.Surface)
        }
    }
}

@Composable private fun Rejection() {
    Column(wide.testTag("reason").heightIn(min=94.dp),Arrangement.spacedBy(6.dp)) {
        Copy("Alasan penolakan toko",13,18,bold=true)
        Box(wide.testTag("field").heightIn(min=48.dp).background(C.Surface,rounded)
            .border(1.dp,C.Border,rounded).padding(horizontal=14.dp),Alignment.CenterStart) {
            Copy("Toko tutup / owner belum tiba di lokasi",15,22,C.Mute)
        }
        Copy("Teks bantuan",12,16,C.Mute)
    }
    Column(wide.testTag("calendar").background(C.Surface,rounded)
        .padding(16.dp,16.dp,16.dp,12.dp),Arrangement.spacedBy(8.dp)) {
        Copy("Janji bayar",16,20,bold=true)
        Copy("November 2026",13,16,C.Mute)
        Column(wide.testTag("grid").background(C.Bg,rounded).padding(8.dp),Arrangement.spacedBy(4.dp)) {
            val rows=listOf("Sen   Sel   Rab   Kam   Jum   Sab   Min","                                                   01",
                "02      03      04      05       06      07      08",
                "09      10       11       12       13      14      15",
                "16       17       18       19      20     21      22",
                "23      24      25      26       27      28      29","30")
            BoxWithConstraints(wide) {
                val compact=maxWidth<290.dp || large
                val grid=if(large) wide.testTag("days").horizontalScroll(rememberScrollState()).width(448.dp) else wide
                Column(grid,Arrangement.spacedBy(4.dp)) {
                    rows.forEachIndexed { i,row ->
                        val line=wide.testTag("week$i").heightIn(min=if(large && i==0) 64.dp else 34.dp)
                        if(!compact) Box(line.padding(horizontal=8.dp),Alignment.CenterStart) {
                            Copy(row,bold=i==0)
                        } else Row(line,verticalAlignment=Alignment.CenterVertically) {
                            val labels=row.trim().split(Regex(" +"))
                            repeat(7) { j ->
                                Box(Modifier.weight(1f),Alignment.Center) {
                                    val label=labels.getOrNull(if(i==1) j-6 else j)
                                    if(label!=null) Copy(label,bold=i==0)
                                }
                            }
                        }
                    }
                }
            }
        }
        SampleButton("date","Gunakan tanggal",inactive=true)
    }
}

@Composable private fun PairValue(id:String,key:String,value:String,inside:Boolean=false) {
    val m=wide.testTag(id).heightIn(min=if(inside) 32.dp else 44.dp)
    val color=if(inside) C.Ink else C.Mute
    val ink=if(inside) C.Mute else C.Ink
    if(large) Column(m,Arrangement.spacedBy(4.dp)) {
        Copy(key,color=color);Copy(value,color=ink,bold=true)
    } else Row(m,verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Copy(key,color=color) }
        Copy(value,color=ink,bold=true)
    }
}

@Composable private fun Signature(b:Boolean) {
    val recipient=if(b) "Agen B (Toko Demo Timur)" else "Agen A (Toko Demo)"
    Column(wide.testTag("signature").heightIn(min=320.dp).background(C.Surface,rounded)
        .padding(16.dp),Arrangement.spacedBy(8.dp)) {
        Copy("Tanda tangan penerima",16,20,bold=true)
        PairValue("recipient","Nama penerima",recipient,true)
        Box(wide.testTag("pad").heightIn(min=112.dp).background(C.NeutralBg,rounded).padding(12.dp),Alignment.CenterStart) {
            Copy("Tanda tangani di sini",14,17,C.Neutral)
        }
        SampleButton("store","Simpan tanda tangan",inactive=true)
    }
    Spacer(Modifier.height(8.dp))
    PairValue("person","Subtotal",recipient)
    PairValue("time","Subtotal","10.14.22 WITA · Radius 8m")
}

@Composable internal fun DeliveryHandoverExample(page:Int,b:Boolean,emit:(HandoverMarker)->Unit={}) {
    val title=listOf("Serah terima 100%","Serah terima sebagian","Serah terima ditolak","Tanda tangan penerima")[page-53]
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(wide.testTag("header").heightIn(min=56.dp).background(C.Surface).border(1.dp,C.Line)
            .padding(horizontal=16.dp),Arrangement.spacedBy(12.dp),Alignment.CenterVertically) {
            val back=Modifier.size(24.dp).testTag("back")
            Box(if(page==56) back.clickable(onClickLabel="Kembali") { emit(HandoverMarker.Previous) } else back) {
                Symbol("back",C.Ink,24)
            }
            Copy(title,18,24,bold=true)
        }
        Column(wide.weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(horizontal=16.dp).padding(top=if(page==56) 64.dp else 12.dp,bottom=if(page==55) 0.dp else 12.dp),
            Arrangement.spacedBy(if(page<=54) 12.dp else 8.dp)) {
            if(page!=56) Outcome(page,b,emit)
            when(page) {
                53 -> {
                    Photo(false)
                    Spacer(Modifier.height(120.dp))
                    Column(wide.testTag("info").heightIn(min=96.dp).background(C.Surface,rounded)
                        .border(1.dp,C.Line,rounded).padding(16.dp),Arrangement.spacedBy(3.dp)) {
                        Copy("Checklist Kondisi Barang",15,18,bold=true)
                        Copy("Roma Kelapa 10 Krt & Beng-Beng 4 Krt 2 Pak diterima utuh tanpa rusak.",14,17,C.Mute)
                    }
                }
                54 -> { Stepper();Photo(true) }
                55 -> Rejection()
                56 -> Signature(b)
            }
        }
        val label=listOf("Lanjut ke tanda tangan penerima","Simpan serah terima sebagian",
            "Laporkan penolakan toko","Simpan bukti serah terima")[page-53]
        Box(wide.padding(16.dp,0.dp,16.dp,if(page==55) 16.dp else 28.dp)) {
            SampleButton("footer",label,when(page){53->"pen";55->null;else->"check"},
                action=if(page==56) null else ({emit(HandoverMarker.Preview56)}))
        }
    }
}

@Preview(widthDp=390,heightDp=844) @Composable private fun Handover53() = OdoocaTheme { DeliveryHandoverExample(53,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Handover54() = OdoocaTheme { DeliveryHandoverExample(54,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Handover55() = OdoocaTheme { DeliveryHandoverExample(55,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Handover56() = OdoocaTheme { DeliveryHandoverExample(56,false) }
