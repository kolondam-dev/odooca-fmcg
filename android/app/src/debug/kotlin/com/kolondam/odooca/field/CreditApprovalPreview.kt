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
import androidx.compose.ui.draw.drawBehind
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

internal enum class CreditScene { Order, Request, Tiers, Audit }
internal enum class CreditMarker { Previous, Preview64, Preview65, Preview66, Preview67 }
internal enum class CreditSample(val outlet: String, val overdue: String, val invoice: String,
    val reason: String, val discount: String, val order: String, val time: String) {
    A("Minimarket Contoh","1.250.000","INV/TEST/014","Owner komitmen transfer sore ini","8%","SO #042","10.05"),
    B("Toko Simulasi Cabang Timur","2.450.000","INV/TEST/027","Toko menjanjikan transfer besok pagi","9%","SO #073","11.15")
}

private val card = Modifier.fillMaxWidth().background(C.Surface,panel).border(1.dp,C.Line,panel)
private fun Modifier.marker(action: (() -> Unit)?) =
    if (action == null) this else clickable(role = Role.Button, onClick = action)

@Composable
private fun Symbol(kind: String, ink: Color, side: Int = 20) {
    Canvas(Modifier.size(side.dp)) {
        scale(size.width/24f,pivot = Offset.Zero) {
            fun line(a: Int,b: Int,c: Int,d: Int) = drawLine(ink,Offset(a.toFloat(),b.toFloat()),
                Offset(c.toFloat(),d.toFloat()),2f,StrokeCap.Round)
            when (kind) {
                "back" -> { line(15,6,9,12); line(9,12,15,18) }
                "store" -> {
                    drawRect(ink,Offset(3f,10f),Size(18f,10f),style = Stroke(2f))
                    line(3,10,5,4); line(5,4,19,4); line(19,4,21,10)
                    line(9,8,9,12); line(15,8,15,12); line(12,16,12,20)
                }
                "photo" -> {
                    drawRoundRect(ink,Offset(2f,6f),Size(20f,13f),CornerRadius(2f),style = Stroke(1.6f))
                    drawCircle(ink,3f,Offset(12f,12f),style = Stroke(1.6f)); line(9,4,15,4)
                }
                "pen" -> {
                    line(12,20,20,20); line(4,20,5,15); line(5,15,16,4)
                    line(16,4,20,8); line(20,8,9,19); line(9,19,4,20)
                }
                "check" -> { line(5,12,10,17); line(10,17,20,7) }
                else -> { line(5,5,19,19); line(5,19,19,5) }
            }
        }
    }
}

@Composable
private fun CreditButton(label: String, tag: String, icon: String = "", action: (() -> Unit)? = null) {
    val ink = when (tag) { "ask" -> C.Primary; "locked" -> Color(0xFF8C9BA8); else -> C.Surface }
    val fill = when (tag) { "ask" -> C.Surface; "locked" -> C.Disabled; else -> C.Primary }
    Row(Modifier.fillMaxWidth().heightIn(min = if (icon == "check") 56.dp else 48.dp)
        .testTag(tag).background(fill,panel).then(if (tag == "locked") Modifier.semantics { disabled() } else Modifier.marker(action)).padding(8.dp),
        Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),Alignment.CenterVertically) {
        if (icon.isNotEmpty()) Symbol(icon,ink)
        Copy(label,15,22,color = ink,centered = true)
    }
}

@Composable
private fun Summary(value: String, label: String, tag: String = "summary", pill: String = "") {
    val wide = LocalDensity.current.fontScale > 1.3f
    Box(card.heightIn(min = 108.dp).testTag(tag).padding(start = 16.dp,top = 16.dp,end = 6.dp,bottom = 8.dp)) {
        @Composable fun Status() {
            val late = pill == "Overdue"
            Copy(pill,12,16,color = C.Bad,modifier = Modifier.testTag("pill").background(C.BadBg,round)
                .widthIn(min = if (late) 55.dp else 88.dp).padding(vertical = if (late) 3.dp else 4.dp),centered = true)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Copy(value,24,32,700,modifier = Modifier.testTag("value"+tag))
            Copy(label,14,20,400,C.Mute)
            if (wide && pill.isNotEmpty()) Status()
        }
        if (!wide && pill.isNotEmpty()) {
            Box(Modifier.align(Alignment.TopEnd).padding(end = 10.dp)) { Status() }
        }
    }
}

