package com.kolondam.odooca.field.data.repo

import androidx.room.withTransaction
import com.kolondam.odooca.field.data.db.OdoocaDatabase
import com.kolondam.odooca.field.data.db.OutletEntity
import com.kolondam.odooca.field.data.db.SnapshotEntity
import com.kolondam.odooca.field.data.network.ApiException
import com.kolondam.odooca.field.data.network.ApiJson
import com.kolondam.odooca.field.data.network.IdentityDto
import com.kolondam.odooca.field.data.network.OdoocaApi
import com.kolondam.odooca.field.data.network.OutletDto
import com.kolondam.odooca.field.data.network.SnapshotDto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

data class HomeSnapshot(val metadata: SnapshotEntity, val outlets: List<OutletEntity>)

class SnapshotRepository(private val api: OdoocaApi, private val db: OdoocaDatabase) {
    fun observeSnapshot(ownerId: String): Flow<SnapshotEntity?> = db.snapshots().observe(ownerId)

    fun observeOutlets(ownerId: String): Flow<List<OutletEntity>> = db.outlets().observe(ownerId)

    // SnapshotDto defaults an absent outlets field to []. Home requires an explicit array.
    private fun checkedJson(raw: String): JsonObject {
        val root = ApiJson.parseToJsonElement(raw)
        require(root is JsonObject && root["outlets"] is JsonArray) { "Invalid snapshot outlets" }
        return root
    }

    private fun SnapshotDto.belongsTo(user: IdentityDto): Boolean =
        scope?.let { it.userId == user.id && it.companyId == user.companyId &&
            it.businessDate == user.businessDate } == true

    private suspend fun read(owner: String): HomeSnapshot? {
        val metadata = db.snapshots().read(owner) ?: return null
        return HomeSnapshot(metadata, db.outlets().read(owner))
    }

    fun isCurrentDay(user: IdentityDto, serverTimeMs: Long): Boolean {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone("Asia/Makassar")
        }
        return day.format(Date(serverTimeMs)) == user.businessDate
    }

    suspend fun cached(user: IdentityDto, serverTimeMs: Long = System.currentTimeMillis()): HomeSnapshot? = db.withTransaction {
        if (!isCurrentDay(user, serverTimeMs)) return@withTransaction null
        val data = read(user.id)
        if (data == null) {
            // A row without snapshot metadata cannot belong to a verified projection.
            db.outlets().deleteFor(user.id)
            return@withTransaction null
        }
        val metadata = data.metadata
        val valid = try {
            val dto = ApiJson.decodeFromJsonElement(SnapshotDto.serializer(), checkedJson(metadata.rawJson))
            metadata.ownerId == user.id && dto.belongsTo(user) &&
                metadata.businessDate == dto.scope?.businessDate &&
                metadata.version == dto.version && metadata.updatedAt == dto.updatedAt &&
                dto.matchesProjection(user.id, data.outlets)
        } catch (_: IllegalArgumentException) {
            false
        }
        // Return normally so eviction commits in the same transaction as the read.
        if (!valid) deleteCache(user.id)
        data.takeIf { valid }
    }

    private fun SnapshotDto.matchesProjection(owner: String, rows: List<OutletEntity>): Boolean {
        if (outlets.size != rows.size) return false
        // Room sorts by name. Consume each primary key once, independent of wire order.
        val remaining = rows.associateByTo(HashMap()) { it.id }
        return outlets.all { remaining.remove(it.id) == it.toEntity(owner) }
    }

    private suspend fun deleteCache(owner: String) {
        db.outlets().deleteFor(owner)
        db.snapshots().deleteFor(owner)
    }

    // Do not leave a previously authorised cache available to a later offline session.
    private suspend fun revoke(owner: String) = withContext(NonCancellable) {
        db.withTransaction { deleteCache(owner) }
    }

    /** Mengambil snapshot dari server dan menggantikan cache pemilik dalam satu transaksi. */
    suspend fun refresh(user: IdentityDto): HomeSnapshot {
        val ownerId = user.id
        val (raw, dto) = try {
            api.snapshot().also { (json, snapshot) ->
                checkedJson(json)
                val ids = HashSet<String>()
                require(snapshot.outlets.all { ids.add(it.id) }) { "Duplicate outlet ID" }
            }
        } catch (e: ApiException) {
            if (e.status == 403 || e.status == 422 || e.status == 409) revoke(ownerId)
            throw e
        } catch (e: IllegalArgumentException) {
            // Invalid or incomplete JSON must not leave a previous route available.
            revoke(ownerId)
            throw e
        }
        if (!dto.belongsTo(user)) {
            revoke(ownerId)
            error("Snapshot scope mismatch")
        }
        return db.withTransaction {
            db.snapshots().upsert(
                SnapshotEntity(
                    ownerId = ownerId,
                    version = dto.version,
                    businessDate = dto.scope?.businessDate.orEmpty(),
                    updatedAt = dto.updatedAt,
                    fetchedAtMs = System.currentTimeMillis(),
                    rawJson = raw,
                ),
            )
            db.outlets().deleteFor(ownerId)
            db.outlets().insertAll(dto.outlets.map { it.toEntity(ownerId) })
            checkNotNull(read(ownerId))
        }
    }

    private fun OutletDto.toEntity(ownerId: String) = OutletEntity(
        ownerId = ownerId,
        id = id,
        name = name,
        channel = channel,
        address = address,
        distance = distance,
        time = time,
        latitude = latitude,
        longitude = longitude,
        radius = radius,
        imageUrl = imageUrl,
    )
}
