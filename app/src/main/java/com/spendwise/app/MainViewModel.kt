package com.spendwise.app

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spendwise.app.data.AppDatabase
import com.spendwise.app.data.Budget
import com.spendwise.app.data.Goal
import com.spendwise.app.data.OVERALL
import com.spendwise.app.data.Categories
import com.spendwise.app.data.CustomCategory
import com.spendwise.app.data.Frequency
import com.spendwise.app.data.Recurring
import com.spendwise.app.data.TxCategory
import com.spendwise.app.data.Txn
import com.spendwise.app.widget.BalanceWidget
import com.spendwise.app.data.Backup
import com.spendwise.app.data.BackupContents
import com.spendwise.app.data.Rates
import com.spendwise.app.premium.PremiumManager
import com.spendwise.app.report.PdfReport
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

const val PREF_APP_LOCK = "app_lock"

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val dao = db.dao()
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    val transactions: StateFlow<List<Txn>> =
        dao.transactions().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val budgets: StateFlow<List<Budget>> =
        dao.budgets().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val goals: StateFlow<List<Goal>> =
        dao.goals().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recurring: StateFlow<List<Recurring>> =
        dao.recurring().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val debts: StateFlow<List<com.spendwise.app.data.Debt>> =
        dao.debts().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val committees: StateFlow<List<com.spendwise.app.data.Committee>> =
        dao.committees().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val reminders = MutableStateFlow(prefs.getBoolean(com.spendwise.app.reminders.PREF_REMINDERS, true))

    val currency = MutableStateFlow(prefs.getString("currency", "PKR") ?: "PKR")
    val themeMode = MutableStateFlow(prefs.getString("theme", "system") ?: "system")
    val appLock = MutableStateFlow(prefs.getBoolean(PREF_APP_LOCK, false))
    val month = MutableStateFlow(YearMonth.now())
    val lastBackup = MutableStateFlow(prefs.getLong("last_backup", 0L))

    init {
        PremiumManager.start(app)
        com.spendwise.app.auth.AuthManager.start(app)
        if (reminders.value) com.spendwise.app.reminders.Reminders.schedule(app)
        viewModelScope.launch { dao.customCategories().collect { Categories.setCustom(it) } }
        viewModelScope.launch { postDueRecurring() }
        // Keep the home screen widget in step with the data.
        viewModelScope.launch { dao.transactions().collect { BalanceWidget.refresh(getApplication<Application>()) } }
    }

    fun setCurrency(code: String) {
        currency.value = code
        prefs.edit().putString("currency", code).apply()
        BalanceWidget.refresh(getApplication<Application>())
    }

    fun setAppLock(enabled: Boolean) {
        appLock.value = enabled
        prefs.edit().putBoolean(PREF_APP_LOCK, enabled).apply()
    }

    fun setTheme(mode: String) {
        themeMode.value = mode
        prefs.edit().putString("theme", mode).apply()
    }

    fun shiftMonth(by: Long) {
        month.value = month.value.plusMonths(by)
    }

    fun saveTxn(txn: Txn) = viewModelScope.launch { dao.upsertTxn(txn); hyphae() }

    /** Sends recent spending to Hyphae, when the user turned that on. */
    fun hyphae(onDone: (Int) -> Unit = {}) = viewModelScope.launch { onDone(com.spendwise.app.link.SpendwiseHub.sync(getApplication())) }

    /** Saves a new transaction and sets it to repeat from its date onwards. */
    fun saveRepeatingTxn(txn: Txn, frequency: Frequency) = viewModelScope.launch {
        dao.upsertTxn(txn)
        val start = LocalDate.ofEpochDay(txn.date)
        dao.upsertRecurring(
            Recurring(
                amount = txn.amount, isIncome = txn.isIncome, category = txn.category, note = txn.note,
                frequency = frequency.name,
                nextDate = frequency.next(start, start.dayOfMonth).toEpochDay(),
                anchorDay = start.dayOfMonth, active = true,
            ),
        )
        postDueRecurring()
    }

    fun setRecurringActive(item: Recurring, active: Boolean) = viewModelScope.launch {
        dao.upsertRecurring(item.copy(active = active))
        if (active) postDueRecurring()
    }

    fun deleteRecurring(item: Recurring) = viewModelScope.launch { dao.deleteRecurring(item) }

    /** Posts every recurring transaction that has come due, catching up on missed ones. */
    private suspend fun postDueRecurring() = com.spendwise.app.data.RecurringEngine.postDue(dao)

    // ---- debts ----

    fun saveDebt(debt: com.spendwise.app.data.Debt) = viewModelScope.launch { dao.upsertDebt(debt) }
    fun deleteDebt(debt: com.spendwise.app.data.Debt) = viewModelScope.launch { dao.deleteDebt(debt) }

    /** Records a repayment; settles the debt automatically once fully repaid. */
    fun repayDebt(debt: com.spendwise.app.data.Debt, amount: Double) = viewModelScope.launch {
        val repaid = (debt.repaid + amount).coerceAtMost(debt.amount)
        dao.upsertDebt(debt.copy(repaid = repaid, settled = repaid >= debt.amount - 0.005))
    }

    // ---- committees ----

    fun saveCommittee(c: com.spendwise.app.data.Committee) = viewModelScope.launch { dao.upsertCommittee(c) }
    fun deleteCommittee(c: com.spendwise.app.data.Committee) = viewModelScope.launch { dao.deleteCommittee(c) }

    /** Marks this month's committee payment, optionally adding it as an expense. */
    fun payCommittee(c: com.spendwise.app.data.Committee, addTransaction: Boolean) = viewModelScope.launch {
        dao.upsertCommittee(c.copy(paidCount = (c.paidCount + 1).coerceAtMost(c.members), lastPaid = YearMonth.now().toString()))
        if (addTransaction) {
            dao.upsertTxn(
                Txn(amount = c.monthly, isIncome = false, category = TxCategory.COMMITTEE.name, note = c.name, date = LocalDate.now().toEpochDay()),
            )
        }
    }

    /** Marks the committee pot as received, optionally adding it as income. */
    fun receiveCommittee(c: com.spendwise.app.data.Committee, addTransaction: Boolean) = viewModelScope.launch {
        dao.upsertCommittee(c.copy(payoutReceived = true))
        if (addTransaction) {
            dao.upsertTxn(
                Txn(amount = c.monthly * c.members, isIncome = true, category = TxCategory.COMMITTEE_IN.name, note = "${c.name} payout", date = LocalDate.now().toEpochDay()),
            )
        }
    }

    // ---- reminders ----

    fun setReminders(enabled: Boolean) {
        reminders.value = enabled
        prefs.edit().putBoolean(com.spendwise.app.reminders.PREF_REMINDERS, enabled).apply()
        val app = getApplication<Application>()
        if (enabled) com.spendwise.app.reminders.Reminders.schedule(app) else com.spendwise.app.reminders.Reminders.cancel(app)
    }

    /** Creates a custom category and hands back its key once saved. */
    fun addCategory(category: CustomCategory, onSaved: (String) -> Unit = {}) = viewModelScope.launch {
        val id = dao.insertCategory(category)
        onSaved("C$id")
    }

    fun updateCategory(category: CustomCategory) = viewModelScope.launch { dao.upsertCategory(category) }
    fun deleteCategory(category: CustomCategory) = viewModelScope.launch { dao.deleteCategory(category) }
    fun deleteTxn(txn: Txn) = viewModelScope.launch { dao.deleteTxn(txn); hyphae() }

    fun saveBudget(category: String, limit: Double) =
        viewModelScope.launch { dao.upsertBudget(Budget(category, limit)) }

    fun deleteBudget(category: String) = viewModelScope.launch { dao.deleteBudget(category) }

    fun saveGoal(goal: Goal) = viewModelScope.launch { dao.upsertGoal(goal) }
    fun deleteGoal(goal: Goal) = viewModelScope.launch { dao.deleteGoal(goal) }

    fun clearAll() = viewModelScope.launch {
        dao.clearTxns()
        dao.clearBudgets()
        dao.clearGoals()
        dao.clearRecurring()
        dao.clearCategories()
        dao.clearDebts()
        dao.clearCommittees()
    }

    /** Writes a backup to a file the user picked (Google Drive, Downloads, ...). */
    suspend fun writeBackup(uri: Uri, password: String?): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val json = Backup.export(db, currency.value, password)
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use {
                it.write(json.toByteArray(Charsets.UTF_8))
            }
            val now = System.currentTimeMillis()
            prefs.edit().putLong("last_backup", now).apply()
            lastBackup.value = now
        }.isSuccess
    }

    suspend fun restoreBackup(contents: BackupContents) {
        withContext(Dispatchers.IO) { Backup.restore(db, contents) }
        setCurrency(contents.currency)
        postDueRecurring()
    }

    /** Builds the PDF report for the selected month. */
    suspend fun buildPdf(): File = withContext(Dispatchers.Default) {
        PdfReport.build(getApplication<Application>(), month.value, transactions.value, budgets.value, currency.value)
    }

    /** Value of one unit of [from] in the main currency, or null when offline with no cached rate. */
    suspend fun rateToMain(from: String): Double? = Rates.rate(getApplication<Application>(), from, currency.value)

    /** Writes every transaction to a CSV in the cache folder and returns the file. */
    fun exportCsv(): File {
        val file = File(getApplication<Application>().cacheDir, "spendwise-transactions.csv")
        val rows = buildString {
            appendLine("Date,Type,Category,Amount,Currency,Original amount,Original currency,Note")
            transactions.value.forEach { t ->
                val note = t.note.replace("\"", "\"\"")
                appendLine(
                    "${LocalDate.ofEpochDay(t.date)},${if (t.isIncome) "Income" else "Expense"}," +
                        "${Categories.of(t.category).label},${t.amount},${currency.value}," +
                        "${if (t.origCurrency.isNotEmpty()) t.origAmount.toString() else ""},${t.origCurrency},\"$note\"",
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
        hyphae()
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
