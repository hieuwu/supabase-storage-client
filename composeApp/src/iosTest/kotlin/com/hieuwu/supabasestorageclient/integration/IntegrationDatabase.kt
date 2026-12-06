package com.hieuwu.supabasestorageclient.integration

import app.cash.sqldelight.driver.native.inMemoryDriver
import com.hieuwu.supabasestorageclient.database.AppDatabase

/**
 * A throwaway in-memory copy of the app's offline cache database. Deliberately not an
 * `expect`/`actual` pair: the integration sources are shared by a plain source folder, so each test
 * target supplies this function from its own folder with the driver that works there.
 */
internal fun createIntegrationDatabase(): AppDatabase = AppDatabase(inMemoryDriver(AppDatabase.Schema))
