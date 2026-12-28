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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

internal enum class DailyBoard { Running, Failed, Locked }
internal enum class DailyMarker { PreviewHome21, PreviewFailure18, PreviewRunning17, PreviewLocked19 }

private val syncPanel = RoundedCornerShape(14.dp)
private val syncRound = RoundedCornerShape(50)
private enum class SyncArt(val side: Int) { Back(24), Refresh(20), Alert(20), Lock(16), Check(24) }

@Composable
private fun SyncSymbol(art: SyncArt, color: Color) {
    Canvas(Modifier.size(art.side.dp)) {
        scale(density, pivot = Offset.Zero) {
            val stroke = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val path = Path().apply {
                when (art) {
                    SyncArt.Back -> { moveTo(15f, 18f); lineTo(9f, 12f); lineTo(15f, 6f) }
                    SyncArt.Check -> {
                        moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f)
                    }
                    SyncArt.Lock -> {
                        drawRoundRect(color, Offset(2f, 7.333f), Size(12f, 7.334f), CornerRadius(2f), style = stroke)
                        moveTo(4.667f, 7.333f); lineTo(4.667f, 4.667f)
                        cubicTo(4.667f, 2.826f, 6.159f, 1.333f, 8f, 1.333f)
                        cubicTo(9.841f, 1.333f, 11.333f, 2.826f, 11.333f, 4.667f)
                        lineTo(11.333f, 7.333f)
                    }
                    SyncArt.Alert -> {
                        moveTo(18.108f, 15f); lineTo(11.442f, 3.333f)
                        cubicTo(11.146f, 2.811f, 10.592f, 2.488f, 9.992f, 2.488f)
                        cubicTo(9.392f, 2.488f, 8.838f, 2.811f, 8.542f, 3.333f)
                        lineTo(1.875f, 15f)
                        cubicTo(1.576f, 15.518f, 1.577f, 16.157f, 1.879f, 16.673f)
                        cubicTo(2.18f, 17.19f, 2.735f, 17.505f, 3.333f, 17.5f)
                        lineTo(16.667f, 17.5f)
                        cubicTo(17.262f, 17.5f, 17.812f, 17.182f, 18.109f, 16.666f)
                        cubicTo(18.406f, 16.15f, 18.406f, 15.516f, 18.108f, 15f)
                        moveTo(10f, 7.5f); lineTo(10f, 10.833f)
                        moveTo(10f, 14.167f); lineTo(10.01f, 14.167f)
                    }
                    SyncArt.Refresh -> {
                        moveTo(2.5f, 10f)
                        cubicTo(2.5f, 5.858f, 5.858f, 2.5f, 10f, 2.5f)
                        cubicTo(12.08f, 2.512f, 14.077f, 3.316f, 15.583f, 4.75f)
                        lineTo(17.5f, 6.667f)
                        moveTo(17.5f, 2.5f); lineTo(17.5f, 6.667f); lineTo(13.333f, 6.667f)
                        moveTo(17.5f, 10f)
                        cubicTo(17.5f, 14.142f, 14.142f, 17.5f, 10f, 17.5f)
                        cubicTo(7.92f, 17.488f, 5.923f, 16.684f, 4.417f, 15.25f)
                        lineTo(2.5f, 13.333f)
                        moveTo(2.5f, 17.5f); lineTo(2.5f, 13.333f); lineTo(6.667f, 13.333f)
                    }
                }
            }
            drawPath(path, color, style = stroke)
        }
    }
}

private fun Modifier.syncCard() = fillMaxWidth().background(C.Surface, syncPanel).border(1.dp, C.Line, syncPanel)

@Composable
private fun ProgressExample(running: Boolean, failure: () -> Unit) {
    Column(Modifier.syncCard().testTag("syncProgress").heightIn(min = 110.dp)
        .then(if (running) Modifier.clickable(onClick = failure) else Modifier)
        .padding(16.dp), Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (running) SyncSymbol(SyncArt.Refresh, C.Primary) else SyncSymbol(SyncArt.Alert, C.Bad)
            Text(if (running) "Menyiapkan data kerja" else "Sync belum selesai", color = C.Ink, style = style(15, 22, 600))
        }
        Box(Modifier.fillMaxWidth().height(8.dp).testTag("track").background(if (running) C.NeutralBg else C.BadBg, syncRound)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(if (running) .60f else .35f).testTag("fill")
                .background(if (running) C.Primary else C.Bad, syncRound))
        }
        Text(if (running) "Mengunduh tagihan outlet · 3/5" else "Koneksi terputus · coba lagi",
            color = C.Mute, style = style(13, 18, 400))
    }
}

