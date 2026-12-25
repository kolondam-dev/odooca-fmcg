package com.kolondam.odooca.field.data.db

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.kolondam.odooca.field.data.network.ApiConfig
import com.kolondam.odooca.field.data.network.OdoocaApi
import com.kolondam.odooca.field.data.network.PersistentCookieJar
import com.kolondam.odooca.field.data.repo.OutboxRepository
import com.kolondam.odooca.field.data.repo.SessionAccess
import com.kolondam.odooca.field.data.repo.SessionLease
import com.kolondam.odooca.field.data.repo.SessionRequestGate
import com.kolondam.odooca.field.data.security.SecretCipher
import com.kolondam.odooca.field.data.security.SessionStore
import com.kolondam.odooca.field.domain.evidence.PhotoHash
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DraftMigrationTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val owners = listOf("A", "B")
    private val legacyQueries = listOf(
        "SELECT * FROM snapshot ORDER BY ownerId",
        "SELECT * FROM outlet ORDER BY ownerId,id",
        "SELECT * FROM outbox ORDER BY ownerId,id",
    )
    private val ddl = """SELECT type,name,sql FROM sqlite_master
        WHERE type IN ('table','index') AND name NOT LIKE 'sqlite_%'
        AND name NOT IN ('android_metadata','room_master_table') ORDER BY type,name"""

    private fun rows(cursor: Cursor) = cursor.use {
        buildList {
            while (it.moveToNext()) {
                add(List(it.columnCount) { i -> it.getType(i) to it.getString(i) })
            }
        }
    }

    private fun schema(version: Int): JSONObject {
        val resource = "/com.kolondam.odooca.field.data.db.OdoocaDatabase/$version.json"
        val bytes = checkNotNull(javaClass.getResourceAsStream(resource)).use { it.readBytes() }
        if (version == 1) {
            assertEquals("dcf229ba9785f4626e33e60c5b49229a8fb6c97e5a04602db4ee44e0fa214544", PhotoHash.sha256Hex(bytes))
        }
        return JSONObject(bytes.decodeToString()).getJSONObject("database").also {
            assertEquals(version, it.getInt("version"))
        }
    }

    private fun install(db: SQLiteDatabase, version: Int) {
        val export = schema(version)
        val tables = export.getJSONArray("entities")
        for (i in 0 until tables.length()) {
            val table = tables.getJSONObject(i)
            fun create(item: JSONObject) {
                db.execSQL(item.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")))
            }
            create(table)
            val indices = table.optJSONArray("indices") ?: continue
            for (j in 0 until indices.length()) create(indices.getJSONObject(j))
        }
        val setup = export.getJSONArray("setupQueries")
        for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
        db.version = version
        assertEquals(version, db.version)
    }

    private fun uuid() = UUID.randomUUID().toString()

    private inner class Legacy(val owner: String) {
        val evidence = uuid()
        val command = uuid()
        val prior = uuid()
        val bytes = "synthetic-$owner".encodeToByteArray()
        val photo = File.createTempFile("legacy-", ".jpg", context.filesDir).apply { writeBytes(bytes) }
        val hash = PhotoHash.sha256Hex(bytes)
        val metadata = """{"client_uuid":"$evidence"}"""
        val payload = """{"client_uuid":"$command", "evidence":{"id":"$evidence","packageHash":"$hash"}}"""
        val receipt = """{"client_uuid":"$prior","status":"accepted","reference":"R-$owner"}"""

        fun seed(db: SQLiteDatabase) {
            db.execSQL("INSERT INTO snapshot VALUES (?,?,?,?,?,?)",
                arrayOf<Any?>(owner, "v-$owner", "2026-12-25", "2026-12-25T00:00:00Z", 11L, """{"owner":"$owner"}"""))
            db.execSQL("INSERT INTO outlet VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                arrayOf<Any?>(owner, "42", "Outlet $owner", "retail", "fixture", "1", "2", 1.25, 2.5, 30.0, null))
            val insert = "INSERT INTO outbox VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)"
            db.execSQL(insert, arrayOf<Any?>(prior, owner, "COMMAND", "ACCEPTED", 1, 1, 0, "[]",
                """{"client_uuid":"$prior"}""", null, "R-$owner", "OK", null, receipt))
            db.execSQL(insert, arrayOf<Any?>(evidence, owner, "EVIDENCE", "QUEUED", 2, 2, 3, "[]",
                metadata, "retry", null, null, photo.absolutePath, null))
            db.execSQL(insert, arrayOf<Any?>(command, owner, "COMMAND", "QUEUED", 3, 0, 0, """["$evidence"]""",
                payload, null, null, null, null, null))
        }

        fun verifyPhoto() {
            assertContentEquals(bytes, photo.readBytes())
            assertEquals(hash, PhotoHash.sha256Hex(photo.readBytes()))
        }
    }

    private fun verifyIntegrity(db: SupportSQLiteDatabase) {
        db.query("PRAGMA integrity_check").use { assertTrue(it.moveToFirst()); assertEquals("ok", it.getString(0)) }
        assertTrue(rows(db.query("PRAGMA foreign_key_check")).isEmpty())
        db.query("PRAGMA foreign_keys").use { assertTrue(it.moveToFirst()); assertEquals(1, it.getInt(0)) }
    }

    @Test
    fun a10MigratesBothOwnersAndResumesOnlyOnExplicitFlush(): Unit = runBlocking(Dispatchers.IO) {
        val legacy = owners.map { Legacy(it) }
        val before = context.openOrCreateDatabase("odooca-field.db", 0, null).use { db ->
            install(db, 1)
            legacy.forEach { it.seed(db) }
            legacyQueries.map { rows(db.rawQuery(it, null)) }
        }
        val expected = context.openOrCreateDatabase("export.db", 0, null).use {
            install(it, 2)
            rows(it.rawQuery(ddl, null))
        }
        val fresh = Room.databaseBuilder(context, OdoocaDatabase::class.java, "fresh.db").build()
        try {
            assertEquals(expected, rows(fresh.openHelper.writableDatabase.query(ddl)))
        } finally {
            fresh.close()
        }

        val room = OdoocaDatabase.create(context)
        try {
            val db = room.openHelper.writableDatabase
            assertEquals(2, db.version)
            assertEquals(expected, rows(db.query(ddl)))
            db.query("SELECT identity_hash FROM room_master_table WHERE id=42").use {
                assertTrue(it.moveToFirst())
                assertEquals(schema(2).getString("identityHash"), it.getString(0))
            }
            assertEquals(before, legacyQueries.map { rows(db.query(it)) })
            for (table in listOf("visit_draft", "draft_photo_write")) {
                assertTrue(rows(db.query("SELECT * FROM $table")).isEmpty())
            }
            legacy.forEach { it.verifyPhoto() }
            verifyIntegrity(db)
        } finally {
            room.close()
        }

        val reopened = OdoocaDatabase.create(context)
        try {
            val db = reopened.openHelper.writableDatabase
            assertEquals(before, legacyQueries.map { rows(db.query(it)) })
            val b = reopened.outbox().all("B")
            resume(reopened, legacy.first())
            assertEquals(b, reopened.outbox().all("B"))
            val a = reopened.outbox().all("A")
            resume(reopened, legacy.last())
            assertEquals(a, reopened.outbox().all("A"))
            legacy.forEach { it.verifyPhoto() }
            verifyIntegrity(db)
        } finally {
            reopened.close()
        }
    }

    private suspend fun resume(room: OdoocaDatabase, item: Legacy) {
        val calls = ConcurrentLinkedQueue<Pair<String, String>>()
        val server = ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"))
        val worker = thread(isDaemon = true) {
            repeat(2) {
                val socket = runCatching { server.accept() }.getOrNull() ?: return@thread
                socket.use {
                    it.soTimeout = 5000
                    val input = it.getInputStream().bufferedReader(Charsets.ISO_8859_1)
                    val path = input.readLine().split(' ')[1]
                    val headers = generateSequence { input.readLine() }.takeWhile { line -> line.isNotEmpty() }
                    val length = headers.single { line -> line.startsWith("Content-Length:", true) }
                        .substringAfter(':').trim().toInt()
                    val body = buildString {
                        repeat(length) { append(input.read().also { value -> check(value >= 0) }.toChar()) }
                    }
                    calls.add(path to body)
                    val response = if (path == "/api/v1/evidence") {
                        """{"client_uuid":"${item.evidence}","binding_sha256":"${item.hash}",
                            "original_sha256":"${item.hash}","watermarked_sha256":"${item.hash}",
                            "latitude":1.25,"longitude":2.5,"accuracy":3.0,"photo_selected_at":"2026-12-25T00:00:00Z"}"""
                    } else {
                        """{"client_uuid":"${item.command}","status":"accepted"}"""
                    }.encodeToByteArray()
                    val output = it.getOutputStream()
                    output.write(("HTTP/1.1 200 OK\r\nConnection: close\r\n" +
                        "Content-Type: application/json\r\nContent-Length: ${response.size}\r\n\r\n").encodeToByteArray())
                    output.write(response)
                    output.flush()
                }
            }
        }
        try {
            val store = SessionStore(context, object : SecretCipher {
                override fun encrypt(plain: String) = plain
                override fun decrypt(token: String) = token
            })
            val api = OdoocaApi(ApiConfig("http://127.0.0.1:${server.localPort}", null), PersistentCookieJar(store), store)
            val gate = object : SessionRequestGate {
                override suspend fun <T> withOwner(ownerId: String, block: suspend (SessionLease) -> T): SessionAccess<T> {
                    assertEquals(item.owner, ownerId)
                    val lease = SessionLease(ownerId, 1, "fixture")
                    return SessionAccess.Granted(lease, block(lease))
                }
                override suspend fun invalidate(lease: SessionLease) = error("unexpected 401")
            }
            val repository = OutboxRepository(room, api, gate)
            assertTrue(calls.isEmpty())
            assertEquals(2, repository.flush(item.owner) { 100L }.sent)
            assertEquals(listOf("/api/v1/evidence", "/api/v1/sync/commands"), calls.map { it.first })
            assertTrue(item.metadata in calls.first().second)
            assertTrue(item.bytes.decodeToString() in calls.first().second)
            assertEquals(item.payload, calls.last().second)
            assertEquals(item.receipt, room.outbox().get(item.prior)?.receiptJson)
            assertEquals(List(3) { "ACCEPTED" }, room.outbox().all(item.owner).map { it.state })
        } finally {
            server.close()
            worker.join(5000)
        }
    }

    private fun draft(owner: String, id: String) = VisitDraftEntity(
        owner, id, "server", "company-$owner", "42", null, "2026-12-25", "v-$owner", "assignment-$owner", "{}",
    )

    private fun attempt(owner: String, draft: String, revision: Long, slot: String = "front"): DraftPhotoWriteEntity {
        val id = uuid()
        return DraftPhotoWriteEntity(id, owner, draft, uuid(), slot, "{}", "draft-media/$id", 7, revision)
    }

    @Test
    fun draftRevisionForeignKeysAndReadySlotsStayOwnerScopedAfterUpgrade(): Unit = runBlocking(Dispatchers.IO) {
        context.openOrCreateDatabase("odooca-field.db", 0, null).use { install(it, 1) }
        val id = uuid()
        val writes = owners.map { attempt(it, id, 1) }
        val room = OdoocaDatabase.create(context)
        val hash = PhotoHash.sha256Hex(byteArrayOf(1))
        try {
            val dao = room.drafts()
            val db = room.openHelper.writableDatabase
            dao.create(draft("A", id))
            assertNull(dao.get("B", id))
            assertEquals(0, dao.edit("B", id, 0, "{}"))
            dao.begin(writes.first(), 0)
            assertFailsWith<SQLiteConstraintException> {
                db.execSQL("UPDATE draft_photo_write SET ownerId='B' WHERE ownerId='A'")
            }
            dao.create(draft("B", id))
            dao.begin(writes.last(), 0)
            for (row in writes) {
                val owner = row.ownerId
                assertNull(dao.ready(owner, id, "front"))
                assertEquals(0, dao.edit(owner, id, 0, "stale"))
                dao.markReady(owner, id, row.writeId, 7, 1, 1, hash)
            }
            val a = writes.first()
            assertNull(dao.attempt("B", id, a.writeId))
            assertFailsWith<IllegalStateException> { dao.markReady("B", id, a.writeId, 7, 2, 1, hash) }
            assertFailsWith<SQLiteConstraintException> { dao.begin(a.copy(ownerId = "B", draftRevision = 3), 2) }
            val retake = attempt("A", id, 3)
            dao.begin(retake, 2)
            assertFailsWith<IllegalStateException> { dao.markReady("A", id, retake.writeId, 8, 3, 1, hash) }
            assertEquals(a.writeId, dao.ready("A", id, "front")?.writeId)
            assertEquals(1, dao.edit("A", id, 3, """{"changed":true}"""))
            assertFailsWith<IllegalStateException> { dao.markReady("A", id, retake.writeId, 7, 3, 1, hash) }
            assertFailsWith<IllegalStateException> { dao.markReady("A", id, retake.writeId, 7, 4, 1, hash) }
            assertEquals("WRITING", dao.attempt("A", id, retake.writeId)?.status)
            verifyIntegrity(db)
        } finally {
            room.close()
        }
        val reopened = OdoocaDatabase.create(context)
        try {
            val dao = reopened.drafts()
            assertEquals(draft("B", id).copy(revision = 2), dao.get("B", id))
            assertEquals(draft("A", id).copy(revision = 4, formJson = """{"changed":true}"""), dao.get("A", id))
            for (row in writes) {
                assertEquals(row.copy(status = "READY", sizeBytes = 1, sha256 = hash, activeSlot = "front"),
                    dao.ready(row.ownerId, id, "front"))
                assertNull(dao.ready(row.ownerId, id, "other"))
                assertTrue(reopened.outbox().all(row.ownerId).isEmpty())
            }
            verifyIntegrity(reopened.openHelper.writableDatabase)
        } finally {
            reopened.close()
        }
    }
}
