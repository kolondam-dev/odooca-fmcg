package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.kolondam.odooca.field.designsystem.*
import com.kolondam.odooca.field.designsystem.OdoocaColors as C

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.draw.drawBehind

private enum class ServiceArt { Home, Store, User, Grid, Check, Plus, Back, Refresh }

@Composable
private fun Glyph(kind: ServiceArt, dpSize: Int, color: Color) {
    Canvas(Modifier.size(dpSize.dp)) {
        val factor = size.width / 24f
        scale(factor, pivot = Offset.Zero) {
            val pen = Stroke(2.dp.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            with(p) {
                when (kind) {
                    ServiceArt.Plus -> { moveTo(5f,12f); lineTo(19f,12f); moveTo(12f,5f); lineTo(12f,19f) }
                    ServiceArt.Back -> { moveTo(15f,6f); lineTo(9f,12f); lineTo(15f,18f) }
                    ServiceArt.Check -> { moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f) }
                    ServiceArt.Refresh -> {
                        moveTo(3f, 12f); cubicTo(3f, 4f, 12f, 0f, 18.7f, 5.7f)
                        lineTo(21f, 8f); moveTo(21f, 3f); lineTo(21f, 8f); lineTo(16f, 8f)
                        moveTo(21f, 12f); cubicTo(21f, 20f, 12f, 24f, 5.3f, 18.3f)
                        lineTo(3f, 16f); moveTo(3f, 21f); lineTo(3f, 16f); lineTo(8f, 16f)
                    }
                    ServiceArt.Home -> {
                        moveTo(3f, 10f); lineTo(12f, 3.5f); lineTo(21f, 10f); lineTo(21f, 20.5f)
                        cubicTo(21f, 21.052f, 20.552f, 21.5f, 20f, 21.5f); lineTo(4f, 21.5f)
                        cubicTo(3.448f, 21.5f, 3f, 21.052f, 3f, 20.5f); lineTo(3f, 10f)
                        moveTo(9f, 21.5f); lineTo(9f, 13.5f); lineTo(15f, 13.5f); lineTo(15f, 21.5f)
                    }
                    ServiceArt.User -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        drawCircle(color, 3f, Offset(12f, 10f), style = pen)
                        moveTo(6.2f, 18.6f)
                        cubicTo(7.5f, 16.674f, 9.675f, 15.52f, 12f, 15.52f)
                        cubicTo(14.325f, 15.52f, 16.5f, 16.674f, 17.8f, 18.6f)
                    }
                    ServiceArt.Grid -> for (x in listOf(3f, 14f)) for (y in listOf(3.5f, 14.5f)) {
                        drawRoundRect(color, Offset(x, y), Size(7f, 7f), CornerRadius(1f), style = pen)
                    }
                    ServiceArt.Store -> {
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

internal enum class ServiceMarker { Preview46, Previous, Preview48, Preview45 }

private val big @Composable get() = LocalDensity.current.fontScale > 1.3f
private val round = RoundedCornerShape(12.dp)
private val width = Modifier.fillMaxWidth()

@Composable private fun Label(s:String, size:Int=14, line:Int=18, ink:Color=C.Ink, bold:Boolean=false) {
    Text(s, color=ink, style=style(size,line,if(bold) 600 else 400))
}

@Composable private fun Panel(id:String, h:Int, action:(()->Unit)?=null, content:@Composable ColumnScope.()->Unit) {
    val m = width.testTag(id).heightIn(min=h.dp).background(C.Surface,round).border(1.dp,C.Line,round)
    Column((if(action==null) m else m.clickable(onClick=action)).padding(16.dp),
        Arrangement.spacedBy(when(id){"history"->12.dp;"summary"->4.dp;"info"->4.dp;else->8.dp}),content=content)
}

@Composable private fun PairLine(id:String,h:Int,left:@Composable ()->Unit,right:@Composable ()->Unit) {
    val m=width.testTag(id).heightIn(min=h.dp)
    if(big) Column(m,Arrangement.spacedBy(4.dp)) { left();right() }
    else Row(m,verticalAlignment=if(id=="time") Alignment.Top else Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { left() }
        right()
    }
}

@Composable private fun ButtonSample(id:String,text:String,disabled:Boolean=false,action:(()->Unit)?=null) {
    val m=(if(action==null) width else Modifier.widthIn(min=120.dp)).heightIn(min=48.dp)
        .testTag(id).background(if(disabled) C.Disabled else C.Primary,round)
    val target=when {
        action!=null -> m.clickable(onClick=action)
        disabled -> m.semantics { disabled() }
        else -> m
    }
    Box(target.padding(8.dp),Alignment.Center) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            if(id!="send") {
                Glyph(if(id=="add") ServiceArt.Plus else ServiceArt.Check,20,Color.White)
                Spacer(Modifier.width(8.dp))
            }
            Label(text,16,22,if(disabled) C.Mute else Color.White,true)
        }
    }
}

@Composable private fun Pill(s:String,waiting:Boolean=false) {
    Box((if(s=="Tepat Waktu") Modifier.testTag("punctual") else Modifier).background(if(waiting) C.WarnBg else if(s=="Direalisasi") C.InfoBg else C.OkBg,round).padding(if(s=="Tepat Waktu") 8.dp else 10.dp,4.dp)) {
        Label(s,12,16,if(waiting) C.Warn else if(s=="Direalisasi") C.Info else C.Ok,true)
    }
}

@Composable private fun History(b:Boolean,emit:(ServiceMarker)->Unit) {
    Panel("cash",80) {
        PairLine("balance",48,{
            Column {
                Label("Saldo",13,16,C.Mute)
                Label(if(b) "Rp 425.000" else "Rp 350.000",24,29,bold=true)
            }
        },{
            Box(Modifier.padding(end=if(big) 0.dp else 8.dp)) {
                ButtonSample("add","Ajukan") { emit(ServiceMarker.Preview46) }
            }
        })
    }
    Box(Modifier.padding(vertical=2.dp).testTag("section")) { Label("Pengajuan & realisasi",14,17,C.Mute,true) }
    Panel("history",212) {
        listOf("BBM","Makan siang","BBM","Parkir").forEachIndexed { i,title ->
            PairLine("row$i",36,{
                Column(verticalArrangement=Arrangement.spacedBy(1.dp)) {
                    Label(title,15,18,bold=true)
                    Label(listOf("5 Nov · Rp 150.000","4 Nov · Rp 35.000","3 Nov · Rp 150.000","2 Nov · Rp 10.000")[i],13,16,C.Mute)
                }
            },{ Pill(listOf("Menunggu","Disetujui","Direalisasi","Direalisasi")[i],i==0) })
        }
    }
}

@Composable private fun Photo(leave:Boolean) {
    val m=if(leave) width else Modifier.width(173.dp)
    Column(m.testTag("photo").heightIn(min=if(leave) 80.dp else 128.dp).background(C.Bg,round)
        .drawBehind {
            drawRoundRect(C.Border,cornerRadius=CornerRadius(12.dp.toPx()),style=Stroke(2.dp.toPx(),
                pathEffect=PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(),12.dp.toPx()))))
        }.padding(6.dp),Arrangement.Center,Alignment.CenterHorizontally) {
        Canvas(Modifier.size(24.dp)) {
            val stroke=androidx.compose.ui.graphics.drawscope.Stroke(1.8.dp.toPx())
            drawRect(C.Primary,androidx.compose.ui.geometry.Offset(2.dp.toPx(),6.dp.toPx()),
                androidx.compose.ui.geometry.Size(20.dp.toPx(),15.dp.toPx()),style=stroke)
            drawCircle(C.Primary,4.dp.toPx(),center.copy(y=13.dp.toPx()),style=stroke)
            drawLine(C.Primary,center.copy(x=9.dp.toPx(),y=4.dp.toPx()),center.copy(x=15.dp.toPx(),y=4.dp.toPx()),2.dp.toPx())
        }
        Label(if(leave) "Lampiran surat dokter (opsional)" else "Ambil foto",14,20,C.Primary,true)
    }
}

@Composable private fun Request(leave:Boolean,b:Boolean,title:String) {
    Panel("form",if(leave) 212 else 364) {
        Label(title,16,20,bold=true)
        Label(if(leave) "Cuti tahunan" else "Kategori dan nominal pengajuan",13,16,C.Mute)
        if(leave) {
            PairLine("start",32,{ Label("Mulai") },{ Label(if(b) "25 November" else "23 November",14,17,C.Mute,true) })
            PairLine("end",32,{ Label("Akhir") },{ Label(if(b) "26 November" else "24 November",14,17,C.Mute,true) })
        } else {
            Row(width.testTag("choices").background(C.Bg,round).padding(4.dp),Arrangement.spacedBy(4.dp)) {
                listOf("BBM","Makan","Nginap","Darurat").forEachIndexed { i,t ->
                    Box(Modifier.weight(1f).heightIn(min=40.dp).semantics { selected=i==0 }
                        .background(if(i==0) C.InfoBg else Color.Transparent,round),Alignment.Center) {
                        Label(t,13,16,if(i==0) C.Primary else C.Ink,i==0)
                    }
                }
            }
            PairLine("amount",32,{ Label("Nominal") },{ Label("Isi nominal",14,17,C.Mute,true) })
            Photo(false)
        }
        ButtonSample("send","Kirim pengajuan",!leave)
    }
    if(leave) {
        Photo(true)
        Spacer(Modifier.height(36.dp))
        Box(width.testTag("note").background(C.WarnBg,round).padding(16.dp,12.dp)) {
            Label("Pengajuan diteruskan ke atasan. Hubungi atasan bila mendesak.",13,18,C.Warn,true)
        }
    } else {
        Spacer(Modifier.height(4.dp))
        Panel("info",96) {
            Label("Ketentuan Kas Lapangan",15,18,bold=true)
            Label("Plafon BBM max Rp 150rb/hari · Lampirkan foto nota asli berstempel.",14,17,C.Mute)
        }
    }
}

@Composable private fun Dashboard(b:Boolean,emit:(ServiceMarker)->Unit) {
    Panel("summary",108) {
        PairLine("time",32,{
            Label(if(b) "08.05 WITA" else "08.02 WITA",26,32,bold=true)
        },{ Pill("Tepat Waktu") })
        Label("Status Presensi Hari Ini",16,20,C.Mute)
    }
    Column(verticalArrangement=Arrangement.spacedBy(16.dp)) {
        for(calendar in listOf(true,false)) {
        val id=if(calendar) "calendar" else "wallet"
        Column(width.testTag(id).heightIn(min=100.dp).background(C.Surface,round).border(1.dp,C.Line,round)
            .clickable { emit(if(calendar) ServiceMarker.Preview48 else ServiceMarker.Preview45) }
            .padding(horizontal=16.dp).padding(top=16.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Canvas(Modifier.size(24.dp)) {
                    val u=size.width/24
                    val stroke=androidx.compose.ui.graphics.drawscope.Stroke(2*u)
                    drawRect(C.Ink,androidx.compose.ui.geometry.Offset(2*u,5*u),
                        androidx.compose.ui.geometry.Size(20*u,16*u),style=stroke)
                    if(calendar) {
                        for(x in listOf(7,17)) drawLine(C.Ink,center.copy(x=x*u,y=2*u),center.copy(x=x*u,y=8*u),2*u)
                        drawLine(C.Ink,center.copy(x=2*u,y=11*u),center.copy(x=22*u,y=11*u),2*u)
                    } else drawCircle(C.Ink,2*u,center.copy(x=17*u))
                }
                Spacer(Modifier.width(8.dp))
                Label(if(calendar) "Cuti Tahunan" else "Uang Lapangan & HR",16,22,C.Primary,true)
            }
            Spacer(Modifier.height(6.dp))
            Label(if(calendar) "Pengajuan Cuti Tahunan" else "Klaim Biaya Operasional",18,24,bold=true)
            Spacer(Modifier.height(6.dp))
            Label(if(calendar) "Sisa kuota: 8 hari kerja · 2 hari diajukan" else "BBM, Parkir, Retribusi & Biaya Harian",14,20,C.Mute)
        }
    }
}

}

@Composable internal fun EmployeeServicesExample(page:Int,b:Boolean,emit:(ServiceMarker)->Unit={}) {
    val title=listOf("Uang lapangan","Ajukan uang lapangan","HRIS","Ajukan cuti")[page-45]
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(width.testTag("header").heightIn(min=if(page==47) 64.dp else 56.dp).background(C.Surface)
            .padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically) {
            if(page==47) {
                Column(Modifier.weight(1f)) {
                    Label("HRIS",13,16,C.Mute)
                    Label(if(b) "Selamat pagi, Agen Demo Timur" else "Selamat pagi, Agen",18,24,bold=true)
                }
                Spacer(Modifier.size(10.dp).background(C.Online,round))
                Box(Modifier.width(56.dp).heightIn(min=if(big) 72.dp else 40.dp),Alignment.Center) {
                    Glyph(ServiceArt.Refresh,24,C.Ink)
                    Box(Modifier.align(Alignment.TopEnd).padding(end=8.dp).background(C.Badge,round).padding(5.dp,1.dp)) {
                        Label("1",12,16,C.Surface,true)
                    }
                }
                Box(Modifier.size(40.dp).background(C.InfoBg,androidx.compose.foundation.shape.CircleShape),Alignment.Center) {
                    Label("A",18,22,C.Primary,true)
                }
            } else {
                val back=Modifier.size(24.dp).testTag("back")
                Box(if(page==46) back.clickable(onClickLabel="Kembali") { emit(ServiceMarker.Previous) } else back,Alignment.Center) {
                    Glyph(ServiceArt.Back,24,C.Ink)
                }
                Spacer(Modifier.width(12.dp))
                Label(title,18,24,bold=true)
            }
        }
        Column(width.weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(16.dp,if(page==47) 4.dp else 12.dp),
            Arrangement.spacedBy(when(page){45->8.dp;47->12.dp;48->12.dp;else->8.dp})) {
            when(page) {
                45 -> History(b,emit)
                47 -> Dashboard(b,emit)
                else -> Request(page==48,b,title)
            }
        }
        if(page==47) Row(width.testTag("nav").height(IntrinsicSize.Min).background(C.Nav)) {
            listOf("Beranda","Sales","HRIS","Lainnya").forEachIndexed { i,label ->
                val c=if(i==2) C.Nav else C.NavFg
                Column(Modifier.weight(1f).testTag("tab$i").semantics { selected=i==2 }.heightIn(min=64.dp)
                    .fillMaxHeight().background(if(i==2) Color.White else C.Nav),
                    Arrangement.Center,Alignment.CenterHorizontally) {
                    Glyph(listOf(ServiceArt.Home,ServiceArt.Store,ServiceArt.User,ServiceArt.Grid)[i],24,c)
                    Label(label,12,15,c,true)
                }
            }
        } else if(page!=45) Box(width.padding(16.dp,0.dp,16.dp,28.dp)) {
            ButtonSample("footer",if(page==46) "Ajukan Uang Lapangan" else "Kirim pengajuan cuti")
        }
    }
}

@Preview(widthDp=390,heightDp=844) @Composable private fun CashHistoryExample() = OdoocaTheme { EmployeeServicesExample(45,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun CashFormExample() = OdoocaTheme { EmployeeServicesExample(46,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun EmployeeHomeExample() = OdoocaTheme { EmployeeServicesExample(47,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun LeaveFormExample() = OdoocaTheme { EmployeeServicesExample(48,false) }
