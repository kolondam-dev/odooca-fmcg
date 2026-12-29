package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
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

internal enum class AllocationPage { Aging, Allocation }
internal enum class AllocationMarker { Previous, Preview68, Preview73 }

// Static examples from one outlet per fixture. No balances are computed.
internal enum class AllocationSample(val outlet: String, val total: String, val first: String,
    val second: String, val paid: String, val remaining: String, val balance: String) {
    A("Minimarket Contoh","3.750.000","INV/TEST/014","INV/TEST/020","750.000","500.000","250.000"),
    B("Toko Simulasi Cabang Timur","5.450.000","INV/TEST/027","INV/TEST/031","950.000","1.500.000","350.000")
}

@Composable
private fun AllocationSummary(sample: AllocationSample, allocation: Boolean) {
    val large = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
    Box(Modifier.fillMaxWidth().heightIn(min = 108.dp).testTag("summary")
        .background(C.Surface,panel).border(1.dp,C.Line,panel).padding(16.dp)) {
        @Composable fun Paid() {
            Copy("Lunas",12,16,color = C.Ok,modifier = Modifier.testTag("paid")
                .background(C.OkBg,round).widthIn(min = 55.dp).padding(vertical = 3.dp),centered = true)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Copy("Rp "+if (allocation) sample.paid else sample.total,24,32,700,modifier = Modifier.testTag("amount"))
            Copy(if (allocation) "Nominal Pembayaran Diterima" else "Total Saldo Piutang Toko",14,20,400,C.Mute)
            if (large && allocation) Paid()
        }
        if (!large && allocation) Box(Modifier.align(Alignment.TopEnd)) { Paid() }
    }
}

@Composable
private fun AllocationInvoice(index: Int, label: String, balance: String) {
    Column(Modifier.fillMaxWidth().heightIn(min = 108.dp).testTag("invoice"+index)
        .background(C.Surface,panel).padding(start = 16.dp,end = 16.dp,top = 16.dp)) {
        Copy(label,16,19,modifier = Modifier.fillMaxWidth().heightIn(min = 39.dp).testTag("title"+index))
        Spacer(Modifier.height(8.dp))
        Copy("Saldo Rp"+balance,13,16,400,C.Mute,Modifier.fillMaxWidth().testTag("balance"+index))
        Spacer(Modifier.height(5.dp))
        Copy("Belum dipilih",12,16,color = C.Neutral,modifier = Modifier
            .testTag("status"+index).background(C.NeutralBg,round).widthIn(min = 95.dp).padding(vertical = 4.dp),centered = true)
    }
}

@Composable
private fun AllocationMethod() {
    Column(Modifier.fillMaxWidth().heightIn(min = 108.dp).testTag("method")
        .background(C.Surface,panel).padding(16.dp),Arrangement.spacedBy(8.dp)) {
        Copy("Metode bayar",16,20)
        Row(Modifier.fillMaxWidth().testTag("options").background(C.Bg,panel).padding(4.dp),
            Arrangement.spacedBy(4.dp)) {
            listOf("Tunai","Giro","Transfer").forEachIndexed { index, label ->
                Box(Modifier.weight(1f).heightIn(min = 40.dp).testTag(label)
                    .semantics { selected = index == 0 }
                    .background(if (index == 0) C.InfoBg else C.Bg,RoundedCornerShape(10.dp)),Alignment.Center) {
                    Copy(label,13,16,if (index == 0) 600 else 400,if (index == 0) C.Info else C.Ink,centered = true)
                }
            }
        }
    }
}

@Composable
internal fun AllocationExample(board: AllocationPage, sample: AllocationSample,
    event: (AllocationMarker) -> Unit = {}) {
    val allocation = board == AllocationPage.Allocation
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("header").background(C.Surface)
            .border(1.dp,C.Line).padding(horizontal = 16.dp),Arrangement.spacedBy(12.dp),Alignment.CenterVertically) {
            Canvas(Modifier.size(24.dp).testTag("back").semantics { contentDescription = "Kembali" }
                .clickable(role = Role.Button) { event(AllocationMarker.Previous) }) {
                drawLine(C.Ink,center+androidx.compose.ui.geometry.Offset(3.dp.toPx(),-6.dp.toPx()),
                    center-androidx.compose.ui.geometry.Offset(3.dp.toPx(),0f),2.dp.toPx(),StrokeCap.Round)
                drawLine(C.Ink,center-androidx.compose.ui.geometry.Offset(3.dp.toPx(),0f),
                    center+androidx.compose.ui.geometry.Offset(3.dp.toPx(),6.dp.toPx()),2.dp.toPx(),StrokeCap.Round)
            }
            Copy(if (allocation) "Alokasi pembayaran" else "Aging piutang toko",18,24,700)
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(16.dp,12.dp),Arrangement.spacedBy(12.dp)) {
            AllocationSummary(sample,allocation)
            AllocationInvoice(0,if (allocation) "Faktur "+sample.first+": Alokasi Rp "+sample.paid+" (Lunas)"
                else sample.first+" · Rp "+sample.paid+" (Lewat 18 hari · Overdue)",sample.balance)
            AllocationInvoice(1,if (allocation) "Faktur "+sample.second+": Alokasi Rp 0 (Sisa Rp "+sample.remaining+")"
                else sample.second+" · Rp "+sample.remaining+" (Lewat 4 hari · Overdue)",sample.balance)
            if (allocation) AllocationMethod()
        }
        Box(Modifier.fillMaxWidth().testTag("footer").padding(16.dp,0.dp,16.dp,28.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("next").background(C.Primary,panel)
                .clickable(role = Role.Button) {
                    event(if (allocation) AllocationMarker.Preview73 else AllocationMarker.Preview68)
                }.padding(8.dp),Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),Alignment.CenterVertically) {
                if (allocation) Canvas(Modifier.size(20.dp)) {
                    val bend = androidx.compose.ui.geometry.Offset(8.dp.toPx(),14.dp.toPx())
                    drawLine(C.Surface,androidx.compose.ui.geometry.Offset(4.dp.toPx(),10.dp.toPx()),bend,1.7.dp.toPx(),StrokeCap.Round)
                    drawLine(C.Surface,bend,androidx.compose.ui.geometry.Offset(16.dp.toPx(),6.dp.toPx()),1.7.dp.toPx(),StrokeCap.Round)
                }
                Copy(if (allocation) "Simpan tanda terima & cetak kuitansi" else "Alokasikan pembayaran faktur",
                    15,22,color = C.Surface,centered = true)
            }
        }
    }
}

@Preview(widthDp = 390,heightDp = 844)
@Composable private fun AgingSample() { OdoocaTheme { AllocationExample(AllocationPage.Aging,AllocationSample.A) } }
@Preview(widthDp = 390,heightDp = 844)
@Composable private fun AllocationSampleScreen() { OdoocaTheme { AllocationExample(AllocationPage.Allocation,AllocationSample.A) } }
