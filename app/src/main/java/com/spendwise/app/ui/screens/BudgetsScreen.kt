package com.spendwise.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.OVERALL
import com.spendwise.app.data.TxCategory
import com.spendwise.app.data.expense
import com.spendwise.app.data.inMonth
import com.spendwise.app.ui.components.*
import com.spendwise.app.ui.theme.ExpenseRed

private sealed interface BudgetEdit {
    data object NewCategory : BudgetEdit
    data object Overall : BudgetEdit
    data class Existing(val category: TxCategory, val limit: Double) : BudgetEdit
}

@Composable
fun BudgetsScreen(vm: MainViewModel) {
    val txns by vm.transactions.collectAsState()
    val budgets by vm.budgets.collectAsState()
    val currency by vm.currency.collectAsState()
    val month by vm.month.collectAsState()

    val monthTx = remember(txns, month) { txns.inMonth(month) }
    val totalSpent = monthTx.expense()
    val spentBy = remember(monthTx) {
        monthTx.filter { !it.isIncome }.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.amount } }
    }
    val overall = budgets.firstOrNull { it.category == OVERALL }
    val catBudgets = budgets.filter { it.category != OVERALL }
        .map { TxCategory.of(it.category) to it.monthlyLimit }
        .sortedByDescending { (c, l) -> (spentBy[c.name] ?: 0.0) / l }

    var editing by remember { mutableStateOf<BudgetEdit?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenTitle("Budgets", subtitle = "Spend with a plan") }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MonthSelector(month, vm::shiftMonth)
            }
        }

        item {
            if (overall == null) {
                AppCard {
                    EmptyState(
                        Icons.Rounded.AccountBalanceWallet,
                        "Set a monthly budget",
                        "Pick a total you want to stay under each month and track it at a glance.",
                    )
                    Button(
                        onClick = { editing = BudgetEdit.Overall },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Set budget") }
                }
            } else {
                val ratio = if (overall.monthlyLimit > 0) totalSpent / overall.monthlyLimit else 0.0
                val color = budgetColor(ratio, MaterialTheme.colorScheme.primary)
                AppCard(onClick = { editing = BudgetEdit.Overall }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Total budget", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Fmt.money(overall.monthlyLimit, currency), style = MaterialTheme.typography.headlineSmall)
                        }
                        DonutChart(
                            listOf(minOf(ratio, 1.0) to color, (1.0 - minOf(ratio, 1.0)) to androidx.compose.ui.graphics.Color.Transparent),
                            Modifier.size(72.dp),
                            thickness = 8.dp,
                        ) {
                            Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = color)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ProgressBar(ratio.toFloat(), color, height = 10.dp)
                    Spacer(Modifier.height(10.dp))
                    Row {
                        Text("Spent ${Fmt.money(totalSpent, currency)}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        val left = overall.monthlyLimit - totalSpent
                        Text(
                            if (left >= 0) "${Fmt.money(left, currency)} left" else "${Fmt.money(-left, currency)} over",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (left >= 0) MaterialTheme.colorScheme.onSurface else ExpenseRed,
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                "Category budgets",
                action = if (catBudgets.size < TxCategory.expenseCats.size) "Add" else null,
                onAction = { editing = BudgetEdit.NewCategory },
            )
        }

        if (catBudgets.isEmpty()) {
            item {
                AppCard {
                    EmptyState(Icons.Rounded.Tune, "No category limits", "Add limits for food, shopping or anything you want to keep in check.")
                    OutlinedButton(
                        onClick = { editing = BudgetEdit.NewCategory },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add category budget")
                    }
                }
            }
        } else {
            items(catBudgets, key = { it.first.name }) { (cat, limit) ->
                val spent = spentBy[cat.name] ?: 0.0
                val ratio = if (limit > 0) spent / limit else 0.0
                val color = budgetColor(ratio, cat.color)
                AppCard(onClick = { editing = BudgetEdit.Existing(cat, limit) }, padding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(cat.icon, cat.color, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(cat.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${Fmt.money(spent, currency)} of ${Fmt.money(limit, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = color)
                    }
                    Spacer(Modifier.height(12.dp))
                    ProgressBar(ratio.toFloat(), color)
                    if (ratio >= 1.0) {
                        Spacer(Modifier.height(8.dp))
                        Text("Over by ${Fmt.money(spent - limit, currency)}", style = MaterialTheme.typography.labelMedium, color = ExpenseRed)
                    }
                }
            }
        }
    }

    when (val e = editing) {
        null -> Unit
        BudgetEdit.Overall -> BudgetDialog(
            title = "Monthly budget",
            choices = null,
            initialCategory = null,
            initialAmount = overall?.monthlyLimit,
            symbol = Fmt.symbol(currency),
            onDelete = if (overall != null) ({ vm.deleteBudget(OVERALL); editing = null }) else null,
            onDismiss = { editing = null },
            onSave = { _, amt -> vm.saveBudget(OVERALL, amt); editing = null },
        )
        BudgetEdit.NewCategory -> {
            val used = catBudgets.map { it.first }.toSet()
            BudgetDialog(
                title = "New category budget",
                choices = TxCategory.expenseCats.filter { it !in used },
                initialCategory = null,
                initialAmount = null,
                symbol = Fmt.symbol(currency),
                onDelete = null,
                onDismiss = { editing = null },
                onSave = { c, amt -> c?.let { vm.saveBudget(it.name, amt) }; editing = null },
            )
        }
        is BudgetEdit.Existing -> BudgetDialog(
            title = "${e.category.label} budget",
            choices = null,
            initialCategory = e.category,
            initialAmount = e.limit,
            symbol = Fmt.symbol(currency),
            onDelete = { vm.deleteBudget(e.category.name); editing = null },
            onDismiss = { editing = null },
            onSave = { _, amt -> vm.saveBudget(e.category.name, amt); editing = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetDialog(
    title: String,
    choices: List<TxCategory>?,
    initialCategory: TxCategory?,
    initialAmount: Double?,
    symbol: String,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    onSave: (TxCategory?, Double) -> Unit,
) {
    var category by remember { mutableStateOf(initialCategory ?: choices?.firstOrNull()) }
    var amount by remember { mutableStateOf(initialAmount?.let { Fmt.plain(it) } ?: "") }
    val valid = (amount.toDoubleOrNull() ?: 0.0) > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (!choices.isNullOrEmpty()) {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        choices.forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(c.label) },
                                leadingIcon = { Icon(c.icon, null, Modifier.size(18.dp), tint = c.color) },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d{0,10}(\\.\\d{0,2})?$"))) amount = v },
                    label = { Text("Monthly limit") },
                    prefix = { Text(symbol) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onSave(category, amount.toDouble()) }) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Remove", color = ExpenseRed) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
