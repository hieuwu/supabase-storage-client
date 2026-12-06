package com.hieuwu.supabasestorageclient.integration

import androidx.test.platform.app.InstrumentationRegistry
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.hieuwu.supabasestorageclient.database.AppDatabase

/**
 * A throwaway in-memory copy of the app's offline cache database. Deliberately not an
 * `expect`/`actual` pair: the integration sources are shared by a plain source folder, so each test
 * target supplies this function from its own folder with the driver that works there.
 *
 * Passing a null name keeps the database in memory, so the app's own `supabase_storage.db` on the
 * device is never touched.
 */
internal fun createIntegrationDatabase(): AppDatabase = AppDatabase(
    AndroidSqliteDriver(
        schema = AppDatabase.Schema,
        context = InstrumentationRegistry.getInstrumentation().targetContext,
        name = null,
    )
)
