package com.expensetracker.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.expensetracker.app.data.AppDatabase
import com.expensetracker.app.data.BudgetDao
import com.expensetracker.app.data.BudgetEntity
import com.expensetracker.app.data.CardDao
import com.expensetracker.app.data.CardEntity
import com.expensetracker.app.data.CsvExporter
import com.expensetracker.app.data.NotificationAllowlist
import com.expensetracker.app.data.TransactionDao
import com.expensetracker.app.data.TransactionEntity
import com.expensetracker.app.data.TransactionType
import com.expensetracker.app.security.AppLockManager
import com.expensetracker.app.security.SecureDataWiper
import com.expensetracker.app.service.TransactionNotificationListener
import com.expensetracker.app.ui.AddEditCardDialog
import com.expensetracker.app.ui.AddEditTransactionDialog
import com.expensetracker.app.ui.BottomNavTab
import com.expensetracker.app.ui.BudgetsScreen
import com.expensetracker.app.ui.CardsScreen
import com.expensetracker.app.ui.CardsViewFilter
import com.expensetracker.app.ui.FintechBottomNavBar
import com.expensetracker.app.ui.HomeDashboardScreen
import com.expensetracker.app.ui.InsightsScreen
import com.expensetracker.app.ui.LockScreen
import com.expensetracker.app.ui.NotificationAllowlistDialog
import com.expensetracker.app.ui.TransactionsScreen
import com.expensetracker.app.ui.theme.ExpenseTrackerTheme
import com.expensetracker.app.ui.theme.FintechColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    private var lastStoppedAtMillis: Long = 0L
    private var isLockedState = mutableStateOf(false)
    private var lockErrorState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Block screenshots, screen recording, and Recents app-switcher previews.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        isLockedState.value = AppLockManager.shouldRequireUnlock(this)

        setContent {
            ExpenseTrackerTheme {
                val locked by isLockedState
                val lockError by lockErrorState

                if (locked) {
                    LaunchedEffect(Unit) {
                        triggerBiometricUnlock()
                    }
                    LockScreen(
                        errorMessage = lockError,
                        onUnlockClick = { triggerBiometricUnlock() }
                    )
                } else {
                    var database by remember { mutableStateOf<AppDatabase?>(null) }
                    var dbError by remember { mutableStateOf<String?>(null) }
                    var retryTick by remember { mutableStateOf(0) }

                    LaunchedEffect(retryTick) {
                        dbError = null
                        val result = withContext(Dispatchers.IO) {
                            runCatching { AppDatabase.getInstance(applicationContext) }
                        }
                        result.onSuccess { database = it }
                            .onFailure { err ->
                                dbError = err.message ?: "Unable to open encrypted database."
                            }
                    }

                    val activeDb = database
                    when {
                        activeDb != null -> ExpenseTrackerApp(
                            transactionDao = activeDb.transactionDao(),
                            cardDao = activeDb.cardDao(),
                            budgetDao = activeDb.budgetDao(),
                            onWipeAllData = {
                                SecureDataWiper.wipeAllData(applicationContext)
                            },
                            onRestartActivity = { recreate() }
                        )
                        dbError != null -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(FintechColors.BackgroundTop, FintechColors.BackgroundBottom)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Could not open database",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = FintechColors.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = dbError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FintechColors.TextSecondary
                                )
                                Button(
                                    onClick = { retryTick++ },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FintechColors.VioletPrimary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Retry")
                                }
                            }
                        }
                        else -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(FintechColors.BackgroundTop, FintechColors.BackgroundBottom)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = FintechColors.VioletBright)
                                Text(
                                    text = "Opening encrypted vault...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FintechColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val elapsed = System.currentTimeMillis() - lastStoppedAtMillis
        if (lastStoppedAtMillis > 0L && elapsed >= AppLockManager.LOCK_TIMEOUT_MS) {
            if (AppLockManager.shouldRequireUnlock(this)) {
                isLockedState.value = true
                lockErrorState.value = null
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lastStoppedAtMillis = System.currentTimeMillis()
    }

    private fun triggerBiometricUnlock() {
        if (!AppLockManager.canAuthenticate(this)) {
            isLockedState.value = false
            return
        }
        lockErrorState.value = null
        AppLockManager.authenticate(
            activity = this,
            onSuccess = {
                isLockedState.value = false
                lockErrorState.value = null
            },
            onError = { message ->
                lockErrorState.value = message
            }
        )
    }
}

@Composable
private fun ExpenseTrackerApp(
    transactionDao: TransactionDao,
    cardDao: CardDao,
    budgetDao: BudgetDao,
    onWipeAllData: () -> Unit,
    onRestartActivity: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableStateOf(BottomNavTab.HOME) }
    var hasNotificationAccess by remember {
        mutableStateOf(isNotificationListenerEnabled(context))
    }

    var showTransactionDialog by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var defaultCardIdForNewTx by remember { mutableStateOf<Long?>(null) }
    var cardsInitialFilter by remember { mutableStateOf(CardsViewFilter.ALL) }

    var showCardDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CardEntity?>(null) }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showAllowlistDialog by remember { mutableStateOf(false) }
    var showWipeStepOneDialog by remember { mutableStateOf(false) }
    var showWipeStepTwoDialog by remember { mutableStateOf(false) }

    var allowedAppsCount by remember {
        mutableStateOf(NotificationAllowlist.getAllowedPackages(context).size)
    }
    var lockEnabled by remember {
        mutableStateOf(AppLockManager.isLockEnabled(context))
    }
    val deviceLockAvailable = remember {
        AppLockManager.canAuthenticate(context)
    }

    // Re-check Notification Access whenever the user returns from Android Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = isNotificationListenerEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val allTransactions by transactionDao.observeAll().collectAsState(initial = emptyList())
    val allCards by cardDao.observeAll().collectAsState(initial = emptyList())
    val allBudgets by budgetDao.observeAll().collectAsState(initial = emptyList())
    val totalSpent = (transactionDao.observeTotalByType(TransactionType.DEBIT).collectAsState(initial = 0.0).value) ?: 0.0
    val totalReceived = (transactionDao.observeTotalByType(TransactionType.CREDIT).collectAsState(initial = 0.0).value) ?: 0.0

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val cardsById = allCards.associateBy { it.id }
                    val csv = CsvExporter.buildCsv(allTransactions, cardsById)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open selected destination.")
                }
            }
            snackbarHostState.showSnackbar(
                if (result.isSuccess) {
                    "Exported ${allTransactions.size} transaction(s) to CSV (unencrypted file)."
                } else {
                    "Export failed: ${result.exceptionOrNull()?.message ?: "unknown error"}"
                }
            )
        }
    }

    val notifyUpcoming: (String) -> Unit = { feature ->
        scope.launch {
            snackbarHostState.showSnackbar("$feature screen is planned for a future phase.")
        }
    }

    val openNotificationSettings: () -> Unit = {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(FintechColors.BackgroundTop, FintechColors.BackgroundBottom)
                )
            )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                FintechBottomNavBar(
                    selectedTab = selectedTab,
                    onTabSelected = { tab ->
                        when (tab) {
                            BottomNavTab.HOME,
                            BottomNavTab.TRANSACTIONS,
                            BottomNavTab.BUDGETS,
                            BottomNavTab.INSIGHTS -> selectedTab = tab
                            BottomNavTab.CARDS -> {
                                cardsInitialFilter = CardsViewFilter.ALL
                                selectedTab = BottomNavTab.CARDS
                            }
                        }
                    }
                )
            },
            floatingActionButton = {
                if (selectedTab == BottomNavTab.TRANSACTIONS) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingTransaction = null
                            showTransactionDialog = true
                        },
                        containerColor = FintechColors.SurfaceLightest,
                        contentColor = FintechColors.IconOnLight,
                        text = { Text("Add") },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_plus),
                                contentDescription = null,
                                tint = FintechColors.IconOnLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                }
            }
        ) { innerPadding ->
            when (selectedTab) {
                BottomNavTab.HOME -> HomeDashboardScreen(
                    cards = allCards,
                    transactions = allTransactions,
                    notificationAccessEnabled = hasNotificationAccess,
                    contentPadding = innerPadding,
                    onProfileClick = { showProfileDialog = true },
                    onNotificationClick = openNotificationSettings,
                    onAddCard = {
                        editingCard = null
                        showCardDialog = true
                    },
                    onEditCard = { card ->
                        editingCard = card
                        showCardDialog = true
                    },
                    onUpcomingFeature = { feature ->
                        when (feature) {
                            "Card Bills" -> {
                                cardsInitialFilter = CardsViewFilter.BILLS
                                selectedTab = BottomNavTab.CARDS
                            }
                            "Budgets" -> selectedTab = BottomNavTab.BUDGETS
                            "Analytics" -> selectedTab = BottomNavTab.INSIGHTS
                            else -> notifyUpcoming(feature)
                        }
                    }
                )

                BottomNavTab.CARDS -> CardsScreen(
                    cards = allCards,
                    transactions = allTransactions,
                    initialFilter = cardsInitialFilter,
                    contentPadding = innerPadding,
                    onAddCard = {
                        editingCard = null
                        showCardDialog = true
                    },
                    onEditCard = { card ->
                        editingCard = card
                        showCardDialog = true
                    },
                    onAddTransactionForCard = { card ->
                        editingTransaction = null
                        defaultCardIdForNewTx = card.id
                        showTransactionDialog = true
                    },
                    onEditTransaction = { tx ->
                        editingTransaction = tx
                        defaultCardIdForNewTx = null
                        showTransactionDialog = true
                    }
                )

                BottomNavTab.TRANSACTIONS -> TransactionsScreen(
                    transactions = allTransactions,
                    cards = allCards,
                    totalSpent = totalSpent,
                    totalReceived = totalReceived,
                    notificationAccessEnabled = hasNotificationAccess,
                    allowedAppsCount = allowedAppsCount,
                    contentPadding = innerPadding,
                    onOpenNotificationSettings = openNotificationSettings,
                    onOpenAllowlist = { showAllowlistDialog = true },
                    onEditTransaction = { tx ->
                        editingTransaction = tx
                        showTransactionDialog = true
                    },
                    onDeleteTransaction = { id ->
                        scope.launch(Dispatchers.IO) {
                            transactionDao.deleteById(id)
                        }
                    },
                    onInsertSample = {
                        scope.launch(Dispatchers.IO) {
                            transactionDao.insert(
                                TransactionEntity(
                                    amount = 250.0,
                                    type = TransactionType.DEBIT,
                                    merchant = "Sample Coffee Shop",
                                    sourceApp = "manual.sample",
                                    rawText = "Sample debit transaction",
                                    category = "Food",
                                    note = "Tap to edit or delete"
                                )
                            )
                        }
                    }
                )

                BottomNavTab.BUDGETS -> BudgetsScreen(
                    budgets = allBudgets,
                    transactions = allTransactions,
                    contentPadding = innerPadding,
                    onSaveBudget = { budget ->
                        scope.launch(Dispatchers.IO) {
                            budgetDao.upsert(budget)
                        }
                    },
                    onDeleteBudget = { category ->
                        scope.launch(Dispatchers.IO) {
                            budgetDao.deleteByCategory(category)
                        }
                    }
                )

                BottomNavTab.INSIGHTS -> InsightsScreen(
                    transactions = allTransactions,
                    contentPadding = innerPadding
                )
            }
        }
    }

    if (showTransactionDialog) {
        AddEditTransactionDialog(
            initial = editingTransaction,
            cards = allCards,
            defaultCardId = defaultCardIdForNewTx,
            onDismiss = {
                showTransactionDialog = false
                editingTransaction = null
                defaultCardIdForNewTx = null
            },
            onSave = { tx ->
                scope.launch(Dispatchers.IO) {
                    if (tx.id == 0L) transactionDao.insert(tx) else transactionDao.update(tx)
                }
                showTransactionDialog = false
                editingTransaction = null
                defaultCardIdForNewTx = null
            },
            onDelete = { id ->
                scope.launch(Dispatchers.IO) {
                    transactionDao.deleteById(id)
                }
                showTransactionDialog = false
                editingTransaction = null
                defaultCardIdForNewTx = null
            }
        )
    }

    if (showCardDialog) {
        AddEditCardDialog(
            initial = editingCard,
            onDismiss = {
                showCardDialog = false
                editingCard = null
            },
            onSave = { card ->
                scope.launch(Dispatchers.IO) {
                    if (card.id == 0L) cardDao.insert(card) else cardDao.update(card)
                }
                showCardDialog = false
                editingCard = null
            },
            onDelete = { id ->
                scope.launch(Dispatchers.IO) {
                    transactionDao.clearCardReference(id)
                    cardDao.deleteById(id)
                }
                showCardDialog = false
                editingCard = null
            }
        )
    }

    if (showAllowlistDialog) {
        NotificationAllowlistDialog(
            onDismiss = { showAllowlistDialog = false },
            onSaved = { count ->
                allowedAppsCount = count
                showAllowlistDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Saved $count allowed notification app(s).")
                }
            }
        )
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = FintechColors.SurfaceCard,
            title = {
                Text(
                    text = "Privacy & Security",
                    fontWeight = FontWeight.Bold,
                    color = FintechColors.TextPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Storage: Local-first (SQLCipher + Android Keystore)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FintechColors.Positive
                    )
                    Text(
                        text = "Screen protection: FLAG_SECURE enabled",
                        style = MaterialTheme.typography.bodySmall,
                        color = FintechColors.Positive
                    )
                    Text(
                        text = "Backups & device transfer: Disabled",
                        style = MaterialTheme.typography.bodySmall,
                        color = FintechColors.Positive
                    )
                    Text(
                        text = "Registered cards: ${allCards.size} • Transactions: ${allTransactions.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = FintechColors.TextSecondary
                    )
                    Text(
                        text = "Notification Access: ${if (hasNotificationAccess) "Enabled" else "Disabled"} • Allowed apps: $allowedAppsCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasNotificationAccess) FintechColors.Positive else FintechColors.Warning
                    )

                    HorizontalDivider(color = FintechColors.BorderSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Lock (Biometric / PIN)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FintechColors.TextPrimary
                            )
                            Text(
                                text = if (deviceLockAvailable) {
                                    "Locks after 30s in background"
                                } else {
                                    "Set a phone screen lock to enable"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = FintechColors.TextSecondary
                            )
                        }
                        Switch(
                            checked = lockEnabled && deviceLockAvailable,
                            enabled = deviceLockAvailable,
                            onCheckedChange = { enabled ->
                                lockEnabled = enabled
                                AppLockManager.setLockEnabled(context, enabled)
                            }
                        )
                    }

                    HorizontalDivider(color = FintechColors.BorderSubtle)

                    TextButton(
                        onClick = {
                            showProfileDialog = false
                            showAllowlistDialog = true
                        }
                    ) {
                        Text("Choose Allowed Notification Apps", color = FintechColors.VioletBright)
                    }
                    TextButton(
                        onClick = {
                            showProfileDialog = false
                            val stamp = java.text.SimpleDateFormat(
                                "yyyyMMdd",
                                java.util.Locale.US
                            ).format(java.util.Date())
                            exportCsvLauncher.launch("penny_$stamp.csv")
                        }
                    ) {
                        Text("Export Transactions (CSV)", color = FintechColors.VioletBright)
                    }
                    TextButton(
                        onClick = {
                            showProfileDialog = false
                            scope.launch {
                                val scrubbed = withContext(Dispatchers.IO) {
                                    transactionDao.scrubStoredNotificationRawText()
                                }
                                snackbarHostState.showSnackbar(
                                    if (scrubbed > 0) {
                                        "Cleared raw notification text from $scrubbed old item(s)."
                                    } else {
                                        "No stored raw notification text found."
                                    }
                                )
                            }
                        }
                    ) {
                        Text("Scrub Old Raw Notification Text", color = FintechColors.TextSecondary)
                    }
                    TextButton(
                        onClick = {
                            showProfileDialog = false
                            showWipeStepOneDialog = true
                        }
                    ) {
                        Text("Delete All Data (Crypto-Shred)", color = FintechColors.Negative)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showProfileDialog = false
                        openNotificationSettings()
                    }
                ) {
                    Text("Notification Settings", color = FintechColors.VioletBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("Close", color = FintechColors.TextSecondary)
                }
            }
        )
    }

    if (showWipeStepOneDialog) {
        AlertDialog(
            onDismissRequest = { showWipeStepOneDialog = false },
            containerColor = FintechColors.SurfaceCard,
            title = {
                Text(
                    text = "Delete All Data? (1 of 2)",
                    fontWeight = FontWeight.Bold,
                    color = FintechColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = "This permanently deletes all ${allTransactions.size} transaction(s), ${allCards.size} card(s), your notification allowlist, and destroys the Android Keystore encryption key.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FintechColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeStepOneDialog = false
                        showWipeStepTwoDialog = true
                    }
                ) {
                    Text("Continue", color = FintechColors.Negative)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeStepOneDialog = false }) {
                    Text("Cancel", color = FintechColors.TextSecondary)
                }
            }
        )
    }

    if (showWipeStepTwoDialog) {
        AlertDialog(
            onDismissRequest = { showWipeStepTwoDialog = false },
            containerColor = FintechColors.SurfaceCard,
            title = {
                Text(
                    text = "Final Confirmation (2 of 2)",
                    fontWeight = FontWeight.Bold,
                    color = FintechColors.Negative
                )
            },
            text = {
                Text(
                    text = "There are no cloud backups. Once wiped, your encrypted financial data cannot be recovered.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FintechColors.TextPrimary
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FintechColors.Negative,
                        contentColor = Color.White
                    ),
                    onClick = {
                        showWipeStepTwoDialog = false
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                onWipeAllData()
                            }
                            onRestartActivity()
                        }
                    }
                ) {
                    Text("Permanently Wipe")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeStepTwoDialog = false }) {
                    Text("Cancel", color = FintechColors.TextSecondary)
                }
            }
        )
    }
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val componentName = ComponentName(context, TransactionNotificationListener::class.java)
    val enabledListeners = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ) ?: return false
    return enabledListeners.split(":").any {
        ComponentName.unflattenFromString(it) == componentName
    }
}
