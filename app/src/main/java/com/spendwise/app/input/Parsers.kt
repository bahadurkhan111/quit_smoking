package com.spendwise.app.input

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.spendwise.app.data.Categories
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.util.Locale

/** Keyword hints for guessing a category, in English and Roman Urdu. */
private val categoryHints: List<Pair<String, List<String>>> = listOf(
    "FOOD" to listOf("chai", "tea", "coffee", "lunch", "dinner", "breakfast", "nashta", "khana", "food", "restaurant", "pizza", "burger", "biryani", "kfc", "mcdonald", "cafe", "hotel", "dhaba", "foodpanda", "shawarma", "samosa"),
    "GROCERIES" to listOf("grocery", "groceries", "sabzi", "vegetables", "fruit", "doodh", "milk", "atta", "bread", "eggs", "anday", "imtiaz", "carrefour", "metro", "naheed", "chase up", "al-fatah", "mart", "store", "kiryana", "karyana"),
    "TRANSPORT" to listOf("petrol", "fuel", "diesel", "cng", "uber", "careem", "indrive", "bykea", "rickshaw", "taxi", "bus", "train", "toll", "parking", "pso", "shell", "total parco", "car wash", "mechanic"),
    "SHOPPING" to listOf("clothes", "kapray", "shoes", "joote", "shopping", "daraz", "amazon", "mall", "khaadi", "gul ahmed", "sapphire", "outfitters", "jacket", "dress"),
    "BILLS" to listOf("bill", "bijli", "electricity", "gas", "sui gas", "water", "internet", "wifi", "ptcl", "load", "recharge", "balance", "jazz", "zong", "telenor", "ufone", "mobile package", "netflix"),
    "RENT" to listOf("rent", "kiraya", "house", "ghar", "maintenance"),
    "HEALTH" to listOf("medicine", "dawai", "doctor", "hospital", "pharmacy", "clinic", "medical", "lab", "test", "gym"),
    "EDUCATION" to listOf("school", "fee", "fees", "tuition", "books", "kitab", "course", "university", "college", "academy"),
    "ENTERTAINMENT" to listOf("movie", "cinema", "game", "games", "outing", "party", "concert", "spotify"),
    "TRAVEL" to listOf("flight", "ticket", "travel", "trip", "hotel booking", "safar"),
    "GIFTS" to listOf("gift", "tohfa", "eidi", "charity", "sadqa", "sadaqah", "zakat", "donation", "khairat"),
    "COMMITTEE" to listOf("committee", "bc", "kameti", "kamiti"),
    "SALARY" to listOf("salary", "tankhwah", "tankhah", "paycheck", "pay"),
    "FREELANCE" to listOf("upwork", "fiverr", "freelance", "client", "project payment", "payoneer"),
    "BUSINESS" to listOf("business", "sale", "sales", "dukaan", "shop income", "profit"),
    "INVESTMENT" to listOf("dividend", "investment", "interest", "munafa", "returns"),
)

private val incomeWords = listOf(
    "received", "receive", "got paid", "earned", "income", "salary", "mila", "mili", "mile", "aaye", "aya", "aayi",
    "credited", "credit", "refund", "wapas mila", "payment received", "upwork", "fiverr", "profit",
)

fun guessCategory(text: String, income: Boolean): String? {
    val t = " " + text.lowercase(Locale.ROOT) + " "
    Categories.custom.filter { it.income == income }.forEach { c ->
        if (t.contains(" " + c.label.lowercase(Locale.ROOT) + " ")) return c.key
    }
    val wanted = if (income) Categories.income.map { it.key }.toSet() else Categories.expense.map { it.key }.toSet()
    return categoryHints.firstOrNull { (key, words) -> key in wanted && words.any { w -> t.contains(" $w ") || t.contains(" $w") } }?.first
}

// ---------------------------------------------------------------- voice

data class VoiceResult(val amount: Double?, val isIncome: Boolean, val category: String?, val note: String)

/**
 * Understands phrases like "500 chai", "spent 2 hazar on petrol", "salary 1.5 lakh received",
 * "paid 3k for electricity bill" or "Ali se 5000 mile".
 */
