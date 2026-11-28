package com.spendwise.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Cat
import com.spendwise.app.data.Categories
import com.spendwise.app.data.CategoryColors
import com.spendwise.app.data.CategoryIcons
import com.spendwise.app.data.CustomCategory
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.Frequency
import com.spendwise.app.data.toStoredLong
import com.spendwise.app.ui.components.AppCard
import com.spendwise.app.ui.components.EmptyState
import com.spendwise.app.ui.components.IconBadge
import com.spendwise.app.ui.theme.ExpenseRed
import com.spendwise.app.ui.theme.IncomeGreen
import java.time.LocalDate

@Composable
private fun BackHeader(title: String, onBack: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back") }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        trailing()
    }
}

// ---------------- Categories ----------------

@Composable
fun CategoriesScreen(vm: MainViewModel, onBack: () -> Unit) {
    var editing by remember { mutableStateOf<Cat?>(null) }
    var creating by remember { mutableStateOf(false) }
    val custom = Categories.custom

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BackHeader("Categories", onBack) {
                FilledIconButton(onClick = { creating = true }) { Icon(Icons.Rounded.Add, "New category") }
            }
        }
        item { Text("Your categories", style = MaterialTheme.typography.titleMedium) }
        if (custom.isEmpty()) {
            item {
                AppCard {
                    EmptyState(Icons.Rounded.Category, "No custom categories", "Make your own, like Committee, Pets or Kids, with any icon and colour.")
                    Button(onClick = { creating = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("Create category")
                    }
                }
            }
        } else {
            item {
                AppCard(padding = 8.dp) {
                    custom.forEach { c -> CategoryRow(c, onClick = { editing = c }) }
                }
            }
        }
        item { Text("Built-in", style = MaterialTheme.typography.titleMedium) }
        item {
            AppCard(padding = 8.dp) {
                Categories.builtIn.forEach { c -> CategoryRow(c, onClick = null) }
            }
        }
    }

    if (creating) {
        CategoryDialog(
            initial = null,
            defaultIncome = false,
            onDismiss = { creating = false },
            onSave = { vm.addCategory(it); creating = false },
            onDelete = null,
        )
    }
    editing?.custom?.let { existing ->
        CategoryDialog(
            initial = existing,
            defaultIncome = existing.isIncome,
            onDismiss = { editing = null },
            onSave = { vm.updateCategory(it.copy(id = existing.id)); editing = null },
            onDelete = { vm.deleteCategory(existing); editing = null },
        )
    }
}

@Composable
private fun CategoryRow(c: Cat, onClick: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(c.icon, c.color, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Text(c.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text(
            if (c.income) "Income" else "Expense",
            style = MaterialTheme.typography.labelMedium,
            color = if (c.income) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CategoryDialog(
    initial: CustomCategory?,
    defaultIncome: Boolean,
    onDismiss: () -> Unit,
    onSave: (CustomCategory) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var isIncome by remember { mutableStateOf(initial?.isIncome ?: defaultIncome) }
    var icon by remember { mutableStateOf(initial?.icon ?: CategoryIcons.first().first) }
    var color by remember {
        mutableStateOf(initial?.let { Color(it.color.toInt()) } ?: CategoryColors.first())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New category" else "Edit category") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(CategoryIcons.first { it.first == icon }.second, color, size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(20) },
                        label = { Text("Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.weight(1f),
                    )
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isIncome, onClick = { isIncome = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) { Text("Expense") }
                    SegmentedButton(
                        selected = isIncome, onClick = { isIncome = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) { Text("Income") }
                }
                Text("Colour", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryColors.forEach { c ->
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (c == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier,
                                )
                                .clickable { color = c },
                        )
                    }
                }
                Text("Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryIcons.forEach { (key, vector) ->
                        val selected = key == icon
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) color else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { icon = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                vector, null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        CustomCategory(
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            isIncome = isIncome,
                            icon = icon,
                            color = color.toStoredLong(),
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = ExpenseRed) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

// ---------------- Recurring ----------------

@Composable
fun RecurringScreen(vm: MainViewModel, onBack: () -> Unit) {
    val items by vm.recurring.collectAsState()
    val currency by vm.currency.collectAsState()

    val monthlyOut = items.filter { it.active && !it.isIncome }.sumOf { perMonth(it.amount, Frequency.of(it.frequency)) }
    val monthlyIn = items.filter { it.active && it.isIncome }.sumOf { perMonth(it.amount, Frequency.of(it.frequency)) }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { BackHeader("Recurring", onBack) }
        if (items.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        Icons.Rounded.Repeat,
                        "Nothing repeating yet",
                        "When you add a transaction, pick Weekly, Monthly or Yearly under Repeat. Salary, rent and bills then add themselves.",
                    )
                }
            }
        } else {
            item {
                AppCard {
                    Text("Every month, roughly", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text("Coming in", style = MaterialTheme.typography.labelMedium)
                            Text(Fmt.money(monthlyIn, currency), style = MaterialTheme.typography.titleLarge, color = IncomeGreen)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Going out", style = MaterialTheme.typography.labelMedium)
                            Text(Fmt.money(monthlyOut, currency), style = MaterialTheme.typography.titleLarge, color = ExpenseRed)
                        }
                    }
                }
            }
            items(items, key = { it.id }) { r ->
                val cat = Categories.of(r.category)
                AppCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(cat.icon, cat.color, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                r.note.ifBlank { cat.label },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${Frequency.of(r.frequency).label} · next ${LocalDate.ofEpochDay(r.nextDate).format(Fmt.dayMonth)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                (if (r.isIncome) "+" else "-") + Fmt.money(r.amount, currency),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (r.isIncome) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Switch(checked = r.active, onCheckedChange = { vm.setRecurringActive(r, it) })
                        IconButton(onClick = { vm.deleteRecurring(r) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ExpenseRed)
                        }
                    }
                }
            }
            item {
                Text(
                    "Pausing stops new entries. Deleting keeps the ones already added.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

private fun perMonth(amount: Double, f: Frequency): Double = when (f) {
    Frequency.DAILY -> amount * 30
    Frequency.WEEKLY -> amount * 52 / 12
    Frequency.MONTHLY -> amount
    Frequency.YEARLY -> amount / 12
}
