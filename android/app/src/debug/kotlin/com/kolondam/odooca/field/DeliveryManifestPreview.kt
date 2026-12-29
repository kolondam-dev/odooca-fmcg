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

private enum class DeliveryArt { Home, Store, User, Grid, Check, Arrow, Truck, Pin, Clock, Back, Refresh }

@Composable
private fun Glyph(kind: DeliveryArt, dpSize: Int, color: Color) {
    Canvas(Modifier.size(dpSize.dp)) {
        val factor = size.width / 24f
        scale(factor, pivot = Offset.Zero) {
            val pen = Stroke(2.dp.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            with(p) {
                when (kind) {
                    DeliveryArt.Pin -> {
                        drawCircle(color,3f, Offset(12f,10f),style=pen)
                        moveTo(12f,22f);cubicTo(1f,11f,4f,2f,12f,2f);cubicTo(20f,2f,23f,11f,12f,22f)
                    }
                    DeliveryArt.Clock -> {
                        drawCircle(color,10f,Offset(12f,12f),style=pen)
                        moveTo(12f,6f);lineTo(12f,12f);lineTo(16f,15f)
                    }
                    DeliveryArt.Truck -> {
                        addRect(Rect(2f, 6f, 14f, 16f))
                        moveTo(14f, 9f); lineTo(18f, 9f); lineTo(22f, 13f)
                        lineTo(22f, 16f); lineTo(14f, 16f)
                        for (x in listOf(7f, 17f)) drawCircle(color, 2f, Offset(x, 18f), style = pen)
                    }
                    DeliveryArt.Arrow -> {
                        moveTo(3f, 11f); lineTo(21f, 3f); lineTo(13f, 21f)
                        lineTo(11f, 13f); close()
                    }
                    DeliveryArt.Back -> { moveTo(15f,6f); lineTo(9f,12f); lineTo(15f,18f) }
                    DeliveryArt.Check -> { moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f) }
                    DeliveryArt.Refresh -> {
                        moveTo(3f, 12f); cubicTo(3f, 4f, 12f, 0f, 18.7f, 5.7f)
                        lineTo(21f, 8f); moveTo(21f, 3f); lineTo(21f, 8f); lineTo(16f, 8f)
                        moveTo(21f, 12f); cubicTo(21f, 20f, 12f, 24f, 5.3f, 18.3f)
                        lineTo(3f, 16f); moveTo(3f, 21f); lineTo(3f, 16f); lineTo(8f, 16f)
                    }
                    DeliveryArt.Home -> {
                        moveTo(3f, 10f); lineTo(12f, 3.5f); lineTo(21f, 10f); lineTo(21f, 20.5f)
                        cubicTo(21f, 21.052f, 20.552f, 21.5f, 20f, 21.5f); lineTo(4f, 21.5f)
                        cubicTo(3.448f, 21.5f, 3f, 21.052f, 3f, 20.5f); lineTo(3f, 10f)
                        moveTo(9f, 21.5f); lineTo(9f, 13.5f); lineTo(15f, 13.5f); lineTo(15f, 21.5f)
                    }
                    DeliveryArt.User -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        drawCircle(color, 3f, Offset(12f, 10f), style = pen)
                        moveTo(6.2f, 18.6f)
                        cubicTo(7.5f, 16.674f, 9.675f, 15.52f, 12f, 15.52f)
                        cubicTo(14.325f, 15.52f, 16.5f, 16.674f, 17.8f, 18.6f)
                    }
                    DeliveryArt.Grid -> for (x in listOf(3f, 14f)) for (y in listOf(3.5f, 14.5f)) {
                        drawRoundRect(color, Offset(x, y), Size(7f, 7f), CornerRadius(1f), style = pen)
                    }
                    DeliveryArt.Store -> {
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

internal enum class DeliveryMarker { Preview50, Preview51, Previous, Preview53, Preview68 }

private val big @Composable get() = LocalDensity.current.fontScale > 1.3f
private val round = RoundedCornerShape(12.dp)
private val width = Modifier.fillMaxWidth()

@Composable private fun Label(s:String, size:Int=14, line:Int=18, ink:Color=C.Ink, bold:Boolean=false) {
    Text(s, color=ink, style=style(size,line,if(bold) 600 else 400))
}

private data class DeliverySample(val number:String,val other:String,val shop:String,val amount:String,
    val street:String,val invoice:String,val second:String,val contact:String)

private val routeA = DeliverySample("DO-001","DO-002","Toko Demo Utara","Rp 5.300.385",
    "Jl. Contoh Blok A","INV-A/014","INV-A/018","Agen A")
private val routeB = DeliverySample("DO-101","DO-102","Toko Demo Sentra Timur","Rp 4.125.000",
    "Jl. Simulasi Blok Timur No. 12","INV-B/024","INV-B/028","Agen B")

@Composable private fun CardRow(id:String,h:Int,outlined:Boolean=false,gap:Int=8,
    action:(()->Unit)?=null,content:@Composable ColumnScope.()->Unit) {
    var m=width.testTag(id).heightIn(min=h.dp).background(C.Surface,round)
    if(outlined) m=m.border(1.dp,C.Line,round)
    if(action!=null) m=m.clickable(onClick=action)
    Column(m.padding(16.dp),Arrangement.spacedBy(gap.dp),content=content)
}

@Composable private fun Chip(label:String,id:String,fg:Color=C.Info,bg:Color=C.InfoBg) {
    Box(Modifier.testTag(id).background(bg,round).padding(10.dp,if(id=="sku") 3.dp else 4.dp)) {
        Label(label,12,16,fg,true)
    }
}

@Composable private fun Info(title:String,detail:String,h:Int=88) {
    CardRow("info",h,true,if(h==88 && !big) 3 else 4) {
        Label(title,15,18,bold=true)
        Label(detail,14,17,C.Mute)
    }
}

@Composable private fun Manifest(d:DeliverySample,emit:(DeliveryMarker)->Unit) {
    for(i in 0..1) {
        CardRow("manifest$i",108,action=if(i==0) ({ emit(DeliveryMarker.Preview50) }) else null) {
            Label(if(i==0) "${d.number} · ${d.shop}" else "${d.other} · Minimarket Demo",16,20,bold=true)
            Label("1 dari 4 toko",13,16,C.Mute)
            Chip("Berikutnya","next$i")
        }
    }
    Spacer(Modifier.height(72.dp))
    Column(width.testTag("short").heightIn(min=88.dp).background(C.Surface,round)
        .padding(horizontal=16.dp).padding(top=16.dp),Arrangement.spacedBy(8.dp)) {
        Label(d.number,16,20,bold=true)
        Label("1 dari 4 toko",13,16,C.Mute)
        Chip("Berikutnya","next2")
    }
    Box(Modifier.padding(top=if(big) 4.dp else 0.dp)) {
        Info("Ringkasan Muatan Armada","Total 3 Surat Jalan · 18 Karton · Nilai COD Rp 9.650.385")
    }
}

@Composable private fun Detail(d:DeliverySample) {
    CardRow("summary",108,true,4) {
        Row(width,verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.testTag("amount").weight(1f,fill=false)) { Label(d.amount,24,32,bold=true) }
            if(!big) Box(Modifier.padding(start=12.dp)) { Chip("3 SKU","sku") }
        }
        if(big) Chip("3 SKU","sku")
        Label("Total Nilai Muatan ${d.number}",14,20,C.Mute)
    }
    Row(width.testTag("outlet").heightIn(min=104.dp).background(C.Surface,round)
        .border(1.dp,C.Line,round).padding(16.dp),Arrangement.spacedBy(12.dp)) {
        Box(Modifier.sizeIn(minWidth=36.dp,minHeight=36.dp).background(C.NeutralBg,RoundedCornerShape(50)),Alignment.Center) {
            Label("1",16,22,C.Neutral,true)
        }
        Column(Modifier.weight(1f),Arrangement.spacedBy(4.dp)) {
            Row(width,verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Label(d.shop,17,24,bold=true) }
                if(!big) Chip("Selesai","done",C.Ok,C.OkBg)
            }
            if(big) Chip("Selesai","done",C.Ok,C.OkBg)
            Label(d.street,14,20,C.Mute)
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                Glyph(DeliveryArt.Clock,16,C.Mute)
                Label("09.15",14,20)
                Glyph(DeliveryArt.Pin,16,C.Mute)
                Label("0,1 km",14,20)
            }
        }
    }
}

@Composable private fun Hub(d:DeliverySample) {
    CardRow("steps",276) {
        Label("Kunjungan Delivery",16,20,bold=true)
        Label("1 dari 5 tahap",13,16,C.Mute)
        listOf("Check-in","Serah terima","Tagihan","Biaya","Selesai").forEachIndexed { i,t ->
            val status=if(i==0) "Saat ini" else "Menunggu"
            val color=if(i==0) C.Primary else C.Mute
            val m=width.heightIn(min=32.dp).testTag("step$i")
            if(big) Column(m) {
                Label("${i+1} · $t",14,17)
                Label(status,14,17,color,true)
            } else Row(m,Arrangement.SpaceBetween,Alignment.CenterVertically) {
                Label("${i+1} · $t",14,17)
                Label(status,14,17,color,true)
            }
        }
    }
    Spacer(Modifier.height(112.dp))
    Info("Rincian Muatan & PIC Toko","3 SKU (14 Krt 2 Pak) · Tagihan COD ${d.amount} · PIC: ${d.contact}",96)
}

@Composable private fun Allocation(d:DeliverySample) {
    listOf(d.invoice,d.second).forEachIndexed { i,no ->
        CardRow("bill$i",108) {
            Label(no,16,20,bold=true)
            Label("Saldo Rp250.000",13,16,C.Mute)
            Chip("Belum dipilih","open$i",C.Neutral,C.NeutralBg)
        }
        if(i==0) CardRow("payment",108) {
            Label("Metode bayar",16,20,bold=true)
            Row(width.testTag("method").background(C.Bg,round).padding(4.dp),Arrangement.spacedBy(4.dp)) {
                listOf("Tunai","Giro","Transfer").forEachIndexed { j,t ->
                    Box(Modifier.weight(1f).testTag("method$j").heightIn(min=40.dp).semantics { selected=j==0 }
                        .background(if(j==0) C.InfoBg else Color.Transparent,round),Alignment.Center) {
                        Label(t,13,16,if(j==0) C.Primary else C.Ink,j==0)
                    }
                }
            }
        }
    }
    Info("Catatan Setoran Kasir Depo","Uang tunai wajib disetor ke Admin Kasir saat closing trip armada.")
}

@Composable private fun Footer(page:Int,d:DeliverySample,emit:(DeliveryMarker)->Unit) {
    val hub=page==51
    val fg=if(hub) C.Primary else Color.White
    val marker=when(page){50->DeliveryMarker.Preview51;51->DeliveryMarker.Preview53;else->DeliveryMarker.Preview68}
    val icon=when(page){50->DeliveryArt.Arrow;51->DeliveryArt.Store;else->DeliveryArt.Check}
    val label=when(page){
        50->"Mulai pengantaran ke toko"
        51->"Mulai Serah Terima Barang (${d.number})"
        else->"Konfirmasi terima pembayaran"
    }
    Box(width.padding(16.dp,0.dp,16.dp,28.dp)) {
        Row(width.testTag("footer").heightIn(min=48.dp).background(if(hub) C.Surface else C.Primary,round)
            .border(1.dp,if(hub) C.Line else C.Primary,round).clickable { emit(marker) }.padding(16.dp,8.dp),
            Arrangement.spacedBy(8.dp,if(hub) Alignment.Start else Alignment.CenterHorizontally),Alignment.CenterVertically) {
            Glyph(icon,20,fg)
            Label(label,16,22,fg,true)
        }
    }
}


@Composable internal fun DeliveryManifestExample(page:Int,b:Boolean,emit:(DeliveryMarker)->Unit={}) {
    val d=if(b) routeB else routeA
    val title=when(page) {
        50->"Detail ${d.number}"
        51->"Hub · ${d.shop}"
        52->"Penagihan COD · ${d.number}"
        else->"Delivery · daftar DO"
    }
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(width.testTag("header").heightIn(min=if(page==49) 64.dp else 56.dp).background(C.Surface)
            .padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically) {
            if(page==49) {
                Column(Modifier.weight(1f)) {
                    Label(title,13,16,C.Mute)
                    Label(if(b) "Selamat pagi, Agen Demo Timur" else "Selamat pagi, Agen",18,24,bold=true)
                }
                Spacer(Modifier.size(10.dp).background(C.Online,round))
                Box(Modifier.width(56.dp).heightIn(min=if(big) 72.dp else 40.dp),Alignment.Center) {
                    Glyph(DeliveryArt.Refresh,24,C.Ink)
                    Box(Modifier.align(Alignment.TopEnd).padding(end=8.dp).background(C.Badge,round).padding(5.dp,1.dp)) {
                        Label("1",12,16,C.Surface,true)
                    }
                }
                Box(Modifier.size(40.dp).background(C.InfoBg,androidx.compose.foundation.shape.CircleShape),Alignment.Center) {
                    Label("A",18,22,C.Primary,true)
                }
            } else {
                val back=Modifier.size(24.dp).testTag("back")
                Box(if(page==51) back.clickable(onClickLabel="Kembali") { emit(DeliveryMarker.Previous) } else back,Alignment.Center) {
                    Glyph(DeliveryArt.Back,24,C.Ink)
                }
                Spacer(Modifier.width(12.dp))
                Label(title,18,24,bold=true)
            }
        }
        Column(width.weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(16.dp,if(page==49) 8.dp else 12.dp),Arrangement.spacedBy(12.dp)) {
            when(page) {
                49 -> Manifest(d,emit)
                50 -> Detail(d)
                51 -> Hub(d)
                else -> Allocation(d)
            }
        }
        if(page==49) Row(width.testTag("nav").height(IntrinsicSize.Min).background(C.Nav)) {
            listOf("Beranda","Delivery","HRIS","Lainnya").forEachIndexed { i,label ->
                val c=if(i==1) C.Nav else C.NavFg
                Column(Modifier.weight(1f).testTag("tab$i").semantics { selected=i==1 }.heightIn(min=64.dp)
                    .fillMaxHeight().background(if(i==1) Color.White else C.Nav),
                    Arrangement.Center,Alignment.CenterHorizontally) {
                    Glyph(listOf(DeliveryArt.Home,DeliveryArt.Truck,DeliveryArt.User,DeliveryArt.Grid)[i],24,c)
                    Label(label,12,15,c,true)
                }
            }
        } else Footer(page,d,emit)
    }
}

@Preview(widthDp=390,heightDp=844) @Composable private fun DeliveryPage49() = OdoocaTheme { DeliveryManifestExample(49,false) }

@Preview(widthDp=390,heightDp=844) @Composable private fun DeliveryPage50() = OdoocaTheme { DeliveryManifestExample(50,false) }

@Preview(widthDp=390,heightDp=844) @Composable private fun DeliveryPage51() = OdoocaTheme { DeliveryManifestExample(51,false) }

@Preview(widthDp=390,heightDp=844) @Composable private fun DeliveryPage52() = OdoocaTheme { DeliveryManifestExample(52,false) }