@Composable
private fun CreditField(label: String, hint: String) {
    Column(Modifier.fillMaxWidth().testTag("field"),verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Copy(label,13,18)
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(C.Surface,RoundedCornerShape(10.dp))
            .border(1.dp,Color(0xFFC3D2E4),RoundedCornerShape(10.dp)).padding(start = 14.dp,end = 6.dp),
            contentAlignment = Alignment.CenterStart) { Copy(hint,15,22,400,C.DisabledFg) }
        Copy("Teks bantuan",12,16,400,C.Mute)
    }
}

@Composable
private fun CreditBanner(text: String, bad: Boolean) {
    Box(Modifier.fillMaxWidth().heightIn(min = 42.dp).testTag("banner")
        .background(if (bad) C.BadBg else C.WarnBg,panel).padding(16.dp,3.dp),Alignment.CenterStart) {
        Copy(text,13,18,color = if (bad) C.Bad else C.Warn)
    }
}

@Composable
private fun PromisePreview() {
    Column(Modifier.fillMaxWidth().testTag("calendar").background(C.Surface,panel).padding(16.dp,16.dp,16.dp,0.dp)) {
        Copy("Janji bayar",16,20)
        Copy("November 2026",13,16,400,C.Mute,Modifier.padding(vertical = 8.dp))
        // Visible calendar rows only. Dates are static examples.
        val large = LocalDensity.current.fontScale > 1.3f
        val grid = if (large) Modifier.horizontalScroll(rememberScrollState()).width(504.dp) else Modifier
        Column(Modifier.fillMaxWidth().background(C.Bg,RoundedCornerShape(10.dp))
            .testTag("weekGrid").then(grid).padding(8.dp,8.dp,8.dp,0.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Sen Sel Rab Kam Jum Sab Min","- - - - - - 01","02 03 04 05 06 07 08",
                "09 10 11 12 13 14 15","16 17 18 19 20 21 22").forEachIndexed { i, week ->
                Row(Modifier.fillMaxWidth().heightIn(min = if (i == 4) 32.dp else 34.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    week.split(" ").forEach { day ->
                        if (day == "-") Spacer(Modifier.weight(1f))
                        else Copy(day,14,17,if (i == 0) 600 else 400,modifier = Modifier.weight(1f),centered = true)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Column(Modifier.fillMaxWidth().heightIn(min = 80.dp).testTag("photo").drawBehind {
        drawRoundRect(Color(0xFFC3D2E4),cornerRadius = CornerRadius(14.dp.toPx()),
            style = Stroke(2.dp.toPx(),pathEffect = PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(),12.dp.toPx()))))
    },horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp,Alignment.CenterVertically)) {
        Symbol("photo",C.Primary,28)
        Copy("Foto bukti komitmen / transfer pending",14,20,color = C.Primary,centered = true)
    }
}

@Composable
private fun Decision(ok: Boolean, label: String) {
    val key = if (ok) "approved" else "rejected"
    Row(Modifier.fillMaxWidth().testTag(key),Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(28.dp).testTag(key+"Icon").background(if (ok) C.Ok else C.Bad,round),Alignment.Center) {
            Symbol(if (ok) "check" else "cross",C.Surface)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Copy(label,15,22)
            Copy("Masuk 08.02 WITA",13,18,400,C.Mute)
        }
    }
}

// Prototype reference only. The locked button has no interaction.
internal val lockedOrderReference = CreditMarker.Preview64

@Composable
internal fun CreditExample(scene: CreditScene, sample: CreditSample, event: (CreditMarker) -> Unit = {}) {
    val order = scene == CreditScene.Order
    val audit = scene == CreditScene.Audit
    val title = when (scene) {
        CreditScene.Order -> "Order · "+sample.outlet
        CreditScene.Request -> "Dispensasi kredit"
        CreditScene.Tiers -> "Pratinjau jenjang approval"
        CreditScene.Audit -> "Audit approval · "+sample.order
    }
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("header").background(C.Surface)
            .border(1.dp,C.Line).padding(horizontal = 16.dp),Arrangement.spacedBy(12.dp),Alignment.CenterVertically) {
            Box(Modifier.testTag("back").marker(if (order) null else { { event(CreditMarker.Previous) } })
                .semantics { contentDescription = "Kembali" }) { Symbol("back",C.Ink,24) }
            Copy(title,18,24,700)
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(16.dp,12.dp)) {
            when (scene) {
                CreditScene.Order -> {
                    CreditBanner("Pemesanan Diblokir · Toko menunggak 2 faktur jatuh tempo (Total Rp "+sample.overdue+")",true)
                    Spacer(Modifier.height(14.dp))
                    Summary("18 Hari · "+sample.invoice,"Faktur Tertua Lewat Jatuh Tempo")
                    Spacer(Modifier.height(12.dp))
                    Column(card.heightIn(min = 100.dp).testTag("credit").padding(16.dp,16.dp,16.dp,4.dp),
                        Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 24.dp),Arrangement.spacedBy(8.dp),Alignment.CenterVertically) {
                            Symbol("store",C.Primary)
                            Copy("Plafon Kredit Terlampaui",15,22,color = C.Primary,modifier = Modifier.weight(1f))
                            Copy("09.15",14,20,400,C.Mute)
                        }
                        Copy(sample.outlet,17,24,700)
                        Copy("Limit Rp 10 Jt · Terpakai Rp 12.450.000",14,20,400,C.Mute)
                    }
                }
                CreditScene.Request -> {
                    Summary("Rp "+sample.overdue,"Total Tagihan Overdue Toko",pill = "Overdue")
                    Spacer(Modifier.height(12.dp))
                    CreditField("Alasan Permohonan Dispensasi",sample.reason)
                    Spacer(Modifier.height(12.dp))
                    PromisePreview()
                }
                CreditScene.Tiers -> {
                    CreditBanner("Order memerlukan 2 jenjang persetujuan sebelum diproses gudang",false)
                    Spacer(Modifier.height(14.dp))
                    Summary("Diskon "+sample.discount+" (Plafon SPV: 5%)","Jenjang 1 · Supervisor Sales")
                    Spacer(Modifier.height(12.dp))
                    Summary("Plafon Kredit Terlampaui","Jenjang 2 · Branch Manager","tier2")
                    Spacer(Modifier.height(12.dp))
                    CreditField("Catatan permohonan untuk SPV dan Branch Manager","Catatan dispensasi khusus ke Branch Manager")
                    Spacer(Modifier.height(24.dp))
                    CreditButton("Kirim order untuk persetujuan","next","check") { event(CreditMarker.Preview66) }
                }
                CreditScene.Audit -> {
                    Summary(sample.order,"Status Keputusan Approval",pill = "Ditolak BM")
                    Spacer(Modifier.height(12.dp))
                    Decision(true,"Tier 1: Disetujui (SPV 09.12)")
                    Spacer(Modifier.height(12.dp))
                    Decision(false,"Tier 2: Ditolak (BM "+sample.time+")")
                }
            }
        }
        if (scene != CreditScene.Tiers) {
            Column(Modifier.fillMaxWidth().testTag("footer").padding(16.dp,0.dp,16.dp,28.dp),Arrangement.spacedBy(8.dp)) {
                if (order) {
                    CreditButton("Minta dispensasi khusus ke SPV","ask")
                    CreditButton("Kirim order (Terkunci piutang)","locked")
                } else if (audit) {
                    CreditButton("Koreksi Order & Ajukan Ulang","next","pen") { event(CreditMarker.Preview67) }
                } else CreditButton("Kirim permohonan ke Supervisor","next") { event(CreditMarker.Preview65) }
            }
        }
    }
}

@Preview(widthDp = 390,heightDp = 844)
@Composable private fun BlockedOrder() { OdoocaTheme { CreditExample(CreditScene.Order,CreditSample.A) } }
@Preview(widthDp = 390,heightDp = 844)
@Composable private fun CreditRequest() { OdoocaTheme { CreditExample(CreditScene.Request,CreditSample.A) } }
@Preview(widthDp = 390,heightDp = 844)
@Composable private fun CreditTiers() { OdoocaTheme { CreditExample(CreditScene.Tiers,CreditSample.A) } }
@Preview(widthDp = 390,heightDp = 844)
@Composable private fun CreditAudit() { OdoocaTheme { CreditExample(CreditScene.Audit,CreditSample.A) } }
