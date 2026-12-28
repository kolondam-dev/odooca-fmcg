package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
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

private val round = RoundedCornerShape(50)
private val panel = RoundedCornerShape(14.dp)
private enum class HomeArt { Home, Store, User, Grid, Truck, Check, Lock, Arrow, Refresh }

@Composable
private fun Glyph(kind: HomeArt, dpSize: Int, color: Color) {
    Canvas(Modifier.size(dpSize.dp)) {
        val factor = size.width / 24f
        scale(factor, pivot = Offset.Zero) {
            val pen = Stroke(2.dp.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            with(p) {
                when (kind) {
                    HomeArt.Check -> { moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f) }
                    HomeArt.Lock -> {
                        addRoundRect(RoundRect(Rect(3f, 11f, 21f, 22f), CornerRadius(3f)))
                        moveTo(7f, 11f); lineTo(7f, 7f)
                        cubicTo(7f, .33f, 17f, .33f, 17f, 7f); lineTo(17f, 11f)
                    }
                    HomeArt.Arrow -> {
                        moveTo(3f, 11f); lineTo(21f, 3f); lineTo(13f, 21f)
                        lineTo(11f, 13f); close()
                    }
                    HomeArt.Refresh -> {
                        moveTo(3f, 12f); cubicTo(3f, 4f, 12f, 0f, 18.7f, 5.7f)
                        lineTo(21f, 8f); moveTo(21f, 3f); lineTo(21f, 8f); lineTo(16f, 8f)
                        moveTo(21f, 12f); cubicTo(21f, 20f, 12f, 24f, 5.3f, 18.3f)
                        lineTo(3f, 16f); moveTo(3f, 21f); lineTo(3f, 16f); lineTo(8f, 16f)
                    }
                    HomeArt.Truck -> {
                        addRect(Rect(2f, 6f, 14f, 16f))
                        moveTo(14f, 9f); lineTo(18f, 9f); lineTo(22f, 13f)
                        lineTo(22f, 16f); lineTo(14f, 16f)
                        for (x in listOf(7f, 17f)) drawCircle(color, 2f, Offset(x, 18f), style = pen)
                    }
                    HomeArt.Home -> {
                        moveTo(3f, 10f); lineTo(12f, 3.5f); lineTo(21f, 10f); lineTo(21f, 20.5f)
                        cubicTo(21f, 21.052f, 20.552f, 21.5f, 20f, 21.5f); lineTo(4f, 21.5f)
                        cubicTo(3.448f, 21.5f, 3f, 21.052f, 3f, 20.5f); lineTo(3f, 10f)
                        moveTo(9f, 21.5f); lineTo(9f, 13.5f); lineTo(15f, 13.5f); lineTo(15f, 21.5f)
                    }
                    HomeArt.User -> {
                        drawCircle(color, 10f, Offset(12f, 12f), style = pen)
                        drawCircle(color, 3f, Offset(12f, 10f), style = pen)
                        moveTo(6.2f, 18.6f)
                        cubicTo(7.5f, 16.674f, 9.675f, 15.52f, 12f, 15.52f)
                        cubicTo(14.325f, 15.52f, 16.5f, 16.674f, 17.8f, 18.6f)
                    }
                    HomeArt.Grid -> for (x in listOf(3f, 14f)) for (y in listOf(3.5f, 14.5f)) {
                        drawRoundRect(color, Offset(x, y), Size(7f, 7f), CornerRadius(1f), style = pen)
                    }
                    HomeArt.Store -> {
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

internal enum class HomeBoard { Start, Sales, Delivery, Canvasser }
internal enum class HomeMarker { Sync17, Session16, ClockOut08, Visit28, Outlet }

private fun Modifier.marker(action: (() -> Unit)?) =
    if (action == null) this else clickable(onClick = action)

@Composable
private fun Card(id: String, min: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().testTag(id).heightIn(min = min.dp)
        .background(C.Surface, panel).border(1.dp, C.Line, panel).padding(horizontal = 16.dp).padding(top = 16.dp, bottom = if (id.startsWith("task")) 4.dp else 16.dp), content = content)
}

@Composable
private fun Chip(value: String, fg: Color = C.Ok, bg: Color = C.OkBg) {
    Copy(value, 12, 16, 600, fg, Modifier.background(bg, round).padding(10.dp, 4.dp))
}

@Composable
private fun ButtonSample(label: String, id: String, solid: Boolean = false, icon: HomeArt? = null,
                         action: (() -> Unit)? = null) {
    val small = id == "clockOut"
    val color = if (solid) C.Surface else C.Primary
    Row(Modifier.fillMaxWidth().testTag(id).heightIn(min = when {
        small -> 44.dp
        solid || id == "send" -> 56.dp
        else -> 48.dp
    }).background(if (solid) C.Primary else C.Surface, panel)
        .border(1.dp, if (solid) C.Primary else C.Border, panel).marker(action).padding(6.dp, 6.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        if (icon != null) Glyph(icon, 20, color)
        Copy(label, if (small) 14 else 15, if (small) 20 else 22, color = color, centered = true)
    }
}

@Composable
private fun Greeting(board: HomeBoard, sample: RouteSample, emit: (HomeMarker) -> Unit) {
    val person = if (sample == RouteSample.B) "Agen Demo Timur" else when (board) {
        HomeBoard.Delivery -> "Antar"
        HomeBoard.Canvasser -> "Agen"
        else -> "Agen A"
    }
    Row(Modifier.fillMaxWidth().testTag("header").background(C.Surface).border(1.dp, C.Line)
        .marker(if (board == HomeBoard.Sales) ({ emit(HomeMarker.Session16) }) else null)
        .padding(16.dp, 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Copy("Kamis, 5 November", 12, 16, 400, C.Mute)
            Copy("Selamat pagi, $person", 18, 24, 700)
        }
        Spacer(Modifier.size(10.dp).background(C.Online, round))
        Box(Modifier.size(40.dp), Alignment.Center) {
            Glyph(HomeArt.Refresh, 24, C.Ink)
            Copy("1", 12, 16, 700, C.Surface, Modifier.align(Alignment.TopEnd).offset(y = if (LocalDensity.current.fontScale > 1.2f) (-14).dp else 2.dp)
                .background(C.Badge, round).widthIn(min = 18.dp).padding(2.dp, 1.dp), true)
        }
        Box(Modifier.size(if (LocalDensity.current.fontScale > 1.2f) 44.dp else 40.dp).background(C.InfoBg, round), Alignment.Center) {
            Copy("A", 17, 24, 700, C.Primary)
        }
    }
}

@Composable
private fun Workday(large: Boolean) {
    Card("work", 239) {
        Copy("Mulai hari kerja", 17, 21, 700)
        listOf("Absen masuk", "Sinkron data harian", "Mulai kunjungan").forEachIndexed { i, label ->
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(if (large && i == 1) 44.dp else 28.dp).background(listOf(C.Ok, C.Primary, C.NeutralBg)[i], round), Alignment.Center) {
                    when (i) {
                        0 -> Glyph(HomeArt.Check, 24, C.Surface)
                        1 -> Copy("2", 14, 20, 700, C.Surface)
                        else -> Glyph(HomeArt.Lock, 16, C.Neutral)
                    }
                }
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Copy(label, 15, 22, color = if (i == 2) C.Mute else C.Ink)
                    Copy(listOf("Masuk 08.02 WITA", "Wajib. Tanpa sync, sesi kunjungan tidak terbuka.",
                        "Terbuka setelah sync selesai")[i], 13, 18, 400, C.Mute)
                    if (i == 1 && large) Chip("Wajib", C.Warn, C.WarnBg)
                }
                if (i == 1 && !large) Chip("Wajib", C.Warn, C.WarnBg)
            }
        }
    }
    Card("data", 98) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Copy("Data kerja hari ini", 15, 18, 700, modifier = Modifier.padding(top = 3.dp, bottom = 2.dp))
            Chip("Belum disinkron", C.Warn, C.WarnBg)
        }
        Spacer(Modifier.height(10.dp))
        Copy("Outlet, produk, harga, tagihan, dan SKU riwayat order akan diunduh.", 13, 16, 400, C.Mute)
    }
}

@Composable
private fun Session(large: Boolean, emit: (HomeMarker) -> Unit) {
    Card("session", 119) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Chip("Sesi aktif")
                Spacer(Modifier.height(8.dp))
                Copy("Masuk 08.02 WITA", 17, 21, 700)
                Spacer(Modifier.height(2.dp))
                Copy("Data tersimpan untuk kerja offline", 13, 16, 400, C.Mute)
            }
            if (!large) Box(Modifier.width(120.dp)) {
                ButtonSample("Absen pulang", "clockOut", action = { emit(HomeMarker.ClockOut08) })
            }
        }
        if (large) ButtonSample("Absen pulang", "clockOut", action = { emit(HomeMarker.ClockOut08) })
    }
}

