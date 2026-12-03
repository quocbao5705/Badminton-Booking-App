package com.example.badmintonbookingapp

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.data.BadmiDatabaseHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun sqlitePersistencePreservesPartnerCourtsServicesAndMultiUserAccounts() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.badmintonbookingapp", context.packageName)

        val helper = BadmiDatabaseHelper(context)
        helper.resetToSeed()

        val courts = helper.loadCourts()
        assertEquals(10, courts.size)
        assertTrue(courts.all { it.imageRes.startsWith("img_court_") && it.services.isNotEmpty() })

        val users = helper.loadAllUsers()
        assertTrue(users.size >= 11)
        assertTrue(users.any { it.profile.isManager && it.profile.managedCourtId == "court_1" })
    }

    @Test
    fun mainActivityLaunchesWelcomeOrWorkspaceScreenCleanly() {
        if (BadmiData.isLoggedIn) {
            if (BadmiData.sampleUser.isManager) {
                composeTestRule.onNodeWithText("Cổng Chủ sân Đối tác").assertExists()
            } else {
                composeTestRule.onNodeWithText("Sân đối tác gần bạn").assertExists()
            }
        } else {
            composeTestRule.onNodeWithText("BadmiSpot").assertExists()
        }
    }
}
