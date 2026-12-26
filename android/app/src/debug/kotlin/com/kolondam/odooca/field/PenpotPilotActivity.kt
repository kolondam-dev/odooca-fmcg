package com.kolondam.odooca.field

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.kolondam.odooca.field.designsystem.*
import com.kolondam.odooca.field.domain.stock.StockPackaging
import com.kolondam.odooca.field.domain.stock.StockQuantityMapper

class PenpotPilotActivity : ComponentActivity() {
    internal val simulatedSkus = mutableListOf<String>()
    internal val footerSimulations = mutableListOf<PilotCart>()
    internal var cart by mutableStateOf(PilotCart.A)
    internal val events = mutableListOf<Int>()
    internal var presentation by mutableStateOf(StockBadgePresentation.B)
    internal var unknown by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        presentation = StockBadgePresentation.entries.firstOrNull {
            it.name == intent.getStringExtra("badge")
        } ?: StockBadgePresentation.B
        unknown = intent.getBooleanExtra("unknown", false)
        cart = if (intent.getStringExtra("cart") == "B") PilotCart.B else PilotCart.A
        setContent {
            OdoocaTheme {
                Box(Modifier.fillMaxSize().background(OdoocaColors.Bg).safeDrawingPadding()) {
                    OrderPilot(presentation, unknown, { events.add(it) }, { finish() },
                        { simulatedSkus.add(it) }, cart, { footerSimulations.add(it) })
                }
            }
        }
    }
}

private val packaging = mapOf(
    "MYR-RMA-01" to StockPackaging(30, 1, 1),
    "MYR-BNG-02" to StockPackaging(160, 20, 1),
)

internal data class PilotSelection(val board: Int, val card: ProductCardState) {
    val pack = packaging.getValue(card.sku)
    val contents = buildString {
        append("1 karton")
        if (pack.pack > 1) append(" = ${pack.carton / pack.pack} pak")
        append(" = ${pack.carton} pcs")
    }
    private fun unit(label: String) = if (label == "Karton") "krt" else label.lowercase()
    val prices = card.lines.joinToString(" · ") { "${it.price} / ${unit(it.unit)}" }
    val available = if (!card.stock.isKnown) "Belum diketahui" else
        card.stock.parts.zip(card.lines).joinToString(" · ") { (part, line) ->
            "${part.quantity} ${unit(line.unit)}"
        }
}

// Only synthetic ratios. Source labels read from left to right, not Penpot child order.
internal fun fixtures(excess: Boolean, unknown: Boolean, variant: StockBadgePresentation): List<ProductCardState> {
    val labels = StockBadgeLabels(StockUnitLabel("Ktn", "karton"), StockUnitLabel("Pak", "pak"),
        StockUnitLabel("Pcs", "pcs"))
    return listOf(
        ProductCardState("MYR-RMA-01", "Roma Kelapa 300g",
            StockQuantityMapper.fromCartonStock(if (unknown) null else 84.0, "carton", packaging.getValue("MYR-RMA-01")),
            labels, listOf(ProductOrderLine("Karton", "Rp 255.000", if (excess) 90 else 10),
                ProductOrderLine("Pcs", "Rp 8.500", 0)),
            if (excess) "Rp 22.950.000" else "Rp 2.550.000", variant),
        ProductCardState("MYR-BNG-02", "Benn-Beng Reguler 20g",
            StockQuantityMapper.fromCartonStock(if (unknown) null else 15.575, "carton", packaging.getValue("MYR-BNG-02")),
            labels, listOf(ProductOrderLine("Karton", "Rp 400.000", 4),
                ProductOrderLine("Pak", "Rp 50.000", 2), ProductOrderLine("Pcs", "Rp 2.500", 0)),
            "Rp 1.700.000", variant),
    )
}

internal fun style(size: Int, line: Int, weight: Int) = TextStyle(
    fontFamily = InterFamily, fontSize = size.sp, lineHeight = line.sp,
    fontWeight = FontWeight(weight), letterSpacing = 0.sp,
    // Preserve fractional Inter advances across the line, as in the source text runs.
    textMotion = TextMotion.Animated,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

@Composable
internal fun OrderPilot(variant: StockBadgePresentation, unknown: Boolean, record: (Int) -> Unit,
    previous: () -> Unit, simulate: (String) -> Unit = {}, cart: PilotCart = PilotCart.A,
    applyFooter: (PilotCart) -> Unit = {},
) {
    var summary by remember(cart) { mutableStateOf(false) }
    var excess by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf<PilotSelection?>(null) }
    overlay?.let { selected ->
        // These exported overlays include their own warning-state backdrop.
        Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
            Board(true, variant, unknown, {}, {}, advance = {})
        }
        PilotSheet(selected, simulate) { overlay = null }
        return
    }
    Box(Modifier.fillMaxSize()) {
        Box(if (summary) Modifier.clearAndSetSemantics {} else Modifier) {
            AnimatedContent(excess, transitionSpec = {
                slideInHorizontally(tween(320, easing = CubicBezierEasing(0f, 0f, .58f, 1f))) { it } togetherWith ExitTransition.None
            }, label = "35-36") { warning ->
                Board(warning, variant, unknown, {
                    if (!summary && !excess && overlay == null) {
                        summary = true
                        record(40)
                        record(39)
                    }
                }, previous, cart = cart, select = {
                    record(it.board)
                    overlay = it
                }) { excess = true }
            }
        }
        if (summary) key(cart) { OrderStack(cart, applyFooter) }
    }
}

