package com.spendwise.app.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.DecimalFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.abs

const val OVERALL = "OVERALL"

enum class TxCategory(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val income: Boolean,
) {
    FOOD("Food & Dining", Icons.Rounded.Restaurant, Color(0xFFF97316), false),
    GROCERIES("Groceries", Icons.Rounded.LocalGroceryStore, Color(0xFF22C55E), false),
    TRANSPORT("Transport", Icons.Rounded.DirectionsCar, Color(0xFF3B82F6), false),
    SHOPPING("Shopping", Icons.Rounded.ShoppingBag, Color(0xFFEC4899), false),
    BILLS("Bills", Icons.Rounded.Bolt, Color(0xFFEAB308), false),
    RENT("Rent & Home", Icons.Rounded.Home, Color(0xFF8B5CF6), false),
    HEALTH("Health", Icons.Rounded.LocalHospital, Color(0xFFEF4444), false),
    EDUCATION("Education", Icons.Rounded.School, Color(0xFF06B6D4), false),
    ENTERTAINMENT("Fun", Icons.Rounded.Movie, Color(0xFFA855F7), false),
    TRAVEL("Travel", Icons.Rounded.Flight, Color(0xFF0EA5E9), false),
    GIFTS("Gifts", Icons.Rounded.CardGiftcard, Color(0xFFF43F5E), false),
    OTHER("Other", Icons.Rounded.MoreHoriz, Color(0xFF64748B), false),
    COMMITTEE("Committee", Icons.Rounded.Groups, Color(0xFF0891B2), false),

    SALARY("Salary", Icons.Rounded.Payments, Color(0xFF16A34A), true),
    FREELANCE("Freelance", Icons.Rounded.Laptop, Color(0xFF0D9488), true),
    BUSINESS("Business", Icons.Rounded.Storefront, Color(0xFF2563EB), true),
    INVESTMENT("Investments", Icons.Rounded.Savings, Color(0xFF7C3AED), true),
    GIFT_IN("Gift", Icons.Rounded.Redeem, Color(0xFFDB2777), true),
    OTHER_IN("Other", Icons.Rounded.AttachMoney, Color(0xFF65A30D), true),
    COMMITTEE_IN("Committee payout", Icons.Rounded.Groups, Color(0xFF0891B2), true);

    companion object {
        fun of(name: String): TxCategory = entries.firstOrNull { it.name == name } ?: OTHER
        val expenseCats: List<TxCategory> get() = entries.filter { !it.income }
        val incomeCats: List<TxCategory> get() = entries.filter { it.income }
    }
}

val GoalColors = listOf(
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF59E0B),
    Color(0xFFEC4899), Color(0xFF3B82F6), Color(0xFF22C55E),
)

object Fmt {
    val currencies = listOf(
        "PKR" to "Rs ", "USD" to "$", "EUR" to "€", "GBP" to "£",
        "INR" to "₹", "AED" to "AED ", "SAR" to "SAR ", "CAD" to "C$",
    )

    fun symbol(code: String): String = currencies.firstOrNull { it.first == code }?.second ?: "$code "

    fun money(value: Double, code: String): String {
        val sign = if (value < 0) "-" else ""
        return sign + symbol(code) + DecimalFormat("#,##0.##").format(abs(value))
    }

    fun compact(value: Double, code: String): String {
        val a = abs(value)
        val body = when {
            a >= 1_000_000 -> DecimalFormat("0.#").format(a / 1_000_000) + "M"
            a >= 10_000 -> DecimalFormat("0.#").format(a / 1_000) + "K"
            else -> DecimalFormat("#,##0").format(a)
        }
        return (if (value < 0) "-" else "") + symbol(code) + body
    }

    fun plain(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else DecimalFormat("0.##").format(value)

    val monthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
    val shortMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM")
    val dayMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")
    val fullDay: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM")
    val dateLong: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")

    fun dayHeader(date: LocalDate): String {
        val today = LocalDate.now()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(fullDay)
        }
    }
}

fun List<Txn>.inMonth(month: YearMonth): List<Txn> =
    filter { YearMonth.from(LocalDate.ofEpochDay(it.date)) == month }

fun List<Txn>.income(): Double = filter { it.isIncome }.sumOf { it.amount }
fun List<Txn>.expense(): Double = filter { !it.isIncome }.sumOf { it.amount }

/** How often a recurring transaction repeats. */
enum class Frequency(val label: String) {
    DAILY("Daily"), WEEKLY("Weekly"), MONTHLY("Monthly"), YEARLY("Yearly");

    fun next(from: LocalDate, anchorDay: Int): LocalDate = when (this) {
        DAILY -> from.plusDays(1)
        WEEKLY -> from.plusWeeks(1)
        MONTHLY -> from.plusMonths(1).let { it.withDayOfMonth(minOf(anchorDay, it.lengthOfMonth())) }
        YEARLY -> from.plusYears(1).let { it.withDayOfMonth(minOf(anchorDay, it.lengthOfMonth())) }
    }

