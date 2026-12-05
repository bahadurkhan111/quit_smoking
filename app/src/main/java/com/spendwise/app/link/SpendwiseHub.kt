package com.spendwise.app.link

import android.content.Context
import com.spendwise.app.data.AppDatabase
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.TxCategory
import com.spendwise.app.data.Txn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * What Spendwise sends to Hyphae: one summary per day for the last 60 days (each spend with its
 * category and note) and one per month for the last 3 months (totals by category and budgets).
 */
object SpendwiseHub {
    private const val DAYS = 60

    suspend fun items(c: Context): List<HyphaeLink.Item> {
        val db = AppDatabase.get(c)
        val dao = db.dao()
        val code = c.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("currency", "PKR") ?: "PKR"
        fun money(v: Double) = Fmt.money(v, code)
        val custom = dao.allCategories().associate { "C${it.id}" to it.name }
        fun label(key: String) = custom[key] ?: TxCategory.entries.firstOrNull { it.name == key }?.label ?: key.lowercase().replaceFirstChar { it.uppercase() }
        fun line(t: Txn) = label(t.category) + " " + money(t.amount) +
            (if (t.origCurrency.isNotBlank() && t.origAmount > 0) " (" + Fmt.money(t.origAmount, t.origCurrency) + ")" else "") +
            (if (t.note.isNotBlank()) ", " + t.note.take(80) else "")

        val now = Calendar.getInstance()
        val since = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -DAYS); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0) }.timeInMillis
        val all = dao.allTxns()
        val out = ArrayList<HyphaeLink.Item>()
        val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US)
        val dayName = SimpleDateFormat("EEE d MMM yyyy", Locale.ENGLISH)

        for ((key, txns) in all.filter { it.date >= since }.groupBy { dayKey.format(it.date) }) {
            val spent = txns.filter { !it.isIncome }
            val earned = txns.filter { it.isIncome }
            val at = txns.minOf { it.date }
            val text = buildString {
                append("Money in Spendwise on ${dayName.format(at)}.")
                if (spent.isNotEmpty()) append(" Spent ${money(spent.sumOf { it.amount })}: " + spent.sortedByDescending { it.amount }.joinToString("; ") { line(it) } + ".")
                if (earned.isNotEmpty()) append(" Received ${money(earned.sumOf { it.amount })}: " + earned.joinToString("; ") { line(it) } + ".")
            }
            val title = if (spent.isNotEmpty()) "Spent ${money(spent.sumOf { it.amount })} on ${dayName.format(at).substringBeforeLast(" ")}" else "Received ${money(earned.sumOf { it.amount })} on ${dayName.format(at).substringBeforeLast(" ")}"
            out += HyphaeLink.Item("day-$key", "spending", title, text, at)
        }

        val monthKey = SimpleDateFormat("yyyyMM", Locale.US)
        val monthName = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
        val budgets = dao.allBudgets().associate { it.category to it.monthlyLimit }
        for (back in 0..2) {
            val m = (now.clone() as Calendar).apply { add(Calendar.MONTH, -back); set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0) }
            val key = monthKey.format(m.timeInMillis)
            val txns = all.filter { monthKey.format(it.date) == key }
            if (txns.isEmpty()) continue
            val spent = txns.filter { !it.isIncome }
            val byCat = spent.groupBy { it.category }.mapValues { (_, v) -> v.sumOf { it.amount } }.entries.sortedByDescending { it.value }
            val text = buildString {
                append("Spendwise summary for ${monthName.format(m.timeInMillis)}" + if (back == 0) " so far." else ".")
                append(" Spent ${money(spent.sumOf { it.amount })}, received ${money(txns.filter { it.isIncome }.sumOf { it.amount })}.")
                if (byCat.isNotEmpty()) append(" By category: " + byCat.joinToString("; ") { (k, v) ->
                    label(k) + " " + money(v) + (budgets[k]?.let { b -> " of a ${money(b)} budget" } ?: "")
                } + ".")
                budgets["OVERALL"]?.let { append(" Overall budget ${money(it)}.") }
                spent.maxByOrNull { it.amount }?.let { append(" Biggest spend: ${line(it)} on ${dayName.format(it.date)}.") }
            }
            out += HyphaeLink.Item("month-$key", "spending-month", "Spending in ${monthName.format(m.timeInMillis)}", text, m.timeInMillis)
        }
        return out
    }

    /** Sends recent spending if the user turned this on. Safe to call often. */
    suspend fun sync(c: Context): Int {
        if (!HyphaeLink.enabled(c)) return -1
        val items = items(c)
        // Days that no longer have any transactions are removed from Hyphae too.
        val prefs = c.getSharedPreferences("hyphae_link", Context.MODE_PRIVATE)
        val sent = prefs.getStringSet("days", emptySet()).orEmpty()
        val now = items.map { it.id }.filter { it.startsWith("day-") }.toSet()
        val windowStart = "day-" + SimpleDateFormat("yyyyMMdd", Locale.US).format(System.currentTimeMillis() - DAYS * 86_400_000L)
        val gone = sent.filter { it !in now && it >= windowStart }.map { HyphaeLink.Item(it, "spending", "", "", 0, delete = true) }
        val n = HyphaeLink.sync(c, items + gone)
        if (n >= 0) prefs.edit().putStringSet("days", now).apply()
        return n
    }
}
