package com.hieuwu.supabasestorageclient.ui

import android.util.Log
import androidx.compose.ui.test.junit4.ComposeTestRule
import com.hieuwu.supabasestorageclient.domain.repository.StorageRepository
import kotlinx.coroutines.runBlocking
import org.koin.core.context.GlobalContext

/**
 * The steps every UI flow starts with, written once: get past onboarding, enter the test project's
 * credentials the way a new user would, and connect. Each step waits for what the previous one put
 * on screen, so a flow fails at the step that actually broke.
 */
internal fun ComposeTestRule.completeOnboarding() {
    useManualClock()

    // Onboarding is a three-slide pager whose last slide is a security notice. Page through it
    // with the Next button rather than Skip: Skip starts a scroll animation to the last slide, and
    // tapping the slide's own checkbox while that animation is in flight cancels the scroll and
    // snaps the pager back. Skip is hidden on the final slide, so it going away is the signal that
    // the pager has settled there. Tapping Next again mid-animation is harmless - it only
    // re-targets the page it is already heading for.
    var steps = 0
    while (isTextPresent(SKIP) && steps++ < MAX_ONBOARDING_STEPS) {
        tapText("Next")
    }
    awaitNoText(SKIP)

    awaitText(SECURITY_ACKNOWLEDGEMENT)
    tapToggleable()
    tapText("Get Started")
}

private const val SKIP = "Skip"
private const val SECURITY_ACKNOWLEDGEMENT = "I understand the security risks"
private const val MAX_ONBOARDING_STEPS = 6

/** Fills in the add-credential sheet and connects to the test project. */
internal fun ComposeTestRule.connectToTestProject(projectName: String = "UI Flow") {
    tapText("Add My First Credentials")

    typeInField("Project Name", projectName)
    typeInField("Supabase URL", UiTestProject.url)
    typeInField("Service Role Key / Anon Key", UiTestProject.key)
    tapText("Add")

    // The saved credential shows up as a card; tapping it verifies the connection and the app
    // navigates to the main screen on success.
    tapText(projectName)
    awaitText("Buckets")
}

internal fun ComposeTestRule.onboardAndConnect(projectName: String = "UI Flow") {
    completeOnboarding()
    connectToTestProject(projectName)
}

/**
 * Creates a bucket from the Buckets tab. The tab's own action is an extended button labelled
 * "Create bucket", which opens the sheet directly - there is no menu in between.
 */
internal fun ComposeTestRule.createBucket(bucketId: String) {
    tapText("Create bucket")
    typeInField("Bucket ID", bucketId)
    tapText("Create")
}

/**
 * Opens the project sheet from the top bar. Once a project is connected the action shows that
 * project's initials instead of an icon, so there is no content description to match - the
 * initials are the handle, derived the same way the avatar derives them.
 */
internal fun ComposeTestRule.openProjectSheet(projectName: String) {
    tapControlLabelled(initialsOf(projectName))
}

/** Mirrors `CredentialAvatar`'s initials: first letters of the first two words, else the first. */
internal fun initialsOf(name: String): String {
    val words = name.trim().split(Regex("[^a-zA-Z0-9]+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> ""
        words.size >= 2 -> (words[0].take(1) + words[1].take(1)).uppercase()
        else -> words[0].take(1).uppercase()
    }
}

/**
 * Removes buckets a UI flow created, including ones left behind by a flow that failed half way.
 *
 * Goes through the app's own storage repository rather than the UI: a cleanup that relied on the
 * screens under test would hide the very failure it is cleaning up after. It reuses the client the
 * app is already connected with instead of building another one - the Supabase `Auth` plugin wants
 * a real android `Context` to build its session store, and standing a second client up from a
 * teardown hook is exactly where that is least reliable.
 *
 * Cleanup problems are logged, never thrown: a failure here would mask the test's own result.
 */
internal fun deleteBucketsWithPrefix(prefix: String) {
    runCatching {
        runBlocking {
            val storage = GlobalContext.get().get<StorageRepository>()
            val buckets = storage.getBuckets().getOrElse { error ->
                Log.w(TAG, "Could not list buckets to clean up", error)
                return@runBlocking
            }
            buckets.filter { it.id.startsWith(prefix) }.forEach { bucket ->
                storage.emptyBucket(bucket.id)
                storage.deleteBucket(bucket.id)
                    .onFailure { Log.w(TAG, "Could not delete leftover bucket ${bucket.id}", it) }
            }
        }
    }.onFailure { Log.w(TAG, "Bucket cleanup failed", it) }
}

private const val TAG = "UiFlowCleanup"