object VoiceParser {
    private val multipliers = mapOf(
        "k" to 1_000.0, "thousand" to 1_000.0, "hazar" to 1_000.0, "hazaar" to 1_000.0, "hajar" to 1_000.0, "ہزار" to 1_000.0,
        "lakh" to 100_000.0, "lac" to 100_000.0, "lakhs" to 100_000.0, "laakh" to 100_000.0, "لاکھ" to 100_000.0,
        "hundred" to 100.0, "sau" to 100.0, "so" to 100.0, "million" to 1_000_000.0, "crore" to 10_000_000.0,
    )
    private val wordNumbers = mapOf(
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9,
        "ten" to 10, "eleven" to 11, "twelve" to 12, "fifteen" to 15, "twenty" to 20, "thirty" to 30, "forty" to 40,
        "fifty" to 50, "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90,
        "ek" to 1, "do" to 2, "teen" to 3, "char" to 4, "paanch" to 5, "panch" to 5, "chay" to 6, "saat" to 7, "aath" to 8,
        "nau" to 9, "das" to 10, "bees" to 20, "pachas" to 50, "pachaas" to 50,
    )
    private val filler = setOf(
        "rs", "rs.", "rupees", "rupee", "rupay", "rupaye", "pkr", "for", "on", "spent", "spend", "paid", "pay", "kharch", "kharcha",
        "ke", "ka", "ki", "ko", "mein", "main", "par", "pe", "se", "of", "the", "a", "an", "i", "my", "to", "and", "liye", "lie",
        "kiye", "kie", "diye", "die", "received", "got", "mila", "mili", "mile", "aaye", "aya", "today", "aaj", "add", "expense",
    )

    fun parse(raw: String): VoiceResult {
        val text = raw.trim()
        val lower = text.lowercase(Locale.ROOT).replace(",", "")
        val tokens = lower.split(Regex("\\s+")).filter { it.isNotBlank() }
        var amount: Double? = null
        val used = mutableSetOf<Int>()

        // Digits win over number words ("do" can also just be a word), so try them first.
        for (pass in 0..1) {
        var i = 0
        while (i < tokens.size && amount == null) {
            val tok = tokens[i].removePrefix("rs").removePrefix(".")
            val compact = Regex("^(\\d+(?:\\.\\d+)?)(k|lakh|lac)?$").find(tok)
            val base = if (pass == 0) compact?.groupValues?.get(1)?.toDoubleOrNull() else wordNumbers[tok]?.toDouble()
            if (base != null) {
                var value: Double = base
                used += i
                if (pass == 0) compact?.groupValues?.get(2)?.takeIf { it.isNotEmpty() }?.let { value *= multipliers[it] ?: 1.0 }
                var j = i + 1
                while (j < tokens.size && multipliers.containsKey(tokens[j])) {
                    value *= multipliers.getValue(tokens[j])
                    used += j
                    j++
                }
                amount = value
            }
            i++
        }
        }

        val isIncome = incomeWords.any { lower.contains(it) }
        val note = tokens.filterIndexed { idx, t -> idx !in used && t !in filler && !multipliers.containsKey(t) }
            .joinToString(" ")
            .replaceFirstChar { it.titlecase(Locale.ROOT) }
            .take(60)
        return VoiceResult(amount, isIncome, guessCategory(lower, isIncome), note)
    }
}

// ---------------------------------------------------------------- receipts

data class ReceiptResult(val amount: Double?, val merchant: String?, val date: LocalDate?, val category: String?)

/** Reads a receipt photo on the device with ML Kit. Nothing is uploaded. */
object ReceiptScanner {
    private val totalWords = listOf("grand total", "net total", "total amount", "amount due", "net payable", "payable", "total", "net amount", "balance due", "amount")
    private val skipWords = listOf("ntn", "strn", "tel", "phone", "ph:", "mobile", "cell", "invoice no", "inv", "pos", "receipt no", "cashier", "table", "gst no")
    private val numberRegex = Regex("(\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.(\\d{1,2}))?")

