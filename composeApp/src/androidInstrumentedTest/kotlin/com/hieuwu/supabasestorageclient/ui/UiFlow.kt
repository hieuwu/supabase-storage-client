package com.hieuwu.supabasestorageclient.ui

import android.content.Intent
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.hieuwu.supabasestorageclient.integration.SupabaseTestProject
import com.hieuwu.supabasestorageclient.integration.resolveTestUrl
import com.hieuwu.supabasestorageclient.data.network.SupabaseClientManager
import com.hieuwu.supabasestorageclient.domain.repository.CredentialRepository
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.hieuwu.supabasestorageclient.MainActivity
import org.koin.core.context.GlobalContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.math.abs

/**
 * The Supabase project the UI flows drive the app against, with the host rewritten for the
 * emulator. Shared with the integration suite so there is one place to configure a test project.
 */
internal object UiTestProject {
    val url: String get() = resolveTestUrl(SupabaseTestProject.url)
    val key: String get() = SupabaseTestProject.key
    val isConfigured: Boolean get() = SupabaseTestProject.isConfigured
}

/**
 * Puts the installed app back to a first-launch state: onboarding not completed, no saved
 * credentials, no live connection.
 *
 * This has to run before the activity starts, because the app picks its start destination on first
 * composition. Wiping [Settings] on its own is not enough: the app's process survives between
 * tests, and the credential store and the Supabase client are Koin singletons holding state in
 * memory that no longer agrees with cleared settings. So the credentials are removed through the
 * repository, which updates both, and the client is dropped the same way logging out drops it.
 */
internal fun resetAppState() {
    val koin = GlobalContext.get()
    koin.get<SupabaseClientManager>().clearClient()
    runBlocking {
        val credentials = koin.get<CredentialRepository>()
        credentials.getCredentials().first().forEach { credentials.removeCredential(it.id) }
    }
    koin.get<Settings>().clear()
}

/**
 * Launches the app on a cleared task.
 *
 * A plain `ActivityScenario.launch` reuses the app's existing task, and the nav controller restores
 * its saved back stack - so a test could open on the screen the previous test left behind instead
 * of the start destination. Clearing the task makes every flow begin where a user would.
 */
internal fun launchApp(): ActivityScenario<MainActivity> {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    return ActivityScenario.launch(intent)
}

/**
 * Taps the smallest control carrying [text] - for a button that shows only an avatar or an icon
 * with a label, where the label is the only handle available.
 *
 * Size is the discriminator because merged ancestors inherit their descendants' text: the top app
 * bar's own node carries the avatar's initials too, and tapping that lands on the title instead of
 * the avatar. The smallest match is the control itself.
 */
internal fun ComposeTestRule.tapControlLabelled(text: String, timeout: Duration = 30.seconds) {
    awaitCondition("control labelled \"$text\"", timeout) {
        onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }
    val matches = onAllNodes(hasText(text))
    val smallest = matches.fetchSemanticsNodes()
        .withIndex()
        .minByOrNull { (_, node) -> node.boundsInRoot.width * node.boundsInRoot.height }
        ?.index
        ?: throw AssertionError("No control labelled \"$text\" on screen")
    matches[smallest].performClick()
}

/**
 * Takes Compose's clock off auto-advance for the rest of the test - see [awaitCondition] for why
 * this app needs that. Call it before the first node query so no query can deadlock.
 */
internal fun ComposeTestRule.useManualClock() {
    mainClock.autoAdvance = false
}

/** Whether [text] is on screen right now, without waiting for it. */
internal fun ComposeTestRule.isTextPresent(text: String, substring: Boolean = false): Boolean =
    runCatching { textNodes(text, substring).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)

/**
 * Every text lookup searches the *unmerged* tree.
 *
 * Material3 wraps some labels in `clearAndSetSemantics` - the extended floating action button's
 * text is one - which erases them from the merged tree that queries use by default. The label is
 * still composed and still on screen, so a merged-tree lookup fails on text the user can plainly
 * read. The unmerged tree holds every composed node, so it finds those too, and clicking a text
 * node still reaches whichever ancestor carries the click.
 */
private fun ComposeTestRule.textNodes(text: String, substring: Boolean) =
    onAllNodes(hasText(text, substring = substring), useUnmergedTree = true)

/**
 * Waits for a node with [text] and returns it. Compose's own `waitUntilAtLeastOneExists` reports a
 * bare timeout; this says what it was waiting for, which is what you want when a flow of a dozen
 * steps fails on step nine.
 */
internal fun ComposeTestRule.awaitText(
    text: String,
    substring: Boolean = false,
    timeout: Duration = 30.seconds,
): SemanticsNodeInteraction {
    awaitCondition("text \"$text\"", timeout) {
        textNodes(text, substring).fetchSemanticsNodes().isNotEmpty()
    }
    return textNodes(text, substring).onFirst()
}

