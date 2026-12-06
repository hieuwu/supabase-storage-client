package com.hieuwu.supabasestorageclient.integration

/** The iOS simulator shares the host's network, so the configured URL works as-is. */
internal fun resolveTestUrl(url: String): String = url