@Composable
private fun Stats(board: HomeBoard, large: Boolean) {
    val values = when (board) {
        HomeBoard.Start -> listOf("–", "–", "–")
        HomeBoard.Sales -> listOf("1/3", "2", "1")
        HomeBoard.Delivery -> listOf("2", "5", "0/5")
        HomeBoard.Canvasser -> listOf("1/3", "0/2", "3")
    }
    val labels = when (board) {
        HomeBoard.Start -> listOf("Outlet hari ini", "Order", "Order terkonfirmasi")
        HomeBoard.Sales -> listOf("Outlet selesai", "Order", "Order terkonfirmasi")
        HomeBoard.Delivery -> listOf("DO hari ini", "Toko", "Selesai")
        HomeBoard.Canvasser -> listOf("Outlet selesai", "DO selesai", "Order")
    }
    Row(Modifier.fillMaxWidth().testTag("stats").height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        repeat(3) { i ->
            Column(Modifier.weight(1f).heightIn(min = 108.dp).fillMaxHeight().background(C.Surface, panel)
                .border(1.dp, C.Line, panel).padding(start = if (large) 6.dp else 16.dp, top = 16.dp, bottom = 16.dp,
                    end = if (large || (i == 2 && board == HomeBoard.Start)) 6.dp else 16.dp),
                Arrangement.spacedBy(4.dp)) {
                Copy(values[i], 24, 32, 700)
                val small = i == 2 && board == HomeBoard.Sales
                Copy(labels[i], if (small) 12 else 14, if (small) 17 else 20, 400, C.Mute)
            }
        }
    }
}

