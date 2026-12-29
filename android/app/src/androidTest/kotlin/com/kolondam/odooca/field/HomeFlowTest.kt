package com.kolondam.odooca.field

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Fresh app + disposable B09 TLS fixture. No orders or visits. */
@RunWith(AndroidJUnit4::class)
class HomeFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun assignedOutletAfterLogin() {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("devHome01") == "true")
        val app = compose.activity.application as OdoocaApplication
        val container = app.container
        require(container.config.baseUrl == "https://127.0.0.1:18443")
        require(container.config.database?.startsWith("fmcg_staging_") == true)
        if (args.getString("runner") == "home02") {
            check(args.getString("db") == container.config.database)
            if (args.getString("phase") == "replay") {
                restoredSession()
                return
            }
            check(args.getString("phase") == "first" && args.getString("coldOffline") == "true")
        }
        val second = args.getString("runner") == "home02" && args.getString("actor") == "2"
        val actor = if (second) "2" else "1"
        if (second) {
            check(container.session.identity.value == null)
            control("second")
        }
        val day = requireNotNull(args.getString("businessDate"))
        val expectedId = requireNotNull(args.getString("outletId"))
        compose.onNodeWithTag("login_user").performTextInput("staging.capture.$actor")
        compose.onNodeWithTag("login_password").performTextInput(requireNotNull(args.getString("fixturePassword")))
        compose.onNodeWithTag("login_submit").performClick()
        // Optional proxy fault after bootstrap. The gateway restores service before retry.
        if (args.getString("coldOffline") == "true") {
            val error = "Tidak ada koneksi."
            compose.waitUntil(30_000) { compose.onAllNodesWithText(error).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(error).assertIsDisplayed()
            compose.onNodeWithText("Data tersimpan", substring = true).assertDoesNotExist()
            compose.onNodeWithText("Belum ada outlet", substring = true).assertDoesNotExist()
            val current = checkNotNull(container.session.identity.value)
            check(runBlocking { container.snapshots.cached(current) } == null)
            compose.onNodeWithText("STAGING TEST Outlet 1").assertDoesNotExist()
            if (args.getString("runner") == "home02") {
                assertEquals(args.getString("owner"), current.id)
                control(if (second) "finish" else "live")
            }
            compose.onNodeWithText("Sinkronkan data").performClick()
        }
        val outlet = "STAGING TEST Outlet $actor"
        compose.waitUntil(30_000) { compose.onAllNodesWithText(outlet).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(outlet).assertIsDisplayed()
        compose.onNodeWithText("Belum ada outlet pada penugasan hari ini.").assertDoesNotExist()
        val user = checkNotNull(container.session.identity.value)
        compose.onNodeWithText(user.name).assertIsDisplayed()
        assertEquals("STAGING TEST Capture $actor", user.name)
        assertEquals(day, user.businessDate)
        val data = checkNotNull(runBlocking { container.snapshots.cached(user) })
        assertEquals(user.id, data.metadata.ownerId)
        assertEquals(day, data.metadata.businessDate)
        val row = data.outlets.single()
        assertEquals(user.id, row.ownerId)
        assertEquals(expectedId, row.id)
        assertEquals(outlet, row.name)
        if (args.getString("runner") == "home02") {
            assertEquals(args.getString("owner"), user.id)
            if (second) {
                compose.onNodeWithText("STAGING TEST Outlet 1").assertDoesNotExist()
            } else {
                marker().writeText(data.metadata.fetchedAtMs.toString())
                control("offline")
            }
        }
    }

    private fun control(mode: String) {
        val run = InstrumentationRegistry.getArguments().getString("uuid")
        val url = java.net.URL("https://127.0.0.1:18443/home/$run/$mode")
        val connection = url.openConnection() as javax.net.ssl.HttpsURLConnection
        try {
            connection.requestMethod = "PUT"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            assertEquals(204, connection.responseCode)
        } finally {
            connection.disconnect()
        }
    }

    private fun marker() = compose.activity.filesDir.resolve("home-fetch-ms")

    private fun restoredSession() {
        val args = InstrumentationRegistry.getArguments()
        val container = (compose.activity.application as OdoocaApplication).container
        val day = requireNotNull(args.getString("businessDate"))
        val outlet = "STAGING TEST Outlet 1"
        val error = "Tidak ada koneksi."
        compose.waitUntil(30_000) { compose.onAllNodesWithText(error).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(error).assertIsDisplayed()
        val user = checkNotNull(container.session.identity.value)
        assertEquals(args.getString("owner"), user.id)
        assertEquals(day, user.businessDate)
        val data = checkNotNull(runBlocking { container.snapshots.cached(user) })
        assertEquals(args.getString("outletId"), data.outlets.single().id)
        assertEquals(user.id, data.metadata.ownerId)
        assertEquals(day, data.metadata.businessDate)
        check(container.session.homeEpoch.value?.restored == true)
        val keys = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        check(keys.containsAlias("odooca_session_key"))
        check(!container.sessionStore.cookiesJson.isNullOrBlank())
        assertEquals(marker().readText().toLong(), data.metadata.fetchedAtMs)
        check(marker().delete())
        val format = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.ROOT).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Makassar")
        }
        val stamp = format.format(java.util.Date(data.metadata.fetchedAtMs))
        compose.onNodeWithText("Data tersimpan • $stamp WITA").assertIsDisplayed()
        compose.onNodeWithText(outlet).assertIsDisplayed()

        control("expired")
        compose.onNodeWithText("Sinkronkan data").performClick()
        compose.waitUntil(30_000) { compose.onAllNodesWithTag("login_user").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("login_user").assertIsDisplayed()
        check(container.session.identity.value == null)
        compose.onNodeWithText(outlet).assertDoesNotExist()
        val activity = compose.activity
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.waitUntil(10_000) {
            !activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
        }
        check(container.session.identity.value == null)
    }
}
