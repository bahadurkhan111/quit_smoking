package com.spendwise.app.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.spendwise.app.MainActivity
import com.spendwise.app.R
import com.spendwise.app.data.AppDatabase
import com.spendwise.app.data.Categories
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.RecurringEngine
import com.spendwise.app.data.finished
import com.spendwise.app.data.monthNumber
import com.spendwise.app.data.paidThisMonth
import com.spendwise.app.data.payoutMonth
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.concurrent.TimeUnit

const val PREF_REMINDERS = "reminders_enabled"
private const val CHANNEL = "reminders"
private const val WORK = "daily_reminders"

object Reminders {
    fun enabled(context: Context) =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean(PREF_REMINDERS, true)

    /** Runs the reminder check once a day around 9 AM. */
    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(9, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMinutes()
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    internal fun notify(context: Context, id: Int, title: String, body: String) {
        if (!canNotify(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Bills, debts and committee payments that are due"
                },
            )
        }
        val open = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF4F46E5.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, n) }
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val dao = AppDatabase.get(ctx).dao()
        runCatching { RecurringEngine.postDue(dao) }
        if (!Reminders.enabled(ctx)) return Result.success()

        Categories.setCustom(dao.allCategories())
        val currency = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("currency", "PKR") ?: "PKR"
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)

        // Bills and other recurring expenses due today or tomorrow.
        dao.recurringNow().filter { it.active && !it.isIncome }.forEach { r ->
            val due = LocalDate.ofEpochDay(r.nextDate)
            if (due == tomorrow) {
                val what = r.note.ifBlank { Categories.of(r.category).label }
                Reminders.notify(ctx, (1000 + r.id).toInt(), "$what is due tomorrow", "${Fmt.money(r.amount, currency)} will be added on ${due.format(Fmt.dayMonth)}.")
            }
        }

        // Debts due today, tomorrow, or overdue (overdue ones remind on Mondays to avoid nagging).
        dao.allDebts().filter { !it.settled && it.dueDate > 0 }.forEach { d ->
            val due = LocalDate.ofEpochDay(d.dueDate)
            val left = Fmt.money(d.amount - d.repaid, currency)
            val (title, body) = when {
                due == today -> (if (d.lent) "${d.person} owes you $left today" else "You owe ${d.person} $left today") to
                    (if (d.lent) "It's due today. A gentle reminder might help." else "It's due today.")
                due == tomorrow -> (if (d.lent) "${d.person}'s payment is due tomorrow" else "Payment to ${d.person} due tomorrow") to "$left left to settle."
                due.isBefore(today) && today.dayOfWeek.value == 1 -> (if (d.lent) "${d.person} is overdue" else "Overdue: ${d.person}") to
                    "$left was due on ${due.format(Fmt.dayMonth)}."
                else -> null to null
            }
            if (title != null && body != null) Reminders.notify(ctx, (2000 + d.id).toInt(), title, body)
        }

        // Committee payment days and payout month.
        val month = YearMonth.now()
        dao.allCommittees().filter { !it.finished() }.forEach { c ->
            val n = c.monthNumber(month)
            if (n < 1 || n > c.members) return@forEach
            val payDay = c.payDay.coerceIn(1, month.lengthOfMonth())
            if (!c.paidThisMonth() && (today.dayOfMonth == payDay || today.dayOfMonth == payDay - 1)) {
                val whenText = if (today.dayOfMonth == payDay) "today" else "tomorrow"
                Reminders.notify(ctx, (3000 + c.id).toInt(), "${c.name}: payment due $whenText", "Month $n of ${c.members} · ${Fmt.money(c.monthly, currency)}")
            }
            if (c.payoutMonth() == month && !c.payoutReceived && today.dayOfMonth == payDay) {
                Reminders.notify(ctx, (4000 + c.id).toInt(), "Your ${c.name} payout is this month", "You should receive ${Fmt.money(c.monthly * c.members, currency)}.")
            }
        }
        return Result.success()
    }
}
