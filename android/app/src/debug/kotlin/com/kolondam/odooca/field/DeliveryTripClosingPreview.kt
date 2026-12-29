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

internal enum class TripMarker { Previous, Preview58, Preview59 }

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
        Copy(label,15,22,if(inactive) C.Mute else C.Surface,true)
    }
}
@Composable private fun Photo(label:String, small:Boolean=false) {
    Column((if(small) Modifier.width(173.dp) else wide).heightIn(min=if(small) 128.dp else 80.dp).testTag(if(small) "receipt" else "photo").background(C.Bg,rounded).drawBehind {
        drawRoundRect(C.Border,cornerRadius=CornerRadius(12.dp.toPx()),
            style=Stroke(2.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(),12.dp.toPx()))))
    }.padding(8.dp),Arrangement.spacedBy(8.dp,Alignment.CenterVertically),Alignment.CenterHorizontally) {
        Symbol("camera",C.Primary,28)
        Copy(label,14,20,C.Primary,true)
    }
}

@Composable private fun ExpenseField(id:String,label:String,value:String) {
    Column(wide.testTag(id)) {
        Copy(label,13,18,bold=true)
        Spacer(Modifier.height(6.dp))
        Box(wide.heightIn(min=48.dp).background(C.Surface,rounded).border(1.dp,C.Border,rounded)
            .padding(horizontal=14.dp,vertical=6.dp),Alignment.CenterStart) {
            Copy(value,15,22,Color(0xff66758a))
        }
        Spacer(Modifier.height(6.dp))
        Copy("Teks bantuan",12,16,C.Mute)
    }
}

@Composable private fun TripCost(b:Boolean) {
    Column(wide.testTag("cost").background(C.Surface,rounded).padding(16.dp),Arrangement.spacedBy(8.dp)) {
        Copy("Biaya toko",16,20,bold=true)
        Copy("Parkir dan bongkar",13,16,C.Mute)
        val key=@Composable { Copy("Nominal",14,17) }
        val amount=@Composable { Copy(if(b) "Rp95.000" else "Rp70.000",14,17,C.Mute,true) }
        if(large) Column { key();amount() }
        else Row(wide.heightIn(min=32.dp),Arrangement.SpaceBetween,Alignment.CenterVertically) { key();amount() }
        Photo("Ambil foto",true)
        SampleButton("draft","Simpan draf")
    }
}

@Composable private fun TripSummary(cash:Boolean,b:Boolean) {
    val value=if(cash) (if(b) "Rp 9.150.000" else "Rp 8.200.000") else if(b) "4 Toko" else "3 Toko"
    val status=if(cash) "Cocok" else "Selesai 100%"
    Column(wide.heightIn(min=108.dp).testTag("summary").background(C.Surface,rounded)
        .border(1.dp,C.Line,rounded).padding(16.dp),Arrangement.spacedBy(4.dp)) {
        val number=@Composable {
            Text(value,Modifier.testTag("amount"),style=style(24,32,700),color=C.Ink)
        }
        val badge=@Composable {
            Box(Modifier.testTag("pill").background(Color(0xffe7f6ed),RoundedCornerShape(50))
                .padding(horizontal=8.dp,vertical=if(cash) 3.dp else 4.dp)) {
                Copy(status,12,16,Color(0xff11663f),true)
            }
        }
        if(large) { number();badge() }
        else Row(wide,Arrangement.SpaceBetween) { number();badge() }
        Copy(if(cash) "Uang Fisik Diserahkan ke Kasir" else
            "Status Ritase Harian "+if(b) "DO-101" else "DO-001",14,20,C.Mute)
    }
}

@Composable internal fun DeliveryTripClosingExample(page:Int,b:Boolean,emit:(TripMarker)->Unit={}) {
    val title=listOf("Biaya operasional toko","Setor uang ke kasir","Penutupan trip armada")[page-57]
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(wide.testTag("header").heightIn(min=56.dp).background(C.Surface).border(1.dp,C.Line)
            .padding(horizontal=16.dp),Arrangement.spacedBy(12.dp),Alignment.CenterVertically) {
            Box(Modifier.size(24.dp).testTag("back").clickable(onClickLabel="Kembali") { emit(TripMarker.Previous) }) {
                Symbol("back",C.Ink,24)
            }
            Text(title,style=style(18,24,700),color=C.Ink)
        }
        Column(wide.weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(horizontal=16.dp,vertical=12.dp),Arrangement.spacedBy(12.dp)) {
            if(page==57) {
                ExpenseField("reason","Parkir & Kuli Bongkar",if(b) "Parkir & Retribusi Pasar Demo Timur" else "Parkir & Retribusi Pasar Demo")
                ExpenseField("expense","Rp 10.000",if(b) "Rp 25.000" else "Rp 15.000")
                Photo("Foto karcis / nota pengeluaran")
            } else {
                if(page==58) TripCost(b)
                TripSummary(page==58,b)
                if(page==59) Box(wide.padding(top=4.dp)) { Photo("Foto speedometer KM akhir armada") }
                else Photo("Foto tanda terima / slip kasir")
            }
        }
        Box(wide.padding(16.dp,0.dp,16.dp,28.dp)) {
            SampleButton("footer",listOf("Simpan biaya toko","Konfirmasi setor kasir","Akhiri trip & kirim laporan")[page-57],
                "check",action=when(page) {
                    57 -> ({emit(TripMarker.Preview58)})
                    58 -> ({emit(TripMarker.Preview59)})
                    else -> null
                })
        }
    }
}
@Preview(widthDp=390,heightDp=844) @Composable private fun Trip57() = OdoocaTheme { DeliveryTripClosingExample(57,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Trip58() = OdoocaTheme { DeliveryTripClosingExample(58,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Trip59() = OdoocaTheme { DeliveryTripClosingExample(59,false) }
