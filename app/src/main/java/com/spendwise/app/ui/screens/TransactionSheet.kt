package com.spendwise.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.TxCategory
import com.spendwise.app.data.Txn
import com.spendwise.app.ui.theme.ExpenseRed
import com.spendwise.app.ui.theme.IncomeGreen
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val DAY_MS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionSheet(vm: MainViewModel, existing: Txn?, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val currency by vm.currency.collectAsState()

    var isIncome by remember { mutableStateOf(existing?.isIncome ?: false) }
    var amount by remember { mutableStateOf(existing?.amount?.let { Fmt.plain(it) } ?: "") }
    var category by remember {
        mutableStateOf(existing?.let { TxCategory.of(it.category) } ?: TxCategory.FOOD)
    }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var date by remember {
        mutableStateOf(existing?.let { LocalDate.ofEpochDay(it.date) } ?: LocalDate.now())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

    fun close() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    val accent = if (isIncome) IncomeGreen else ExpenseRed
    val categories = if (isIncome) TxCategory.incomeCats else TxCategory.expenseCats

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .imePadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (existing == null) "New transaction" else "Edit transaction",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (existing != null) {
                    IconButton(onClick = {
                        vm.deleteTxn(existing)
                        close()
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ExpenseRed)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isIncome,
                    onClick = {
                        isIncome = false
                        if (category.income) category = TxCategory.FOOD
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text("Expense") }
                SegmentedButton(
                    selected = isIncome,
                    onClick = {
                        isIncome = true
                        if (!category.income) category = TxCategory.SALARY
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text("Income") }
            }

            Spacer(Modifier.height(20.dp))
            Text("Amount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Fmt.symbol(currency).trim(),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Spacer(Modifier.width(8.dp))
                TextField(
                    value = amount,
                    onValueChange = { v ->
                        if (v.isEmpty() || v.matches(Regex("^\\d{0,10}(\\.\\d{0,2})?$"))) {
                            amount = v
                            amountError = false
                        }
                    },
                    placeholder = { Text("0", fontSize = 36.sp, fontWeight = FontWeight.Bold) },
                    textStyle = MaterialTheme.typography.displaySmall.copy(color = accent),
                    singleLine = true,
                    isError = amountError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedIndicatorColor = accent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (amountError) {
                Text("Enter an amount above zero", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(20.dp))
            Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 4,
                modifier = Modifier.fillMaxWidth(),
            ) {
                categories.forEach { c ->
                    val selected = c == category
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { category = c }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) c.color else c.color.copy(alpha = 0.12f))
                                .then(
                                    if (selected) Modifier.border(2.dp, c.color, RoundedCornerShape(16.dp)) else Modifier,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                c.icon,
                                contentDescription = null,
                                tint = if (selected) androidx.compose.ui.graphics.Color.White else c.color,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            c.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(60) },
                label = { Text("Note (optional)") },
                leadingIcon = { Icon(Icons.Rounded.EditNote, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))
            OutlinedCard(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (date == LocalDate.now()) "Today" else date.format(Fmt.dateLong),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val value = amount.toDoubleOrNull()
                    if (value == null || value <= 0.0) {
                        amountError = true
                    } else {
                        vm.saveTxn(
                            Txn(
                                id = existing?.id ?: 0,
                                amount = value,
                                isIncome = isIncome,
                                category = category.name,
                                note = note.trim(),
                                date = date.toEpochDay(),
                            ),
                        )
                        close()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(if (existing == null) "Add transaction" else "Save changes", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = date.toEpochDay() * DAY_MS)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { date = LocalDate.ofEpochDay(it / DAY_MS) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