@Composable
internal fun Board(
    warning: Boolean, variant: StockBadgePresentation, unknown: Boolean,
    openSummary: () -> Unit, previous: () -> Unit, cart: PilotCart = PilotCart.A,
    select: (PilotSelection) -> Unit = {}, advance: () -> Unit,
) {
    val cards = fixtures(warning, unknown, variant)
    val density = LocalDensity.current
    var footerHeight by remember { mutableStateOf(160.dp) }
    Box(Modifier.fillMaxSize().background(OdoocaColors.Bg).testTag(if (warning) "36" else "35")) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().background(OdoocaColors.Surface).heightIn(min = OdoocaSize.Header)
                .drawBehind {
                    val y = size.height - .5.dp.toPx()
                    drawLine(OdoocaColors.Line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
                .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                val back = if (warning) Modifier else Modifier.semantics { contentDescription = "Kembali" }
                    .clickable(onClick = previous)
                Canvas(Modifier.size(24.dp).then(back)) {
                    val u = size.width / 24
                    val start = Offset(9*u, 12*u)
                    for (y in listOf(6, 18)) drawLine(OdoocaColors.Ink, start, Offset(15*u, y*u),
                        2.dp.toPx(), StrokeCap.Round)
                }
                Spacer(Modifier.width(12.dp))
                Text("Order · Pinaesaan Calaca", color = OdoocaColors.Ink, style = style(18, 24, 700))
            }
            Column(Modifier.fillMaxWidth().testTag("products").verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = footerHeight + 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = OdoocaSize.Field)
                    .background(OdoocaColors.Surface, RoundedCornerShape(10.dp))
                    .border(1.dp, OdoocaColors.Border, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(20.dp)) {
                        val u = size.width / 24
                        drawCircle(OdoocaColors.Mute, 7*u, Offset(11*u, 11*u), style = Stroke(2.dp.toPx()))
                        drawLine(OdoocaColors.Mute, Offset(16.7f*u, 16.7f*u), Offset(21*u, 21*u),
                            2.dp.toPx(), StrokeCap.Round)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("Cari nama atau SKU", color = OdoocaColors.Mute, style = style(15, 22, 400))
                }
                Warning("Limit kredit terlampaui · order menunggu approval",
                    if (warning) Modifier else Modifier.testTag("advance").clickable(onClick = advance))
                cards.forEachIndexed { index, card ->
                    if (index == 1 && warning) {
                        Warning("Melebihi stok sistem (84 krt). Boleh lanjut, tandai untuk cek gudang.")
                    }
                    ProductCard(card,
                        onDetail = if (warning) null else ({ select(PilotSelection(37, card)) }),
                        onDiscount = if (warning) null else ({ select(PilotSelection(38, card)) }))
                }
            }
        }
        val action = if (warning) Modifier else Modifier.clickable(onClick = openSummary)
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().testTag("footer")
            .onSizeChanged { footerHeight = with(density) { it.height.toDp() } }
            .background(OdoocaColors.Surface).drawBehind {
                val y = .5.dp.toPx()
                drawLine(OdoocaColors.Line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }.then(action).padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val shape = RoundedCornerShape(OdoocaRadius.Lg)
            val button = Modifier.fillMaxWidth().heightIn(min = OdoocaSize.ButtonLg)
            Box(button.border(1.dp, OdoocaColors.Border, shape), contentAlignment = Alignment.Center) {
                Text("Diskon footer · −${cart.footerDiscount}", color = OdoocaColors.Primary, style = style(15, 22, 600))
            }
            Box(button.background(OdoocaColors.Primary, shape), contentAlignment = Alignment.Center) {
                Text("${cart.rows.size} SKU · ${cart.total}   Lihat", color = OdoocaColors.Surface, style = style(15, 22, 600))
            }
        }
    }
}

@Composable
internal fun Warning(message: String, modifier: Modifier = Modifier) {
    Text(message, modifier.fillMaxWidth().background(OdoocaColors.WarnBg, RoundedCornerShape(12.dp))
        .padding(horizontal = 16.dp, vertical = 12.dp), color = OdoocaColors.Warn, style = style(13, 18, 600))
}

@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 320, heightDp = 844)
@Preview(widthDp = 360, heightDp = 844)
@Preview(widthDp = 320, heightDp = 844, fontScale = 2f)
@Preview(widthDp = 360, heightDp = 844, fontScale = 2f)
@Composable
private fun Pilot35() = OdoocaTheme { Board(false, StockBadgePresentation.B, false, {}, {}, advance = {}) }

@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 320, heightDp = 844)
@Preview(widthDp = 360, heightDp = 844)
@Preview(widthDp = 320, heightDp = 844, fontScale = 2f)
@Preview(widthDp = 360, heightDp = 844, fontScale = 2f)
@Composable
private fun Pilot36() = OdoocaTheme { Board(true, StockBadgePresentation.B, false, {}, {}, advance = {}) }
