package com.spendwise.app.data

import java.time.LocalDate

/** Posts recurring transactions that have come due. Used by the app and the daily reminder job. */
object RecurringEngine {
    suspend fun postDue(dao: BudgetDao) {
        val today = LocalDate.now()
        dao.recurringNow().filter { it.active && it.nextDate <= today.toEpochDay() }.forEach { r ->
            val freq = Frequency.of(r.frequency)
            var next = LocalDate.ofEpochDay(r.nextDate)
            val due = mutableListOf<Txn>()
            while (!next.isAfter(today) && due.size < 400) {
                due += Txn(amount = r.amount, isIncome = r.isIncome, category = r.category, note = r.note, date = next.toEpochDay())
                next = freq.next(next, r.anchorDay)
            }
            dao.insertTxns(due)
            dao.upsertRecurring(r.copy(nextDate = next.toEpochDay()))
        }
    }
}
