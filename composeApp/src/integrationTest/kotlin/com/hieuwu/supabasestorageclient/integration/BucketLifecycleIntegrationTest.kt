package com.hieuwu.supabasestorageclient.integration

import com.hieuwu.supabasestorageclient.domain.model.SizeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Buckets are the app's top-level screen: if creating, listing, editing and deleting them breaks,
 * there is nothing to browse. This drives all four against a live Supabase project.
 */
class BucketLifecycleIntegrationTest {

    @Test
    fun createsListsUpdatesAndDeletesABucket() = integrationTest {
        val app = IntegrationStorage.create()
        val bucketId = uniqueName("e2e-lifecycle")

        app.repository.createBucket(
            id = bucketId,
            public = true,
            fileSizeLimit = 5,
            unit = SizeUnit.MEGABYTES,
        ).getOrThrow()

        try {
            val created = app.repository.getBuckets().getOrThrow().find { it.id == bucketId }
            assertNotNull(created, "a bucket just created should appear in the bucket list")
            assertEquals(bucketId, created.name)
            assertTrue(created.public, "bucket was created public")
            val createdLimit = created.fileSizeLimit
            assertNotNull(createdLimit, "a 5 MB limit should come back set")

            app.repository.updateBucket(
                id = bucketId,
                public = false,
                fileSizeLimit = 1,
                unit = SizeUnit.MEGABYTES,
            ).getOrThrow()

            val updated = app.repository.getBuckets().getOrThrow().single { it.id == bucketId }
            assertFalse(updated.public, "bucket was just made private")
            // Asserting the ordering rather than an exact byte count keeps this independent of how
            // Supabase rounds a megabyte.
            val updatedLimit = updated.fileSizeLimit
            assertNotNull(updatedLimit, "the lowered limit should still come back set")
            assertTrue(
                updatedLimit < createdLimit,
                "lowering the limit from 5 MB to 1 MB should shrink it, was $createdLimit -> $updatedLimit",
            )
        } finally {
            app.repository.deleteBucket(bucketId).getOrThrow()
        }

        assertNull(
            app.repository.getBuckets().getOrThrow().find { it.id == bucketId },
            "a deleted bucket should be gone from the bucket list",
        )
    }
}
