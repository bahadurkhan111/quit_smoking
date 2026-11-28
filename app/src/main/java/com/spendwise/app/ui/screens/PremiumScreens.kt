package com.spendwise.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Upcoming
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Backup
import com.spendwise.app.data.BackupContents
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.InvalidBackupException
import com.spendwise.app.data.WrongPasswordException
import com.spendwise.app.premium.PREMIUM_ENFORCED
import com.spendwise.app.premium.Plan
import com.spendwise.app.premium.PremiumManager
import com.spendwise.app.premium.StoreState
import com.spendwise.app.ui.components.AppCard
import com.spendwise.app.ui.components.IconBadge
import com.spendwise.app.ui.theme.ExpenseRed
import com.spendwise.app.ui.theme.HeroGradient
import com.spendwise.app.ui.theme.IncomeGreen
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** True when Premium features can be used (always true while PREMIUM_ENFORCED is false). */
@Composable
fun rememberPremium(): Boolean {
    val owned by PremiumManager.owned.collectAsState()
    return !PREMIUM_ENFORCED || owned
}

@Composable
private fun Header(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back") }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium)
    }
}

// ---------------- Premium ----------------

@Composable
fun PremiumScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val owned by PremiumManager.owned.collectAsState()
    val prices by PremiumManager.prices.collectAsState()
    val store by PremiumManager.store.collectAsState()
    val message by PremiumManager.message.collectAsState()
    var plan by remember { mutableStateOf(Plan.YEARLY) }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            PremiumManager.clearMessage()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header("Premium", onBack)

        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(HeroGradient).padding(24.dp)) {
            Column {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Star, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                Spacer(Modifier.height(14.dp))
                Text("Spendwise Premium", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        owned -> "You're Premium. Thank you for supporting Spendwise!"
                        !PREMIUM_ENFORCED -> "Every Premium feature is free while Spendwise is in beta."
                        else -> "More automation, more insight. Your budgeting stays free forever."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }

        AppCard(padding = 8.dp) {
            Perk(Icons.Rounded.CloudUpload, Color(0xFF0EA5E9), "Backup & restore", "Save to Google Drive or your phone, with optional password encryption")
            Perk(Icons.Rounded.CurrencyExchange, Color(0xFF14B8A6), "Multi-currency", "Log in USD, AED or any currency with live exchange rates")
            Perk(Icons.Rounded.PictureAsPdf, Color(0xFFEF4444), "PDF reports", "A clean monthly report to keep or share")
            Perk(Icons.Rounded.Upcoming, Color(0xFFA855F7), "More on the way", "SMS auto-capture, smart insights and family sharing")
        }

        if (!owned) {
            Plan.entries.forEach { p ->
                val selected = p == plan
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(20.dp),
                        )
                        .clickable { plan = p },
                ) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selected, onClick = { plan = p })
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.title, style = MaterialTheme.typography.titleMedium)
                                if (p == Plan.YEARLY) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "BEST VALUE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.clip(RoundedCornerShape(50)).background(IncomeGreen).padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(p.period, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            prices[p] ?: suggestedPrice(p),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Button(
                onClick = { (context as? Activity)?.let { PremiumManager.buy(it, plan) } },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Continue", style = MaterialTheme.typography.titleMedium) }
            if (store is StoreState.Unavailable) {
                Text(
                    (store as StoreState.Unavailable).reason + " Prices shown are planned prices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = {
                    kotlinx.coroutines.MainScope().launch { PremiumManager.refreshPurchases() }
                    Toast.makeText(context, "Checking Google Play for purchases", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text("Restore purchase") }
        }
    }
}

private fun suggestedPrice(p: Plan) = when (p) {
    Plan.MONTHLY -> "Rs 299"
    Plan.YEARLY -> "Rs 1,999"
    Plan.LIFETIME -> "Rs 4,999"
}

@Composable
private fun Perk(icon: ImageVector, color: Color, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, color, size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Shown in place of a Premium feature when the user doesn't have it. */
@Composable
fun PremiumLocked(feature: String, onUpgrade: () -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Lock, MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("$feature is Premium", style = MaterialTheme.typography.titleSmall)
                Text("Unlock it with Spendwise Premium.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onUpgrade, shape = RoundedCornerShape(12.dp)) { Text("Upgrade") }
        }
    }
}

// ---------------- Backup ----------------

private sealed interface RestoreStep {
    data class NeedPassword(val text: String, val wrong: Boolean = false) : RestoreStep
    data class Confirm(val contents: BackupContents) : RestoreStep
}

