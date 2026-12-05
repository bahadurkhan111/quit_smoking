package com.spendwise.app.link

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Sends this app's updates to Hyphae, the Celium Labs memory app, on the same phone.
 * Phone to phone through Android only; nothing goes online.
 *
 * 1. The user taps "Send to Hyphae". Start [connectIntent] for a result; Hyphae asks them once.
 * 2. Call [sync] with recent items whenever something changes. Items have stable ids, so sending
 *    the same item again updates it instead of adding a copy.
 *
 * The manifest needs: <queries><package android:name="com.celiumlabs.hyphae" /></queries>
 */
object HyphaeLink {
    const val PACKAGE = "com.celiumlabs.hyphae"
    private val ITEMS: Uri = Uri.parse("content://com.celiumlabs.hyphae.link/items")
    private val STATUS: Uri = Uri.parse("content://com.celiumlabs.hyphae.link/status")

    data class Item(val id: String, val kind: String, val title: String, val text: String, val at: Long, val delete: Boolean = false)

    private fun prefs(c: Context) = c.getSharedPreferences("hyphae_link", Context.MODE_PRIVATE)

    fun installed(c: Context): Boolean = runCatching { c.packageManager.getPackageInfo(PACKAGE, 0); true }.getOrDefault(false)

    /** The user wants updates sent. Hyphae still decides whether this app is allowed. */
    fun enabled(c: Context): Boolean = prefs(c).getBoolean("on", false)
    fun setEnabled(c: Context, on: Boolean) = prefs(c).edit().putBoolean("on", on).apply()

    fun connectIntent(): Intent = Intent("com.celiumlabs.hyphae.CONNECT").setPackage(PACKAGE)

    /** "approved", "not_connected", or "missing" when Hyphae isn't installed or is too old. */
    fun status(c: Context): String = runCatching {
        c.contentResolver.query(STATUS, null, null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: "missing"

    /** Sends items when the user turned this on. Returns how many changed, or -1 if it couldn't send. */
    suspend fun sync(c: Context, items: List<Item>): Int = withContext(Dispatchers.IO) {
        if (!enabled(c) || items.isEmpty() || !installed(c)) return@withContext -1
        val values = items.map { i ->
            ContentValues().apply {
                put("id", i.id); put("kind", i.kind); put("title", i.title); put("text", i.text); put("at", i.at)
                if (i.delete) put("delete", true)
            }
        }
        runCatching { values.chunked(100).sumOf { c.contentResolver.bulkInsert(ITEMS, it.toTypedArray()).coerceAtLeast(0) } }.getOrDefault(-1)
            .also { if (it >= 0) prefs(c).edit().putLong("last", System.currentTimeMillis()).apply() }
    }

    fun lastSync(c: Context): Long = prefs(c).getLong("last", 0)
}