@Composable
private fun Next(board: HomeBoard, sample: RouteSample) {
    val delivery = board == HomeBoard.Delivery
    Copy(when (board) {
        HomeBoard.Delivery -> "Pengiriman berikutnya"
        HomeBoard.Sales -> "Outlet berikutnya · 2 dari 3"
        else -> "Berikutnya"
    }, 14, 17, color = C.Mute)
    if (board == HomeBoard.Canvasser) {
        repeat(2) { i ->
            Card("task$i", 100) {

                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Glyph(if (i == 0) HomeArt.Store else HomeArt.Truck, 20, C.Primary)
                        Copy(if (i == 0) "Kunjungan Sales" else "Pengiriman DO-001", 15, 22, color = C.Primary)
                    }
                    if (i == 0) Copy("09.15", 14, 20, color = C.Mute, modifier = Modifier.padding(vertical = 2.dp))
                    else Chip("Belum mulai", C.Neutral, C.NeutralBg)
                }
                Spacer(Modifier.height(6.dp))
                Copy(if (i == 0) sample.destination else "3 toko · 20 krt 8 pak", 17, 24, 700)
                Spacer(Modifier.height(6.dp))
                Copy(if (i == 0) "0,1 km · ${sample.addresses[1]}" else "Delivery Urban Barat", 14, 20, 400, C.Mute)
            }
        }
    } else {
        Card("next", if (delivery) 162 else 138) {
            if (delivery) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Copy(sample.destination, 17, 21, 700)
                    Chip("DO-001", C.Neutral, C.NeutralBg)
                }
            } else Copy(sample.destination, 17, 21, 700)
            Spacer(Modifier.height(if (delivery) 8.dp else 10.dp))
            Copy(sample.addresses[1], 14, 17, 400, C.Mute)
            if (delivery) {
                Spacer(Modifier.height(8.dp))
                Copy("20 krt 8 pak · 1.760 pcs", 14, 17, 400)
            }
            Spacer(Modifier.height(if (delivery) 8.dp else 10.dp))
            ButtonSample(if (delivery) "Navigasi" else "Navigasi ke outlet", "directions", icon = HomeArt.Arrow)
        }
    }
}

