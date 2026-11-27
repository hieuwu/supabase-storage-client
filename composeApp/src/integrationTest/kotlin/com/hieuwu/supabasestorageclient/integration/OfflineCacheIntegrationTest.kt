package com.hieuwu.supabasestorageclient.integration

import kotlinx.coroutines.flow.toList
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The app is expected to keep showing what the user last saw when it cannot reach Supabase. These
 * tests warm the cache from the network, then take the client away - which is exactly what the
 * data layer sees when the network is gone - and assert the cached answer comes back instead of
 * a failure.
 */
class OfflineCacheIntegrationTest {

    @Test
    fun fallsBackToCachedBucketsAndContentsWhenSupabaseIsUnreachable() = integrationTest {
        val app = IntegrationStorage.create()
        app.withBucket { bucketId ->
            app.repository.uploadFileAsFlow(bucketId, "cached.txt", "cached".encodeToByteArray()).toList()

            // Warm the cache over the network.
            assertTrue(app.repository.getBuckets().getOrThrow().any { it.id == bucketId })
            assertTrue(
                app.repository.getBucketContents(bucketId, "").getOrThrow().any { it.name == "cached.txt" },
            )

            app.goOffline()
            try {
                assertTrue(
                    app.repository.getBuckets().getOrThrow().any { it.id == bucketId },
                    "buckets should be served from the cache while offline",
                )
                assertTrue(
                    app.repository.getBucketContents(bucketId, "").getOrThrow().any { it.name == "cached.txt" },
                    "bucket contents should be served from the cache while offline",
                )
            } finally {
                app.goOnline()
            }
        }
    }

    @Test
    fun reportsFailureWhenOfflineWithAnEmptyCache() = integrationTest {
        val app = IntegrationStorage.create()
        app.withBucket { bucketId ->
            assertTrue(app.repository.getBuckets().getOrThrow().any { it.id == bucketId })
            app.repository.clearCache().getOrThrow()

            app.goOffline()
            try {
                assertTrue(
                    app.repository.getBuckets().isFailure,
                    "with nothing cached there is nothing to show, so the failure should surface",
                )
            } finally {
                app.goOnline()
            }
        }
    }
}
