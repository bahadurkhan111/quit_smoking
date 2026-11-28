package com.spendwise.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.spendwise.app.ACTION_ADD
import com.spendwise.app.MainActivity
import com.spendwise.app.R
import com.spendwise.app.data.AppDatabase
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.expense
import com.spendwise.app.data.income
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.YearMonth

/** Home screen widget: this month's balance, income, spending and a quick add button. */
class BalanceWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                render(context, manager, ids)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Redraws every placed widget. Safe to call often; does nothing if none are placed. */
        fun refresh(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, BalanceWidget::class.java))
            if (ids.isEmpty()) return
            scope.launch { runCatching { render(app, manager, ids) } }
        }

        private suspend fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val month = YearMonth.now()
            val list = AppDatabase.get(context).dao()
                .between(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
            val currency = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .getString("currency", "PKR") ?: "PKR"
            val income = list.income()
            val expense = list.expense()

            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                flags,
            )
            val add = PendingIntent.getActivity(
                context, 1,
                Intent(context, MainActivity::class.java).setAction(ACTION_ADD)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                flags,
            )

            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.widget_balance).apply {
                    setTextViewText(R.id.w_month, month.format(Fmt.monthYear))
                    setTextViewText(R.id.w_balance, Fmt.money(income - expense, currency))
                    setTextViewText(R.id.w_income, "↓ " + Fmt.compact(income, currency))
                    setTextViewText(R.id.w_expense, "↑ " + Fmt.compact(expense, currency))
                    setOnClickPendingIntent(R.id.w_root, open)
                    setOnClickPendingIntent(R.id.w_add, add)
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