@Composable
private fun SyncStepsExample(running: Boolean, sample: RouteSample) {
    val titles = listOf("Outlet & PJP hari ini", "Produk, harga & stok sistem", "Tagihan (AR) outlet",
        "SKU riwayat order per toko", "Program diskon & budget")
    val details = listOf("${sample.names.size} outlet", "150 SKU", if (running) "Mengunduh…" else "Selesai diunduh",
        if (running) "Menunggu" else "Koneksi terputus", "Menunggu")
    Column(Modifier.syncCard().testTag("steps").padding(16.dp), Arrangement.spacedBy(14.dp)) {
        titles.forEachIndexed { i, title ->
            val active = running && i == 2
            val error = !running && i == 3
            Row(Modifier.fillMaxWidth().testTag("stage$i"), Arrangement.spacedBy(12.dp)) {
                val bg = if (active) C.Primary else if (i < 3) C.Ok else C.NeutralBg
                Box(Modifier.defaultMinSize(28.dp, 28.dp).background(bg, syncRound), Alignment.Center) {
                    when {
                        active -> Text("2", color = C.Surface, style = style(14, 20, 700))
                        i < 3 -> SyncSymbol(SyncArt.Check, C.Surface)
                        else -> SyncSymbol(SyncArt.Lock, C.Neutral)
                    }
                }
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Text(title, style = style(15, 22, 600),
                        color = if (error) C.Bad else if (i < 3) C.Ink else C.Mute)
                    Text(details[i], style = style(13, 18, 400), color = if (error) C.Bad else C.Mute)
                }
                if (active) Text("Wajib", Modifier.background(C.WarnBg, syncRound)
                    .padding(horizontal = 10.dp, vertical = 4.dp), color = C.Warn, style = style(12, 16, 600))
            }
        }
    }
}

@Composable
private fun DailyFooter(board: DailyBoard, emit: (DailyMarker) -> Unit) {
    val running = board == DailyBoard.Running
    val locked = board == DailyBoard.Locked
    Column(Modifier.fillMaxWidth().testTag("actionBar").background(C.Surface).border(1.dp, C.Line)
        .then(if (running) Modifier.clickable { emit(DailyMarker.PreviewHome21) } else Modifier)
        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp), Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().testTag(if (running) "startVisit" else "retry").heightIn(min = 56.dp)
            .background(if (running) C.Disabled else C.Primary, syncPanel)
            .then(if (running) Modifier else Modifier.clickable { emit(DailyMarker.PreviewRunning17) })
            .padding(horizontal = 12.dp, vertical = 8.dp),
            Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            if (!running) SyncSymbol(SyncArt.Refresh, C.Surface)
            Text(if (running) "Mulai kunjungan" else "Ulangi sinkron", color = if (running) C.DisabledFg else C.Surface,
                style = style(15, 22, 600), textAlign = TextAlign.Center)
        }
        if (!running) {
            Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("offline")
                .border(1.dp, if (locked) C.Line else C.Border, syncPanel)
                .then(if (locked) Modifier.semantics { disabled() }
                    else Modifier.clickable { emit(DailyMarker.PreviewLocked19) })
                .padding(8.dp), Alignment.Center) {
                Text("Lanjut offline", color = if (locked) C.DisabledFg else C.Primary, style = style(15, 22, 600))
            }
            Text(if (locked) "Lanjut offline tersedia setelah tagihan (AR) selesai diunduh."
                else "Memakai data terakhir: SKU riwayat dan budget diskon bisa tidak terbaru.",
                Modifier.fillMaxWidth().testTag("note").heightIn(min = 32.dp), color = C.Mute, style = style(13, 16, 400))
        }
    }
}

@Composable
internal fun DailySyncExample(board: DailyBoard, sample: RouteSample, emit: (DailyMarker) -> Unit = {}) {
    val running = board == DailyBoard.Running
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().testTag("header").background(C.Surface).border(1.dp, C.Line)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.testTag("chevron")) { SyncSymbol(SyncArt.Back, C.Ink) }
            Text("Sinkron data harian", color = C.Ink, style = style(18, 24, 700))
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("syncBody").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
            ProgressExample(running) { emit(DailyMarker.PreviewFailure18) }
            SyncStepsExample(running, sample)
        }
        DailyFooter(board, emit)
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun DailyRunningPreview() = OdoocaTheme { DailySyncExample(DailyBoard.Running, RouteSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun DailyFailurePreview() = OdoocaTheme { DailySyncExample(DailyBoard.Failed, RouteSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun DailyLockedPreview() = OdoocaTheme { DailySyncExample(DailyBoard.Locked, RouteSample.A) }
