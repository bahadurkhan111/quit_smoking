package com.spendwise.app.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.foundation.background
import com.spendwise.app.premium.PREMIUM_ENFORCED
import com.spendwise.app.ui.theme.HeroGradient
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.spendwise.app.MainViewModel
import com.spendwise.app.data.Fmt
import com.spendwise.app.ui.components.AppCard
import com.spendwise.app.ui.components.IconBadge
import com.spendwise.app.ui.theme.ExpenseRed

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onCategories: () -> Unit,
    onRecurring: () -> Unit,
    onPremium: () -> Unit,
    onBackup: () -> Unit,
    onAccount: () -> Unit,
) {
    val account by com.spendwise.app.auth.AuthManager.user.collectAsState()
    val context = LocalContext.current
    val currency by vm.currency.collectAsState()
    val theme by vm.themeMode.collectAsState()
    val appLock by vm.appLock.collectAsState()
    val remindersOn by vm.reminders.collectAsState()
    val notifyLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted -> vm.setReminders(granted) }
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back") }
            Spacer(Modifier.width(4.dp))
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        AppCard(onClick = if (account == null) onAccount else null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val user = account
                Box(
                    Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape).background(HeroGradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        user?.name?.firstOrNull()?.uppercase() ?: "?",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(user?.name ?: "Not signed in", style = MaterialTheme.typography.titleMedium)
                    Text(
                        user?.email ?: "Optional. Your data stays on this phone either way.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (user == null) {
                    FilledTonalButton(onClick = onAccount, shape = RoundedCornerShape(12.dp)) { Text("Sign in") }
                } else {
                    TextButton(onClick = { com.spendwise.app.auth.AuthManager.signOut() }) { Text("Sign out") }
                }
            }
        }

        Surface(
            onClick = onPremium,
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.background(HeroGradient).padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Star, null, tint = Color.White, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Spendwise Premium", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        if (PREMIUM_ENFORCED) "Backup, multi-currency, PDF reports and more" else "Free during beta. See what's included",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = Color.White)
            }
        }

        AppCard {
            Text("Main currency", style = MaterialTheme.typography.titleMedium)
            Text(
                "Totals and budgets use this. You can still log single entries in other currencies.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Fmt.currencies.forEach { (code, symbol) ->
                    FilterChip(
                        selected = currency == code,
                        onClick = { vm.setCurrency(code) },
                        label = { Text("${symbol.trim()}  $code") },
                        shape = RoundedCornerShape(50),
                    )
                }
            }
        }

        AppCard {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            val modes = listOf("system" to "System", "light" to "Light", "dark" to "Dark")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                modes.forEachIndexed { i, (key, label) ->
                    SegmentedButton(
                        selected = theme == key,
                        onClick = { vm.setTheme(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = modes.size),
                    ) { Text(label) }
                }
            }
        }

        AppCard(padding = 8.dp) {
            SettingRow(Icons.Rounded.Category, Color(0xFFF97316), "Categories", "Create your own with any icon and colour", onClick = onCategories)
            SettingRow(Icons.Rounded.Repeat, Color(0xFF14B8A6), "Recurring", "Salary, rent and bills that add themselves", onClick = onRecurring)
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Rounded.Fingerprint, Color(0xFF6366F1), size = 40.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("App lock", style = MaterialTheme.typography.titleSmall)
                    Text("Fingerprint, face or phone PIN to open", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = appLock, onCheckedChange = { on ->
                    if (!on) {
                        vm.setAppLock(false)
                    } else {
                        val status = BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                        if (status == BiometricManager.BIOMETRIC_SUCCESS) {
                            vm.setAppLock(true)
                        } else {
                            Toast.makeText(context, "Set a screen lock on your phone first", Toast.LENGTH_LONG).show()
                        }
                    }
                })
            }
        }

        AppCard(padding = 8.dp) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.NotificationsActive, Color(0xFFF59E0B), size = 40.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Reminders", style = MaterialTheme.typography.titleSmall)
                    Text("Bills, debts and committee days, each morning", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = remindersOn, onCheckedChange = { on ->
                    if (on && !com.spendwise.app.reminders.Reminders.canNotify(context) && android.os.Build.VERSION.SDK_INT >= 33) {
                        notifyLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        vm.setReminders(on)
                    }
                })
            }
            SettingRow(Icons.Rounded.Widgets, Color(0xFFEC4899), "Home screen widget", "Long-press your home screen, tap Widgets, find Spendwise") {}
            HyphaeRow(vm)
        }

        AppCard(padding = 8.dp) {
            SettingRow(Icons.Rounded.CloudUpload, Color(0xFF0EA5E9), "Backup & restore", "Google Drive or your phone, optionally encrypted", onClick = onBackup)
            SettingRow(Icons.Rounded.FileDownload, Color(0xFF0EA5E9), "Export to CSV", "Share your transactions as a spreadsheet") {
                val file = vm.exportCsv()
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(send, "Export transactions"))
            }
            SettingRow(Icons.Rounded.AutoAwesome, Color(0xFFA855F7), "Load demo data", "Six months of sample entries, budgets and goals") {
                vm.loadSampleData()
                Toast.makeText(context, "Demo data added", Toast.LENGTH_SHORT).show()
            }
            SettingRow(Icons.Rounded.DeleteForever, ExpenseRed, "Clear all data", "Remove every transaction, budget and goal") {
                confirmClear = true
            }
        }

        AppCard(padding = 8.dp) {
            SettingRow(Icons.Rounded.Info, MaterialTheme.colorScheme.primary, "Spendwise 1.6", "Your data stays on this device. No account, no tracking. Exchange rates come from open.er-api.com.") {}
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all data?") },
            text = { Text("This permanently deletes all transactions, budgets and goals. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearAll()
                    confirmClear = false
                }) { Text("Delete everything", color = ExpenseRed) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SettingRow(icon: ImageVector, color: Color, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, color, size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}


/** Send spending to Hyphae, the Celium Labs memory app, when it's on this phone. */
@Composable
private fun HyphaeRow(vm: MainViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    if (!com.spendwise.app.link.HyphaeLink.installed(context)) return
    var on by remember { mutableStateOf(com.spendwise.app.link.HyphaeLink.enabled(context) && com.spendwise.app.link.HyphaeLink.status(context) == "approved") }
    val connect = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) {
            com.spendwise.app.link.HyphaeLink.setEnabled(context, true); on = true
            vm.hyphae { n -> if (n >= 0) Toast.makeText(context, "Sent to Hyphae", Toast.LENGTH_SHORT).show() }
        }
    }
    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(Icons.Rounded.AutoAwesome, Color(0xFF22C55E), size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Send to Hyphae", style = MaterialTheme.typography.titleSmall)
            Text(
                "Ask Hyphae about your spending alongside everything else. Phone to phone, never online.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = on, onCheckedChange = { want ->
            if (!want) { com.spendwise.app.link.HyphaeLink.setEnabled(context, false); on = false }
            else if (com.spendwise.app.link.HyphaeLink.status(context) == "approved") {
                com.spendwise.app.link.HyphaeLink.setEnabled(context, true); on = true; vm.hyphae()
            } else runCatching { connect.launch(com.spendwise.app.link.HyphaeLink.connectIntent()) }
                .onFailure { Toast.makeText(context, "Update Hyphae to connect", Toast.LENGTH_SHORT).show() }
        })
    }
}
