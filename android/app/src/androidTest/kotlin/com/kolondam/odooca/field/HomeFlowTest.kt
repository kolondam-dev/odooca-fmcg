package com.kolondam.odooca.field

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
        val day = requireNotNull(args.getString("businessDate"))
        val expectedId = requireNotNull(args.getString("outletId"))
        compose.onNodeWithTag("login_user").performTextInput("staging.capture.1")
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
            compose.onNodeWithText("Sinkronkan data").performClick()
        }
        val outlet = "STAGING TEST Outlet 1"
        compose.waitUntil(30_000) { compose.onAllNodesWithText(outlet).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(outlet).assertIsDisplayed()
        compose.onNodeWithText("Belum ada outlet pada penugasan hari ini.").assertDoesNotExist()
        val user = checkNotNull(container.session.identity.value)
        compose.onNodeWithText(user.name).assertIsDisplayed()
        assertEquals("STAGING TEST Capture 1", user.name)
        assertEquals(day, user.businessDate)
        val data = checkNotNull(runBlocking { container.snapshots.cached(user) })
        assertEquals(user.id, data.metadata.ownerId)
        assertEquals(day, data.metadata.businessDate)
        val row = data.outlets.single()
        assertEquals(user.id, row.ownerId)
        assertEquals(expectedId, row.id)
        assertEquals(outlet, row.name)
    }
}
