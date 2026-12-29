package com.kolondam.odooca.field

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.kolondam.odooca.field.designsystem.*

internal enum class OrderPosMarker { PreviewUnnumberedOutlet }

@Composable
internal fun CanvasserOrderExample(
    sample: RouteSample,
    variant: StockBadgePresentation = StockBadgePresentation.B,
    emit: (OrderPosMarker) -> Unit = {},
) {
    val cards = fixtures(false, sample == RouteSample.B, variant)
    val cart = PilotCart.A
    Column(Modifier.fillMaxSize().background(OdoocaColors.Bg)) {
        Row(Modifier.testTag("header").fillMaxWidth().background(OdoocaColors.Surface).heightIn(min = OdoocaSize.Header)
            .drawBehind {
                val y = size.height - .5.dp.toPx()
                drawLine(OdoocaColors.Line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            val back = Modifier.testTag("back").semantics { contentDescription = "Kembali" }
                .clickable { emit(OrderPosMarker.PreviewUnnumberedOutlet) }
            Canvas(Modifier.size(24.dp).then(back)) {
                val u = size.width / 24
                val start = Offset(9*u, 12*u)
                for (y in listOf(6, 18)) drawLine(OdoocaColors.Ink, start, Offset(15*u, y*u),
                    2.dp.toPx(), StrokeCap.Round)
            }
            Spacer(Modifier.width(12.dp))
            Text("Order · "+sample.names[1], color = OdoocaColors.Ink, style = style(18, 24, 700))
        }
        Column(Modifier.fillMaxWidth().weight(1f).testTag("body").verticalScroll(rememberScrollState())
            .padding(16.dp,12.dp,16.dp,20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.testTag("search").fillMaxWidth().heightIn(min = OdoocaSize.Field)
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
                Text("Cari nama atau SKU", color = OdoocaColors.DisabledFg, style = style(15, 22, 400))
            }
            Warning("Limit kredit terlampaui · order menunggu approval", Modifier.testTag("banner"))
            cards.forEach { ProductCard(it) }
        }
        Column(Modifier.fillMaxWidth().testTag("footer")
            .background(OdoocaColors.Surface).drawBehind {
                val y = .5.dp.toPx()
                drawLine(OdoocaColors.Line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }.padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val shape = RoundedCornerShape(OdoocaRadius.Lg)
            val button = Modifier.fillMaxWidth().heightIn(min = OdoocaSize.ButtonLg)
            Box(button.testTag("discount").border(1.dp, OdoocaColors.Border, shape), contentAlignment = Alignment.Center) {
                Text("Diskon footer · −${cart.footerDiscount}", color = OdoocaColors.Primary, style = style(15, 22, 600))
            }
            Box(button.testTag("view").background(OdoocaColors.Primary, shape), contentAlignment = Alignment.Center) {
                Text("${cart.rows.size} SKU · ${cart.total}   Lihat", color = OdoocaColors.Surface, style = style(15, 22, 600))
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun CanvasserOrderPreview() = OdoocaTheme { CanvasserOrderExample(RouteSample.A) }

@Preview(widthDp = 320, heightDp = 844, fontScale = 2f)
@Composable
private fun UnknownOrderPreview() = OdoocaTheme { CanvasserOrderExample(RouteSample.B) }
