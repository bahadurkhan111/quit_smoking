package com.spendwise.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.Categories
import com.spendwise.app.data.TxCategory
import com.spendwise.app.data.Txn
import com.spendwise.app.data.expense
import com.spendwise.app.data.inMonth
import com.spendwise.app.data.income
import com.spendwise.app.ui.components.*
import java.time.LocalDate

private enum class TypeFilter(val label: String) { ALL("All"), EXPENSE("Expenses"), INCOME("Income") }

@Composable
fun ActivityScreen(vm: MainViewModel, onEdit: (Txn) -> Unit) {
    val txns by vm.transactions.collectAsState()
    val currency by vm.currency.collectAsState()
    val month by vm.month.collectAsState()

    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf(TypeFilter.ALL) }

    val filtered = remember(txns, month, query, typeFilter) {
        txns.inMonth(month).filter { t ->
            val typeOk = when (typeFilter) {
                TypeFilter.ALL -> true
                TypeFilter.EXPENSE -> !t.isIncome
                TypeFilter.INCOME -> t.isIncome
            }
            val q = query.trim()
            val textOk = q.isEmpty() ||
                t.note.contains(q, ignoreCase = true) ||
                Categories.of(t.category).label.contains(q, ignoreCase = true)
            typeOk && textOk
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.date }.toList() }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenTitle("Activity", subtitle = "All transactions") }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MonthSelector(month, vm::shiftMonth)
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search notes or categories") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Clear") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TypeFilter.entries.forEach { f ->
                    FilterChip(
                        selected = typeFilter == f,
                        onClick = { typeFilter = f },
                        label = { Text(f.label) },
                        shape = RoundedCornerShape(50),
                    )
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                AmountChip("In", Fmt.money(filtered.income(), currency), positive = true)
                AmountChip("Out", Fmt.money(filtered.expense(), currency), positive = false)
            }
        }

        if (grouped.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        Icons.Rounded.SearchOff,
                        "No transactions",
                        if (query.isNotBlank()) "Nothing matches \"$query\"." else "No entries for this month yet.",
                    )
                }
            }
        } else {
            grouped.forEach { (day, list) ->
                item(key = "header-$day") {
                    val dayNet = list.income() - list.expense()
                    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp)) {
                        Text(
                            Fmt.dayHeader(LocalDate.ofEpochDay(day)),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            Fmt.money(dayNet, currency),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item(key = "group-$day") {
                    AppCard(padding = 8.dp) {
                        list.forEach { t -> TransactionRow(t, currency) { onEdit(t) } }
                    }
                }
            }
        }
    }
}
