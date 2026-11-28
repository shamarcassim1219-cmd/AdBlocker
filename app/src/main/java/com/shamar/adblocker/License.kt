package com.shamar.adblocker

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

/**
 * Simple license-key gate for the app itself.
 *
 * Valid keys are listed one-per-line in a plain text file in the developer's own GitHub repo
 * (KEYS_URL below) - edit that file on github.com to add or remove keys, no server needed.
 * Keys are cached on-device after the first successful check so the app still unlocks if
 * offline later, as long as it validated at least once while online.
 */
object License {

    // Edit this to the raw URL of a text file in your own repo, one key per line.
    // Example file content:
    //   ABC123-XXXX
    //   DEF456-YYYY
    const val KEYS_URL = "https://raw.githubusercontent.com/shamarcassim1219-cmd/AdBlocker/main/keys.txt"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("ab", Context.MODE_PRIVATE)

    fun isLicensed(ctx: Context): Boolean = prefs(ctx).getBoolean("licensed", false)

    fun savedKey(ctx: Context): String = prefs(ctx).getString("license_key", "") ?: ""

    /**
     * Checks [key] against the remote key list. Runs network I/O - call off the main thread.
     * On success, remembers the result on-device so isLicensed() keeps working offline.
     */
    fun check(ctx: Context, key: String): Boolean {
        val k = key.trim()
        if (k.isEmpty()) return false
        val remote = fetchKeys()
        if (remote != null) {
            val ok = remote.any { it.equals(k, ignoreCase = true) }
            if (ok) {
                prefs(ctx).edit().putBoolean("licensed", true).putString("license_key", k).apply()
            }
            return ok
        }
        // No network right now: only accept it if it's the exact key that was already
        // validated online before (so a licensed user isn't locked out while offline).
        return isLicensed(ctx) && savedKey(ctx).equals(k, ignoreCase = true)
    }

    private fun fetchKeys(): List<String>? {
        return try {
            val c = URL(KEYS_URL).openConnection() as HttpURLConnection
            c.connectTimeout = 10000
            c.readTimeout = 15000
            val lines = c.inputStream.bufferedReader().readLines()
                .map { it.substringBefore("#").trim() } // strip "  # label (date)" comments
                .filter { it.isNotEmpty() }
            c.disconnect()
            lines
        } catch (e: Exception) {
            null
        }
    }
}
