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
    fun sqlitePersistencePreservesCourtImagesAndMultiUserAccounts() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.badmintonbookingapp", context.packageName)

        val helper = BadmiDatabaseHelper(context)
        helper.resetToSeed()

        val courts = helper.loadCourts()
        assertTrue(courts.isNotEmpty())
        assertTrue(courts.all { it.imageRes.startsWith("img_court_") })

        val users = helper.loadAllUsers()
        assertTrue(users.size >= 2)
        assertTrue(users.any { it.profile.isManager })
    }

    @Test
    fun mainActivityLaunchesWelcomeOrHomeScreenCleanly() {
        if (BadmiData.isLoggedIn) {
            composeTestRule.onNodeWithText("Sân nổi bật gần bạn").assertExists()
        } else {
            composeTestRule.onNodeWithText("BadmiSpot").assertExists()
        }
    }
}
