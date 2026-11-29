package com.spendwise.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** A single income or expense entry. [date] is stored as an epoch day. */
@Entity(tableName = "transactions")
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val isIncome: Boolean,
    val category: String,
    val note: String,
    val date: Long,
    /** Currency the money was actually in, if different from the main one. Empty means the main currency. */
    val origCurrency: String = "",
    /** Amount in [origCurrency]. [amount] always holds the value converted to the main currency. */
    val origAmount: Double = 0.0,
)

/** Monthly spending limit. [category] is a category key, or OVERALL for the total budget. */
@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey val category: String,
    val monthlyLimit: Double,
)

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val target: Double,
    val saved: Double,
    val colorIndex: Int,
)

/**
 * A transaction that repeats. [nextDate] (epoch day) is the next one still to be posted.
 * [anchorDay] keeps monthly and yearly items on the same day of the month.
 */
@Entity(tableName = "recurring")
data class Recurring(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val isIncome: Boolean,
    val category: String,
    val note: String,
    val frequency: String,
    val nextDate: Long,
    val anchorDay: Int,
    val active: Boolean,
)

/** A category the user made. Its key in transactions is "C" + id. */
@Entity(tableName = "custom_categories")
data class CustomCategory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isIncome: Boolean,
    val icon: String,
    val color: Long,
)

/** Money lent to or borrowed from someone. [lent] true means they owe you. */
@Entity(tableName = "debts")
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val person: String,
    val amount: Double,
    val repaid: Double,
    val lent: Boolean,
    val note: String,
    /** Epoch day, or 0 for no due date. */
    val dueDate: Long,
    val createdAt: Long,
    val settled: Boolean,
)

/** A rotating savings committee (BC): everyone pays monthly, one member takes the pot each month. */
@Entity(tableName = "committees")
data class Committee(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val monthly: Double,
    val members: Int,
    /** First month of the committee, as "yyyy-MM". */
    val startMonth: String,
    /** Which month (1 = first) the pot is yours. */
    val myTurn: Int,
    /** Day of the month payments are due. */
    val payDay: Int,
    val paidCount: Int,
    /** Last month a payment was marked, as "yyyy-MM", or empty. */
    val lastPaid: String,
    val payoutReceived: Boolean,
)

@Dao
interface BudgetDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun transactions(): Flow<List<Txn>>

    @Query("SELECT * FROM transactions WHERE date BETWEEN :from AND :to")
    suspend fun between(from: Long, to: Long): List<Txn>

    @Upsert
    suspend fun upsertTxn(txn: Txn)

    @Insert
    suspend fun insertTxns(list: List<Txn>)

    @Delete
    suspend fun deleteTxn(txn: Txn)

    @Query("SELECT * FROM budgets")
    fun budgets(): Flow<List<Budget>>

    @Upsert
    suspend fun upsertBudget(budget: Budget)

    @Query("DELETE FROM budgets WHERE category = :category")
    suspend fun deleteBudget(category: String)

    @Query("SELECT * FROM goals ORDER BY id")
    fun goals(): Flow<List<Goal>>

    @Upsert
    suspend fun upsertGoal(goal: Goal)

    @Delete
    suspend fun deleteGoal(goal: Goal)

    @Query("SELECT * FROM recurring ORDER BY nextDate")
    fun recurring(): Flow<List<Recurring>>

    @Query("SELECT * FROM recurring")
    suspend fun recurringNow(): List<Recurring>

    @Upsert
    suspend fun upsertRecurring(item: Recurring)

    @Delete
    suspend fun deleteRecurring(item: Recurring)

    @Query("SELECT * FROM custom_categories ORDER BY name")
    fun customCategories(): Flow<List<CustomCategory>>

    @Insert
    suspend fun insertCategory(category: CustomCategory): Long

    @Upsert
    suspend fun upsertCategory(category: CustomCategory)

    @Delete
    suspend fun deleteCategory(category: CustomCategory)

    @Query("SELECT * FROM transactions")
    suspend fun allTxns(): List<Txn>

    @Query("SELECT * FROM budgets")
    suspend fun allBudgets(): List<Budget>

    @Query("SELECT * FROM goals")
    suspend fun allGoals(): List<Goal>

    @Query("SELECT * FROM custom_categories")
    suspend fun allCategories(): List<CustomCategory>

    @Upsert
    suspend fun upsertTxns(list: List<Txn>)

    @Upsert
    suspend fun upsertBudgets(list: List<Budget>)

    @Upsert
    suspend fun upsertGoals(list: List<Goal>)

    @Upsert
    suspend fun upsertRecurringList(list: List<Recurring>)

    @Upsert
    suspend fun upsertCategories(list: List<CustomCategory>)

    @Query("SELECT * FROM debts ORDER BY settled, CASE WHEN dueDate = 0 THEN 1 ELSE 0 END, dueDate, id DESC")
    fun debts(): Flow<List<Debt>>

    @Query("SELECT * FROM debts")
    suspend fun allDebts(): List<Debt>

    @Upsert
    suspend fun upsertDebt(debt: Debt)

    @Upsert
    suspend fun upsertDebts(list: List<Debt>)

    @Delete
    suspend fun deleteDebt(debt: Debt)

    @Query("SELECT * FROM committees ORDER BY id")
    fun committees(): Flow<List<Committee>>

    @Query("SELECT * FROM committees")
    suspend fun allCommittees(): List<Committee>

    @Upsert
    suspend fun upsertCommittee(c: Committee)

    @Upsert
    suspend fun upsertCommittees(list: List<Committee>)

    @Delete
    suspend fun deleteCommittee(c: Committee)

    @Query("DELETE FROM debts")
    suspend fun clearDebts()

    @Query("DELETE FROM committees")
    suspend fun clearCommittees()

    @Query("DELETE FROM transactions")
    suspend fun clearTxns()

    @Query("DELETE FROM budgets")
    suspend fun clearBudgets()

    @Query("DELETE FROM goals")
    suspend fun clearGoals()

    @Query("DELETE FROM recurring")
    suspend fun clearRecurring()

    @Query("DELETE FROM custom_categories")
    suspend fun clearCategories()
}

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `recurring` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`amount` REAL NOT NULL, `isIncome` INTEGER NOT NULL, " +
                "`category` TEXT NOT NULL, `note` TEXT NOT NULL, " +
                "`frequency` TEXT NOT NULL, `nextDate` INTEGER NOT NULL, " +
                "`anchorDay` INTEGER NOT NULL, `active` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `custom_categories` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `isIncome` INTEGER NOT NULL, " +
                "`icon` TEXT NOT NULL, `color` INTEGER NOT NULL)",
        )
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `origCurrency` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `origAmount` REAL NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `debts` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `person` TEXT NOT NULL, " +
                "`amount` REAL NOT NULL, `repaid` REAL NOT NULL, `lent` INTEGER NOT NULL, " +
                "`note` TEXT NOT NULL, `dueDate` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "`settled` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `committees` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                "`monthly` REAL NOT NULL, `members` INTEGER NOT NULL, `startMonth` TEXT NOT NULL, " +
                "`myTurn` INTEGER NOT NULL, `payDay` INTEGER NOT NULL, `paidCount` INTEGER NOT NULL, " +
                "`lastPaid` TEXT NOT NULL, `payoutReceived` INTEGER NOT NULL)",
        )
    }
}

@Database(
    entities = [Txn::class, Budget::class, Goal::class, Recurring::class, CustomCategory::class, Debt::class, Committee::class],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): BudgetDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "spendwise.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { instance = it }
            }
    }
}
