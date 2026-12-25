package com.kolondam.odooca.field.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SnapshotEntity::class, OutletEntity::class, OutboxEntity::class,
        VisitDraftEntity::class, DraftPhotoWriteEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class OdoocaDatabase : RoomDatabase() {
    abstract fun snapshots(): SnapshotDao
    abstract fun outlets(): OutletDao
    abstract fun outbox(): OutboxDao
    abstract fun drafts(): VisitDraftDao

    companion object {
        fun create(context: Context): OdoocaDatabase =
            Room.databaseBuilder(context, OdoocaDatabase::class.java, "odooca-field.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}

/** Legacy rows and their media paths remain untouched. */
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `visit_draft` (`ownerId` TEXT NOT NULL, `draftId` TEXT NOT NULL, `serverId` " +
            "TEXT NOT NULL, `companyId` TEXT NOT NULL, `outletId` TEXT NOT NULL, `warehouseId` TEXT, " +
            "`businessDateWita` TEXT NOT NULL, `snapshotVersion` TEXT NOT NULL, `assignmentRef` TEXT, `formJson` " +
            "TEXT NOT NULL, `revision` INTEGER NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`ownerId`, `draftId`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `draft_photo_write` (`writeId` TEXT NOT NULL, `ownerId` TEXT NOT NULL, " +
            "`draftId` TEXT NOT NULL, `captureUuid` TEXT NOT NULL, `slot` TEXT NOT NULL, `captureJson` TEXT NOT " +
            "NULL, `relativePath` TEXT NOT NULL, `sessionGeneration` INTEGER NOT NULL, `draftRevision` INTEGER NOT " +
            "NULL, `status` TEXT NOT NULL, `sizeBytes` INTEGER, `sha256` TEXT, `activeSlot` TEXT, PRIMARY " +
            "KEY(`writeId`), FOREIGN KEY(`ownerId`, `draftId`) REFERENCES `visit_draft`(`ownerId`, `draftId`) ON " +
            "UPDATE NO ACTION ON DELETE RESTRICT )",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_draft_photo_write_relativePath` ON `draft_photo_write` " +
            "(`relativePath`)",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_draft_photo_write_ownerId_draftId_activeSlot` ON " +
            "`draft_photo_write` (`ownerId`, `draftId`, `activeSlot`)",
        )
    }
}
