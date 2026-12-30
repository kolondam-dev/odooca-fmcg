package com.kolondam.odooca.field.data.repo

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kolondam.odooca.field.data.db.OdoocaDatabase
import com.kolondam.odooca.field.data.db.OutboxEntity
import com.kolondam.odooca.field.data.network.ApiConfig
import com.kolondam.odooca.field.data.network.ApiException
import com.kolondam.odooca.field.data.network.IdentityDto
import com.kolondam.odooca.field.data.network.OdoocaApi
import com.kolondam.odooca.field.data.network.PersistentCookieJar
import com.kolondam.odooca.field.data.security.SecretCipher
import com.kolondam.odooca.field.data.security.SessionStore
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.time.Instant
import java.util.UUID
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeSnapshotTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val filename = "home-${UUID.randomUUID()}.db"
    private val server = ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))
    private lateinit var worker: Thread
    private val today = Instant.parse("2026-12-29T16:00:00Z").toEpochMilli()
    private lateinit var db: OdoocaDatabase
    private lateinit var api: OdoocaApi
    private lateinit var store: SessionStore
    private lateinit var session: SessionManager
    private val repo get() = SnapshotRepository(api, db)

    @Volatile private var owner = "A"
    @Volatile private var company = "C"
    @Volatile private var day = "2026-12-30"
    @Volatile private var capabilities = "[]"
    @Volatile private var status = 200
    @Volatile private var snapshotOverride: String? = null

    private fun open() = Room.databaseBuilder(context, OdoocaDatabase::class.java, filename)
        .allowMainThreadQueries().build()

    private fun serve(socket: Socket) {
        socket.use {
            it.soTimeout = 5_000
            val input = it.getInputStream().bufferedReader()
            val path = input.readLine().split(' ')[1]
            val headers = generateSequence { input.readLine() }.takeWhile { line -> line.isNotEmpty() }
            var size = 0
            for (header in headers) {
                if (header.startsWith("Content-Length:", true)) size = header.substringAfter(':').trim().toInt()
            }
            repeat(size) { check(input.read() != -1) }
            val snapshot = path == "/api/v1/sync/snapshot"
            val code = if (snapshot) status else 200
            val body = when {
                code != 200 -> """{"error":"denied"}"""
                snapshot -> snapshotOverride ?: """{"version":"v","updatedAt":"now",
                    "scope":{"user_id":"$owner","company_id":"$company","warehouse_id":"W","business_date":"$day"},
                    "outlets":[{"id":"$owner","name":"Outlet $owner","latitude":1,"longitude":2,"radius":50}]}"""
                path == "/web/session/authenticate" -> """{"result":{"uid":1}}"""
                else -> """{"id":"$owner","name":"Test","companyId":"$company",
                    "capabilities":$capabilities,"businessDate":"$day"}"""
            }.toByteArray()
            val response = "HTTP/1.1 $code Test\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
            it.getOutputStream().write(response.toByteArray() + body)
        }
    }

    @BeforeTest
    fun setup() {
        worker = thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: return@thread
                serve(socket)
            }
        }
        store = SessionStore(context, object : SecretCipher {
            override fun encrypt(plain: String) = plain
            override fun decrypt(token: String) = token
        })
        store.clearSession()
        api = OdoocaApi(ApiConfig("http://127.0.0.1:${server.localPort}", null), PersistentCookieJar(store), store)
        session = SessionManager(api, store)
        db = open()
    }

    @AfterTest
    fun cleanup() {
        server.close()
        worker.join(5_000)
        db.close()
        context.deleteDatabase(filename)
        store.clearSession()
    }

    private suspend fun login(id: String): IdentityDto {
        owner = id
        return session.login(id, "synthetic")
    }

    private fun snapshotJson(field: String) =
        """{"version":"v","updatedAt":"now",
            "scope":{"user_id":"A","company_id":"C","warehouse_id":"W","business_date":"2026-12-30"}$field}"""

    private fun reopen() {
        db.close()
        db = open()
    }

    private val first =
        """{"id":"1","name":"Zulu","channel":"retail","address":"street","distance":"1 km","time":"5 min","latitude":1,"longitude":2,"radius":50,"image_url":"local"}"""
    private val second = """{"id":"2","name":"Alpha","latitude":3,"longitude":4,"radius":60}"""

    private fun wire(vararg rows: String) = snapshotJson(""","outlets":[${rows.joinToString(",")}]""")

    private suspend fun seedOutbox(id: String): OutboxEntity {
        val item = OutboxEntity(
            id = UUID.randomUUID().toString(), ownerId = id, kind = "TEST", state = "AUTH_REQUIRED",
            createdAtMs = 100, attempts = 2, nextAttemptAtMs = 500, dependsOnJson = "[]",
            payload = """{ "id": "$id", "note": "é •" }""", error = "held",
            receiptReference = "ref-$id", receiptMessage = "stored", filePath = "private/$id",
            receiptJson = """{"owner":"$id"}""",
        )
        db.outbox().insert(item)
        return item
    }

    private suspend fun withOwners(test: suspend (IdentityDto) -> Unit) {
        val b = login("B")
        val other = repo.refresh(b)
        val a = login("A")
        val sentinels = listOf(seedOutbox(a.id), seedOutbox(b.id))
        test(a)
        reopen()
        assertEquals(other.metadata, db.snapshots().read(b.id))
        assertEquals(other.outlets, db.outlets().read(b.id))
        assertEquals(other, repo.cached(b, today))
        for (expected in sentinels) {
            val rows = db.outbox().all(expected.ownerId)
            assertEquals(listOf(expected), rows)
            assertContentEquals(expected.payload.toByteArray(), rows.single().payload.toByteArray())
        }
    }

    private suspend fun verifyEvictionAndRecovery(a: IdentityDto) {
        reopen()
        assertNull(db.snapshots().read(a.id))
        assertTrue(db.outlets().read(a.id).isEmpty())
        snapshotOverride = wire(first, second)
        val recovered = repo.refresh(a)
        assertEquals(listOf("2", "1"), recovered.outlets.map { it.id })
        reopen()
        assertEquals(recovered, repo.cached(a, today))
    }

    @Test
    fun staleMissingExtraAndOrphanRowsCannotBecomeAssignments() = runBlocking {
        withOwners { a ->
            for (case in listOf("empty", "missing", "extra", "orphan", "wrongId")) {
                snapshotOverride = wire(first)
                val valid = repo.refresh(a)
                val row = valid.outlets.single()
                when (case) {
                    "empty" -> db.snapshots().upsert(valid.metadata.copy(rawJson = wire()))
                    "missing" -> db.outlets().deleteFor(a.id)
                    "extra" -> db.outlets().insertAll(listOf(row.copy(id = "3")))
                    "orphan" -> db.snapshots().deleteFor(a.id)
                    "wrongId" -> {
                        db.outlets().deleteFor(a.id)
                        db.outlets().insertAll(listOf(row.copy(id = "3")))
                    }
                }
                reopen()
                assertNull(repo.cached(a, today), case)
                verifyEvictionAndRecovery(a)
            }
        }
    }

    @Test
    fun everyProjectedFieldMustMatchForTheSameId() = runBlocking {
        withOwners { a ->
            snapshotOverride = wire(first)
            val row = repo.refresh(a).outlets.single()
            for (changed in listOf(
                row.copy(name = "other"), row.copy(channel = ""), row.copy(address = ""),
                row.copy(distance = ""), row.copy(time = ""), row.copy(latitude = 8.0),
                row.copy(longitude = 9.0), row.copy(radius = 51.0), row.copy(imageUrl = null),
            )) {
                snapshotOverride = wire(first)
                assertEquals(row, repo.refresh(a).outlets.single())
                db.outlets().insertAll(listOf(changed))
                reopen()
                assertEquals(changed, db.outlets().read(a.id).single())
                assertNull(repo.cached(a, today))
                verifyEvictionAndRecovery(a)
            }
        }
    }

    @Test
    fun metadataAndScopeMustMatchIndependently() = runBlocking {
        withOwners { a ->
            snapshotOverride = wire(first, second)
            val m = repo.refresh(a).metadata
            for (bad in listOf(
                m.copy(version = "old"), m.copy(updatedAt = "yesterday"), m.copy(businessDate = "2026-12-29"),
                m.copy(rawJson = m.rawJson.replace("\"A\"", "\"B\"")),
                m.copy(rawJson = m.rawJson.replace("\"C\"", "\"D\"")),
                m.copy(rawJson = m.rawJson.replace(day, "2026-12-29")),
            )) {
                assertNotEquals(m, bad)
                db.snapshots().upsert(bad)
                reopen()
                assertEquals(bad, db.snapshots().read(a.id))
                assertNull(repo.cached(a, today))
                verifyEvictionAndRecovery(a)
            }
        }
    }

    @Test
    fun duplicateRawIdsCannotHideBehindCollapsedRows() = runBlocking {
        withOwners { a ->
            for (duplicate in listOf(first, first.replace("Zulu", "changed"))) {
                snapshotOverride = wire(first)
                val m = repo.refresh(a).metadata
                db.snapshots().upsert(m.copy(rawJson = wire(duplicate, first)))
                reopen()
                assertNull(repo.cached(a, today))
                verifyEvictionAndRecovery(a)
            }
        }
    }

    @Test
    fun duplicateRefreshRevokesInsteadOfReplacing() = runBlocking {
        withOwners { a ->
            for (duplicate in listOf(first, first.replace("Zulu", "changed"))) {
                snapshotOverride = wire(second)
                repo.refresh(a)
                snapshotOverride = wire(first, duplicate)
                assertFailsWith<IllegalArgumentException> { repo.refresh(a) }
                verifyEvictionAndRecovery(a)
            }
        }
    }

    @Test
    fun sortedProjectionAndLocalFetchTimeSurviveReopen() = runBlocking {
        withOwners { a ->
            for (raw in listOf(wire(first, second), wire(second, first), wire())) {
                snapshotOverride = raw
                val result = repo.refresh(a)
                assertEquals(if (raw == wire()) emptyList() else listOf("2", "1"), result.outlets.map { it.id })
                val local = result.metadata.copy(fetchedAtMs = today - 123)
                db.snapshots().upsert(local)
                reopen()
                assertEquals(HomeSnapshot(local, result.outlets), repo.cached(a, today))
            }
        }
    }

    @Test
    fun failedMetadataDeleteRollsBackOutletEviction() = runBlocking {
        withOwners { a ->
            snapshotOverride = wire(first, second)
            val valid = repo.refresh(a)
            val bad = valid.metadata.copy(version = "different")
            db.snapshots().upsert(bad)
            reopen()
            db.openHelper.writableDatabase.execSQL(
                """CREATE TEMP TRIGGER stop_delete BEFORE DELETE ON snapshot
                   WHEN OLD.ownerId = 'A' BEGIN SELECT RAISE(ABORT, 'stop eviction'); END""",
            )
            val failure = assertFailsWith<SQLiteException> { repo.cached(a, today) }
            assertTrue(failure.message.orEmpty().contains("stop eviction"))
            reopen()
            assertEquals(bad, db.snapshots().read(a.id))
            assertEquals(valid.outlets, db.outlets().read(a.id))
            assertNull(repo.cached(a, today))
            verifyEvictionAndRecovery(a)
        }
    }

    private val invalidSnapshots = listOf(
        snapshotJson(""),
        snapshotJson(""","outlets":null"""),
        snapshotJson(""","outlets":{}"""),
        snapshotJson(""","outlets":"[]""""),
        snapshotJson(""","outlets":false"""),
        snapshotJson(""","outlets":42"""),
        snapshotJson(""","outlets":[null]"""),
        snapshotJson(""","outlets":[]""").dropLast(1),
    )

    private suspend fun verifyRevokedAfterReopen(a: IdentityDto, b: IdentityDto) {
        db.close()
        db = open()
        assertNull(db.snapshots().read(a.id))
        assertTrue(db.outlets().read(a.id).isEmpty())
        assertNull(repo.cached(a, today))
        assertEquals("B", repo.cached(b, today)?.outlets?.single()?.id)
    }

    @Test
    fun incompleteWireRevokesOnlyRequestingOwnerUntilValidRefresh() = runBlocking {
        val b = login("B")
        repo.refresh(b)
        val a = login("A")
        for (raw in invalidSnapshots) {
            snapshotOverride = null
            assertEquals("A", repo.refresh(a).outlets.single().id)
            snapshotOverride = raw
            assertFailsWith<IllegalArgumentException> { repo.refresh(a) }
            verifyRevokedAfterReopen(a, b)
        }
        snapshotOverride = null
        assertEquals("A", repo.refresh(a).outlets.single().id)
    }

    @Test
    fun malformedLegacyCacheIsRemovedEvenWithExistingOutletRows() = runBlocking {
        val b = login("B")
        repo.refresh(b)
        val a = login("A")
        for (raw in invalidSnapshots) {
            val metadata = repo.refresh(a).metadata
            db.snapshots().upsert(metadata.copy(rawJson = raw))
            db.close()
            db = open()
            assertEquals("A", db.outlets().read(a.id).single().id)
            assertNull(repo.cached(a, today))
            verifyRevokedAfterReopen(a, b)
        }
    }

    @Test
    fun explicitEmptyArrayIsSuccessfulAndPersistsAsEmpty() = runBlocking {
        val b = login("B")
        repo.refresh(b)
        val a = login("A")
        repo.refresh(a)
        snapshotOverride = snapshotJson(""","outlets":[]""")
        assertTrue(repo.refresh(a).outlets.isEmpty())
        db.close()
        db = open()
        assertTrue(checkNotNull(repo.cached(a, today)).outlets.isEmpty())
        assertEquals("B", repo.cached(b, today)?.outlets?.single()?.id)
    }

    @Test
    fun revocationSurvivesReopenAndKeepsOtherOwner() = runBlocking {
        val b = login("B")
        repo.refresh(b)
        val a = login("A")
        for (failure in listOf("403", "422", "409", "owner", "company", "day")) {
            status = 200
            owner = a.id
            company = a.companyId
            day = a.businessDate
            repo.refresh(a)
            assertEquals("A", repo.cached(a, today)?.outlets?.single()?.id)
            when (failure) {
                "owner" -> owner = "B"
                "company" -> company = "other"
                "day" -> day = "2026-12-31"
                else -> status = failure.toInt()
            }
            if (status == 200) {
                assertFailsWith<IllegalStateException> { repo.refresh(a) }
            } else {
                assertEquals(status, assertFailsWith<ApiException> { repo.refresh(a) }.status)
            }
            verifyRevokedAfterReopen(a, b)
        }
    }

    @Test
    fun restoredCacheRequiresCurrentWitaDayAndCompany() = runBlocking {
        val a = login("A")
        repo.refresh(a)
        db.close()
        db = open()
        val restored = SessionManager(api, store)
        val current = checkNotNull(restored.identity.value)
        assertTrue(checkNotNull(restored.homeEpoch.value).restored)
        assertEquals("A", repo.cached(current, today)?.outlets?.single()?.id)
        assertNull(repo.cached(current, today - 1))
        assertNull(repo.cached(current, today + 86_400_000))
        assertNull(repo.cached(current.copy(companyId = "other"), today))
    }

    @Test
    fun staleLeaseCannotPublishOrLogOutLaterSession() = runBlocking {
        val a = login("A")
        val original = checkNotNull(session.homeEpoch.value)
        val release = CompletableDeferred<Unit>()
        val gated = async(start = CoroutineStart.UNDISPATCHED) {
            lateinit var captured: SessionLease
            session.withHome(original) { _, lease ->
                captured = lease
                release.await()
                assertEquals(original, session.homeEpoch.value)
            }
            captured
        }
        val next = async(start = CoroutineStart.UNDISPATCHED) { login("A") }
        assertFalse(next.isCompleted)
        release.complete(Unit)
        val stale = gated.await()
        assertEquals(a, next.await())
        val reauthenticated = checkNotNull(session.homeEpoch.value)
        assertNotEquals(original, reauthenticated)
        session.invalidate(stale)
        session.logoutHome(original)
        assertEquals(reauthenticated, session.homeEpoch.value)
        login("B")
        assertEquals(a, login("A"))
        for (old in listOf(original, reauthenticated)) {
            session.withHome(old) { _, _ -> error("published after ABA") }
        }
        val prior = checkNotNull(session.homeEpoch.value)
        company = "D"
        session.refreshIdentity()
        session.withHome(prior) { _, _ -> error("published after company change") }
        val changed = checkNotNull(session.homeEpoch.value)
        day = "2026-12-31"
        session.refreshIdentity()
        session.withHome(changed) { _, _ -> error("published after day change") }
        capabilities = """["attendance.approval_only"]"""
        session.refreshIdentity()
        assertNull(session.homeEpoch.value)
        session.withHome(original) { _, _ -> error("approval-only Home") }
    }
}
