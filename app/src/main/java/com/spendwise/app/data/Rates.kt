package com.spendwise.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Exchange rates from open.er-api.com (free, no key), cached for 12 hours.
 * Only currency codes are sent; none of your data leaves the phone.
 */
object Rates {
    private const val MAX_AGE_MS = 12 * 60 * 60 * 1000L

    /** How many units of [base] one unit of [from] is worth, or null if unknown and offline. */
    suspend fun rate(context: Context, from: String, base: String): Double? {
        if (from == base) return 1.0
        val table = table(context, base) ?: return null
        val perBase = table.optDouble(from, Double.NaN)
        if (perBase.isNaN() || perBase <= 0.0) return null
        return 1.0 / perBase
    }

    private suspend fun table(context: Context, base: String): JSONObject? {
        val prefs = context.getSharedPreferences("rates", Context.MODE_PRIVATE)
        val cached = prefs.getString("rates_$base", null)
        val age = System.currentTimeMillis() - prefs.getLong("time_$base", 0L)
        if (cached != null && age < MAX_AGE_MS) return runCatching { JSONObject(cached) }.getOrNull()

        val fresh = withContext(Dispatchers.IO) {
            runCatching {
                val conn = URL("https://open.er-api.com/v6/latest/$base").openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                try {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    JSONObject(body).getJSONObject("rates")
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
        if (fresh != null) {
            prefs.edit().putString("rates_$base", fresh.toString()).putLong("time_$base", System.currentTimeMillis()).apply()
            return fresh
        }
        return cached?.let { runCatching { JSONObject(it) }.getOrNull() }
    }
}
