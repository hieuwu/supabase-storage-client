package com.hieuwu.supabasestorageclient.integration

import kotlinx.coroutines.flow.toList
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Supabase storage has no real directories - the app fakes them with a placeholder object. This
 * checks that the fake holds up: a created folder shows as a folder, files land inside it, and
 * emptying the bucket clears the lot.
 */
class FolderNavigationIntegrationTest {

    @Test
    fun createsAFolderPutsAFileInItAndEmptiesTheBucket() = integrationTest {
        val app = IntegrationStorage.create()
        app.withBucket { bucketId ->
            val folder = "reports"
            app.repository.createFolder(bucketId, folder).getOrThrow()

            val root = app.repository.getBucketContents(bucketId, "").getOrThrow()
            val folderEntry = root.single { it.name == folder }
            assertTrue(folderEntry.isFolder, "a created folder should be listed as a folder")

            val csv = "quarter,revenue\nQ1,42\n".encodeToByteArray()
            app.repository.uploadFileAsFlow(bucketId, "$folder/q1.csv", csv).toList()

            val inside = app.repository.getBucketContents(bucketId, folder).getOrThrow()
            assertTrue(
                inside.any { it.name == "q1.csv" && !it.isFolder },
                "a file uploaded into a folder should be listed under it, got ${inside.map { it.name }}",
            )

            app.repository.emptyBucket(bucketId).getOrThrow()
            assertTrue(
                app.repository.getBucketContents(bucketId, "").getOrThrow().isEmpty(),
                "emptying a bucket should leave nothing behind",
            )
        }
    }
}
