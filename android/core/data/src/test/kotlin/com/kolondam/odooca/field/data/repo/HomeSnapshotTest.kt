package com.kolondam.odooca.field.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kolondam.odooca.field.data.db.OdoocaDatabase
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
