package com.hieuwu.supabasestorageclient.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hieuwu.supabasestorageclient.integration.uniqueName
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What a user actually does once connected: make a bucket, open it, make a folder inside it, and
 * delete the bucket again - every step a tap or a keystroke on the real screens.
 */
@RunWith(AndroidJUnit4::class)
class BucketFlowUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Before
    fun startFresh() {
        assumeTrue(SupabaseTestProjectMessage.REQUIREMENT, UiTestProject.isConfigured)
        resetAppState()
    }

    @After
    fun removeBucketsLeftBehind() {
        deleteBucketsWithPrefix(BUCKET_PREFIX)
    }

    @Test
    fun createsABucketThroughTheUiAndDeletesItAgain() {
        val bucketId = uniqueName(BUCKET_PREFIX)

        launchApp().use {
            compose.onboardAndConnect(projectName = "Bucket Flow")

            compose.createBucket(bucketId)
            compose.awaitText(bucketId).assertIsDisplayed()

            // Delete it from that bucket's own overflow menu, then confirm.
            compose.tapActionInRowWith(rowText = bucketId, actionDescription = "More")
            compose.tapText("Delete bucket")
            compose.tapText("Confirm")

            compose.awaitNoText(bucketId)
        }
    }

    @Test
    fun opensABucketAndCreatesAFolderInsideIt() {
        val bucketId = uniqueName(BUCKET_PREFIX)
        val folderName = "ui-reports"

        launchApp().use {
            compose.onboardAndConnect(projectName = "Folder Flow")

            compose.createBucket(bucketId)
            compose.awaitText(bucketId)

            // Tapping the row navigates into the bucket's file browser, where the plain Add action
            // offers the folder and upload choices.
            compose.tapText(bucketId)
            compose.tapDescription("Add")
            compose.tapText("New Folder")
            compose.typeInField("Folder Name", folderName)
            compose.tapText("Create")

            compose.awaitText(folderName).assertIsDisplayed()
        }
    }

    private companion object {
        const val BUCKET_PREFIX = "uiflow"
    }
}
