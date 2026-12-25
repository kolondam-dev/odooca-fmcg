package com.kolondam.odooca.field.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import java.util.UUID

@Entity(tableName = "visit_draft", primaryKeys = ["ownerId", "draftId"])
data class VisitDraftEntity(
    val ownerId: String,
    val draftId: String,
    val serverId: String,
    val companyId: String,
    val outletId: String,
    val warehouseId: String?,
    val businessDateWita: String,
    val snapshotVersion: String,
    val assignmentRef: String?,
    val formJson: String,
    val revision: Long = 0,
    val status: String = "ACTIVE",
)

/** Only the current READY attempt has an activeSlot. SQLite permits multiple NULLs. */
@Entity(
    tableName = "draft_photo_write",
    foreignKeys = [ForeignKey(
        entity = VisitDraftEntity::class,
        parentColumns = ["ownerId", "draftId"],
        childColumns = ["ownerId", "draftId"],
        onDelete = ForeignKey.RESTRICT,
    )],
    indices = [
        Index(value = ["relativePath"], unique = true),
        Index(value = ["ownerId", "draftId", "activeSlot"], unique = true),
    ],
)
data class DraftPhotoWriteEntity(
    @PrimaryKey val writeId: String,
    val ownerId: String,
    val draftId: String,
    val captureUuid: String,
    val slot: String,
    val captureJson: String,
    val relativePath: String,
    val sessionGeneration: Long,
    val draftRevision: Long,
    val status: String = "WRITING",
    val sizeBytes: Long? = null,
    val sha256: String? = null,
    val activeSlot: String? = null,
)

@Dao
abstract class VisitDraftDao {
    @Insert
    protected abstract suspend fun insertDraft(row: VisitDraftEntity)

    suspend fun create(row: VisitDraftEntity) {
        require(row.ownerId.isNotBlank() && row.draftId.isNotBlank())
        require(row.status == "ACTIVE" && row.revision == 0L)
        insertDraft(row)
    }

    @Query("SELECT * FROM visit_draft WHERE ownerId=:owner AND draftId=:draft")
    abstract suspend fun get(owner: String, draft: String): VisitDraftEntity?

    @Query("""UPDATE visit_draft SET formJson=:form, revision=revision+1
        WHERE ownerId=:owner AND draftId=:draft AND revision=:expected AND status='ACTIVE'""")
    abstract suspend fun edit(owner: String, draft: String, expected: Long, form: String): Int

    @Query("""SELECT * FROM draft_photo_write
        WHERE ownerId=:owner AND draftId=:draft AND writeId=:id""")
    abstract suspend fun attempt(owner: String, draft: String, id: String): DraftPhotoWriteEntity?

    @Query("""SELECT * FROM draft_photo_write WHERE ownerId=:owner AND draftId=:draft
        AND activeSlot=:slot AND slot=:slot AND status='READY'""")
    abstract suspend fun ready(owner: String, draft: String, slot: String): DraftPhotoWriteEntity?

    @Insert
    protected abstract suspend fun insertAttempt(row: DraftPhotoWriteEntity)

    @Query("""UPDATE visit_draft SET revision=revision+1
        WHERE ownerId=:owner AND draftId=:draft AND revision=:expected AND status='ACTIVE'""")
    protected abstract suspend fun advance(owner: String, draft: String, expected: Long): Int

    @Transaction
    open suspend fun begin(row: DraftPhotoWriteEntity, expected: Long) {
        require(row.status == "WRITING" && row.activeSlot == null && row.sizeBytes == null && row.sha256 == null)
        require(row.slot.isNotBlank() && row.draftRevision == expected + 1)
        require(UUID.fromString(row.captureUuid).toString() == row.captureUuid)
        require(UUID.fromString(row.writeId).toString() == row.writeId)
        require(row.relativePath == "draft-media/" + row.writeId)
        check(advance(row.ownerId, row.draftId, expected) == 1)
        insertAttempt(row)
    }

    @Query("""UPDATE draft_photo_write SET activeSlot=NULL
        WHERE ownerId=:owner AND draftId=:draft AND activeSlot=:slot""")
    protected abstract suspend fun detach(owner: String, draft: String, slot: String)

    @Query("""UPDATE draft_photo_write SET status='READY', sizeBytes=:size, sha256=:hash, activeSlot=slot
        WHERE ownerId=:owner AND draftId=:draft AND writeId=:id AND status='WRITING'
        AND sessionGeneration=:generation AND draftRevision=:expected""")
    protected abstract suspend fun promote(
        owner: String, draft: String, id: String, generation: Long, expected: Long, size: Long, hash: String,
    ): Int

    /** Caller supplies the current authenticated generation and verified file metadata. */
    @Transaction
    open suspend fun markReady(
        owner: String, draft: String, id: String, generation: Long, expected: Long, size: Long, hash: String,
    ) {
        require(size > 0 && hash.matches(Regex("[0-9a-f]{64}")))
        val row = checkNotNull(attempt(owner, draft, id))
        check(advance(owner, draft, expected) == 1)
        detach(owner, draft, row.slot)
        check(promote(owner, draft, id, generation, expected, size, hash) == 1)
    }
}
