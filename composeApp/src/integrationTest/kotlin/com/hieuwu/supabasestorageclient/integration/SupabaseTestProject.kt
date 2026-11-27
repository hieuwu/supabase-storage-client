package com.hieuwu.supabasestorageclient.integration

import com.hieuwu.supabasestorageclient.BuildKonfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes

/**
 * The Supabase project the integration tests talk to. The values are baked in by
 * `composeApp/build.gradle.kts` from `local.properties` (`supabase.test.url` / `supabase.test.key`)
 * or from the `SUPABASE_TEST_URL` / `SUPABASE_TEST_KEY` environment variables, because Kotlin/Native
 * can read neither at test time and these tests have to run on iOS too.
 *
 * Point this at a local `supabase start` stack or a throwaway cloud project - never at anything
 * whose data matters. The tests create and delete their own buckets.
 */
internal object SupabaseTestProject {
    val url: String = BuildKonfig.SUPABASE_TEST_URL
    val key: String = BuildKonfig.SUPABASE_TEST_KEY

    val isConfigured: Boolean = url.isNotBlank() && key.isNotBlank()

    const val SKIP_MESSAGE: String =
        "[integration] skipped - no Supabase project configured. Set supabase.test.url and supabase.test.key " +
            "in local.properties, or SUPABASE_TEST_URL and SUPABASE_TEST_KEY in the environment. " +
            "See README -> Integration tests."
}

/**
 * Runs [body] against the configured Supabase project, or skips it when nothing is configured, so
 * `./gradlew check` stays green on a machine without a test project. The timeout is generous
 * because every call here is a real network round trip.
 */
internal fun integrationTest(body: suspend CoroutineScope.() -> Unit): TestResult = runTest(timeout = 3.minutes) {
    if (!SupabaseTestProject.isConfigured) {
        println(SupabaseTestProject.SKIP_MESSAGE)
        return@runTest
    }
    body()
}

/**
 * A name no other test run will collide with. Base-36 keeps it inside the lowercase alphanumeric
 * set that Supabase accepts for bucket ids.
 */
internal fun uniqueName(prefix: String): String =
    "$prefix-${Random.nextLong(1, Long.MAX_VALUE).toString(36)}"
