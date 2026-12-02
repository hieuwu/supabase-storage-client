package com.hieuwu.supabasestorageclient.integration

/**
 * An Android emulator is its own machine, so a loopback address in the configuration means the
 * emulator, not the developer's Mac. 10.0.2.2 is the emulator's alias for the host, which is where
 * a local `supabase start` stack is listening. A remote URL is passed through untouched.
 */
internal fun resolveTestUrl(url: String): String =
    url.replace("://127.0.0.1", "://10.0.2.2")
        .replace("://localhost", "://10.0.2.2")
