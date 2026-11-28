package com.spendwise.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.PictureAsPdf
import kotlinx.coroutines.launch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.Categories
import com.spendwise.app.data.TxCategory
import com.spendwise.app.data.expense
import com.spendwise.app.data.inMonth
import com.spendwise.app.data.income
import com.spendwise.app.ui.components.*
import com.spendwise.app.ui.theme.ExpenseRed
import com.spendwise.app.ui.theme.IncomeGreen
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

private data class MonthStat(val month: YearMonth, val income: Double, val expense: Double)

@Composable
fun InsightsScreen(vm: MainViewModel, onUpgrade: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val premium = rememberPremium()
    var makingPdf by remember { mutableStateOf(false) }
    val txns by vm.transactions.collectAsState()
    val currency by vm.currency.collectAsState()
    val month by vm.month.collectAsState()

    val stats = remember(txns, month) {
        (5 downTo 0).map { back ->
            val ym = month.minusMonths(back.toLong())
            val list = txns.inMonth(ym)
            MonthStat(ym, list.income(), list.expense())
        }
    }
    val current = stats.last()
    val previous = stats[stats.size - 2]
    val monthTx = remember(txns, month) { txns.inMonth(month) }

    val daysCounted = if (month == YearMonth.now()) LocalDate.now().dayOfMonth else month.lengthOfMonth()
    val avgDaily = current.expense / daysCounted
    val savingsRate = if (current.income > 0) (current.income - current.expense) / current.income else 0.0
    val change = if (previous.expense > 0) (current.expense - previous.expense) / previous.expense else 0.0

    val topCats = remember(monthTx) {
        monthTx.filter { !it.isIncome }
            .groupBy { Categories.of(it.category) }
            .mapValues { e -> e.value.sumOf { it.amount } }
            .toList().sortedByDescending { it.second }
    }
    val biggest = monthTx.filter { !it.isIncome }.maxByOrNull { it.amount }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenTitle("Insights", subtitle = "Understand your habits") {
                FilledTonalButton(
                    onClick = {
                        if (!premium) {
                            onUpgrade()
                        } else if (!makingPdf) {
                            makingPdf = true
                            scope.launch {
                                val file = runCatching { vm.buildPdf() }.getOrNull()
                                makingPdf = false
                                if (file == null) {
                                    android.widget.Toast.makeText(context, "Couldn't create the report", android.widget.Toast.LENGTH_LONG).show()
                                } else {
                                    val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(android.content.Intent.createChooser(send, "Share report"))
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (makingPdf) "Making…" else "PDF")
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MonthSelector(month, vm::shiftMonth)
            }
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Last 6 months", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    AmountChip("In", "", positive = true)
                    Spacer(Modifier.width(12.dp))
                    AmountChip("Out", "", positive = false)
                }
                Spacer(Modifier.height(20.dp))
                IncomeExpenseBars(stats, month)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Avg. daily spend", Fmt.compact(avgDaily, currency), Icons.Rounded.CalendarToday, Color(0xFF3B82F6), Modifier.weight(1f))
                    StatTile(
                        "Savings rate",
                        if (current.income > 0) "${(savingsRate * 100).toInt()}%" else "--",
                        Icons.Rounded.Savings,
                        if (savingsRate >= 0) IncomeGreen else ExpenseRed,
                        Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(
                        "vs last month",
                        if (previous.expense > 0) "${if (change >= 0) "+" else "-"}${(abs(change) * 100).toInt()}%" else "--",
                        Icons.Rounded.CompareArrows,
                        if (change <= 0) IncomeGreen else ExpenseRed,
                        Modifier.weight(1f),
                    )
                    StatTile("Transactions", monthTx.size.toString(), Icons.Rounded.Receipt, Color(0xFFA855F7), Modifier.weight(1f))
                }
            }
        }

        item {
            AppCard {
                Text("Top categories", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                if (topCats.isEmpty()) {
                    EmptyState(Icons.Rounded.Insights, "No data for this month", "Add some expenses to see where your money goes.")
                } else {
                    val max = topCats.first().second
                    topCats.take(6).forEach { (cat, amt) ->
                        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(cat.icon, cat.color, size = 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row {
                                    Text(cat.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text(Fmt.money(amt, currency), style = MaterialTheme.typography.labelLarge)
                                }
                                Spacer(Modifier.height(6.dp))
                                ProgressBar((amt / max).toFloat(), cat.color, height = 6.dp)
                            }
                        }
                    }
                }
            }
        }

        if (biggest != null) {
            item {
                val cat = Categories.of(biggest.category)
                AppCard {
                    Text("Biggest expense", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(cat.icon, cat.color)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(biggest.note.ifBlank { cat.label }, style = MaterialTheme.typography.titleSmall)
                            Text(
                                LocalDate.ofEpochDay(biggest.date).format(Fmt.dateLong),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(Fmt.money(biggest.amount, currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomeExpenseBars(stats: List<MonthStat>, selected: YearMonth) {
    val max = stats.maxOf { maxOf(it.income, it.expense) }.takeIf { it > 0 } ?: 1.0
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        stats.forEach { s ->
            val isSelected = s.month == selected
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    Modifier.height(140.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Bar((s.income / max).toFloat(), IncomeGreen, isSelected)
                    Bar((s.expense / max).toFloat(), ExpenseRed, isSelected)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    s.month.format(Fmt.shortMonth),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float, color: Color, highlighted: Boolean) {
    val h by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "bar",
    )
    Box(
        Modifier
            .width(11.dp)
            .fillMaxHeight(h.coerceAtLeast(0.03f))
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlighted) color else color.copy(alpha = 0.45f)),
    )
}
