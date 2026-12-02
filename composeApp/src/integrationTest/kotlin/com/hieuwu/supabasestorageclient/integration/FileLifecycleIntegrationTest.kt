package com.hieuwu.supabasestorageclient.integration

import com.hieuwu.supabasestorageclient.domain.model.StorageUploadStatus
import kotlinx.coroutines.flow.toList
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The core loop of the app: put a file in a bucket, see it listed, read it back, rename it, remove
 * it. Every assertion here is against bytes that actually made the round trip to Supabase.
 */
class FileLifecycleIntegrationTest {

    @Test
    fun uploadsListsDownloadsMovesAndDeletesAFile() = integrationTest {
        val app = IntegrationStorage.create()
        app.withBucket(public = true) { bucketId ->
            val content = "supabucket end-to-end payload".encodeToByteArray()
            val path = "notes.txt"

            val statuses = app.repository.uploadFileAsFlow(bucketId, path, content).toList()
            assertTrue(
                statuses.last() is StorageUploadStatus.Success,
                "upload should finish with Success, got ${statuses.last()}",
            )
            val progress = statuses.filterIsInstance<StorageUploadStatus.Progress>()
            assertTrue(progress.isNotEmpty(), "upload should report progress the UI can show")
            assertEquals(
                content.size.toLong(),
                progress.last().totalBytesSent,
                "final progress should account for every byte",
            )

            val listed = app.repository.getBucketContents(bucketId, "").getOrThrow()
            val file = listed.single { it.name == path }
            assertFalse(file.isFolder, "an uploaded object is a file, not a folder")
            assertEquals(content.size.toLong(), file.size, "listed size should match what was sent")

            val metadata = app.repository.getFileMetadata(bucketId, path).getOrThrow()
            assertEquals(path, metadata.name)

            val publicUrl = app.repository.getPublicUrl(bucketId, path).getOrThrow()
            assertTrue(
                publicUrl.endsWith("/$bucketId/$path"),
                "public url should address the object, was $publicUrl",
            )

            assertContentEquals(
                content,
                app.repository.downloadFile(bucketId, path).getOrThrow(),
                "downloaded bytes should be identical to what was uploaded",
            )

            val renamed = "renamed.txt"
            app.repository.moveFile(bucketId, path, renamed).getOrThrow()
            val afterMove = app.repository.getBucketContents(bucketId, "").getOrThrow().map { it.name }
            assertFalse(path in afterMove, "the old name should be gone after a rename")
            assertTrue(renamed in afterMove, "the new name should be listed after a rename")

            app.repository.deleteFile(bucketId, renamed).getOrThrow()
            assertTrue(
                app.repository.getBucketContents(bucketId, "").getOrThrow().none { it.name == renamed },
                "a deleted file should be gone from the listing",
            )
        }
    }
}
