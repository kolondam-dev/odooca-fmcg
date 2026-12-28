package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.key

internal enum class CameraScene { Ready, Outside, Review, Expired }
internal enum class CameraEvent { Preview11, Preview06, Preview09 }
internal enum class CameraDemo(val place: String) {
    A("Lokasi simulasi · Toko Uji A"),
    B("Lokasi simulasi · Cabang Contoh B di Kawasan Pertokoan Uji")
}

private fun Modifier.cameraAction(label: String, action: (() -> Unit)?) =
    if (action == null) semantics { disabled(); role = Role.Button; contentDescription = label }
    else clickable(role = Role.Button, onClick = action).semantics { contentDescription = label }

@Composable
private fun StoreDrawing() {
    Canvas(Modifier.size(96.dp).testTag("store")) {
        scale(density, pivot = Offset.Zero) {
            val path = Path().apply {
                moveTo(12f,36f); lineTo(18f,16f); lineTo(78f,16f); lineTo(84f,36f)
                lineTo(84f,80f); lineTo(12f,80f); lineTo(12f,36f)
                for (i in 0..2) {
                    val x = 12f + 24f*i
                    cubicTo(x,52f,x+24f,52f,x+24f,36f)
                }
                moveTo(36f,80f); lineTo(36f,56f); lineTo(60f,56f); lineTo(60f,80f)
            }
            drawPath(path, Color(0xFF5C6FA8), style = Stroke(2f, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun CameraControls(scene: CameraScene, emit: (CameraEvent) -> Unit) {
    val outside = scene == CameraScene.Outside
    val expired = scene == CameraScene.Expired
    Box(Modifier.fillMaxWidth().height(200.dp).testTag("controls").padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center) {
        if (outside || scene == CameraScene.Ready) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(if (outside) "Di luar area: foto tidak bisa diambil" else "Kamera belakang · ketuk ikon untuk ganti",
                    Modifier.testTag("pill").background(if (outside) C.WarnBg else C.NeutralBg, RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    color = if (outside) C.Warn else C.Ink, style = style(12,16,600), textAlign = TextAlign.Center)
                val color = if (outside) Color(0xFF6B7A99) else C.Surface
                Box(Modifier.size(84.dp).testTag("ring").border(4.dp,color,CircleShape)
                    .cameraAction("Ambil foto", if (outside) null else ({ emit(CameraEvent.Preview11) })),
                    Alignment.Center) {
                    Box(Modifier.size(64.dp).testTag("disc").background(color,CircleShape))
                }
            }
        } else {
            val shape = RoundedCornerShape(14.dp)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).testTag("actions"),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val again = if (expired) "Ambil ulang" else "Ulangi"
                Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 56.dp).testTag("again")
                    .background(C.Surface,shape).border(1.dp,C.Border,shape)
                    .clickable(role = Role.Button) { emit(CameraEvent.Preview09) }.padding(8.dp), Alignment.Center) {
                    Text(again, color = C.Primary, style = style(15,22,600), textAlign = TextAlign.Center)
                }
                Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 56.dp).testTag("use")
                    .background(if (expired) C.Disabled else C.Primary,shape)
                    .then(if (expired) Modifier.semantics(mergeDescendants = true) { disabled(); role = Role.Button }
                        else Modifier.clickable(role = Role.Button) { emit(CameraEvent.Preview06) })
                    .padding(8.dp), Alignment.Center) {
                    Text("Gunakan foto", color = if (expired) C.DisabledFg else C.Surface,
                        style = style(15,22,600), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun AttendanceCameraExample(board: CameraScene, sample: CameraDemo,
                                    emit: (CameraEvent) -> Unit = {}) = key(board, sample) {
    val expired = board == CameraScene.Expired
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxSize().background(Color(0xFF0B1430))) {
        Box(Modifier.fillMaxWidth().height(56.dp).testTag("header").padding(horizontal = 16.dp), Alignment.Center) {
            Canvas(Modifier.align(Alignment.CenterStart).size(24.dp).testTag("close")) {
                scale(density, pivot = Offset.Zero) {
                    drawLine(C.Surface,Offset(6f,6f),Offset(18f,18f),2f,StrokeCap.Round)
                    drawLine(C.Surface,Offset(18f,6f),Offset(6f,18f),2f,StrokeCap.Round)
                }
            }
            Text("Foto toko", color = C.Surface, style = style(17,24,600))
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth().height(if (expired) 407.dp else 497.dp).testTag("view"), Alignment.Center) {
                StoreDrawing()
            }
            Column(Modifier.fillMaxWidth().testTag("meta").background(Color(0xFF070B1A),shape)
                .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (board == CameraScene.Outside) "Di luar area · 340 m dari batas" else "05/11/2026 09:17:32 · ±8 m",
                    color = C.Surface, style = style(13,16,700))
                Text(sample.place, color = C.NavFg, style = style(13,16,400))
                Text("SHA-256 contoh…uji", color = Color(0xFF8C9BBF), style = style(12,15,400))
            }
            if (expired) Text("Foto diambil lebih dari 60 detik setelah lokasi dikunci (kini 94 detik). Ambil ulang agar lokasi dan foto cocok.",
                Modifier.fillMaxWidth().testTag("banner").background(C.WarnBg,shape)
                    .padding(horizontal = 16.dp, vertical = 12.dp), color = C.Warn, style = style(13,18,600))
        }
        CameraControls(board, emit)
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun CameraReadyPreview() = OdoocaTheme { AttendanceCameraExample(CameraScene.Ready, CameraDemo.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun CameraOutsidePreview() = OdoocaTheme { AttendanceCameraExample(CameraScene.Outside, CameraDemo.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun CameraReviewPreview() = OdoocaTheme { AttendanceCameraExample(CameraScene.Review, CameraDemo.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun CameraExpiredPreview() = OdoocaTheme { AttendanceCameraExample(CameraScene.Expired, CameraDemo.A) }