/** Waits for [text] to go away - which is how a delete or a logout shows up on screen. */
internal fun ComposeTestRule.awaitNoText(
    text: String,
    substring: Boolean = false,
    timeout: Duration = 30.seconds,
) = awaitCondition("text \"$text\" to disappear", timeout) {
    textNodes(text, substring).fetchSemanticsNodes().isEmpty()
}

internal fun ComposeTestRule.tapText(text: String, substring: Boolean = false) {
    awaitText(text, substring).performClick()
}

/**
 * Taps the one toggleable control on screen. The security acknowledgement is a bare `Checkbox`
 * with no label of its own, so there is no text or description to match on.
 */
internal fun ComposeTestRule.tapToggleable(timeout: Duration = 30.seconds) {
    awaitCondition("a toggleable control", timeout) {
        onAllNodes(isToggleable()).fetchSemanticsNodes().isNotEmpty()
    }
    onAllNodes(isToggleable()).onFirst().performClick()
}

internal fun ComposeTestRule.tapDescription(description: String, timeout: Duration = 30.seconds) {
    awaitCondition("content description \"$description\"", timeout) {
        onAllNodes(hasContentDescription(description)).fetchSemanticsNodes().isNotEmpty()
    }
    onAllNodes(hasContentDescription(description)).onFirst().performClick()
}

/** Types into the field carrying [label], the way the user would after tapping it. */
internal fun ComposeTestRule.typeInField(label: String, value: String) {
    awaitText(label)
    // Deliberately the merged tree here: a text field merges its label into its own node, so this
    // resolves to the editable field. On the unmerged tree the label is a separate, un-editable
    // text node and the replacement would fail.
    onAllNodes(hasText(label)).onFirst().performTextReplacement(value)
}

/**
 * Polls [condition] while stepping Compose's clock by hand.
 *
 * The app shows shimmer placeholders and a spinner overlay built on `rememberInfiniteTransition`.
 * Under the default auto-advancing clock there is always another animation frame pending, so
 * `waitForIdle` - which every node query goes through - never returns and the test deadlocks
 * rather than failing. Taking the clock off auto-advance makes idle mean "composition settled",
 * and advancing it a frame at a time is what renders the state the app's coroutines produce.
 * Real time is allowed to pass between frames so the network calls behind those states can finish.
 */
/**
 * Taps the action carrying [actionDescription] that sits in the same row as [rowText].
 *
 * List rows repeat their action icons - every bucket has its own "More" - so matching on the
 * description alone would act on whichever row happens to come first, which on a shared test
 * project may well be somebody else's bucket. Picking the one closest to the row's own vertical
 * centre scopes the tap to the row the test means.
 */
internal fun ComposeTestRule.tapActionInRowWith(
    rowText: String,
    actionDescription: String,
    timeout: Duration = 30.seconds,
) {
    val rowCenterY = awaitText(rowText).fetchSemanticsNode().boundsInRoot.center.y
    awaitCondition("action \"$actionDescription\" next to \"$rowText\"", timeout) {
        onAllNodes(hasContentDescription(actionDescription)).fetchSemanticsNodes().isNotEmpty()
    }
    val actions = onAllNodes(hasContentDescription(actionDescription))
    val index = actions.fetchSemanticsNodes()
        .withIndex()
        .minByOrNull { (_, node) -> abs(node.boundsInRoot.center.y - rowCenterY) }
        ?.index
        ?: throw AssertionError("No \"$actionDescription\" action on screen")
    actions[index].performClick()
}

private fun ComposeTestRule.awaitCondition(
    what: String,
    timeout: Duration,
    condition: () -> Boolean,
) {
    mainClock.autoAdvance = false
    val deadline = System.nanoTime() + timeout.inWholeNanoseconds
    while (true) {
        mainClock.advanceTimeBy(FRAME_MILLIS)
        if (runCatching(condition).getOrDefault(false)) return
        if (System.nanoTime() >= deadline) {
            // The merged tree is the one queries run against, so print that first; the unmerged
            // tree is what is actually composed, and the difference between them is usually the
            // explanation when something visible cannot be found.
            throw AssertionError(
                "Timed out after $timeout waiting for $what." +
                    "\nMerged tree (what queries see):\n${dumpTree(merged = true)}" +
                    "\nUnmerged tree (what is composed):\n${dumpTree(merged = false)}"
            )
        }
        Thread.sleep(REAL_TIME_STEP_MILLIS)
    }
}

private fun ComposeTestRule.dumpTree(merged: Boolean): String =
    runCatching { onRoot(useUnmergedTree = !merged).printToString(maxDepth = 40) }
        .getOrElse { "<could not read the semantics tree: ${it.message}>" }

private const val FRAME_MILLIS = 32L
private const val REAL_TIME_STEP_MILLIS = 16L
