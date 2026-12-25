package com.kolondam.odooca.field.designsystem

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import com.kolondam.odooca.field.domain.stock.StockQuantity

data class ProductOrderLine(val unit: String, val price: String, val ordered: Int)

data class ProductCardState(
    val sku: String,
    val name: String,
    val stock: StockQuantity,
    val labels: StockBadgeLabels,
    val lines: List<ProductOrderLine>,
    val subtotal: String,
    val presentation: StockBadgePresentation = StockBadgePresentation.B,
)

private fun type(size: Int, height: Int, weight: Int) = TextStyle(
    fontFamily = InterFamily, fontSize = size.sp, lineHeight = height.sp,
    fontWeight = FontWeight(weight), letterSpacing = 0.sp,
    // Keep the static Inter caption metrics for SKU and price. Other styles use fractional advances.
    textMotion = if (size == 13 && weight == 400) TextMotion.Static else TextMotion.Animated,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

@Composable
fun ProductCard(
    state: ProductCardState,
    modifier: Modifier = Modifier,
    onDetail: (() -> Unit)? = null,
    onDiscount: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(OdoocaRadius.Lg)
    val detail = if (onDetail == null) Modifier else Modifier.clickable(onClick = onDetail)
    Column(
        modifier.fillMaxWidth().testTag(state.sku)
            .background(OdoocaColors.Surface, shape)
            .border(1.dp, OdoocaColors.Line, shape).then(detail).padding(OdoocaSpacing.S4),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f).testTag("title-" + state.sku)) {
                Text(state.name, color = OdoocaColors.Ink, style = type(17, 24, 700))
                Spacer(Modifier.height(2.dp))
                Text(state.sku, color = OdoocaColors.Mute, style = type(13, 18, 400))
                Spacer(Modifier.height(2.dp))
                StockQuantityBadge(
                    quantity = state.stock, labels = state.labels,
                    presentation = state.presentation,
                    modifier = Modifier.testTag("stock-" + state.sku),
                )
            }
            ProductGlyph(tag = false, onClick = onDiscount)
            ProductGlyph(tag = true)
        }
        // B is 22 dp high at normal scale. Allow the title to grow beyond the legacy 64.
        Spacer(Modifier.height(8.dp))
        state.lines.forEach { line ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(line.unit, color = OdoocaColors.Ink, style = type(15, 22, 600))
                    Text(line.price, color = OdoocaColors.Mute, style = type(13, 18, 400))
                }
                StepMark(false)
                Box(Modifier.widthIn(min = 60.dp), contentAlignment = Alignment.Center) {
                    Text(line.ordered.toString(), color = OdoocaColors.Ink, style = type(16, 24, 700))
                }
                StepMark(true)
            }
            Spacer(Modifier.height(12.dp))
        }
        Text(state.subtotal, Modifier.align(Alignment.End).testTag("subtotal-" + state.sku), color = OdoocaColors.Primary,
            style = type(16, 24, 700))
    }
}

// The prototype does not attach a quantity mutation to these marks.
@Composable
private fun StepMark(plus: Boolean) {
    val shape = RoundedCornerShape(OdoocaRadius.Md)
    val surface = if (plus) Modifier.background(OdoocaColors.Primary, shape)
        else Modifier.border(1.dp, OdoocaColors.Border, shape)
    Canvas(Modifier.size(40.dp).then(surface)) {
        val color = if (plus) OdoocaColors.Surface else OdoocaColors.Ink
        val x = Offset((35f / 6).dp.toPx(), 0f)
        val y = Offset(0f, x.x)
        drawLine(color, center - x, center + x, 2.dp.toPx(), StrokeCap.Round)
        if (plus) drawLine(color, center - y, center + y, 2.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun ProductGlyph(tag: Boolean, onClick: (() -> Unit)? = null) {
    val action = if (onClick == null) Modifier else Modifier
        .semantics { contentDescription = "Diskon baris" }.clickable(onClick = onClick)
    Box(Modifier.size(40.dp).border(1.dp, OdoocaColors.Border, RoundedCornerShape(OdoocaRadius.Md))
        .then(action), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(20.dp)) {
            val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val c = OdoocaColors.Primary
            val u = size.width / 24f
            if (tag) {
                drawPath(Path().apply {
                    moveTo(12*u, 2*u)
                    lineTo(2*u, 2*u)
                    lineTo(2*u, 12*u)
                    lineTo(11.3f*u, 21.3f*u)
                    cubicTo(11.69f*u, 21.68f*u, 12.31f*u, 21.68f*u, 12.7f*u, 21.3f*u)
                    lineTo(21.3f*u, 12.7f*u)
                    cubicTo(21.68f*u, 12.31f*u, 21.68f*u, 11.69f*u, 21.3f*u, 11.3f*u)
                    lineTo(12*u, 2*u)
                }, c, style = stroke)
                drawCircle(c, 1.dp.toPx(), Offset(7*u, 7*u))
            } else {
                drawRoundRect(c, Offset(3*u, 3*u), androidx.compose.ui.geometry.Size(18*u, 18*u),
                    androidx.compose.ui.geometry.CornerRadius(2*u), style = stroke)
                drawCircle(c, 2*u, Offset(8.5f*u, 8.5f*u), style = stroke)
                drawPath(Path().apply {
                    moveTo(21*u, 15*u)
                    lineTo(17.9f*u, 11.9f*u)
                    cubicTo(17.12f*u, 11.14f*u, 15.88f*u, 11.14f*u, 15.1f*u, 11.9f*u)
                    lineTo(6*u, 21*u)
                }, c, style = stroke)
            }
        }
    }
}