    suspend fun scan(context: Context, uri: Uri): ReceiptResult {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val result = try {
            recognizer.process(image).await()
        } finally {
            recognizer.close()
        }
        val lines = result.textBlocks.flatMap { b -> b.lines.map { it.text.trim() } }.filter { it.isNotBlank() }
        return parse(lines)
    }

    fun parse(lines: List<String>): ReceiptResult {
        val amount = findTotal(lines)
        val merchant = lines.take(6).firstOrNull { l ->
            val low = l.lowercase(Locale.ROOT)
            l.count { it.isLetter() } >= 3 && skipWords.none { low.contains(it) } &&
                listOf("receipt", "invoice", "tax", "welcome", "bill", "cash memo", "sales").none { low.contains(it) }
        }?.let { cleanMerchant(it) }
        val date = lines.firstNotNullOfOrNull { findDate(it) }
        val category = guessCategory((merchant.orEmpty() + " " + lines.take(12).joinToString(" ")), income = false)
        return ReceiptResult(amount, merchant, date, category)
    }

    private fun numbersIn(line: String): List<Double> = numberRegex.findAll(line).mapNotNull { m ->
        val whole = m.groupValues[1].replace(",", "")
        val frac = m.groupValues[2]
        (if (frac.isNotEmpty()) "$whole.$frac" else whole).toDoubleOrNull()
    }.toList()

    private fun findTotal(lines: List<String>): Double? {
        for (word in totalWords) {
            val idx = lines.indexOfLast { l ->
                val low = l.lowercase(Locale.ROOT)
                low.contains(word) && !low.contains("sub total") && !low.contains("subtotal") && !low.contains("total items") && !low.contains("total qty")
            }
            if (idx >= 0) {
                val here = numbersIn(lines[idx]).filter { it >= 1 }
                if (here.isNotEmpty()) return here.last()
                // Amount is often on the next line in two-column receipts.
                lines.drop(idx + 1).take(2).forEach { next ->
                    numbersIn(next).filter { it >= 1 }.maxOrNull()?.let { return it }
                }
            }
        }
        // Fall back to the largest sensible money-looking number.
        return lines.filter { l -> skipWords.none { l.lowercase(Locale.ROOT).contains(it) } && findDate(l) == null }
            .flatMap { numbersIn(it) }
            .filter { it in 1.0..10_000_000.0 }
            .maxOrNull()
    }

    private fun cleanMerchant(s: String) =
        s.replace(Regex("[^\\p{L}\\p{N} &'.-]"), "").trim().split(Regex("\\s+")).joinToString(" ") { w ->
            w.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
        }.take(40)

    private val datePatterns = listOf(
        Regex("(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{2,4})") to "dmy",
        Regex("(\\d{4})[/.-](\\d{1,2})[/.-](\\d{1,2})") to "ymd",
        Regex("(\\d{1,2})[ -]([A-Za-z]{3,9})[ -,]*(\\d{2,4})") to "dMy",
    )

    private fun findDate(line: String): LocalDate? {
        for ((regex, kind) in datePatterns) {
            val m = regex.find(line) ?: continue
            val g = m.groupValues
            val date = runCatching {
                when (kind) {
                    "dmy" -> {
                        val y = g[3].toInt().let { if (it < 100) 2000 + it else it }
                        LocalDate.of(y, g[2].toInt(), g[1].toInt())
                    }
                    "ymd" -> LocalDate.of(g[1].toInt(), g[2].toInt(), g[3].toInt())
                    else -> {
                        val y = g[3].toInt().let { if (it < 100) 2000 + it else it }
                        val mon = java.time.Month.values().firstOrNull { it.name.startsWith(g[2].uppercase(Locale.ROOT).take(3)) } ?: return@runCatching null
                        LocalDate.of(y, mon, g[1].toInt())
                    }
                }
            }.getOrNull()
            if (date != null && !date.isAfter(LocalDate.now()) && date.isAfter(LocalDate.now().minusYears(2))) return date
        }
        return null
    }
}