    companion object {
        fun of(name: String): Frequency = entries.firstOrNull { it.name == name } ?: MONTHLY
    }
}

/** Icons people can pick for their own categories. */
val CategoryIcons: List<Pair<String, ImageVector>> = listOf(
    "restaurant" to Icons.Rounded.Restaurant, "cafe" to Icons.Rounded.LocalCafe,
    "grocery" to Icons.Rounded.LocalGroceryStore, "bag" to Icons.Rounded.ShoppingBag,
    "car" to Icons.Rounded.DirectionsCar, "fuel" to Icons.Rounded.LocalGasStation,
    "taxi" to Icons.Rounded.LocalTaxi, "train" to Icons.Rounded.Train,
    "home" to Icons.Rounded.Home, "bolt" to Icons.Rounded.Bolt,
    "wifi" to Icons.Rounded.Wifi, "phone" to Icons.Rounded.PhoneAndroid,
    "health" to Icons.Rounded.LocalHospital, "fitness" to Icons.Rounded.FitnessCenter,
    "spa" to Icons.Rounded.Spa, "clothes" to Icons.Rounded.Checkroom,
    "school" to Icons.Rounded.School, "child" to Icons.Rounded.ChildCare,
    "pets" to Icons.Rounded.Pets, "movie" to Icons.Rounded.Movie,
    "games" to Icons.Rounded.SportsEsports, "flight" to Icons.Rounded.Flight,
    "gift" to Icons.Rounded.CardGiftcard, "party" to Icons.Rounded.Celebration,
    "heart" to Icons.Rounded.Favorite, "brush" to Icons.Rounded.Brush,
    "tools" to Icons.Rounded.Build, "card" to Icons.Rounded.CreditCard,
    "work" to Icons.Rounded.Work, "laptop" to Icons.Rounded.Laptop,
    "store" to Icons.Rounded.Storefront, "savings" to Icons.Rounded.Savings,
    "money" to Icons.Rounded.AttachMoney, "payments" to Icons.Rounded.Payments,
    "more" to Icons.Rounded.MoreHoriz,
)

val CategoryColors: List<Color> = listOf(
    Color(0xFFF97316), Color(0xFFEAB308), Color(0xFF22C55E), Color(0xFF14B8A6),
    Color(0xFF06B6D4), Color(0xFF3B82F6), Color(0xFF6366F1), Color(0xFF8B5CF6),
    Color(0xFFA855F7), Color(0xFFEC4899), Color(0xFFEF4444), Color(0xFF64748B),
)

fun iconFor(key: String): ImageVector = CategoryIcons.firstOrNull { it.first == key }?.second ?: Icons.Rounded.MoreHoriz

/** A category as the UI sees it: built-in or custom. */
data class Cat(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val income: Boolean,
    val custom: CustomCategory? = null,
)

/** Looks up any category key. Custom ones are kept in Compose state so screens update live. */
object Categories {
    val builtIn: List<Cat> = TxCategory.entries.map { Cat(it.name, it.label, it.icon, it.color, it.income) }
    private val fallback = builtIn.first { it.key == TxCategory.OTHER.name }

    private var customList by mutableStateOf<List<Cat>>(emptyList())

    fun setCustom(list: List<CustomCategory>) {
        customList = list.map { Cat("C${it.id}", it.name, iconFor(it.icon), Color(it.color.toInt()), it.isIncome, it) }
    }

    fun of(key: String): Cat =
        builtIn.firstOrNull { it.key == key } ?: customList.firstOrNull { it.key == key } ?: fallback

    val custom: List<Cat> get() = customList
    val expense: List<Cat> get() = builtIn.filter { !it.income } + customList.filter { !it.income }
    val income: List<Cat> get() = builtIn.filter { it.income } + customList.filter { it.income }
}

fun Color.toStoredLong(): Long = this.toArgb().toLong()

// ---- committee schedule helpers ----

fun Committee.start(): YearMonth = runCatching { YearMonth.parse(startMonth) }.getOrDefault(YearMonth.now())

/** 1-based month of the committee that [month] falls in (can be < 1 before it starts or > members after). */
fun Committee.monthNumber(month: YearMonth = YearMonth.now()): Int =
    (java.time.temporal.ChronoUnit.MONTHS.between(start(), month) + 1).toInt()

fun Committee.payoutMonth(): YearMonth = start().plusMonths((myTurn - 1).toLong())
fun Committee.pot(): Double = monthly * members
fun Committee.paidThisMonth(): Boolean = lastPaid == YearMonth.now().toString()
fun Committee.finished(): Boolean = paidCount >= members && payoutReceived
