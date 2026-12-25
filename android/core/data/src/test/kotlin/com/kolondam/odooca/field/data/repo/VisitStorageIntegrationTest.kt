package com.kolondam.odooca.field.data.repo

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteFullException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.SupportSQLiteStatement
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.kolondam.odooca.field.data.db.OdoocaDatabase
import com.kolondam.odooca.field.data.network.ApiConfig
import com.kolondam.odooca.field.data.network.ApiJson
import com.kolondam.odooca.field.data.network.OdoocaApi
import com.kolondam.odooca.field.data.network.PersistentCookieJar
import com.kolondam.odooca.field.data.security.SecretCipher
import com.kolondam.odooca.field.data.security.SessionStore
import com.kolondam.odooca.field.domain.evidence.EvidenceCapture
import com.kolondam.odooca.field.domain.evidence.PhotoHash
import com.kolondam.odooca.field.domain.sync.CommandState
import com.kolondam.odooca.field.domain.sync.QueueKind
import com.kolondam.odooca.field.domain.visit.BuildResult
import com.kolondam.odooca.field.domain.visit.Fix
import com.kolondam.odooca.field.domain.visit.Site
import com.kolondam.odooca.field.domain.visit.VisitContext
import java.io.File
import java.util.UUID
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** DEV-03B: atomisitas pasangan antrean pada DB file-backed, bukan sekadar aturan planner. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VisitStorageIntegrationTest {
    private lateinit var context: Context
    private lateinit var database: OdoocaDatabase
    private lateinit var outbox: OutboxRepository
    private lateinit var visit: VisitRepository
    private lateinit var photo: File
    private val databaseName = "visit-storage-${UUID.randomUUID()}.db"
    private val bytes = byteArrayOf(1, 2, 3, 4)
    private val now = 1_796_978_400_000L
    private val site = Site(-1.0, 124.0, 50.0)
    private val fix = Fix(site.latitude, site.longitude, 3.0, now - 1_000)
    private val visitContext = VisitContext(
        UUID.randomUUID().toString(), UUID.randomUUID().toString(), "2026-12-11",
        "fixture-v1", "42", site, fix, null,
    )

    @BeforeTest
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        photo = File.createTempFile("synthetic-evidence-", ".jpg", context.filesDir)
        photo.writeBytes(bytes)
        openDatabase()
    }

    @AfterTest
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
        photo.delete()
    }

    private fun openDatabase(fault: FullOnCommand? = null) {
        database = Room.databaseBuilder(context, OdoocaDatabase::class.java, databaseName)
            .allowMainThreadQueries()
            .apply { if (fault != null) openHelperFactory(fault) }
            .build()
        val store = SessionStore(context, object : SecretCipher {
            override fun encrypt(plain: String) = plain
            override fun decrypt(token: String): String? = token
        })
        val api = OdoocaApi(ApiConfig("", null), PersistentCookieJar(store), store)
        val noNetwork = object : SessionRequestGate {
            override suspend fun <T> withOwner(
                ownerId: String,
                block: suspend (SessionLease) -> T,
            ): SessionAccess<T> = error("enqueue must not open a network session")

            override suspend fun invalidate(lease: SessionLease) = error("enqueue must not invalidate a session")
        }
        outbox = OutboxRepository(database, api, noNetwork)
        visit = VisitRepository(database, outbox)
    }

    private fun reopen() {
        database.close()
        openDatabase()
    }

    private fun capture(id: String) = EvidenceCapture(
        id, visitContext.outletId, visitContext.businessDate, visitContext.snapshotVersion,
        now - 1_000, now, fix, site,
    )

    @Test
    fun duplicateCommandRollsBackNewEvidenceAndPreservesOtherOwnerAfterReopen(): Unit = runBlocking {
        val commandId = UUID.randomUUID().toString()
        val evidenceId = UUID.randomUUID().toString()
        val otherId = UUID.randomUUID().toString()
        outbox.enqueueCommand("A", commandId, """{"original":true}""", nowMs = now)
        outbox.enqueueCommand("B", otherId, """{"other":true}""", nowMs = now)
        val original = assertNotNull(database.outbox().get(commandId))
        val other = assertNotNull(database.outbox().get(otherId))

        // First insert uses a fresh UUID; only the second insert conflicts.
        assertFailsWith<SQLiteConstraintException> {
            visit.queueCheckIn("A", now, commandId, capture(evidenceId), photo, visitContext)
        }

        assertNull(database.outbox().get(evidenceId))
        assertEquals(listOf(original), database.outbox().all("A"))
        assertEquals(listOf(other), database.outbox().all("B"))
        reopen()
        assertNull(database.outbox().get(evidenceId))
        assertEquals(listOf(original), database.outbox().all("A"))
        assertEquals(listOf(other), database.outbox().all("B"))
        assertContentEquals(bytes, photo.readBytes())
    }

    @Test
    fun validCheckInPersistsBothLinkedRowsAndOriginalPhotoAfterReopen(): Unit = runBlocking {
        val commandId = UUID.randomUUID().toString()
        val evidenceId = UUID.randomUUID().toString()
        val result = assertIs<BuildResult.Ok>(
            visit.queueCheckIn("A", now, commandId, capture(evidenceId), photo, visitContext),
        )

        reopen()
        val rows = database.outbox().all("A")
        assertEquals(listOf(evidenceId, commandId), rows.map { it.id })
        val (evidence, command) = rows
        assertEquals(QueueKind.EVIDENCE.name, evidence.kind)
        assertEquals(QueueKind.COMMAND.name, command.kind)
        assertEquals(CommandState.QUEUED.name, evidence.state)
        assertEquals(CommandState.QUEUED.name, command.state)
        assertEquals("[]", evidence.dependsOnJson)
        assertEquals("""["$evidenceId"]""", command.dependsOnJson)
        assertEquals(photo.absolutePath, evidence.filePath)
        assertEquals(result.json, command.payload)
        val ref = ApiJson.parseToJsonElement(command.payload).jsonObject
            .getValue("payload").jsonObject.getValue("evidence").jsonObject
        assertEquals(evidenceId, ref.getValue("id").jsonPrimitive.content)
        assertEquals(PhotoHash.sha256Hex(bytes), ref.getValue("packageHash").jsonPrimitive.content)
        assertContentEquals(bytes, File(assertNotNull(evidence.filePath)).readBytes())
        assertEquals(emptyList(), database.outbox().all("B"))
    }

    // Fail at the SQLite statement boundary, inside the real Room transaction.
    // The fault is scoped to one database and one command, never to the host filesystem.
    private class FullOnCommand(
        val commandId: String,
        val evidenceId: String,
    ) : SupportSQLiteOpenHelper.Factory {
        var attemptedPayload: ByteArray? = null

        override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
            val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
            return object : SupportSQLiteOpenHelper by helper {
                override val writableDatabase: SupportSQLiteDatabase
                    get() = intercept(helper.writableDatabase)

                override val readableDatabase: SupportSQLiteDatabase
                    get() = intercept(helper.readableDatabase)
            }
        }

        private fun intercept(db: SupportSQLiteDatabase) = object : SupportSQLiteDatabase by db {
            override fun compileStatement(sql: String): SupportSQLiteStatement {
                val statement = db.compileStatement(sql)
                if (!sql.trimStart().startsWith("INSERT", ignoreCase = true) ||
                    !sql.contains("outbox", ignoreCase = true)
                ) return statement
                return object : SupportSQLiteStatement by statement {
                    private val strings = mutableMapOf<Int, String>()

                    override fun bindString(index: Int, value: String) {
                        statement.bindString(index, value)
                        strings[index] = value
                    }

                    override fun clearBindings() {
                        strings.clear()
                        statement.clearBindings()
                    }

                    private fun checkSpace() {
                        if (commandId !in strings.values) return
                        check(db.inTransaction())
                        db.query("SELECT id FROM outbox WHERE id = ?", arrayOf(evidenceId)).use {
                            check(it.moveToFirst())
                        }
                        attemptedPayload = strings.values.single { it.startsWith("{") && commandId in it }
                            .encodeToByteArray()
                        throw SQLiteFullException("S1 synthetic full on command insert")
                    }

                    override fun execute() {
                        checkSpace()
                        statement.execute()
                    }

                    override fun executeInsert(): Long {
                        checkSpace()
                        return statement.executeInsert()
                    }
                }
            }
        }
    }

    @Test
    fun fullOnCommandRollsBackEvidenceAndRetryPersistsSameIntentExactlyOnce(): Unit = runBlocking {
        val commandId = UUID.randomUUID().toString()
        val evidenceId = UUID.randomUUID().toString()
        val draft = capture(evidenceId)
        val otherId = UUID.randomUUID().toString()
        outbox.enqueueCommand("B", otherId, """{"client_uuid":"$otherId"}""", nowMs = now)
        val other = assertNotNull(database.outbox().get(otherId)).copy(
            state = CommandState.ACCEPTED.name,
            receiptReference = "R-$otherId",
            receiptJson = """{"client_uuid":"$otherId","status":"accepted","reference":"R-$otherId"}""",
        )
        database.outbox().update(other)
        val pendingId = UUID.randomUUID().toString()
        outbox.enqueueCommand("B", pendingId, """{"client_uuid":"$pendingId"}""", nowMs = now + 2)
        val otherRows = listOf(other, assertNotNull(database.outbox().get(pendingId)))
        val fault = FullOnCommand(commandId, evidenceId)
        database.close()
        openDatabase(fault)

        suspend fun submit() = visit.queueCheckIn("A", now, commandId, draft, photo, visitContext)
        suspend fun assertRolledBack() {
            assertNull(database.outbox().get(evidenceId))
            assertNull(database.outbox().get(commandId))
            assertEquals(emptyList(), database.outbox().all("A"))
            assertEquals(otherRows, database.outbox().all("B"))
            assertEquals(capture(evidenceId), draft)
            assertContentEquals(bytes, photo.readBytes())
        }

        assertFailsWith<SQLiteFullException> { submit() }
        val attempted = assertNotNull(fault.attemptedPayload)
        assertRolledBack()
        reopen() // Remove the fault, keeping the same DB, photo, capture, UUIDs and timestamp.
        assertRolledBack()
        val result = assertIs<BuildResult.Ok>(submit())
        assertContentEquals(attempted, result.json.encodeToByteArray())

        reopen()
        val rows = database.outbox().all("A")
        assertEquals(listOf(evidenceId, commandId), rows.map { it.id })
        val (evidence, command) = rows
        assertEquals(QueueKind.EVIDENCE.name, evidence.kind)
        assertEquals(QueueKind.COMMAND.name, command.kind)
        assertEquals(photo.absolutePath, evidence.filePath)
        assertEquals("""["$evidenceId"]""", command.dependsOnJson)
        assertContentEquals(attempted, command.payload.encodeToByteArray())
        for (row in rows) {
            assertEquals("A", row.ownerId)
            assertEquals(CommandState.QUEUED.name, row.state)
            assertNull(row.receiptJson)
        }
        assertEquals(otherRows, database.outbox().all("B"))
        assertContentEquals(bytes, photo.readBytes())
    }
}
