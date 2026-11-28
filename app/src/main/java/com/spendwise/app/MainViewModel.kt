package com.spendwise.app

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spendwise.app.data.AppDatabase
import com.spendwise.app.data.Budget
import com.spendwise.app.data.Goal
import com.spendwise.app.data.OVERALL
import com.spendwise.app.data.TxCategory
import com.spendwise.app.data.Txn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).dao()
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    val transactions: StateFlow<List<Txn>> =
        dao.transactions().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val budgets: StateFlow<List<Budget>> =
        dao.budgets().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val goals: StateFlow<List<Goal>> =
        dao.goals().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currency = MutableStateFlow(prefs.getString("currency", "PKR") ?: "PKR")
    val themeMode = MutableStateFlow(prefs.getString("theme", "system") ?: "system")
    val month = MutableStateFlow(YearMonth.now())

    fun setCurrency(code: String) {
        currency.value = code
        prefs.edit().putString("currency", code).apply()
    }

    fun setTheme(mode: String) {
        themeMode.value = mode
        prefs.edit().putString("theme", mode).apply()
    }

    fun shiftMonth(by: Long) {
        month.value = month.value.plusMonths(by)
    }

    fun saveTxn(txn: Txn) = viewModelScope.launch { dao.upsertTxn(txn) }
    fun deleteTxn(txn: Txn) = viewModelScope.launch { dao.deleteTxn(txn) }

    fun saveBudget(category: String, limit: Double) =
        viewModelScope.launch { dao.upsertBudget(Budget(category, limit)) }

    fun deleteBudget(category: String) = viewModelScope.launch { dao.deleteBudget(category) }

    fun saveGoal(goal: Goal) = viewModelScope.launch { dao.upsertGoal(goal) }
    fun deleteGoal(goal: Goal) = viewModelScope.launch { dao.deleteGoal(goal) }

    fun clearAll() = viewModelScope.launch {
        dao.clearTxns()
        dao.clearBudgets()
        dao.clearGoals()
    }

    /** Writes every transaction to a CSV in the cache folder and returns the file. */
    fun exportCsv(): File {
        val file = File(getApplication<Application>().cacheDir, "spendwise-transactions.csv")
        val rows = buildString {
            appendLine("Date,Type,Category,Amount,Currency,Note")
            transactions.value.forEach { t ->
                val note = t.note.replace("\"", "\"\"")
                appendLine(
                    "${LocalDate.ofEpochDay(t.date)},${if (t.isIncome) "Income" else "Expense"}," +
                        "${TxCategory.of(t.category).label},${t.amount},${currency.value},\"$note\"",
                )
            }
        }
        file.writeText(rows)
        return file
    }

    /** Fills the app with six months of realistic demo data. */
    fun loadSampleData() = viewModelScope.launch {
        val today = LocalDate.now()
        val r = Random(42)
        val list = mutableListOf<Txn>()
        val spendCats = listOf(
            TxCategory.FOOD, TxCategory.GROCERIES, TxCategory.TRANSPORT,
            TxCategory.SHOPPING, TxCategory.ENTERTAINMENT, TxCategory.HEALTH,
        )
        val notes = mapOf(
            TxCategory.FOOD to listOf("Lunch", "Dinner out", "Coffee", "Pizza night"),
            TxCategory.GROCERIES to listOf("Weekly groceries", "Fruit & veg", "Supermarket"),
            TxCategory.TRANSPORT to listOf("Fuel", "Ride share", "Car service"),
            TxCategory.SHOPPING to listOf("Clothes", "Headphones", "Shoes"),
            TxCategory.ENTERTAINMENT to listOf("Cinema", "Streaming", "Game"),
            TxCategory.HEALTH to listOf("Pharmacy", "Gym membership", "Checkup"),
        )
        for (m in 0..5) {
            val first = today.minusMonths(m.toLong()).withDayOfMonth(1)
            val days = if (m == 0) today.dayOfMonth else first.lengthOfMonth()
            fun day(d: Int) = first.withDayOfMonth(d.coerceIn(1, days)).toEpochDay()

            list += Txn(amount = 180000.0, isIncome = true, category = TxCategory.SALARY.name, note = "Monthly salary", date = day(1))
            list += Txn(amount = 35000.0 + r.nextInt(60000), isIncome = true, category = TxCategory.FREELANCE.name, note = "Client payout", date = day(14))
            list += Txn(amount = 45000.0, isIncome = false, category = TxCategory.RENT.name, note = "House rent", date = day(2))
            list += Txn(amount = 6000.0 + r.nextInt(5000), isIncome = false, category = TxCategory.BILLS.name, note = "Electricity & internet", date = day(5))
            repeat(10) {
                val c = spendCats[r.nextInt(spendCats.size)]
                list += Txn(
                    amount = (500 + r.nextInt(4500)).toDouble(),
                    isIncome = false,
                    category = c.name,
                    note = notes.getValue(c).let { it[r.nextInt(it.size)] },
                    date = day(1 + r.nextInt(days)),
                )
            }
        }
        dao.insertTxns(list)
        dao.upsertBudget(Budget(OVERALL, 120000.0))
        dao.upsertBudget(Budget(TxCategory.FOOD.name, 12000.0))
        dao.upsertBudget(Budget(TxCategory.GROCERIES.name, 15000.0))
        dao.upsertBudget(Budget(TxCategory.TRANSPORT.name, 10000.0))
        dao.upsertBudget(Budget(TxCategory.SHOPPING.name, 8000.0))
        dao.upsertGoal(Goal(name = "Emergency fund", target = 300000.0, saved = 125000.0, colorIndex = 0))
        dao.upsertGoal(Goal(name = "New laptop", target = 250000.0, saved = 80000.0, colorIndex = 2))
        dao.upsertGoal(Goal(name = "Vacation", target = 400000.0, saved = 60000.0, colorIndex = 1))
    }
}