@Composable
private fun HomeBottom(board: HomeBoard, sample: RouteSample, emit: (HomeMarker) -> Unit) {
    val five = board == HomeBoard.Canvasser
    Row(Modifier.fillMaxWidth().testTag("bar").background(C.Surface).border(1.dp, C.Line)
        .padding(16.dp, if (five) 16.dp else 12.dp).padding(bottom = 8.dp), Arrangement.spacedBy(12.dp)) {
        when (board) {
            HomeBoard.Start -> ButtonSample("Sinkronkan data harian", "cta", true, HomeArt.Refresh)
            HomeBoard.Sales -> ButtonSample("Mulai kunjungan · ${sample.destination}", "cta", true,
                action = { emit(HomeMarker.Visit28) })
            HomeBoard.Delivery -> ButtonSample("Mulai pengiriman", "cta", true, HomeArt.Truck)
            HomeBoard.Canvasser -> {
                Box(Modifier.weight(1f)) {
                    ButtonSample("Mulai kunjungan", "cta", true, action = { emit(HomeMarker.Outlet) })
                }
                Box(Modifier.weight(1f)) { ButtonSample("Mulai kirim", "send") }
            }
        }
    }
    val labels = listOf("Beranda", "Sales", "Delivery", "HRIS", "Lainnya").filter {
        five || it != (if (board == HomeBoard.Delivery) "Sales" else "Delivery")
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).testTag("nav").background(C.Nav)
        .marker(if (board == HomeBoard.Start) ({ emit(HomeMarker.Sync17) }) else null)) {
        labels.forEachIndexed { i, label ->
            val active = i == 0
            val fg = if (!active) C.NavFg else if (five) C.Ink else C.Nav
            Column(Modifier.weight(1f).testTag("tab$i").heightIn(min = 64.dp).fillMaxHeight()
                .semantics { selected = active }.background(if (active) C.Surface else C.Nav)
                .marker(if (five && i == 1) ({ emit(HomeMarker.Outlet) }) else null),
                Arrangement.spacedBy(if (five) 2.dp else 4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Glyph(when (label) {
                    "Beranda" -> HomeArt.Home
                    "Sales" -> HomeArt.Store
                    "Delivery" -> HomeArt.Truck
                    "HRIS" -> HomeArt.User
                    else -> HomeArt.Grid
                }, 24, fg)
                Copy(label, 12, if (five) 16 else 15, color = fg, centered = true)
            }
        }
    }
}

@Composable
internal fun WorkHomeExample(board: HomeBoard, sample: RouteSample, emit: (HomeMarker) -> Unit = {}) {
    val large = LocalDensity.current.fontScale > 1.2f
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Greeting(board, sample, emit)
        Column(Modifier.weight(1f).fillMaxWidth().testTag("body").verticalScroll(rememberScrollState())
            .padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp)) {
            when (board) {
                HomeBoard.Start -> Workday(large)
                HomeBoard.Sales -> Session(large, emit)
                HomeBoard.Delivery -> Unit
                HomeBoard.Canvasser -> FlowRow(Modifier.testTag("status"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Absen 08.02")
                    Chip("Data tersinkron")
                }
            }
            Stats(board, large)
            if (board != HomeBoard.Start) Next(board, sample)
        }
        HomeBottom(board, sample, emit)
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun HomeStartPreview() = OdoocaTheme { WorkHomeExample(HomeBoard.Start, RouteSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun HomeSalesPreview() = OdoocaTheme { WorkHomeExample(HomeBoard.Sales, RouteSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun HomeDeliveryPreview() = OdoocaTheme { WorkHomeExample(HomeBoard.Delivery, RouteSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun HomeCanvasserPreview() = OdoocaTheme { WorkHomeExample(HomeBoard.Canvasser, RouteSample.A) }
