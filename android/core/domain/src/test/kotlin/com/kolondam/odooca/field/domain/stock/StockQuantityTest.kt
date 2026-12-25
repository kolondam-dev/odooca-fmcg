package com.kolondam.odooca.field.domain.stock

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StockQuantityTest {
    private val three = StockPackaging(24, 6, 1)
    private val two = StockPackaging(24, 1, 1)
    private fun map(stock: Double?, packaging: StockPackaging = three, basis: String? = "carton") =
        StockQuantityMapper.fromCartonStock(stock, basis, packaging)

    @Test
    fun decomposesOneFreeStockBalanceByActualSkuRatio() {
        assertEquals(listOf(StockPart(StockTier.LARGEST, 1), StockPart(StockTier.INNER, 2),
            StockPart(StockTier.SMALLEST, 3)), map(1.625).parts)
        assertEquals(listOf(StockPart(StockTier.LARGEST, 1), StockPart(StockTier.SMALLEST, 3)),
            map(1.125, two).parts)
        // Same carton equivalent, different actual packaging, different quantities.
        assertEquals(listOf(1L, 1L, 1L), map(1.625, StockPackaging(8, 4, 1)).parts.map { it.quantity })
        assertTrue(map(1.625).isKnown)
    }

    @Test
    fun explicitZeroRetainsAllApplicableTiersButUnknownNeverBecomesZero() {
        assertEquals(listOf(0L, 0L, 0L), map(0.0).parts.map { it.quantity })
        assertEquals(listOf(0L, 0L), map(0.0, two).parts.map { it.quantity })
        assertEquals(listOf(null, null, null), map(null).parts.map { it.quantity })
        assertFalse(map(null).isKnown)
        assertFalse(map(0.0, basis = null).isKnown)
        assertFalse(map(0.0, basis = "pcs").isKnown)
        assertFalse(map(-1.0).isKnown)
        assertFalse(map(Double.NaN).isKnown)
        assertFalse(map(Double.POSITIVE_INFINITY).isKnown)
    }

    @Test
    fun equalPackIsValidAliasButSingleTierIsUnsupportedNotMissing() {
        assertEquals(listOf(StockPart(StockTier.LARGEST, 1), StockPart(StockTier.SMALLEST, 6)),
            map(150.0 / 144, StockPackaging(144, 144, 1)).parts)
        assertEquals(listOf(0L, 0L), map(0.0, StockPackaging(144, 144, 1)).parts.map { it.quantity })
        assertEquals(StockQuantityIssue.UNSUPPORTED_DISPLAY_TIER, map(12.0, StockPackaging(1, 1, 1)).issue)
        assertEquals(StockQuantityIssue.UNKNOWN_DATA, map(null).issue)
    }

    @Test
    fun toleratesDivisionNoiseNotFractionalPiecesAndDeclinesDegeneratePacking() {
        assertEquals(listOf(0L, 0L, 1L), map(1.0 / 24).parts.map { it.quantity })
        assertFalse(map(1.5 / 24).isKnown)
        assertFalse(map(1e300).isKnown)
        assertFalse(map(9_007_199_254_740_992.0 / 24).isKnown)
        listOf(StockPackaging(24, 5, 1), StockPackaging(24, 0, 1), StockPackaging(24, 6, 2)).forEach {
            assertEquals(StockQuantity.Unknown, map(1.0, it))
        }
    }
}
