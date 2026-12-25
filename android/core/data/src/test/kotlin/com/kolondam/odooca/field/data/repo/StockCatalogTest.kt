package com.kolondam.odooca.field.data.repo

import com.kolondam.odooca.field.data.db.SnapshotEntity
import com.kolondam.odooca.field.data.network.ApiJson
import com.kolondam.odooca.field.data.network.SnapshotDto
import com.kolondam.odooca.field.domain.stock.StockUnitNames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class StockCatalogTest {
    private val raw = """
        {
          "version":"snapshot-v2", "updatedAt":"2026-12-24T00:00:00Z",
          "scope":{"company_id":"1","user_id":"A","warehouse_id":"5","business_date":"2026-12-24"},
          "products":[
            {"id":"1","name":"Three","carton_label":"Box","pack_label":"Renceng","unit_label":"Pieces","stock":1.625,"stock_basis":"carton","packaging":{"carton":24,"pack":6,"pcs":1}},
            {"id":"2","name":"Zero","stock":0,"stock_basis":"carton","packaging":{"carton":24,"pack":1,"pcs":1}},
            {"id":"3","name":"Missing","stock_basis":"carton","packaging":{"carton":24,"pack":6,"pcs":1}},
            {"id":"4","name":"Legacy","stock":0}
          ]
        }
    """.trimIndent()
    private val row = SnapshotEntity("A", "snapshot-v2", "2026-12-24",
        "2026-12-24T00:00:00Z", 123L, raw)

    @Test
    fun rawColdCacheAndNetworkDecodeUseSameMappingAndKeepUnknownDistinct() {
        val fresh = ApiJson.decodeFromString(SnapshotDto.serializer(), raw)
        val cached = assertNotNull(row.stockCatalogFor("A", "1"))
        assertEquals(123L, cached.fetchedAtMs)
        assertEquals(fresh.scope, cached.scope)
        assertEquals(StockUnitNames("Box", "Renceng", "Pieces"), cached.products[0].stockUnitNames())
        assertEquals(StockUnitNames(null, null, null), cached.products[1].stockUnitNames())
        val stock = cached.products.map { it.stockQuantity() }
        assertEquals(fresh.products.map { it.stockQuantity() }, stock)
        assertEquals(listOf(1L, 2L, 3L), stock[0].parts.map { it.quantity })
        assertEquals(listOf(0L, 0L), stock[1].parts.map { it.quantity })
        assertFalse(stock[2].isKnown)
        assertFalse(stock[3].isKnown)
    }

    @Test
    fun anotherOwnerAndInconsistentCacheCannotExposeStock() {
        assertNull(row.stockCatalogFor("B", "1"))
        assertNull(row.stockCatalogFor("A", "2"))
        assertNull(row.copy(ownerId = "B").stockCatalogFor("B", "1"))
        assertNull(row.copy(version = "mismatch").stockCatalogFor("A", "1"))
        assertNull(row.copy(rawJson = "invalid").stockCatalogFor("A", "1"))
    }
}
