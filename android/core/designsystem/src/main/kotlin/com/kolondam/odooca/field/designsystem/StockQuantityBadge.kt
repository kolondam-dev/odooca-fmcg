package com.kolondam.odooca.field.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kolondam.odooca.field.domain.stock.StockPackaging
import com.kolondam.odooca.field.domain.stock.StockPart
import com.kolondam.odooca.field.domain.stock.StockQuantity
import com.kolondam.odooca.field.domain.stock.StockQuantityMapper
import com.kolondam.odooca.field.domain.stock.StockQuantityIssue
import com.kolondam.odooca.field.domain.stock.StockUnitNames
import com.kolondam.odooca.field.domain.stock.StockTier

enum class StockBadgePresentation { A, B, C }

/** Labels are explicit per caller/SKU; a packaging ratio is not evidence of a unit's name. */
data class StockUnitLabel(val short: String, val spoken: String)

data class StockBadgeLabels(
    val largest: StockUnitLabel = StockUnitLabel("Ktn", "karton"),
    val inner: StockUnitLabel = StockUnitLabel("Pak", "pack"),
    val smallest: StockUnitLabel = StockUnitLabel("Pcs", "pcs"),
) {
    fun forTier(tier: StockTier): StockUnitLabel = when (tier) {
        StockTier.LARGEST -> largest
        StockTier.INNER -> inner
        StockTier.SMALLEST -> smallest
    }

    companion object {
        fun fromUnitNames(names: StockUnitNames): StockBadgeLabels {
            val defaults = StockBadgeLabels()
            fun explicit(value: String?, fallback: StockUnitLabel) =
                value?.trim()?.takeIf { it.isNotEmpty() }?.let { StockUnitLabel(it, it) } ?: fallback
            return StockBadgeLabels(
                explicit(names.largest, defaults.largest),
                explicit(names.inner, defaults.inner),
                explicit(names.smallest, defaults.smallest),
            )
        }
    }
}

// StockBadge semantic aliases approved in Figma 6:149, separate from generated shared tokens.
private val BadgeLabelColor = Color(0xFF52637C)
private val BadgeDividerColor = Color(0xFFD1DBE8)

private fun badgeType(size: Int, line: Int, bold: Boolean) = TextStyle(
    fontFamily = InterFamily,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = 0.sp,
)

private fun StockPart.text() = quantity?.toString() ?: "—"