@Composable
fun BackupScreen(vm: MainViewModel, onBack: () -> Unit, onUpgrade: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val premium = rememberPremium()
    val lastBackup by vm.lastBackup.collectAsState()

    var askPassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var restoreStep by remember { mutableStateOf<RestoreStep?>(null) }

    val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val ok = vm.writeBackup(uri, password.ifBlank { null })
            busy = false
            password = ""
            Toast.makeText(context, if (ok) "Backup saved" else "Couldn't save the backup", Toast.LENGTH_LONG).show()
        }
    }

    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (text == null) {
            Toast.makeText(context, "Couldn't open that file", Toast.LENGTH_LONG).show()
            return@rememberLauncherForActivityResult
        }
        restoreStep = if (Backup.isEncrypted(text)) {
            RestoreStep.NeedPassword(text)
        } else {
            try {
                RestoreStep.Confirm(Backup.read(text, null))
            } catch (e: InvalidBackupException) {
                Toast.makeText(context, e.message, Toast.LENGTH_LONG).show()
                null
            } catch (e: Exception) {
                Toast.makeText(context, "That backup file looks damaged", Toast.LENGTH_LONG).show()
                null
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header("Backup & restore", onBack)

        if (!premium) {
            PremiumLocked("Backup", onUpgrade)
            return@Column
        }

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.CloudUpload, Color(0xFF0EA5E9))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Back up now", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (lastBackup > 0) "Last backup ${Fmt.dayHeader(Instant.ofEpochMilli(lastBackup).atZone(ZoneId.systemDefault()).toLocalDate())}"
                        else "No backup yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Saves everything: transactions, budgets, goals, recurring items and categories. In the next screen, pick Google Drive to keep it in the cloud, or any folder on your phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { askPassword = true },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(if (busy) "Working…" else "Create backup") }
        }

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.Restore, Color(0xFF8B5CF6))
                Spacer(Modifier.width(12.dp))
                Text("Restore", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Pick a Spendwise backup file from Google Drive or your phone. Restoring replaces the data currently on this phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = { openDoc.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")) },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("Choose backup file") }
        }

        Text(
            "Tip: if you don't see Google Drive in the file picker, install the Google Drive app and sign in.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }

    if (askPassword) {
        var visiblePassword by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { askPassword = false },
            title = { Text("Protect with a password?") },
            text = {
                Column {
                    Text(
                        "Optional. With a password the file is encrypted, and you'll need the same password to restore. There's no way to recover a forgotten password.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = visiblePassword,
                        onValueChange = { visiblePassword = it },
                        label = { Text("Password (optional)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    password = visiblePassword
                    askPassword = false
                    createDoc.launch("spendwise-backup-${LocalDate.now()}.json")
                }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { askPassword = false }) { Text("Cancel") } },
        )
    }

    when (val step = restoreStep) {
        null -> Unit
        is RestoreStep.NeedPassword -> {
            var entered by remember(step) { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { restoreStep = null },
                title = { Text("Enter backup password") },
                text = {
                    Column {
                        if (step.wrong) {
                            Text("That password didn't work. Try again.", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                        }
                        OutlinedTextField(
                            value = entered,
                            onValueChange = { entered = it },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        restoreStep = try {
                            RestoreStep.Confirm(Backup.read(step.text, entered))
                        } catch (e: WrongPasswordException) {
                            RestoreStep.NeedPassword(step.text, wrong = true)
                        } catch (e: Exception) {
                            Toast.makeText(context, "That backup file looks damaged", Toast.LENGTH_LONG).show()
                            null
                        }
                    }) { Text("Unlock") }
                },
                dismissButton = { TextButton(onClick = { restoreStep = null }) { Text("Cancel") } },
            )
        }
        is RestoreStep.Confirm -> {
            val c = step.contents
            AlertDialog(
                onDismissRequest = { restoreStep = null },
                title = { Text("Restore this backup?") },
                text = {
                    Text(
                        "It has ${c.txns.size} transactions, ${c.budgets.size} budgets, ${c.goals.size} goals, " +
                            "${c.recurring.size} recurring items and ${c.categories.size} custom categories" +
                            (if (c.exportedAt > 0) ", saved ${Fmt.dayHeader(Instant.ofEpochMilli(c.exportedAt).atZone(ZoneId.systemDefault()).toLocalDate())}" else "") +
                            ".\n\nEverything currently on this phone will be replaced.",
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        restoreStep = null
                        busy = true
                        scope.launch {
                            vm.restoreBackup(c)
                            busy = false
                            Toast.makeText(context, "Backup restored", Toast.LENGTH_LONG).show()
                        }
                    }) { Text("Restore", color = ExpenseRed) }
                },
                dismissButton = { TextButton(onClick = { restoreStep = null }) { Text("Cancel") } },
            )
        }
    }
}
