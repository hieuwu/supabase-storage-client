package com.hieuwu.supabasestorageclient.integration

import co.touchlab.kermit.Logger
import com.hieuwu.supabasestorageclient.data.datasource.LocalStorageDataSource
import com.hieuwu.supabasestorageclient.data.datasource.local.LocalStorageDataSourceImpl
import com.hieuwu.supabasestorageclient.data.datasource.remote.RemoteStorageDataSourceImpl
import com.hieuwu.supabasestorageclient.data.network.SupabaseClientManager
import com.hieuwu.supabasestorageclient.domain.model.Credential
import com.hieuwu.supabasestorageclient.domain.repository.CredentialRepository
import com.hieuwu.supabasestorageclient.data.repository.StorageRepositoryImpl
import com.hieuwu.supabasestorageclient.domain.repository.StorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * The app's real storage stack wired up the way Koin wires it at runtime: the actual
 * [SupabaseClientManager], [RemoteStorageDataSourceImpl] talking to a live Supabase project, and
 * [LocalStorageDataSourceImpl] over a throwaway in-memory copy of the app's SQLDelight cache.
 *
 * Only the credential store is substituted - the real one is backed by the Android keystore and
 * the iOS keychain, which a test has no business writing to.
 */
internal class IntegrationStorage private constructor(
    private val credential: Credential,
    private val clientManager: SupabaseClientManager,
    val repository: StorageRepository,
    val localDataSource: LocalStorageDataSource,
    val credentialId: String,
) {
    /** Drops the Supabase client, which is what the app does on logout and what a dead network looks like to the data layer. */
    fun goOffline() = clientManager.clearClient()

    fun goOnline() = clientManager.setClient(clientManager.createClient(credential))

    companion object {
        fun create(
            url: String = SupabaseTestProject.url,
            key: String = SupabaseTestProject.key,
        ): IntegrationStorage {
            val credentialId = uniqueName("integration-credential")
            val credential = Credential(
                id = credentialId,
                name = "Integration test",
                // Each test target decides how to reach the configured host - an emulator cannot
                // use the loopback address a local Supabase stack is published on.
                url = resolveTestUrl(url),
                key = key,
            )
            val logger = Logger.withTag("integration-test")
            val clientManager = SupabaseClientManager()
            clientManager.setClient(clientManager.createClient(credential))

            val localDataSource = LocalStorageDataSourceImpl(createIntegrationDatabase())
            val repository = StorageRepositoryImpl(
                remoteDataSource = RemoteStorageDataSourceImpl(clientManager, logger),
                localDataSource = localDataSource,
                credentialRepository = SingleCredentialRepository(credential),
                logger = logger,
            )
            return IntegrationStorage(credential, clientManager, repository, localDataSource, credentialId)
        }
    }
}

/**
 * Creates a bucket for [block] to work in and takes it down afterwards, so a failing assertion
 * never leaves buckets behind in the test project.
 */
internal suspend fun IntegrationStorage.withBucket(
    public: Boolean = true,
    block: suspend (bucketId: String) -> Unit,
) {
    val bucketId = uniqueName("e2e")
    repository.createBucket(bucketId, public = public, fileSizeLimit = null, unit = null).getOrThrow()
    try {
        block(bucketId)
    } finally {
        // A bucket has to be empty before Supabase will delete it.
        repository.emptyBucket(bucketId)
        repository.deleteBucket(bucketId)
    }
}

/** Stands in for the keystore/keychain-backed credential store with a single fixed credential. */
private class SingleCredentialRepository(private val credential: Credential) : CredentialRepository {
    private val _lastUsedId = MutableStateFlow<String?>(credential.id)
    override val lastUsedId: StateFlow<String?> = _lastUsedId

    override fun getCredentials(): Flow<List<Credential>> = flowOf(listOf(credential))
    override suspend fun saveCredential(credential: Credential): Result<Unit> = Result.success(Unit)
    override suspend fun removeCredential(id: String): Result<Unit> = Result.success(Unit)
    override fun getLastUsedId(): String? = _lastUsedId.value
    override fun setLastUsedId(id: String): Result<Unit> {
        _lastUsedId.value = id
        return Result.success(Unit)
    }
}
