package com.hieuwu.supabasestorageclient.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Getting back to the credentials screen from inside the app. The avatar in the top bar opens a
 * sheet listing the connected projects, and from there "Add New Credential" returns to the
 * credentials screen with the saved project still listed - leaving a project is not deleting it.
 *
 * Note this is a navigation back to credentials, not a disconnect: `MainScreen` takes an `onLogout`
 * callback that nothing in it ever calls, so the Supabase client stays live.
 */
@RunWith(AndroidJUnit4::class)
class ProjectSwitcherFlowUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Before
    fun startFresh() {
        assumeTrue(SupabaseTestProjectMessage.REQUIREMENT, UiTestProject.isConfigured)
        resetAppState()
    }

    @Test
    fun reachesTheCredentialsScreenFromTheProjectSheet() {
        val projectName = "Switcher Flow"

        launchApp().use {
            compose.onboardAndConnect(projectName = projectName)

            compose.openProjectSheet(projectName)
            compose.tapText("Add New Credential")

            compose.awaitText("Credentials").assertIsDisplayed()
            compose.awaitText(projectName).assertIsDisplayed()
        }
    }
}
