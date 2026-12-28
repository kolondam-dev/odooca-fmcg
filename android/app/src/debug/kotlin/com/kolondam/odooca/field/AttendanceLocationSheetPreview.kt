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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity

internal enum class LocationOverlay { Rules, Accuracy, Access }
internal enum class LocationMarker { CloseOverlay, PreviewCamera09, PreviewCamera10 }

private val locationPanel = RoundedCornerShape(14.dp)

@Composable
private fun RuleIcon(index: Int) {
    Box(Modifier.size(40.dp).background(C.NeutralBg, RoundedCornerShape(10.dp)), Alignment.Center) {
        Canvas(Modifier.size(20.dp)) {
            scale(density, pivot = Offset.Zero) {
                val pen = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val path = Path()
                when (index) {
                    0 -> {
                        drawCircle(C.Neutral, 2.5f, Offset(10f, 8.333f), style = pen)
                        path.moveTo(16.667f, 8.333f)
                        path.cubicTo(16.667f, 13.333f, 10f, 18.333f, 10f, 18.333f)
                        path.cubicTo(10f, 18.333f, 3.333f, 13.333f, 3.333f, 8.333f)
                        path.cubicTo(3.333f, 4.651f, 6.318f, 1.667f, 10f, 1.667f)
                        path.cubicTo(13.682f, 1.667f, 16.667f, 4.651f, 16.667f, 8.333f)
                    }
                    1 -> {
                        drawCircle(C.Neutral, 2.5f, Offset(10f, 10.833f), style = pen)
                        path.moveTo(12.083f, 3.333f)
                        path.lineTo(7.917f, 3.333f)
                        path.lineTo(5.833f, 5.833f)
                        path.lineTo(3.333f, 5.833f)
                        path.quadraticTo(1.667f, 5.833f, 1.667f, 7.5f)
                        path.lineTo(1.667f, 15f)
                        path.quadraticTo(1.667f, 16.667f, 3.333f, 16.667f)
                        path.lineTo(16.667f, 16.667f)
                        path.quadraticTo(18.333f, 16.667f, 18.333f, 15f)
                        path.lineTo(18.333f, 7.5f)
                        path.quadraticTo(18.333f, 5.833f, 16.667f, 5.833f)
                        path.lineTo(14.167f, 5.833f)
                        path.close()
                    }
                    else -> {
                        drawRoundRect(C.Neutral, Offset(2.5f, 2.5f), androidx.compose.ui.geometry.Size(15f, 15f),
                            androidx.compose.ui.geometry.CornerRadius(2f), style = pen)
                        drawCircle(C.Neutral, 1.667f, Offset(7.5f, 7.5f), style = pen)
                        path.moveTo(17.5f, 12.5f)
                        path.lineTo(14.917f, 9.917f)
                        path.quadraticTo(13.75f, 8.75f, 12.583f, 9.917f)
                        path.lineTo(5f, 17.5f)
                    }
                }
                drawPath(path, C.Neutral, style = pen)
            }
        }
    }
}

@Composable
private fun ExampleStatus() {
    Text("Selesai", Modifier.background(C.OkBg, RoundedCornerShape(50)).padding(10.dp, 4.dp),
        color = C.Ok, style = style(12, 16, 600))
}

@Composable
private fun RuleList() {
    val large = LocalDensity.current.fontScale > 1.2f
    val titles = listOf("Area absen", "Hanya kamera", "Peta")
    val details = listOf("Absen dan check-in sah hanya di dalam radius area.",
        "Foto langsung dari kamera, tanpa unggah galeri.", "Peta hanya panduan; validasi dilakukan server.")
    Column(Modifier.fillMaxWidth().testTag("rules").background(C.Surface, locationPanel)
        .border(1.dp, C.Line, locationPanel).padding(16.dp), Arrangement.spacedBy(12.dp)) {
        titles.forEachIndexed { index, title ->
            Row(Modifier.fillMaxWidth().testTag("rule$index"), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                RuleIcon(index)
                Column(Modifier.weight(1f), Arrangement.spacedBy(if (large) 2.dp else 1.dp)) {
                    Text(title, color = C.Ink, style = style(15, 18, 600))
                    Text(details[index], color = C.Mute, style = style(13, 16, 400))
                    if (large) ExampleStatus()
                }
                if (!large) ExampleStatus()
            }
        }
    }
}

