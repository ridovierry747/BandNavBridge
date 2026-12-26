package com.bandnavbridge.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Penyimpanan lokal ringan menggunakan SharedPreferences untuk menyimpan status sakelar dan interval filter.
 */
class BridgePreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isForwardingEnabled: Boolean
        get() = prefs.getBoolean(KEY_FORWARDING_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_FORWARDING_ENABLED, value).apply()
        }

    var minIntervalMs: Long
        get() = prefs.getLong(KEY_MIN_INTERVAL_MS, DEFAULT_MIN_INTERVAL_MS)
        set(value) {
            prefs.edit().putLong(KEY_MIN_INTERVAL_MS, value.coerceAtLeast(1_000L)).apply()
        }

    companion object {
        private const val PREFS_NAME = "band_nav_bridge_prefs"
        private const val KEY_FORWARDING_ENABLED = "forwarding_enabled"
        private const val KEY_MIN_INTERVAL_MS = "min_interval_ms"
        const val DEFAULT_MIN_INTERVAL_MS = 5_000L
    }
}
