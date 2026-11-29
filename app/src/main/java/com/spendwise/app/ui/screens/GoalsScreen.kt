package com.spendwise.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.Goal
import com.spendwise.app.data.GoalColors
import com.spendwise.app.ui.components.*
import com.spendwise.app.ui.theme.ExpenseRed
import com.spendwise.app.ui.theme.HeroGradient
import com.spendwise.app.ui.theme.IncomeGreen

@Composable
fun GoalsScreen(vm: MainViewModel, showTitle: Boolean = true) {
    val goals by vm.goals.collectAsState()
    val currency by vm.currency.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Goal?>(null) }

    val totalSaved = goals.sumOf { it.saved }
    val totalTarget = goals.sumOf { it.target }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            if (showTitle) {
                ScreenTitle("Goals", subtitle = "Save for what matters") {
                    FilledIconButton(onClick = { creating = true }) { Icon(Icons.Rounded.Add, "New goal") }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Savings goals", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    FilledIconButton(onClick = { creating = true }) { Icon(Icons.Rounded.Add, "New goal") }
                }
            }
        }
        if (goals.isNotEmpty()) {
            item {
                val ratio = if (totalTarget > 0) totalSaved / totalTarget else 0.0
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(HeroGradient).padding(24.dp),
                ) {
                    Column {
                        Text("Total saved", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                        Text(Fmt.money(totalSaved, currency), color = Color.White, style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "of ${Fmt.money(totalTarget, currency)} across ${goals.size} goal${if (goals.size == 1) "" else "s"}",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(16.dp))
                        Box(
                            Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.2f)),
                        ) {
                            Box(
                                Modifier.fillMaxHeight().fillMaxWidth(ratio.toFloat().coerceIn(0f, 1f))
                                    .clip(RoundedCornerShape(50)).background(Color.White),
                            )
                        }
                    }
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                AppCard {
                    EmptyState(Icons.Rounded.Flag, "No goals yet", "Create a goal like an emergency fund or a new phone and track your progress.")
                    Button(onClick = { creating = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("Create a goal")
                    }
                }
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                val color = GoalColors[goal.colorIndex % GoalColors.size]
                val ratio = if (goal.target > 0) goal.saved / goal.target else 0.0
                val done = ratio >= 1.0
                AppCard(onClick = { selected = goal }, padding = 18.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Flag, if (done) IncomeGreen else color, size = 44.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(goal.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (done) "Goal reached" else "${Fmt.money(goal.target - goal.saved, currency)} to go",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (done) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("${(ratio * 100).toInt().coerceAtMost(100)}%", style = MaterialTheme.typography.titleMedium, color = color)
                    }
                    Spacer(Modifier.height(14.dp))
                    ProgressBar(ratio.toFloat(), if (done) IncomeGreen else color, height = 10.dp)
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Text(Fmt.money(goal.saved, currency), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Text(Fmt.money(goal.target, currency), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (creating) {
        NewGoalDialog(
            symbol = Fmt.symbol(currency),
            nextColor = goals.size,
            onDismiss = { creating = false },
            onCreate = { vm.saveGoal(it); creating = false },
        )
    }
    selected?.let { goal ->
        GoalActionDialog(
            goal = goal,
            currency = currency,
            onDismiss = { selected = null },
            onUpdate = { vm.saveGoal(it); selected = null },
            onDelete = { vm.deleteGoal(goal); selected = null },
        )
    }
}

private val amountRegex = Regex("^\\d{0,10}(\\.\\d{0,2})?$")

@Composable
private fun NewGoalDialog(symbol: String, nextColor: Int, onDismiss: () -> Unit, onCreate: (Goal) -> Unit) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf("") }
    var colorIndex by remember { mutableIntStateOf(nextColor % GoalColors.size) }
    val valid = name.isNotBlank() && (target.toDoubleOrNull() ?: 0.0) > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(40) },
                    label = { Text("Goal name") }, singleLine = true, shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = target, onValueChange = { if (it.isEmpty() || it.matches(amountRegex)) target = it },
                    label = { Text("Target amount") }, prefix = { Text(symbol) }, singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = saved, onValueChange = { if (it.isEmpty() || it.matches(amountRegex)) saved = it },
                    label = { Text("Already saved (optional)") }, prefix = { Text(symbol) }, singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoalColors.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(if (i == colorIndex) 32.dp else 26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { colorIndex = i },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onCreate(
                    Goal(
                        name = name.trim(),
                        target = target.toDouble(),
                        saved = saved.toDoubleOrNull() ?: 0.0,
                        colorIndex = colorIndex,
                    ),
                )
            }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun GoalActionDialog(
    goal: Goal,
    currency: String,
    onDismiss: () -> Unit,
    onUpdate: (Goal) -> Unit,
    onDelete: () -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    val value = amount.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(goal.name) },
        text = {
            Column {
                Text(
                    "${Fmt.money(goal.saved, currency)} saved of ${Fmt.money(goal.target, currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = amount, onValueChange = { if (it.isEmpty() || it.matches(amountRegex)) amount = it },
                    label = { Text("Amount") }, prefix = { Text(Fmt.symbol(currency)) }, singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onUpdate(goal.copy(saved = (goal.saved - value).coerceAtLeast(0.0))) },
                        enabled = value > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("Withdraw") }
                    Button(
                        onClick = { onUpdate(goal.copy(saved = goal.saved + value)) },
                        enabled = value > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("Add") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        dismissButton = { TextButton(onClick = onDelete) { Text("Delete goal", color = ExpenseRed) } },
    )
}
