package com.kolondam.odooca.field.data.repo

import com.kolondam.odooca.field.data.db.SnapshotEntity
import com.kolondam.odooca.field.data.network.ApiJson
import com.kolondam.odooca.field.data.network.ProductDto
import com.kolondam.odooca.field.data.network.ScopeDto
import com.kolondam.odooca.field.data.network.SnapshotDto
import com.kolondam.odooca.field.domain.stock.StockPackaging
import com.kolondam.odooca.field.domain.stock.StockQuantity
import com.kolondam.odooca.field.domain.stock.StockQuantityMapper
import com.kolondam.odooca.field.domain.stock.StockUnitNames

fun ProductDto.stockQuantity(): StockQuantity {
    val ratios = packaging?.let {
        val carton = it.carton ?: return@let null
        val pack = it.pack ?: return@let null
        val pcs = it.pcs ?: return@let null
        StockPackaging(carton, pack, pcs)
    }
    return StockQuantityMapper.fromCartonStock(stock, stockBasis, ratios)
}

fun ProductDto.stockUnitNames() = StockUnitNames(
    cartonLabel?.trim()?.takeIf { it.isNotEmpty() },
    packLabel?.trim()?.takeIf { it.isNotEmpty() },
    unitLabel?.trim()?.takeIf { it.isNotEmpty() },
)

/** Timestamp and scope travel with quantities: cache is not current server availability. */
data class CachedStockCatalog(
    val scope: ScopeDto,
    val version: String,
    val updatedAt: String,
    val fetchedAtMs: Long,
    val products: List<ProductDto>,
)

internal fun SnapshotEntity.stockCatalogFor(ownerId: String, companyId: String): CachedStockCatalog? {
    if (this.ownerId != ownerId) return null
    val snapshot = runCatching { ApiJson.decodeFromString(SnapshotDto.serializer(), rawJson) }.getOrNull()
        ?: return null
    val scope = snapshot.scope ?: return null
    if (scope.userId != ownerId || scope.companyId != companyId || version != snapshot.version || businessDate != scope.businessDate ||
        updatedAt != snapshot.updatedAt
    ) return null
    return CachedStockCatalog(scope, version, updatedAt, fetchedAtMs, snapshot.products)
}
