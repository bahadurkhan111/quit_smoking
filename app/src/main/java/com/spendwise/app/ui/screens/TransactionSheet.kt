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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.speech.RecognizerIntent
import com.spendwise.app.input.ReceiptScanner
import com.spendwise.app.input.VoiceParser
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
import com.spendwise.app.data.Categories
import com.spendwise.app.data.Frequency
import com.spendwise.app.data.Txn
import com.spendwise.app.ui.theme.ExpenseRed
import com.spendwise.app.ui.theme.IncomeGreen
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val DAY_MS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionSheet(vm: MainViewModel, existing: Txn?, onDismiss: () -> Unit, startVoice: Boolean = false) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val currency by vm.currency.collectAsState()

    var isIncome by remember { mutableStateOf(existing?.isIncome ?: false) }
    val foreignExisting = existing != null && existing.origCurrency.isNotEmpty() && existing.origCurrency != currency
    var amount by remember {
        mutableStateOf(
            existing?.let { Fmt.plain(if (foreignExisting) it.origAmount else it.amount) } ?: "",
        )
    }
    var txCurrency by remember { mutableStateOf(if (foreignExisting) existing!!.origCurrency else currency) }
    var rateText by remember {
        mutableStateOf(if (foreignExisting && existing!!.origAmount > 0) Fmt.plain(existing.amount / existing.origAmount) else "")
    }
    var rateState by remember { mutableStateOf("") }
    var currencyMenu by remember { mutableStateOf(false) }
    val premium = rememberPremium()
    val isForeign = txCurrency != currency
    LaunchedEffect(txCurrency) {
        if (txCurrency != currency && !(foreignExisting && txCurrency == existing?.origCurrency)) {
            rateState = "Getting today's rate…"
            val r = vm.rateToMain(txCurrency)
            if (r != null) {
                rateText = String.format(java.util.Locale.US, "%.4f", r).trimEnd('0').trimEnd('.')
                rateState = ""
            } else {
                rateState = "Offline. Type the rate yourself."
            }
        }
    }
    var categoryKey by remember { mutableStateOf(existing?.category ?: "FOOD") }
    val category = Categories.of(categoryKey)
    var repeat by remember { mutableStateOf<Frequency?>(null) }
    var creatingCategory by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var date by remember {
        mutableStateOf(existing?.let { LocalDate.ofEpochDay(it.date) } ?: LocalDate.now())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

    fun close() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    // ---- voice and receipt input ----
    var heard by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var scanMenu by remember { mutableStateOf(false) }
    var photoUri by remember { mutableStateOf<android.net.Uri?>(null) }

    fun toast(msg: String) = android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (text.isNullOrBlank()) return@rememberLauncherForActivityResult
        val r = VoiceParser.parse(text)
        heard = "Heard: \u201C$text\u201D"
        if (r.isIncome != isIncome) {
            isIncome = r.isIncome
            categoryKey = if (r.isIncome) "SALARY" else "FOOD"
        }
        r.category?.let { categoryKey = it }
        r.amount?.let {
            amount = Fmt.plain(it)
            amountError = false
        }
        if (r.note.isNotBlank()) note = r.note
        if (r.amount == null) toast("Didn't catch an amount. Type it in, or try again like \u201C500 chai\u201D.")
    }

    fun listen() {
        val intent = android.content.Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Say it like \u201C500 chai\u201D or \u201Csalary 1 lakh received\u201D")
        try {
            voiceLauncher.launch(intent)
        } catch (e: android.content.ActivityNotFoundException) {
            toast("Voice input needs the Google app. Install or update it from the Play Store.")
        }
    }

    fun readReceipt(uri: android.net.Uri) {
        scanning = true
        scope.launch {
            val r = runCatching { ReceiptScanner.scan(context, uri) }.getOrNull()
            scanning = false
            if (r == null) {
                toast("Couldn't read that photo. Try again in better light.")
                return@launch
            }
            isIncome = false
            categoryKey = r.category ?: categoryKey.takeIf { !Categories.of(it).income } ?: "SHOPPING"
            r.amount?.let {
                amount = Fmt.plain(it)
                amountError = false
            }
            r.merchant?.let { note = it }
            r.date?.let { date = it }
            heard = "Scanned receipt" + (r.merchant?.let { " from $it" } ?: "") + ". Check the details."
            if (r.amount == null) toast("Couldn't find the total. Please type it in.")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) photoUri?.let { readReceipt(it) }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { readReceipt(it) }
    }

    fun takePhoto() {
        val file = java.io.File(context.cacheDir, "receipt-${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        photoUri = uri
        runCatching { cameraLauncher.launch(uri) }.onFailure { toast("No camera app found.") }
    }

    LaunchedEffect(Unit) {
        if (startVoice && existing == null) {
            kotlinx.coroutines.delay(250)
            listen()
        }
    }

    val accent = if (isIncome) IncomeGreen else ExpenseRed
    val categories = if (isIncome) Categories.income else Categories.expense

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
            if (existing == null) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickInput(Icons.Rounded.Mic, "Speak", Modifier.weight(1f), onClick = { listen() })
                    Box(Modifier.weight(1f)) {
                        QuickInput(
                            Icons.Rounded.CameraAlt,
                            if (scanning) "Reading\u2026" else "Scan receipt",
                            Modifier.fillMaxWidth(),
                            loading = scanning,
                            onClick = { if (!scanning) scanMenu = true },
                        )
                        DropdownMenu(expanded = scanMenu, onDismissRequest = { scanMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Take a photo") },
                                leadingIcon = { Icon(Icons.Rounded.CameraAlt, null) },
                                onClick = { scanMenu = false; takePhoto() },
                            )
                            DropdownMenuItem(
                                text = { Text("Choose from gallery") },
                                leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null) },
                                onClick = {
                                    scanMenu = false
                                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            )
                        }
                    }
                }
                heard?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isIncome,
                    onClick = {
                        isIncome = false
                        if (category.income) categoryKey = "FOOD"
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text("Expense") }
                SegmentedButton(
                    selected = isIncome,
                    onClick = {
                        isIncome = true
                        if (!category.income) categoryKey = "SALARY"
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text("Income") }
            }

            Spacer(Modifier.height(20.dp))
            Text("Amount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (premium) currencyMenu = true
                                else android.widget.Toast.makeText(context, "Multi-currency is a Premium feature", android.widget.Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            Fmt.symbol(txCurrency).trim(),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Change currency", tint = accent)
                    }
                    DropdownMenu(expanded = currencyMenu, onDismissRequest = { currencyMenu = false }) {
                        Fmt.currencies.forEach { (code, symbol) ->
                            DropdownMenuItem(
                                text = { Text("${symbol.trim()}  $code" + if (code == currency) "  (main)" else "") },
                                onClick = {
                                    txCurrency = code
                                    currencyMenu = false
                                },
                            )
                        }
                    }
                }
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
            if (isForeign) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d{0,9}(\\.\\d{0,6})?$"))) rateText = v },
                        label = { Text("1 $txCurrency = ? $currency") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    val converted = (amount.toDoubleOrNull() ?: 0.0) * (rateText.toDoubleOrNull() ?: 0.0)
                    Text(
                        "≈ " + Fmt.money(converted, currency),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (rateState.isNotEmpty()) {
                    Text(rateState, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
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
                            .clickable { categoryKey = c.key }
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
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { creatingCategory = true }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New category", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("New", style = MaterialTheme.typography.labelSmall, maxLines = 1)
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

            if (existing == null) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Repeat, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Repeat", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = repeat == null, onClick = { repeat = null }, label = { Text("Never") })
                    listOf(Frequency.WEEKLY, Frequency.MONTHLY, Frequency.YEARLY).forEach { f ->
                        FilterChip(selected = repeat == f, onClick = { repeat = f }, label = { Text(f.label) })
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val value = amount.toDoubleOrNull()
                    val rate = if (isForeign) rateText.toDoubleOrNull() else 1.0
                    if (value == null || value <= 0.0) {
                        amountError = true
                    } else if (rate == null || rate <= 0.0) {
                        rateState = "Enter the exchange rate to save"
                    } else {
                        val txn = Txn(
                            id = existing?.id ?: 0,
                            amount = if (isForeign) Math.round(value * rate * 100) / 100.0 else value,
                            origCurrency = if (isForeign) txCurrency else "",
                            origAmount = if (isForeign) value else 0.0,
                            isIncome = isIncome,
                            category = category.key,
                            note = note.trim(),
                            date = date.toEpochDay(),
                        )
                        val freq = repeat
                        if (existing == null && freq != null) vm.saveRepeatingTxn(txn, freq) else vm.saveTxn(txn)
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

    if (creatingCategory) {
        CategoryDialog(
            initial = null,
            defaultIncome = isIncome,
            onDismiss = { creatingCategory = false },
            onSave = { c ->
                creatingCategory = false
                vm.addCategory(c) { key ->
                    isIncome = c.isIncome
                    categoryKey = key
                }
            },
            onDelete = null,
        )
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

@Composable
private fun QuickInput(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
