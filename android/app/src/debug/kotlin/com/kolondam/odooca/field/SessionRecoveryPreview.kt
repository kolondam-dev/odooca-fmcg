package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

internal enum class RecoveryBoard { Sheet, Expired }
internal enum class RecoveryMarker { Previous, PreviewSyncQueue61 }

internal val RouteSample.exampleAccount get() = when (this) {
    RouteSample.A -> "a@example.invalid"
    RouteSample.B -> "simulasi.tim.b@example.invalid"
}

private val recoveryShape = RoundedCornerShape(14.dp)

@Composable
private fun RecoverySymbol(refresh: Boolean) {
    Canvas(Modifier.size(if (refresh) 20.dp else 24.dp)) {
        scale(density, pivot = Offset.Zero) {
            val path = Path().apply {
                if (refresh) {
                    moveTo(2.5f, 10f)
                    cubicTo(2.5f, 5.857f, 5.858f, 2.5f, 10f, 2.5f)
                    cubicTo(12.08f, 2.512f, 14.077f, 3.316f, 15.583f, 4.75f)
                    lineTo(17.5f, 6.667f)
                    moveTo(17.5f, 2.5f); lineTo(17.5f, 6.667f); lineTo(13.333f, 6.667f)
                    moveTo(17.5f, 10f)
                    cubicTo(17.5f, 14.143f, 14.142f, 17.5f, 10f, 17.5f)
                    cubicTo(7.92f, 17.488f, 5.923f, 16.684f, 4.417f, 15.25f)
                    lineTo(2.5f, 13.333f)
                    moveTo(2.5f, 17.5f); lineTo(2.5f, 13.333f); lineTo(6.667f, 13.333f)
                } else {
                    moveTo(15f, 18f); lineTo(9f, 12f); lineTo(15f, 6f)
                }
            }
            drawPath(path, if (refresh) C.Surface else C.Ink,
                style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun RecoveryButton(syncMarker: (() -> Unit)? = null) {
    val active = syncMarker != null
    Row(Modifier.fillMaxWidth().testTag("recoveryButton").heightIn(min = 48.dp)
        .background(C.Primary, recoveryShape)
        .then(if (syncMarker == null) Modifier else Modifier.clickable(onClick = syncMarker))
        .padding(horizontal = 20.dp, vertical = 8.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        if (active) RecoverySymbol(true)
        Text(if (active) "Masuk & sinkronkan outbox" else "Masuk lagi",
            color = C.Surface, style = style(15, 22, 600), textAlign = TextAlign.Center)
    }
}

@Composable
private fun RecoveryOverlay(sample: RouteSample) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.matchParentSize().focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()
            .clearAndSetSemantics { hideFromAccessibility() }) {
            CanvasserOutletExample(sample)
        }
        Box(Modifier.matchParentSize().testTag("scrim").background(C.Ink.copy(alpha = .52f))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            })
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().testTag("sheet")
            .background(C.Surface, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp)
                .background(C.Border, RoundedCornerShape(50)))
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().testTag("recovery").padding(16.dp), Arrangement.spacedBy(8.dp)) {
                Text("Sesi berakhir", color = C.Ink, style = style(16, 20, 600))
                Text("Masuk kembali dengan akun asal untuk membuka antrean yang tersimpan.",
                    Modifier.heightIn(min = 32.dp), color = C.Mute, style = style(13, 16, 400))
                RecoveryButton()
            }
        }
    }
}

@Composable
private fun RecoveryBanner(info: Boolean) {
    Box(Modifier.fillMaxWidth().testTag(if (info) "notice" else "offlineSample").heightIn(min = 42.dp)
        .background(if (info) C.InfoBg else C.OkBg, RoundedCornerShape(12.dp))
        .padding(horizontal = 16.dp, vertical = 3.dp), Alignment.CenterStart) {
        Text(if (info) "Sesi login Anda telah berakhir. Masuk kembali untuk melanjutkan kirim outbox."
            else "Aman: Seluruh 3 item transaksi offline di perangkat tidak akan terhapus.",
            color = if (info) C.Info else C.Ok, style = style(13, 18, 600))
    }
}

@Composable
private fun ExpiredExample(sample: RouteSample, emit: (RecoveryMarker) -> Unit) {
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().testTag("titleBar").background(C.Surface).border(1.dp, C.Line)
            .heightIn(min = 56.dp).padding(start = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).testTag("previous").clickable { emit(RecoveryMarker.Previous) }
                .semantics { contentDescription = "Kembali" }, Alignment.Center) { RecoverySymbol(false) }
            Text("Sesi kedaluwarsa (401)", color = C.Ink, style = style(18, 24, 700))
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("content").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)) {
            RecoveryBanner(true)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth().heightIn(min = 108.dp).testTag("summary")
                .background(C.Surface, recoveryShape).border(1.dp, C.Line, recoveryShape).padding(16.dp),
                Arrangement.spacedBy(4.dp)) {
                Text(sample.exampleAccount, color = C.Ink, style = style(24, 32, 700))
                Text("Akun Pengguna Sesi", color = C.Mute, style = style(14, 20, 400))
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().testTag("mask"), Arrangement.spacedBy(6.dp)) {
                Text("Kata sandi akun Odoo Anda", color = C.Ink, style = style(13, 18, 600))
                val shape = RoundedCornerShape(10.dp)
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(C.Surface, shape)
                    .border(1.dp, C.Border, shape).padding(horizontal = 14.dp, vertical = 6.dp), Alignment.CenterStart) {
                    Text("•••••••••••• (PIN Sesi Odoo)", color = C.DisabledFg, style = style(15, 22, 400))
                }
                Text("Teks bantuan", color = C.Mute, style = style(12, 16, 400))
            }
            Spacer(Modifier.height(12.dp))
            RecoveryBanner(false)
        }
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp)) {
            RecoveryButton { emit(RecoveryMarker.PreviewSyncQueue61) }
        }
    }
}

@Composable
internal fun SessionRecoveryExample(board: RecoveryBoard, sample: RouteSample, emit: (RecoveryMarker) -> Unit = {}) {
    when (board) {
        RecoveryBoard.Sheet -> RecoveryOverlay(sample)
        RecoveryBoard.Expired -> ExpiredExample(sample, emit)
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun RecoverySheetPreview() = OdoocaTheme { SessionRecoveryExample(RecoveryBoard.Sheet, RouteSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun ExpiredSessionPreview() = OdoocaTheme { SessionRecoveryExample(RecoveryBoard.Expired, RouteSample.A) }
