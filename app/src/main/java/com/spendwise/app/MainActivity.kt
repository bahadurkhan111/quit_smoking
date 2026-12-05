package com.spendwise.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.spendwise.app.data.Txn
import com.spendwise.app.ui.screens.*
import com.spendwise.app.ui.theme.HeroGradient
import com.spendwise.app.ui.theme.SpendwiseTheme
import com.spendwise.app.ui.welcome.AuthScreen
import com.spendwise.app.ui.welcome.WelcomeFlow
import kotlinx.coroutines.delay

const val ACTION_ADD = "com.spendwise.app.ADD"

/** Re-lock only after the app has been away this long, so share sheets and pickers don't trigger it. */
private const val RELOCK_AFTER_MS = 15_000L

class MainActivity : FragmentActivity() {
    private val locked = mutableStateOf(false)
    private val openAdd = mutableStateOf(false)
    private var lastStopped = 0L
    private var authenticating = false

    private fun lockEnabled(): Boolean =
        getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean(PREF_APP_LOCK, false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        locked.value = lockEnabled()
        openAdd.value = intent?.action == ACTION_ADD

        setContent {
            val vm: MainViewModel = viewModel()
            val mode by vm.themeMode.collectAsState()
            val dark = when (mode) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            SpendwiseTheme(dark = dark) {
                val prefs = remember { getSharedPreferences("settings", Context.MODE_PRIVATE) }
                var onboarded by remember { mutableStateOf(prefs.getBoolean("onboarding_done", false)) }
                when {
                    locked.value -> LockScreen(onUnlock = ::authenticate)
                    !onboarded -> WelcomeFlow(onFinished = {
                        prefs.edit().putBoolean("onboarding_done", true).apply()
                        onboarded = true
                    })
                    else -> SpendwiseApp(vm, openAdd = openAdd.value, onAddHandled = { openAdd.value = false })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_ADD) openAdd.value = true
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { com.spendwise.app.link.SpendwiseHub.sync(applicationContext) }
        val away = System.currentTimeMillis() - lastStopped
        if (lockEnabled() && lastStopped > 0 && away > RELOCK_AFTER_MS && !authenticating) {
            locked.value = true
        }
    }

    override fun onStop() {
        super.onStop()
        if (!authenticating) lastStopped = System.currentTimeMillis()
    }

    private fun authenticate() {
        if (authenticating) return
        authenticating = true
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    authenticating = false
                    locked.value = false
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authenticating = false
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Spendwise")
            .setSubtitle("Confirm it's you")
            .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
            .build()
        runCatching { prompt.authenticate(info) }.onFailure { authenticating = false }
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(350)
        onUnlock()
    }
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Box(
                Modifier.size(88.dp).clip(CircleShape).background(HeroGradient),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Lock, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text("Spendwise is locked", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                "Use your fingerprint, face or phone PIN to continue.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(28.dp))
            Button(onClick = onUnlock, shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp)) {
                Text("Unlock", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Home", Icons.Rounded.Home),
    Tab("activity", "Activity", Icons.Rounded.ReceiptLong),
    Tab("budgets", "Budgets", Icons.Rounded.AccountBalanceWallet),
    Tab("goals", "Plans", Icons.Rounded.Flag),
    Tab("insights", "Insights", Icons.Rounded.Insights),
)

private val tabRoutes = tabs.map { it.route }.toSet()

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun SpendwiseApp(vm: MainViewModel, openAdd: Boolean, onAddHandled: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    var sheetOpen by remember { mutableStateOf(false) }
    var showAuth by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Txn?>(null) }
    var voiceStart by remember { mutableStateOf(false) }
    val openSheet: (Txn?) -> Unit = { txn ->
        editing = txn
        voiceStart = false
        sheetOpen = true
    }

    // Ask once for notification permission (Android 13+) so reminders can be shown.
    val context = androidx.compose.ui.platform.LocalContext.current
    val notifyPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (android.os.Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("asked_notifications", false) &&
            !com.spendwise.app.reminders.Reminders.canNotify(context)
        ) {
            prefs.edit().putBoolean("asked_notifications", true).apply()
            notifyPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(openAdd) {
        if (openAdd) {
            openSheet(null)
            onAddHandled()
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (route == null || route in tabRoutes) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { nav.switchTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (route == "home" || route == "activity") {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallFloatingActionButton(
                    onClick = {
                        editing = null
                        voiceStart = true
                        sheetOpen = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.primary,
                ) { Icon(androidx.compose.material.icons.Icons.Rounded.Mic, contentDescription = "Add by voice") }
                ExtendedFloatingActionButton(
                    onClick = { openSheet(null) },
                    icon = { Icon(Icons.Rounded.Add, null) },
                    text = { Text("Add") },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            composable("home") {
                HomeScreen(
                    vm = vm,
                    onEdit = { openSheet(it) },
                    onSeeAll = { nav.switchTab("activity") },
                    onBudgets = { nav.switchTab("budgets") },
                    onSettings = { nav.navigate("settings") },
                )
            }
            composable("activity") { ActivityScreen(vm, onEdit = { openSheet(it) }) }
            composable("budgets") { BudgetsScreen(vm) }
            composable("goals") { PlansScreen(vm) }
            composable("insights") { InsightsScreen(vm, onUpgrade = { nav.navigate("premium") }) }
            composable("settings") {
                SettingsScreen(
                    vm,
                    onBack = { nav.popBackStack() },
                    onCategories = { nav.navigate("categories") },
                    onRecurring = { nav.navigate("recurring") },
                    onPremium = { nav.navigate("premium") },
                    onBackup = { nav.navigate("backup") },
                    onAccount = { showAuth = true },
                )
            }
            composable("categories") { CategoriesScreen(vm, onBack = { nav.popBackStack() }) }
            composable("recurring") { RecurringScreen(vm, onBack = { nav.popBackStack() }) }
            composable("premium") { PremiumScreen(onBack = { nav.popBackStack() }) }
            composable("backup") { BackupScreen(vm, onBack = { nav.popBackStack() }, onUpgrade = { nav.navigate("premium") }) }
        }
    }

    if (sheetOpen) {
        TransactionSheet(vm = vm, existing = editing, onDismiss = { sheetOpen = false }, startVoice = voiceStart)
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = showAuth,
        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it / 4 },
        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it / 4 },
    ) {
        androidx.activity.compose.BackHandler { showAuth = false }
        AuthScreen(onDone = { showAuth = false })
    }
    }
}
