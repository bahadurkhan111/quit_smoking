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
import androidx.compose.ui.graphics.Color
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

    SALARY("Salary", Icons.Rounded.Payments, Color(0xFF16A34A), true),
    FREELANCE("Freelance", Icons.Rounded.Laptop, Color(0xFF0D9488), true),
    BUSINESS("Business", Icons.Rounded.Storefront, Color(0xFF2563EB), true),
    INVESTMENT("Investments", Icons.Rounded.Savings, Color(0xFF7C3AED), true),
    GIFT_IN("Gift", Icons.Rounded.Redeem, Color(0xFFDB2777), true),
    OTHER_IN("Other", Icons.Rounded.AttachMoney, Color(0xFF65A30D), true);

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