@Composable
private fun LocationButton(label: String, tag: String, height: Int, action: (() -> Unit)? = null) {
    Box(Modifier.fillMaxWidth().heightIn(min = height.dp).testTag(tag).background(C.Primary, locationPanel)
        .then(if (action == null) Modifier else Modifier.clickable(role = Role.Button, onClick = action))
        .padding(8.dp, 6.dp), Alignment.Center) {
        Text(label, color = C.Surface, textAlign = TextAlign.Center, style = style(15, 22, 600))
    }
}

// The source uses the inside-area illustration on all three boards.
// Its plain footer is different from the camera icon button on the standalone board.
@Composable
internal fun LocationUnderlay(board: LocationOverlay, sample: AreaSample, emit: (LocationMarker) -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.matchParentSize().focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()
            .clearAndSetSemantics { hideFromAccessibility() }) {
            AttendanceAreaExample(AreaBoard.Inside, sample)
        }
        Box(Modifier.matchParentSize().pointerInput(Unit) {
            awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
        })
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(C.Surface).border(1.dp, C.Line)
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 20.dp)) {
            LocationButton("Ambil selfie", "underButton", 56) {
                emit(if (board == LocationOverlay.Rules) LocationMarker.PreviewCamera09 else LocationMarker.PreviewCamera10)
            }
        }
    }
}

@Composable
internal fun AttendanceLocationSheetExample(board: LocationOverlay, sample: AreaSample,
                                           emit: (LocationMarker) -> Unit = {}) = key(board, sample) {
    val open = remember { mutableStateOf(true) }
    val rules = board == LocationOverlay.Rules
    val accuracy = board == LocationOverlay.Accuracy
    Box(Modifier.fillMaxSize()) {
        val blocked = Modifier.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()
            .clearAndSetSemantics { hideFromAccessibility() }
        Box(Modifier.matchParentSize().then(if (open.value) blocked else Modifier)) {
            LocationUnderlay(board, sample, emit)
        }
        if (open.value) {
            Box(Modifier.matchParentSize().testTag("scrim").background(C.Ink.copy(alpha = .52f))
                .pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                })
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if (rules) 420.dp else 240.dp)
                .testTag("sheet").background(C.Surface, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)) {
                Box(Modifier.align(Alignment.CenterHorizontally).testTag("handle").size(40.dp, 4.dp)
                    .background(C.Border, RoundedCornerShape(50)))
                Spacer(Modifier.height(if (rules) 16.dp else 12.dp))
                if (rules) {
                    Text("Aturan geofence", Modifier.testTag("title"), color = C.Ink, style = style(18, 22, 700))
                    Spacer(Modifier.height(12.dp))
                    RuleList()
                    Spacer(Modifier.height(12.dp))
                    LocationButton("Mengerti", "primary", 56) {
                        open.value = false
                        emit(LocationMarker.CloseOverlay)
                    }
                } else {
                    Column(Modifier.fillMaxWidth().testTag("recovery").padding(16.dp), Arrangement.spacedBy(8.dp)) {
                        Text(if (accuracy) "Akurasi lokasi rendah" else "Akses lokasi ditolak",
                            Modifier.fillMaxWidth().testTag("title"), color = C.Ink, style = style(16, 20, 600))
                        Text(if (accuracy) "Pindah ke tempat terbuka, lalu ukur ulang."
                            else "Buka Pengaturan untuk mengaktifkan izin lokasi.",
                            Modifier.fillMaxWidth().testTag("detail"), color = C.Mute, style = style(13, 16, 400))
                        LocationButton(if (accuracy) "Ukur ulang" else "Buka Pengaturan", "primary", 48)
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun LocationRulesPreview() = OdoocaTheme { AttendanceLocationSheetExample(LocationOverlay.Rules, AreaSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun LocationAccuracyPreview() = OdoocaTheme { AttendanceLocationSheetExample(LocationOverlay.Accuracy, AreaSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun LocationAccessPreview() = OdoocaTheme { AttendanceLocationSheetExample(LocationOverlay.Access, AreaSample.A) }
