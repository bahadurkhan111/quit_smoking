package com.spendwise.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.OVERALL
import com.spendwise.app.data.Categories
import com.spendwise.app.data.TxCategory
import com.spendwise.app.data.Txn
import com.spendwise.app.data.expense
import com.spendwise.app.data.inMonth
import com.spendwise.app.data.income
import com.spendwise.app.ui.components.*
import com.spendwise.app.ui.theme.HeroGradient
import java.time.LocalTime

@Composable
fun HomeScreen(
    vm: MainViewModel,
    onEdit: (Txn) -> Unit,
    onSeeAll: () -> Unit,
    onBudgets: () -> Unit,
    onSettings: () -> Unit,
) {
    val txns by vm.transactions.collectAsState()
    val budgets by vm.budgets.collectAsState()
    val currency by vm.currency.collectAsState()
    val month by vm.month.collectAsState()

    val monthTx = remember(txns, month) { txns.inMonth(month) }
    val income = monthTx.income()
    val expense = monthTx.expense()
    val byCategory = remember(monthTx) {
        monthTx.filter { !it.isIncome }
            .groupBy { Categories.of(it.category) }
            .mapValues { e -> e.value.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }
    }
    val overall = budgets.firstOrNull { it.category == OVERALL }

    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ScreenTitle(title = "Overview", subtitle = greeting) {
                FilledTonalIconButton(onClick = onSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MonthSelector(month, vm::shiftMonth)
            }
        }
        item { BalanceCard(income, expense, currency) }

        if (overall != null) {
            item {
                val ratio = if (overall.monthlyLimit > 0) expense / overall.monthlyLimit else 0.0
                AppCard(onClick = onBudgets) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Monthly budget", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(
                            "${(ratio * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = budgetColor(ratio, MaterialTheme.colorScheme.primary),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    ProgressBar(ratio.toFloat(), budgetColor(ratio, MaterialTheme.colorScheme.primary), height = 10.dp)
                    Spacer(Modifier.height(10.dp))
                    val left = overall.monthlyLimit - expense
                    Text(
                        if (left >= 0) "${Fmt.money(left, currency)} left of ${Fmt.money(overall.monthlyLimit, currency)}"
                        else "Over budget by ${Fmt.money(-left, currency)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            AppCard {
                Text("Where your money went", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))
                if (byCategory.isEmpty()) {
                    EmptyState(Icons.Rounded.PieChart, "No spending yet", "Expenses you add this month will show up here.")
                } else {
                    val top = byCategory.take(5)
                    val rest = byCategory.drop(5).sumOf { it.second }
                    val slices = top.map { it.second to it.first.color } +
                        (if (rest > 0) listOf(rest to Color(0xFF94A3B8)) else emptyList())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonutChart(slices, Modifier.size(132.dp), thickness = 16.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Fmt.compact(expense, currency), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            top.forEach { (cat, amt) ->
                                LegendRow(cat.color, cat.label, Fmt.compact(amt, currency), "${(amt / expense * 100).toInt()}%")
                            }
                            if (rest > 0) {
                                LegendRow(Color(0xFF94A3B8), "Others", Fmt.compact(rest, currency), "${(rest / expense * 100).toInt()}%")
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader("Recent activity", action = if (monthTx.isNotEmpty()) "See all" else null, onAction = onSeeAll) }

        if (monthTx.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        Icons.Rounded.ReceiptLong,
                        "Nothing here yet",
                        "Tap + to add your first income or expense. You can also load demo data from Settings.",
                    )
                }
            }
        } else {
            item {
                AppCard(padding = 8.dp) {
                    monthTx.take(6).forEach { t -> TransactionRow(t, currency) { onEdit(t) } }
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(income: Double, expense: Double, currency: String) {
    val net = income - expense
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(HeroGradient)
            .padding(24.dp),
    ) {
        Column {
            Text("Net balance this month", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
            Spacer(Modifier.height(6.dp))
            Text(Fmt.money(net, currency), style = MaterialTheme.typography.displaySmall, color = Color.White)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HeroStat("Income", Fmt.money(income, currency), Icons.Rounded.ArrowDownward, Modifier.weight(1f))
                HeroStat("Expenses", Fmt.money(expense, currency), Icons.Rounded.ArrowUpward, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, icon: ImageVector, modifier: Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            Text(value, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
        }
    }
}
