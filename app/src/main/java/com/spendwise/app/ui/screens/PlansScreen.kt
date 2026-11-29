package com.spendwise.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Committee
import com.spendwise.app.data.Debt
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.finished
import com.spendwise.app.data.monthNumber
import com.spendwise.app.data.paidThisMonth
import com.spendwise.app.data.payoutMonth
import com.spendwise.app.data.pot
import com.spendwise.app.data.start
import com.spendwise.app.ui.components.AppCard
import com.spendwise.app.ui.components.EmptyState
import com.spendwise.app.ui.components.IconBadge
import com.spendwise.app.ui.components.ProgressBar
import com.spendwise.app.ui.components.ScreenTitle
import com.spendwise.app.ui.theme.ExpenseRed
import com.spendwise.app.ui.theme.IncomeGreen
import java.time.LocalDate
import java.time.YearMonth

private val amountPattern = Regex("^\\d{0,10}(\\.\\d{0,2})?$")
private const val DAY_MS = 86_400_000L

/** The "Plans" tab: savings goals, debts and committees. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf("Goals", "Debts", "Committees")

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
            ScreenTitle("Plans", subtitle = "Goals, debts and committees")
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                labels.forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = tab == i,
                        onClick = { tab = i },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = labels.size),
                    ) { Text(label, maxLines = 1) }
                }
            }
        }
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "plans",
            modifier = Modifier.weight(1f),
        ) { t ->
            when (t) {
                0 -> GoalsScreen(vm, showTitle = false)
                1 -> DebtsSection(vm)
                else -> CommitteesSection(vm)
            }
        }
    }
}

// ---------------------------------------------------------------- debts

@Composable
private fun DebtsSection(vm: MainViewModel) {
    val debts by vm.debts.collectAsState()
    val currency by vm.currency.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Debt?>(null) }

    val open = debts.filter { !it.settled }
    val owedToMe = open.filter { it.lent }.sumOf { it.amount - it.repaid }
    val iOwe = open.filter { !it.lent }.sumOf { it.amount - it.repaid }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryTile("Owed to you", Fmt.money(owedToMe, currency), IncomeGreen, Modifier.weight(1f))
                SummaryTile("You owe", Fmt.money(iOwe, currency), ExpenseRed, Modifier.weight(1f))
            }
        }
        item {
            Button(onClick = { creating = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Add a debt")
            }
        }
        if (debts.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        Icons.Rounded.People,
                        "No debts tracked",
                        "Keep track of money you lent or borrowed. Spendwise reminds you when it's due.",
                    )
                }
            }
        } else {
            items(debts, key = { it.id }) { d -> DebtCard(d, currency) { selected = d } }
        }
    }

    if (creating) {
        DebtDialog(currency = currency, onDismiss = { creating = false }, onSave = { vm.saveDebt(it); creating = false })
    }
    selected?.let { d ->
        DebtActionDialog(
            debt = d,
            currency = currency,
            onDismiss = { selected = null },
            onRepay = { amt -> vm.repayDebt(d, amt); selected = null },
            onSettle = { vm.saveDebt(d.copy(settled = true, repaid = d.amount)); selected = null },
            onReopen = { vm.saveDebt(d.copy(settled = false)); selected = null },
            onDelete = { vm.deleteDebt(d); selected = null },
        )
    }
}

@Composable
private fun SummaryTile(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Spacer(Modifier.height(10.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DebtCard(d: Debt, currency: String, onClick: () -> Unit) {
    val left = d.amount - d.repaid
    val color = if (d.lent) IncomeGreen else ExpenseRed
    val due = d.dueDate.takeIf { it > 0 }?.let { LocalDate.ofEpochDay(it) }
    val overdue = !d.settled && due != null && due.isBefore(LocalDate.now())
    AppCard(onClick = onClick, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(d.person.firstOrNull()?.uppercase() ?: "?", color = color, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(d.person, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    buildString {
                        append(if (d.lent) "Owes you" else "You owe")
                        if (d.note.isNotBlank()) append(" · ${d.note}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (d.settled) "Settled" else Fmt.money(left, currency),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (d.settled) MaterialTheme.colorScheme.onSurfaceVariant else color,
                )
                if (due != null && !d.settled) {
                    Text(
                        if (overdue) "Overdue · ${due.format(Fmt.dayMonth)}" else "Due ${Fmt.dayHeader(due)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (overdue) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (d.repaid > 0 && !d.settled) {
            Spacer(Modifier.height(12.dp))
            ProgressBar((d.repaid / d.amount).toFloat(), color, height = 6.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                "${Fmt.money(d.repaid, currency)} of ${Fmt.money(d.amount, currency)} paid back",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtDialog(currency: String, onDismiss: () -> Unit, onSave: (Debt) -> Unit) {
    var lent by remember { mutableStateOf(true) }
    var person by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var due by remember { mutableStateOf<LocalDate?>(null) }
    var picking by remember { mutableStateOf(false) }
    val valid = person.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New debt") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = lent, onClick = { lent = true }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("I lent") }
                    SegmentedButton(selected = !lent, onClick = { lent = false }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("I borrowed") }
                }
                OutlinedTextField(
                    value = person, onValueChange = { person = it.take(40) },
                    label = { Text(if (lent) "Who owes you?" else "Who do you owe?") },
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amount, onValueChange = { if (it.isEmpty() || it.matches(amountPattern)) amount = it },
                    label = { Text("Amount") }, prefix = { Text(Fmt.symbol(currency)) }, singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note, onValueChange = { note = it.take(50) },
                    label = { Text("What for? (optional)") }, singleLine = true, shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = { picking = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CalendarMonth, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(due?.let { "Due ${it.format(Fmt.dateLong)}" } ?: "Add a due date (optional)")
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(
                    Debt(
                        person = person.trim(), amount = amount.toDouble(), repaid = 0.0, lent = lent,
                        note = note.trim(), dueDate = due?.toEpochDay() ?: 0L,
                        createdAt = System.currentTimeMillis(), settled = false,
                    ),
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = (due ?: LocalDate.now().plusWeeks(1)).toEpochDay() * DAY_MS)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { due = LocalDate.ofEpochDay(it / DAY_MS) }
                    picking = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { due = null; picking = false }) { Text("No date") }
            },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun DebtActionDialog(
    debt: Debt,
    currency: String,
    onDismiss: () -> Unit,
    onRepay: (Double) -> Unit,
    onSettle: () -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    val value = amount.toDoubleOrNull() ?: 0.0
    val left = debt.amount - debt.repaid
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(debt.person) },
        text = {
            Column {
                Text(
                    if (debt.settled) "Settled. ${Fmt.money(debt.amount, currency)} in total."
                    else "${if (debt.lent) "Owes you" else "You owe"} ${Fmt.money(left, currency)} of ${Fmt.money(debt.amount, currency)}.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!debt.settled) {
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = amount, onValueChange = { if (it.isEmpty() || it.matches(amountPattern)) amount = it },
                        label = { Text("Amount paid back") }, prefix = { Text(Fmt.symbol(currency)) }, singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onRepay(value) }, enabled = value > 0, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Text("Record")
                        }
                        OutlinedButton(onClick = onSettle, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Text("Settle all")
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (debt.settled) TextButton(onClick = onReopen) { Text("Reopen") } else TextButton(onClick = onDismiss) { Text("Done") }
        },
        dismissButton = { TextButton(onClick = onDelete) { Text("Delete", color = ExpenseRed) } },
    )
}

// ---------------------------------------------------------------- committees

@Composable
private fun CommitteesSection(vm: MainViewModel) {
    val committees by vm.committees.collectAsState()
    val currency by vm.currency.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var paying by remember { mutableStateOf<Committee?>(null) }
    var receiving by remember { mutableStateOf<Committee?>(null) }
    var deleting by remember { mutableStateOf<Committee?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Button(onClick = { creating = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Add a committee")
            }
        }
        if (committees.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        Icons.Rounded.Groups,
                        "No committees yet",
                        "Track your BC or committee: monthly payments, whose turn it is, and when your payout comes.",
                    )
                }
            }
        } else {
            items(committees, key = { it.id }) { c ->
                CommitteeCard(
                    c, currency,
                    onPay = { paying = c },
                    onReceive = { receiving = c },
                    onLongPress = { deleting = c },
                )
            }
        }
    }

    if (creating) {
        CommitteeDialog(currency, onDismiss = { creating = false }, onSave = { vm.saveCommittee(it); creating = false })
    }
    paying?.let { c ->
        ConfirmWithTxn(
            title = "Mark ${c.name} as paid?",
            body = "Records this month's payment of ${Fmt.money(c.monthly, currency)}.",
            checkLabel = "Also add it as an expense",
            onDismiss = { paying = null },
            onConfirm = { add -> vm.payCommittee(c, add); paying = null },
        )
    }
    receiving?.let { c ->
        ConfirmWithTxn(
            title = "Got your ${c.name} payout?",
            body = "Marks the pot of ${Fmt.money(c.pot(), currency)} as received.",
            checkLabel = "Also add it as income",
            onDismiss = { receiving = null },
            onConfirm = { add -> vm.receiveCommittee(c, add); receiving = null },
        )
    }
    deleting?.let { c ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${c.name}?") },
            text = { Text("Transactions already added stay in your history.") },
            confirmButton = { TextButton(onClick = { vm.deleteCommittee(c); deleting = null }) { Text("Delete", color = ExpenseRed) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CommitteeCard(c: Committee, currency: String, onPay: () -> Unit, onReceive: () -> Unit, onLongPress: () -> Unit) {
    val now = YearMonth.now()
    val n = c.monthNumber(now)
    val payout = c.payoutMonth()
    val isMyMonth = payout == now
    val running = n in 1..c.members
    val accent = Color(0xFF0891B2)

    AppCard(padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Groups, accent, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${Fmt.money(c.monthly, currency)} × ${c.members} = ${Fmt.money(c.pot(), currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onLongPress) { Text("Delete", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.height(12.dp))
        ProgressBar(c.paidCount.toFloat() / c.members, accent, height = 8.dp)
        Spacer(Modifier.height(8.dp))
        Row {
            Text(
                when {
                    c.finished() -> "Completed"
                    n < 1 -> "Starts ${c.start().format(Fmt.monthYear)}"
                    n > c.members -> "Ended · ${c.paidCount} of ${c.members} paid"
                    else -> "Month $n of ${c.members} · ${c.paidCount} paid"
                },
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Pay on the ${ordinal(c.payDay)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isMyMonth && !c.payoutReceived) IncomeGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Star, null, tint = if (c.payoutReceived) IncomeGreen else accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    c.payoutReceived -> "Payout received"
                    isMyMonth -> "Your turn is this month!"
                    else -> "Your turn: ${payout.format(Fmt.monthYear)} (month ${c.myTurn})"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isMyMonth) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )
        }
        if (!c.finished()) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (running && c.paidCount < c.members) {
                    if (c.paidThisMonth()) {
                        OutlinedButton(onClick = {}, enabled = false, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Text("Paid this month")
                        }
                    } else {
                        Button(onClick = onPay, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) { Text("Mark paid") }
                    }
                }
                if (!c.payoutReceived && !now.isBefore(payout)) {
                    Button(
                        onClick = onReceive,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                        modifier = Modifier.weight(1f),
                    ) { Text("Got payout") }
                }
            }
        }
    }
}

private fun ordinal(d: Int): String {
    val suffix = if (d in 11..13) "th" else when (d % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
    return "$d$suffix"
}

@Composable
private fun ConfirmWithTxn(title: String, body: String, checkLabel: String, onDismiss: () -> Unit, onConfirm: (Boolean) -> Unit) {
    var add by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(body)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = add, onCheckedChange = { add = it })
                    Text(checkLabel)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(add) }) { Text("Confirm") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CommitteeDialog(currency: String, onDismiss: () -> Unit, onSave: (Committee) -> Unit) {
    var name by remember { mutableStateOf("") }
    var monthly by remember { mutableStateOf("") }
    var members by remember { mutableStateOf("10") }
    var turn by remember { mutableStateOf("1") }
    var payDay by remember { mutableStateOf("1") }
    var start by remember { mutableStateOf(YearMonth.now()) }
    val m = members.toIntOrNull() ?: 0
    val t = turn.toIntOrNull() ?: 0
    val d = payDay.toIntOrNull() ?: 0
    val valid = name.isNotBlank() && (monthly.toDoubleOrNull() ?: 0.0) > 0 && m in 2..60 && t in 1..m && d in 1..31

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New committee") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(30) }, label = { Text("Name, e.g. Office BC") },
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = monthly, onValueChange = { if (it.isEmpty() || it.matches(amountPattern)) monthly = it },
                    label = { Text("Monthly payment") }, prefix = { Text(Fmt.symbol(currency)) }, singleLine = true,
                    shape = RoundedCornerShape(14.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("Members", members, { members = it }, Modifier.weight(1f))
                    NumberField("Your turn", turn, { turn = it }, Modifier.weight(1f))
                    NumberField("Pay day", payDay, { payDay = it }, Modifier.weight(1f))
                }
                Text("First month", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { start = start.minusMonths(1) }) { Icon(Icons.Rounded.ChevronLeft, "Earlier") }
                    Text(start.format(Fmt.monthYear), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    IconButton(onClick = { start = start.plusMonths(1) }) { Icon(Icons.Rounded.ChevronRight, "Later") }
                }
                if (valid) {
                    Text(
                        "Pot: ${Fmt.money((monthly.toDoubleOrNull() ?: 0.0) * m, currency)}. Your payout: ${start.plusMonths((t - 1).toLong()).format(Fmt.monthYear)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val monthsDone = (java.time.temporal.ChronoUnit.MONTHS.between(start, YearMonth.now())).toInt().coerceIn(0, m)
                onSave(
                    Committee(
                        name = name.trim(), monthly = monthly.toDouble(), members = m, startMonth = start.toString(),
                        myTurn = t, payDay = d, paidCount = monthsDone, lastPaid = "",
                        payoutReceived = start.plusMonths((t - 1).toLong()).isBefore(YearMonth.now()),
                    ),
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) onChange(it) },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
