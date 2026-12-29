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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

private val panel = RoundedCornerShape(14.dp)
private enum class MenuArt { Home, Store, User, Grid, Clock, Doc, Wallet, Info, Back, Next, Refresh }

@Composable
private fun Glyph(kind: MenuArt, dpSize: Int, color: Color) {
    Canvas(Modifier.size(dpSize.dp)) {
        val factor = size.width / 24f
        scale(factor, pivot = Offset.Zero) {
            val pen = Stroke(2.dp.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            with(p) {
                when (kind) {
                    MenuArt.Clock, MenuArt.Info -> {
                        drawCircle(color,10f,Offset(12f,12f),style=pen)
                        if(kind==MenuArt.Clock) { moveTo(12f,6f);lineTo(12f,12f);lineTo(16f,14f) }
                        else { moveTo(12f,11f);lineTo(12f,16f);drawCircle(color,1f,Offset(12f,8f)) }
                    }
                    MenuArt.Doc -> {
                        moveTo(4f,2f);lineTo(14f,2f);lineTo(20f,8f);lineTo(20f,22f);lineTo(4f,22f);close()
                        moveTo(14f,2f);lineTo(14f,8f);lineTo(20f,8f)
                        for(y in listOf(12f,16f)){moveTo(8f,y);lineTo(16f,y)}
                    }
                    MenuArt.Wallet -> {
                        addRoundRect(RoundRect(Rect(3f,6f,21f,21f),CornerRadius(2f)))
                        moveTo(3f,8f);lineTo(3f,3f);lineTo(19f,3f);lineTo(19f,6f)
                        addRoundRect(RoundRect(Rect(16f,12f,22f,16f),CornerRadius(2f)))
                    }
                    MenuArt.Back -> {moveTo(15f,6f);lineTo(9f,12f);lineTo(15f,18f)}
                    MenuArt.Next -> {moveTo(9f,6f);lineTo(15f,12f);lineTo(9f,18f)}
                    MenuArt.Refresh -> {
                        moveTo(3f, 12f); cubicTo(3f, 4f, 12f, 0f, 18.7f, 5.7f)
                        lineTo(21f, 8f); moveTo(21f, 3f); lineTo(21f, 8f); lineTo(16f, 8f)
                        moveTo(21f, 12f); cubicTo(21f, 20f, 12f, 24f, 5.3f, 18.3f)
                        lineTo(3f, 16f); moveTo(3f, 21f); lineTo(3f, 16f); lineTo(8f, 16f)
                    }
                    MenuArt.Home -> {
                        moveTo(3f, 10f); lineTo(12f, 3.5f); lineTo(21f, 10f); lineTo(21f, 20.5f)
                        cubicTo(21f, 21.052f, 20.552f, 21.5f, 20f, 21.5f); lineTo(4f, 21.5f)
                        cubicTo(3.448f, 21.5f, 3f, 21.052f, 3f, 20.5f); lineTo(3f, 10f)
                        moveTo(9f, 21.5f); lineTo(9f, 13.5f); lineTo(15f, 13.5f); lineTo(15f, 21.5f)
                    }
                    MenuArt.User -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        drawCircle(color, 3f, Offset(12f, 10f), style = pen)
                        moveTo(6.2f, 18.6f)
                        cubicTo(7.5f, 16.674f, 9.675f, 15.52f, 12f, 15.52f)
                        cubicTo(14.325f, 15.52f, 16.5f, 16.674f, 17.8f, 18.6f)
                    }
                    MenuArt.Grid -> for (x in listOf(3f, 14f)) for (y in listOf(3.5f, 14.5f)) {
                        drawRoundRect(color, Offset(x, y), Size(7f, 7f), CornerRadius(1f), style = pen)
                    }
                    MenuArt.Store -> {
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

internal enum class ActivityMarker { Preview61, Preview62, Preview43, Preview45, Previous, Preview71 }

private val wide = Modifier.fillMaxWidth()
private fun Modifier.event(marker:ActivityMarker?, emit:(ActivityMarker)->Unit) =
    if(marker==null) this else clickable { emit(marker) }

@Composable private fun More(b:Boolean,emit:(ActivityMarker)->Unit) {
    val titles=listOf("Antrean sinkronisasi","Riwayat aktivitas","Riwayat pengajuan","Uang lapangan","Profil & sesi","Tentang aplikasi")
    val notes=listOf("1 transaksi siap kirim","Log kejadian detik WITA","Diskon & dispensasi kredit",
        "Saldo kas kecil Rp 350.000",if(b) "Demo B · Salesman Canvass" else "Demo A · Salesman Canvass","Odooca FMCG v19.0.2")
    val icons=listOf(MenuArt.Refresh,MenuArt.Clock,MenuArt.Doc,MenuArt.Wallet,MenuArt.User,MenuArt.Info)
    val links=listOf(ActivityMarker.Preview61,ActivityMarker.Preview62,ActivityMarker.Preview43,ActivityMarker.Preview45)
    titles.forEachIndexed { i,title ->
        if(i==4) Spacer(Modifier.height(12.dp))
        Row(Modifier.width(326.dp).heightIn(min=40.dp).testTag("row$i").event(links.getOrNull(i),emit),
            Arrangement.spacedBy(12.dp),Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(C.NeutralBg,RoundedCornerShape(10.dp)),Alignment.Center) {
                Glyph(icons[i],24,C.Ink)
            }
            Column(Modifier.weight(1f),Arrangement.spacedBy(2.dp)) {
                Copy(title,15,18)
                Copy(notes[i],13,16,400,C.Mute)
            }
            Glyph(MenuArt.Next,20,C.Mute)
        }
        if(i<5) Spacer(Modifier.height(12.dp))
    }
}

@Composable private fun Tabs() {
    val labels=listOf("Beranda","Sales","HRIS","Lainnya")
    val icons=listOf(MenuArt.Home,MenuArt.Store,MenuArt.User,MenuArt.Grid)
    val measure=androidx.compose.ui.text.rememberTextMeasurer()
    val widths=labels.map { measure.measure(it,style(12,15,600)).size.width.toFloat() }
    BoxWithConstraints(wide.testTag("nav").background(C.Nav)) {
        val equal=widths.max()*4<=constraints.maxWidth
        Row(wide.height(IntrinsicSize.Min)) {
            labels.forEachIndexed { i,label ->
                val fg=if(i==3) C.Nav else C.NavFg
                Column(Modifier.weight(if(equal) 1f else widths[i]).heightIn(min=64.dp).fillMaxHeight()
                    .semantics { selected=i==3 }.background(if(i==3) C.Surface else C.Nav),
                    Arrangement.spacedBy(4.dp,Alignment.CenterVertically),Alignment.CenterHorizontally) {
                    Glyph(icons[i],24,fg)
                    Copy(label,12,15,color=fg)
                }
            }
        }
    }
}

@Composable private fun Record(i:Int,title:String,detail:String,queue:Boolean=false) {
    val ok=!queue && i>=3
    Column(wide.testTag("row$i").heightIn(min=if(queue) 164.dp else 108.dp)
        .background(C.Surface,panel).padding(16.dp),Arrangement.spacedBy(8.dp)) {
        Copy(title,16,20)
        Copy(detail,13,16,400,C.Mute)
        Copy(when { queue->"Draf tersimpan";ok->"Terverifikasi";else->"Draf di perangkat" },
            12,16,600,if(ok) C.Ok else C.Neutral,
            Modifier.background(if(ok) C.OkBg else C.NeutralBg,RoundedCornerShape(50)).padding(10.dp,4.dp))
        if(queue) Box(wide.testTag("resume$i").heightIn(min=48.dp).border(1.dp,C.Border,panel),Alignment.Center) {
            Copy("Lanjutkan draf",15,22,color=C.Primary)
        }
    }
}

@Composable private fun Queue(store:String,amount:String) {
    Box(wide.testTag("banner").background(C.WarnBg,panel).padding(16.dp,12.dp)) {
        Copy("Offline. Transaksi tersimpan lokal dan otomatis dikirim saat online.",13,18,600,C.Warn,Modifier.testTag("message"))
    }
    Column(wide.offset(y=(-6).dp),Arrangement.spacedBy(12.dp)) {
        Record(0,"Order · $store (Rp $amount)","Perangkat · 09.24.16 WITA",true)
        Record(1,"Realisasi BBM · Rp 150.000","Perangkat · 09.24.16 WITA",true)
    }
}

@Composable private fun History(store:String,amount:String,b:Boolean) {
    val code=if(b) "101" else "001"
    Column(wide,Arrangement.spacedBy(12.dp)) {
        Record(0,"08.15.22 WITA · Check-in","$store · Foto outlet")
        Record(1,"08.45.10 WITA · Kirim SO #$code","Rp $amount · $store")
        Record(2,"09.12.04 WITA · Check-out","$store · Foto penutup")
        Record(3,"10.05.12 WITA · Penagihan COD","INV/2026/014 · $store")
        Record(4,"10.14.22 WITA · Serah terima POD","DO-$code · $store")
        Record(5,"11.30.05 WITA · Sync outbox berhasil","3 transaksi terkirim ke server")
    }
}

@Composable internal fun ActivityHistoryExample(page:Int,b:Boolean,emit:(ActivityMarker)->Unit={}) {
    val store=if(b) "Toko Demo Timur" else "Toko Demo"
    val amount=if(b) "1.575.000" else "5.300.385"
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(wide.testTag("header").heightIn(min=56.dp).background(C.Surface).border(1.dp,C.Line)
            .padding(horizontal=16.dp),Arrangement.spacedBy(12.dp),Alignment.CenterVertically) {
            if(page!=60) Box(Modifier.size(24.dp).testTag("back")
                .event(if(page==61) ActivityMarker.Previous else null,emit)) { Glyph(MenuArt.Back,24,C.Ink) }
            Copy(listOf("Lainnya","Antrean sinkronisasi","Riwayat aktivitas")[page-60],18,24,700)
        }
        Column(wide.weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(16.dp,if(page==60) 28.dp else 12.dp)) {
            when(page) {
                60 -> More(b,emit)
                61 -> Queue(store,amount)
                62 -> History(store,amount,b)
            }
        }
        if(page==60) {
            Box(wide.padding(horizontal=16.dp).heightIn(min=44.dp).testTag("footer").background(C.BadBg,panel),
                Alignment.Center) { Copy("Keluar akun",15,22,color=C.Bad) }
            Spacer(Modifier.height(32.dp))
            Tabs()
        }
        if(page==61) {
            Row(wide.padding(horizontal=16.dp).heightIn(min=48.dp).testTag("footer").background(C.Primary,panel)
                .event(ActivityMarker.Preview71,emit).padding(8.dp),
                Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),Alignment.CenterVertically) {
                Glyph(MenuArt.Refresh,20,C.Surface)
                Copy("Kirim antrean sekarang",15,22,700,C.Surface,centered=true)
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}
@Preview(widthDp=390,heightDp=844) @Composable private fun Activity60() = OdoocaTheme { ActivityHistoryExample(60,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Activity61() = OdoocaTheme { ActivityHistoryExample(61,false) }
@Preview(widthDp=390,heightDp=844) @Composable private fun Activity62() = OdoocaTheme { ActivityHistoryExample(62,false) }
