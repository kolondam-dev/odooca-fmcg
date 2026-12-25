package com.kolondam.odooca.field.domain.stock

import kotlin.math.abs
import kotlin.math.round

enum class StockTier { LARGEST, INNER, SMALLEST }

data class StockPart(val tier: StockTier, val quantity: Long?)

/** Read-only availability; null quantity is unknown, never an implied zero. */
enum class StockQuantityIssue { UNKNOWN_DATA, UNSUPPORTED_DISPLAY_TIER }

data class StockQuantity(val parts: List<StockPart>, val issue: StockQuantityIssue? = null) {
    val isKnown: Boolean get() = parts.isNotEmpty() && parts.all { it.quantity != null }
    companion object {
        val Unknown = StockQuantity(emptyList(), StockQuantityIssue.UNKNOWN_DATA)
        val Unsupported = StockQuantity(emptyList(), StockQuantityIssue.UNSUPPORTED_DISPLAY_TIER)
    }
}

/** Each ratio is expressed in pieces, not the number of the preceding package. */
data class StockPackaging(val carton: Int, val pack: Int, val pcs: Int)

/** Optional labels already accepted by the shared mobile contract. */
data class StockUnitNames(val largest: String?, val inner: String?, val smallest: String?)

object StockQuantityMapper {
    fun fromCartonStock(stock: Double?, basis: String?, packaging: StockPackaging?): StockQuantity {
        // Validate canonical packaging separately from display eligibility.
        if (packaging == null || packaging.pcs != 1 || packaging.carton !in 1..1_000_000 ||
            packaging.pack !in 1..packaging.carton || packaging.carton % packaging.pack != 0
        ) return StockQuantity.Unknown

        // Same-size pack is an alias, not a distinct stock-display tier (PWA splitUnits).
        if (packaging.carton == 1) return StockQuantity.Unsupported
        val hasInner = packaging.pack > 1 && packaging.pack < packaging.carton
        val tiers = if (!hasInner) listOf(StockTier.LARGEST, StockTier.SMALLEST)
            else listOf(StockTier.LARGEST, StockTier.INNER, StockTier.SMALLEST)
        val unknown = StockQuantity(tiers.map { StockPart(it, null) }, StockQuantityIssue.UNKNOWN_DATA)
        if (basis != "carton" || stock == null || !stock.isFinite() || stock < 0) return unknown

        val pieces = stock * packaging.carton
        // Odoo serializes division by carton, so allow only floating-point representation noise
        // close to a whole piece. Real fractional pieces and unsafe magnitudes remain unknown.
        val whole = round(pieces)
        if (!pieces.isFinite() || whole > 9_007_199_254_740_991.0 || Math.ulp(pieces) > 0.25 ||
            abs(pieces - whole) > minOf(0.000001, maxOf(0.000000001, Math.ulp(pieces) * 4))
        ) return unknown
        val total = whole.toLong()
        val rest = total % packaging.carton
        return StockQuantity(buildList {
            add(StockPart(StockTier.LARGEST, total / packaging.carton))
            if (hasInner) add(StockPart(StockTier.INNER, rest / packaging.pack))
            add(StockPart(StockTier.SMALLEST, if (hasInner) rest % packaging.pack else rest))
        })
    }
}
