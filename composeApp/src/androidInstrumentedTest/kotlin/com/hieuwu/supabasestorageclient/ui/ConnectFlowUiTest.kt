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
 * The first run of the app, driven entirely through the UI: onboarding, typing a project's URL and
 * key into the credential sheet, connecting, and landing on the bucket list.
 *
 * The compose rule is the empty one so that app state can be wiped before the activity starts -
 * the app decides whether to show onboarding on its first composition.
 */
@RunWith(AndroidJUnit4::class)
class ConnectFlowUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Before
    fun startFresh() {
        assumeTrue(SupabaseTestProjectMessage.REQUIREMENT, UiTestProject.isConfigured)
        resetAppState()
    }

    @Test
    fun aNewUserOnboardsEntersCredentialsAndReachesTheBucketList() {
        launchApp().use {
            compose.onboardAndConnect(projectName = "Connect Flow")

            // The bottom bar of the main screen is the proof we got through the connection.
            compose.awaitText("Buckets").assertIsDisplayed()
            compose.awaitText("Settings").assertIsDisplayed()
        }
    }

    @Test
    fun aRejectedKeyKeepsTheUserOnTheCredentialsScreen() {
        launchApp().use {
            compose.completeOnboarding()
            compose.tapText("Add My First Credentials")
            compose.typeInField("Project Name", "Bad Key")
            compose.typeInField("Supabase URL", UiTestProject.url)
            compose.typeInField("Service Role Key / Anon Key", "definitely-not-a-valid-key")
            compose.tapText("Add")
            compose.tapText("Bad Key")

            // Verification fails, so the app reports it and stays put rather than showing buckets.
            compose.awaitText("Verification failed", substring = true).assertIsDisplayed()
            compose.awaitText("Credentials").assertIsDisplayed()
        }
    }
}

internal object SupabaseTestProjectMessage {
    const val REQUIREMENT: String =
        "No Supabase test project configured - set supabase.test.url and supabase.test.key in " +
            "local.properties. See README -> Testing."
}