/**
 * Figma StockQuantityBadge node 6:149. Presentation is chosen by caller (default B);
 * the applicable tiers come from the quantity model. No click/action or silent auto-switch.
 * Flow wrapping and minimum rather than fixed height allow larger text to stay legible.
 * Cached stock is a point-in-time readback, not a promise of order reservation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockQuantityBadge(
    quantity: StockQuantity,
    modifier: Modifier = Modifier,
    presentation: StockBadgePresentation = StockBadgePresentation.B,
    labels: StockBadgeLabels = StockBadgeLabels(),
) {
    val isA = presentation == StockBadgePresentation.A
    val isC = presentation == StockBadgePresentation.C
    val three = quantity.parts.size == 3
    val minWidth = when {
        quantity.parts.isEmpty() -> 0
        isA -> if (three) 112 else 78
        isC -> if (three) 132 else 88
        else -> if (three) 155 else 106
    }
    val unsupported = quantity.issue == StockQuantityIssue.UNSUPPORTED_DISPLAY_TIER
    val spoken = if (unsupported) {
        "Satuan stok belum didukung oleh badge"
    } else if (quantity.parts.isEmpty() || quantity.parts.all { it.quantity == null }) {
        "Stok sistem belum diketahui"
    } else {
        "Stok sistem: " + quantity.parts.joinToString(", ") {
            val label = labels.forTier(it.tier).spoken
            it.quantity?.let { n -> "$n $label" } ?: "$label belum diketahui"
        }
    }
    FlowRow(
        modifier = modifier
            .clearAndSetSemantics { contentDescription = spoken }
            .widthIn(min = minWidth.dp)
            .heightIn(min = (if (isA) 18 else if (isC) 38 else 22).dp)
            .background(OdoocaColors.NeutralBg, RoundedCornerShape((if (isA) 9 else if (isC) 10 else 11).dp))
            .padding(horizontal = (if (isA) 5 else if (isC) 0 else 6).dp, vertical = (if (isC) 4 else 2).dp),
        horizontalArrangement = Arrangement.spacedBy(0.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (quantity.parts.isEmpty()) {
            Text(if (unsupported) "Satuan belum didukung" else "—", modifier = Modifier.padding(horizontal = OdoocaSpacing.S2),
                color = OdoocaColors.Ink, style = badgeType(10, 12, true))
        }
        quantity.parts.forEachIndexed { index, part ->
            // Divider and its following tier stay together if the allocated slot wraps.
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (index > 0) {
                    Box(Modifier.padding(horizontal = (if (isA) 4 else if (isC) 0 else 5).dp)
                        .width(0.65.dp).height((if (isA) 8 else if (isC) 28 else 12).dp)
                        .background(BadgeDividerColor))
                }
                StockBadgeSegment(part, labels.forTier(part.tier).short, presentation)
            }
        }
    }
}

@Composable
private fun StockBadgeSegment(part: StockPart, label: String, presentation: StockBadgePresentation) {
    val isA = presentation == StockBadgePresentation.A
    val isC = presentation == StockBadgePresentation.C
    val icon = when (part.tier) {
        StockTier.LARGEST -> if (presentation == StockBadgePresentation.B) R.drawable.stock_badge_largest_b
            else R.drawable.stock_badge_largest_ac
        StockTier.INNER -> if (presentation == StockBadgePresentation.B) R.drawable.stock_badge_inner_b
            else R.drawable.stock_badge_inner_ac
        StockTier.SMALLEST -> if (presentation == StockBadgePresentation.B) R.drawable.stock_badge_smallest_b
            else R.drawable.stock_badge_smallest_ac
    }
    if (isC) {
        Column(Modifier.widthIn(min = 43.3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(11.dp))
                Text(label, color = BadgeLabelColor, style = badgeType(8, 10, false), softWrap = true)
            }
            Text(part.text(), color = OdoocaColors.Ink, style = badgeType(14, 16, true), softWrap = true)
        }
    } else {
        val largest = part.tier == StockTier.LARGEST
        Row(
            Modifier.widthIn(min = (if (isA) { if (largest) 24 else 22 } else { if (largest) 40 else 37 }).dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(icon), contentDescription = null, modifier = Modifier.size((if (isA) 11 else 13).dp))
            Text(part.text(), color = OdoocaColors.Ink, style = if (isA) badgeType(9, 10, true) else badgeType(10, 12, true))
            if (!isA) Text(label, color = BadgeLabelColor, style = badgeType(8, 10, false), softWrap = true)
        }
    }
}

@Preview(showBackground = true, widthDp = 320)
@Preview(showBackground = true, widthDp = 160, fontScale = 2f)
@Composable
private fun StockBadgePreview() {
    val two = StockQuantityMapper.fromCartonStock(12.0 + 7.0 / 24, "carton", StockPackaging(24, 1, 1))
    val three = StockQuantityMapper.fromCartonStock(12.0 + 43.0 / 48, "carton", StockPackaging(48, 12, 1))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(8.dp)) {
        StockBadgePresentation.entries.forEach {
            StockQuantityBadge(two, presentation = it)
            StockQuantityBadge(three, presentation = it)
        }
        StockQuantityBadge(StockQuantityMapper.fromCartonStock(0.0, "carton", StockPackaging(24, 6, 1)))
        StockQuantityBadge(StockQuantityMapper.fromCartonStock(null, "carton", StockPackaging(24, 6, 1)))
        StockQuantityBadge(StockQuantity.Unknown)
        StockQuantityBadge(StockQuantity.Unsupported)
    }
}
