package com.hieuwu.supabasestorageclient.integration

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Entering a project URL and key is the first thing a user does. This is the integration form of
 * that: good credentials reach the project, a bad key does not and the failure is reported rather
 * than swallowed.
 */
class ConnectionIntegrationTest {

    @Test
    fun reachesTheProjectWithValidCredentials() = integrationTest {
        val app = IntegrationStorage.create()
        assertTrue(
            app.repository.getBuckets().isSuccess,
            "the configured credentials should be able to list buckets",
        )
    }

    @Test
    fun reportsFailureForARejectedKey() = integrationTest {
        val app = IntegrationStorage.create(key = "definitely-not-a-valid-key")
        assertTrue(
            app.repository.getBuckets().isFailure,
            "a rejected key should surface as a failure, not an empty bucket list",
        )
    }
}
