package com.zephiiel.pawbudget.nativeapp

import android.net.Uri
import android.os.Bundle
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import android.content.res.Configuration
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import org.json.JSONObject
import java.io.File
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.Locale.Builder
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

private val GlassLightBackground = Color(0xFFF2F5FB)
private val GlassLightSurface = Color(0xFFE9EFF8)
private val GlassLightPrimary = Color(0xFF4269C8)
private val GlassLightSecondary = Color(0xFF687EA9)
private val GlassLightTertiary = Color(0xFF7967A8)
private val GlassLightOnSurface = Color(0xFF182238)
private val GlassLightOutline = Color(0xFFB8C5DB)
private val GlassDarkBackground = Color(0xFF0C1220)
private val GlassDarkSurface = Color(0xFF182337)
private val GlassDarkPrimary = Color(0xFFAEC2FF)
private val GlassDarkSecondary = Color(0xFFB0C3E8)
private val GlassDarkTertiary = Color(0xFFD0BDF7)
private val GlassDarkOnSurface = Color(0xFFEAF0FC)
private val GlassDarkOutline = Color(0xFF4A5A75)
private val PhilippinesLocale = Builder().setLanguage("en").setRegion("PH").build()
private val Currency = NumberFormat.getCurrencyInstance(PhilippinesLocale)
private val DateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", PhilippinesLocale)

private enum class Page(val label: String, val symbol: String) {
    Overview("Overview", "◫"),
    Transactions("Transactions", "≡"),
    Pending("Pending", "◷"),
    Budgets("Budgets", "▤"),
    Todo("To-do", "✓"),
    Settings("Settings", "⚙"),
}

private data class TransactionFilter(val label: String, val matches: (Transaction) -> Boolean)

private data class BillingMoveUndo(
    val previousPeriods: Map<String, String?>,
    val targetPeriod: String,
)

private data class PdfExportRequest(
    val data: TrackerData,
    val startMonth: YearMonth,
    val endMonth: YearMonth,
)

private fun backupContents(data: TrackerData): String = JSONObject()
    .put("format", "ledger-monthly-tracker")
    .put("version", 1)
    .put("exportedAt", java.time.Instant.now().toString())
    .put("data", data.toJson())
    .toString(2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val isDarkTheme = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDarkTheme
            isAppearanceLightNavigationBars = !isDarkTheme
        }
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = if (isDarkTheme) 0xFF0C1220.toInt() else 0xFFF2F5FB.toInt()
        val windowBackground = if (isDarkTheme) {
            intArrayOf(0xFF0C1220.toInt(), 0xFF182337.toInt(), 0xFF0C1220.toInt())
        } else {
            intArrayOf(0xFFF2F5FB.toInt(), 0xFFE9EFF8.toInt(), 0xFFF2F5FB.toInt())
        }
        window.decorView.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            windowBackground,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.navigationBarDividerColor = AndroidColor.TRANSPARENT
        }
        val store = TrackerStore(this)
        setContent {
            MaterialTheme(
                colorScheme = if (isSystemInDarkTheme()) {
                    darkColorScheme(
                        primary = GlassDarkPrimary,
                        onPrimary = Color(0xFF14264D),
                        secondary = GlassDarkSecondary,
                        onSecondary = Color(0xFF1E2B42),
                        tertiary = GlassDarkTertiary,
                        onTertiary = Color(0xFF30234D),
                        background = GlassDarkBackground,
                        onBackground = GlassDarkOnSurface,
                        surface = GlassDarkSurface,
                        onSurface = GlassDarkOnSurface,
                        surfaceVariant = Color(0xFF26334A),
                        onSurfaceVariant = Color(0xFFC0CBE0),
                        outline = GlassDarkOutline,
                        error = Color(0xFFFFB4AB),
                    )
                } else {
                    lightColorScheme(
                        primary = GlassLightPrimary,
                        onPrimary = Color.White,
                        secondary = GlassLightSecondary,
                        onSecondary = Color.White,
                        tertiary = GlassLightTertiary,
                        onTertiary = Color.White,
                        background = GlassLightBackground,
                        onBackground = GlassLightOnSurface,
                        surface = Color(0xF7FFFFFF),
                        onSurface = GlassLightOnSurface,
                        surfaceVariant = GlassLightSurface,
                        onSurfaceVariant = Color(0xFF52617A),
                        outline = GlassLightOutline,
                        error = Color(0xFFB3261E),
                    )
                },
                shapes = Shapes(
                    small = RoundedCornerShape(16.dp),
                    medium = RoundedCornerShape(24.dp),
                    large = RoundedCornerShape(30.dp),
                ),
            ) {
                PawBudgetApp(store)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PawBudgetApp(store: TrackerStore) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isDarkTheme = isSystemInDarkTheme()
    val loadResult = remember { runCatching { store.load() } }
    if (loadResult.isFailure) {
        ErrorScreen(loadResult.exceptionOrNull()?.message ?: "Could not load PawBudget data.")
        return
    }
    var data by remember { mutableStateOf(loadResult.getOrThrow()) }
    var page by remember { mutableStateOf(Page.Overview) }
    var selectedMonth by remember { mutableStateOf(cycleMonth(LocalDate.now(), data.cycleStartDay)) }
    var status by remember { mutableStateOf("All changes saved") }
    var filter by remember { mutableStateOf<TransactionFilter?>(null) }
    var paymentTypeFilter by remember { mutableStateOf<String?>(null) }
    var transactionDialog by remember { mutableStateOf(false) }
    var editedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var budgetDialog by remember { mutableStateOf(false) }
    var editedBudget by remember { mutableStateOf<Budget?>(null) }
    var budgetAccountDialog by remember { mutableStateOf(false) }
    var accountTotalsPaymentType by remember { mutableStateOf<String?>(null) }
    var todoDialog by remember { mutableStateOf(false) }
    var editedTodo by remember { mutableStateOf<PeriodTodo?>(null) }
    var showImportConfirmation by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<TrackerData?>(null) }
    var selectedPendingIds by remember { mutableStateOf(setOf<String>()) }
    var selectedTodoIds by remember { mutableStateOf(setOf<String>()) }
    var pendingBillingMoveUndo by remember { mutableStateOf<BillingMoveUndo?>(null) }
    var confirmation by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var showPdfExportDialog by remember { mutableStateOf(false) }
    var pdfExportStartMonth by remember { mutableStateOf(selectedMonth) }
    var pdfExportEndMonth by remember { mutableStateOf(selectedMonth) }
    var pendingPdfExport by remember { mutableStateOf<PdfExportRequest?>(null) }
    var availableUpdate by remember { mutableStateOf<NativeUpdate?>(null) }
    var updateMessage by remember { mutableStateOf("(Up-to-date)") }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<UpdateDownloadProgress?>(null) }
    val coroutineScope = rememberCoroutineScope()

    suspend fun checkForUpdates() {
        isCheckingUpdate = true
        availableUpdate = null
        updateMessage = "Checking GitHub for updates…"
        try {
            val result = checkForNativeUpdate(BuildConfig.VERSION_NAME)
            availableUpdate = result.update
            updateMessage = result.message
        } catch (error: Exception) {
            updateMessage = "Could not check for updates. ${error.message ?: "Check your internet connection and try again."}"
        } finally {
            isCheckingUpdate = false
        }
    }

    fun persist(next: TrackerData): Boolean {
        return try {
            store.save(next)
            data = next
            status = "All changes saved"
            true
        } catch (error: Exception) {
            status = error.message ?: "Could not save changes."
            false
        }
    }

    fun undoBillingMove(undo: BillingMoveUndo) {
        val ids = undo.previousPeriods.keys
        if (persist(data.copy(transactions = data.transactions.map { transaction ->
                if (transaction.id in ids && transaction.billingPeriodStart == undo.targetPeriod) {
                    transaction.copy(billingPeriodStart = undo.previousPeriods[transaction.id])
                } else {
                    transaction
                }
            }))) {
            pendingBillingMoveUndo = null
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri: Uri? ->
        if (uri == null) {
            status = "Backup export cancelled."
        } else {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(backupContents(data)) }
                    ?: error("Android could not open the selected file.")
            }.onSuccess { status = "Backup saved to the selected location." }
                .onFailure { status = "Could not export backup: ${it.message}" }
        }
    }
    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        val request = pendingPdfExport
        pendingPdfExport = null
        if (uri == null) {
            status = "PDF export cancelled."
        } else if (request == null) {
            status = "Could not export PDF: the selected billing cycles were unavailable."
        } else {
            runCatching {
                val pdf = createBillingCyclesPdf(request)
                context.contentResolver.openOutputStream(uri)?.use { output -> output.write(pdf) }
                    ?: error("Android could not open the selected file.")
            }.onSuccess {
                status = "Billing cycle PDF saved."
            }.onFailure { error ->
                status = "Could not export PDF: ${error.message}"
            }
        }
    }
    fun shareBackup() {
        runCatching {
            val backupDirectory = File(context.cacheDir, "backups")
            if (!backupDirectory.exists() && !backupDirectory.mkdirs()) {
                error("Could not create a temporary backup file.")
            }
            val backupFile = File(backupDirectory, "pawbudget-backup-${LocalDate.now()}.pawbudget")
            backupFile.writeText(backupContents(data))
            val backupUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                backupFile,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, backupUri)
                putExtra(Intent.EXTRA_SUBJECT, "PawBudget backup")
                putExtra(Intent.EXTRA_TITLE, "PawBudget backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share PawBudget backup"))
        }.onFailure { status = "Could not share backup: ${it.message}" }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val contents = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Android could not read the selected file.")
                TrackerData.fromBackup(JSONObject(contents))
            }.onSuccess {
                pendingImport = it
                showImportConfirmation = true
            }.onFailure {
                status = "Could not import backup: ${it.message}"
            }
        }
    }

    val periodTransactions = remember(data.transactions, selectedMonth, data.cycleStartDay) {
        transactionsForPeriod(data.transactions, selectedMonth, data.cycleStartDay)
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAt })
    }
    val statementPeriodTransactions = remember(data.transactions, selectedMonth, data.cycleStartDay) {
        transactionsForStatementPeriod(data.transactions, selectedMonth, data.cycleStartDay)
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAt })
    }
    val visiblePeriodTransactions = remember(periodTransactions, data.excludedAccounts) {
        transactionsExcludingAccounts(periodTransactions, data.excludedAccounts.toSet())
    }
    val selectedPendingTransactions = statementPeriodTransactions.filter {
        it.id in selectedPendingIds && it.paymentType == "credit"
    }
    val selectedTodos = data.todos.filter {
        it.periodStart == periodStartLabel(selectedMonth, data.cycleStartDay) && it.id in selectedTodoIds
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(
                    colors.background,
                    colors.surfaceVariant,
                    colors.background,
                ),
            ),
        ),
        contentWindowInsets = WindowInsets(left = 0.dp, top = 0.dp, right = 0.dp, bottom = 0.dp),
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
                color = colors.background,
                contentColor = colors.onSurface,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.24f)),
            ) {
            Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (page == Page.Settings || (page == Page.Transactions && filter != null)) {
                        IconButton(onClick = {
                            filter = null
                            page = Page.Overview
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to overview")
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (page != Page.Settings) {
                                Image(
                                    painter = painterResource(R.drawable.pawbudget_icon),
                                    contentDescription = "Open settings and lists",
                                    modifier = Modifier.size(48.dp).padding(end = 8.dp).clickable { page = Page.Settings },
                                )
                            }
                            Text(if (page == Page.Settings) "Settings & lists" else "PawBudget", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (page != Page.Settings) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        selectedMonth = selectedMonth.minusMonths(1)
                                        selectedPendingIds = emptySet()
                                        selectedTodoIds = emptySet()
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous billing period")
                                }
                                Text(
                                    selectedMonth.format(DateTimeFormatter.ofPattern("MMM yyyy", PhilippinesLocale)),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                                IconButton(
                                    onClick = {
                                        selectedMonth = selectedMonth.plusMonths(1)
                                        selectedPendingIds = emptySet()
                                        selectedTodoIds = emptySet()
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next billing period")
                                }
                            }
                            Text(
                                "${cycleStartDate(selectedMonth, data.cycleStartDay).format(DateFormat)} – ${periodEnd(selectedMonth, data.cycleStartDay).format(DateFormat)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.offset(y = (-3).dp),
                            )
                        }
                    }
                }
            }
            }
        },
        floatingActionButton = {
            when (page) {
                Page.Overview, Page.Transactions -> ExtendedFloatingActionButton(
                    onClick = {
                        editedTransaction = null
                        transactionDialog = true
                    },
                    modifier = Modifier.padding(bottom = 92.dp),
                    containerColor = colors.primary.copy(alpha = 0.85f),
                    contentColor = colors.onPrimary,
                ) { CompactAddFabContent("Transaction") }
                Page.Budgets -> ExtendedFloatingActionButton(
                    onClick = { editedBudget = null; budgetDialog = true },
                    modifier = Modifier.padding(bottom = 92.dp),
                    containerColor = colors.primary.copy(alpha = 0.85f),
                    contentColor = colors.onPrimary,
                ) { CompactAddFabContent("Budget") }
                Page.Todo -> if (selectedTodoIds.isEmpty()) {
                    ExtendedFloatingActionButton(
                        onClick = { editedTodo = null; todoDialog = true },
                        modifier = Modifier.padding(bottom = 92.dp),
                        containerColor = colors.primary.copy(alpha = 0.85f),
                        contentColor = colors.onPrimary,
                    ) { CompactAddFabContent("Task") }
                }
                Page.Pending, Page.Settings -> Unit
            }
        },
        containerColor = Color.Transparent,
        contentColor = colors.onBackground,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (targetState.ordinal > initialState.ordinal) {
                        (slideInHorizontally { it } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it } + fadeOut())
                    } else {
                        (slideInHorizontally { -it } + fadeIn()) togetherWith
                            (slideOutHorizontally { it } + fadeOut())
                    }
                },
                label = "pageTransition",
            ) { visiblePage ->
                when (visiblePage) {
            Page.Overview -> OverviewPage(
                data, visiblePeriodTransactions, selectedMonth,
                onEditExcludedAccounts = { budgetAccountDialog = true },
                onPaidTotals = { accountTotalsPaymentType = "paid" },
                onCreditTotals = { accountTotalsPaymentType = "credit" },
                onCategory = { category -> filter = TransactionFilter(category) { it.category == category }; page = Page.Transactions },
                onAccount = { account -> filter = TransactionFilter(account) { it.account == account }; page = Page.Transactions },
                modifier = Modifier.fillMaxSize(),
            )
            Page.Transactions -> TransactionsPage(
                visiblePeriodTransactions, filter,
                paymentTypeFilter = paymentTypeFilter,
                onPaymentTypeFilter = { paymentTypeFilter = it },
                onClearFilter = { filter = null },
                onEdit = { editedTransaction = it; transactionDialog = true },
                modifier = Modifier.fillMaxSize(),
            )
            Page.Pending -> PendingPage(
                statementPeriodTransactions,
                selectedPendingIds,
                onSelect = { id, selected ->
                    if (!selected) {
                        selectedPendingIds = selectedPendingIds - id
                    } else {
                        val isPaid = statementPeriodTransactions.firstOrNull { it.id == id }?.isPaid
                        val conflictingIds = statementPeriodTransactions
                            .filter { it.paymentType == "credit" && it.isPaid != isPaid }
                            .map { it.id }
                            .toSet()
                        selectedPendingIds = (selectedPendingIds - conflictingIds) + id
                        }
                },
                onEdit = {
                        selectedPendingIds = emptySet()
                        editedTransaction = it
                        transactionDialog = true
                },
                modifier = Modifier.fillMaxSize(),
            )
            Page.Budgets -> BudgetsPage(
                data.budgets.filter { it.periodStart == periodStartLabel(selectedMonth, data.cycleStartDay) },
                onEdit = { editedBudget = it; budgetDialog = true },
                modifier = Modifier.fillMaxSize(),
            )
            Page.Todo -> TodoPage(
                data.todos.filter { it.periodStart == periodStartLabel(selectedMonth, data.cycleStartDay) },
                selectedIds = selectedTodoIds,
                onSelect = { id, selected -> selectedTodoIds = if (selected) selectedTodoIds + id else selectedTodoIds - id },
                onEdit = {
                        selectedTodoIds = emptySet()
                        editedTodo = it
                        todoDialog = true
                },
                modifier = Modifier.fillMaxSize(),
            )
            Page.Settings -> SettingsPage(
                data = data,
                status = status,
                onCycleDay = { day ->
                    val todos = data.todos.map { todo ->
                        val remappedStart = periodStartFor(LocalDate.parse(todo.periodStart), day).toString()
                        todo.copy(periodStart = remappedStart)
                    }
                    if (persist(data.copy(cycleStartDay = day, todos = todos))) {
                        selectedMonth = cycleMonth(LocalDate.now(), day)
                    }
                },
                onAddCategory = { value -> addSettingOption(value, data.categories, "category", { next -> data.copy(categories = next) }, ::persist) },
                onRemoveCategory = { value -> persist(data.copy(categories = data.categories.filterNot { it == value })) },
                onAddAccount = { value -> addSettingOption(value, data.accounts, "account", { next -> data.copy(accounts = next) }, ::persist) },
                onRemoveAccount = { value -> persist(data.copy(accounts = data.accounts.filterNot { it == value })) },
                onExport = {
                    exportLauncher.launch("pawbudget-backup-${LocalDate.now()}.pawbudget")
                },
                onExportPdf = {
                    pdfExportStartMonth = selectedMonth
                    pdfExportEndMonth = selectedMonth
                    showPdfExportDialog = true
                },
                onShare = ::shareBackup,
                onImport = { importLauncher.launch(arrayOf("application/json", "text/json", "application/octet-stream", "*/*")) },
                currentVersion = BuildConfig.VERSION_NAME,
                updateMessage = updateMessage,
                availableUpdate = availableUpdate,
                isCheckingUpdate = isCheckingUpdate,
                isDownloadingUpdate = isDownloadingUpdate,
                downloadProgress = downloadProgress,
                onCheckUpdates = { coroutineScope.launch { checkForUpdates() } },
                onInstallUpdate = {
                    val update = availableUpdate ?: return@SettingsPage
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                        !context.packageManager.canRequestPackageInstalls()
                    ) {
                        val permissionIntent = Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:${context.packageName}"),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(permissionIntent)
                        updateMessage = "Allow PawBudget to install apps in Android settings, then try again."
                    } else {
                        isDownloadingUpdate = true
                        downloadProgress = null
                        updateMessage = "Downloading version ${update.version}…"
                        coroutineScope.launch {
                            try {
                                downloadAndOpenNativeUpdate(context, update) { progress ->
                                    coroutineScope.launch { downloadProgress = progress }
                                }
                                updateMessage = "The Android installer opened. Follow its prompts to finish updating."
                            } catch (error: Exception) {
                                updateMessage = error.message ?: "Could not install the update. Try again."
                            } finally {
                                isDownloadingUpdate = false
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
                }
            }
            if (page == Page.Pending && selectedPendingTransactions.isNotEmpty()) {
                val selectionIsPaid = selectedPendingTransactions.first().isPaid
                SelectionActionBar(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 92.dp),
                    selectedCount = selectedPendingTransactions.size,
                    totalAmount = selectedPendingTransactions.sumOf { it.amount },
                    secondaryInfo = null,
                    primaryAction = if (selectionIsPaid) "Mark unpaid" else "Mark paid",
                    onPrimaryAction = {
                        val markPaid = !selectionIsPaid
                        val ids = selectedPendingTransactions.map { it.id }.toSet()
                        if (persist(data.copy(transactions = data.transactions.map {
                                if (it.id in ids) it.copy(isPaid = markPaid) else it
                            }))) selectedPendingIds = emptySet()
                    },
                    secondaryAction = if (selectionIsPaid) null else "Next billing",
                    onSecondaryAction = if (selectionIsPaid) null else {
                        {
                            val targetPeriod = periodStartLabel(selectedMonth.plusMonths(1), data.cycleStartDay)
                            val moving = selectedPendingTransactions.filterNot { it.isPaid }
                            val undo = BillingMoveUndo(
                                previousPeriods = moving.associate { it.id to it.billingPeriodStart },
                                targetPeriod = targetPeriod,
                            )
                            if (moving.isNotEmpty() && persist(data.copy(transactions = data.transactions.map {
                                    if (it.id in undo.previousPeriods) it.copy(billingPeriodStart = targetPeriod) else it
                                }))) {
                                pendingBillingMoveUndo = undo
                                selectedPendingIds = emptySet()
                            }
                        }
                    },
                    onClearSelection = { selectedPendingIds = emptySet() },
                    onUndoMove = pendingBillingMoveUndo?.let { undo -> { undoBillingMove(undo) } },
                )
            }
            if (page == Page.Pending && selectedPendingTransactions.isEmpty() && pendingBillingMoveUndo != null) {
                UndoMoveButton(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 92.dp),
                    onClick = { pendingBillingMoveUndo?.let(::undoBillingMove) },
                )
            }
            if (page == Page.Todo && selectedTodos.isNotEmpty()) {
                val remainingBudget = budgetRemaining(
                    data.budgets.filter { it.periodStart == periodStartLabel(selectedMonth, data.cycleStartDay) }.sumOf { it.amount },
                    periodTransactions,
                    data.excludedAccounts.toSet(),
                )
                SelectionActionBar(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 92.dp),
                    selectedCount = selectedTodos.size,
                    totalAmount = selectedTodos.sumOf { it.amount ?: 0.0 },
                    secondaryInfo = "Budget after tasks · ${money(budgetAfterSelectedTodos(remainingBudget, selectedTodos))}",
                    primaryAction = if (selectedTodos.all { it.completed }) "Mark not done" else "Mark done",
                    onPrimaryAction = {
                        val completed = !selectedTodos.all { it.completed }
                        val ids = selectedTodos.map { it.id }.toSet()
                        if (persist(data.copy(todos = data.todos.map {
                                if (it.id in ids) it.copy(completed = completed) else it
                            }))) selectedTodoIds = emptySet()
                    },
                    secondaryAction = null,
                    onSecondaryAction = null,
                    onClearSelection = { selectedTodoIds = emptySet() },
                )
            }
            if (page != Page.Settings) {
                val navigationShape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 24.dp)
                        .fillMaxWidth()
                        .height(72.dp)
                        .background(colors.surface.copy(alpha = 0.85f), navigationShape)
                        .border(
                            BorderStroke(1.dp, colors.outline.copy(alpha = 0.24f)),
                            navigationShape,
                        ),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(Page.Overview, Page.Transactions, Page.Pending, Page.Budgets, Page.Todo).forEach { item ->
                            FloatingNavigationItem(
                                item = item,
                                selected = page == item,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    page = item
                                    if (item != Page.Transactions) filter = null
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPdfExportDialog) {
        BillingCycleExportDialog(
            startMonth = pdfExportStartMonth,
            endMonth = pdfExportEndMonth,
            cycleStartDay = data.cycleStartDay,
            onStartMonthChange = { pdfExportStartMonth = it },
            onEndMonthChange = { pdfExportEndMonth = it },
            onDismiss = { showPdfExportDialog = false },
            onExport = { startMonth, endMonth ->
                pendingPdfExport = PdfExportRequest(data, startMonth, endMonth)
                showPdfExportDialog = false
                val fileName = if (startMonth == endMonth) {
                    "pawbudget-${startMonth}.pdf"
                } else {
                    "pawbudget-${startMonth}-to-${endMonth}.pdf"
                }
                pdfExportLauncher.launch(fileName)
            },
        )
    }

    confirmation?.let { (message, confirmAction) ->
        AlertDialog(
            onDismissRequest = { confirmation = null },
            title = { Text("Confirm deletion") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { confirmAction(); confirmation = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text("Cancel") } },
        )
    }

    if (transactionDialog) {
        TransactionEditor(
            initial = editedTransaction,
            categories = data.categories,
            accounts = data.accounts,
            defaultDate = LocalDate.now().takeIf {
                it >= cycleStartDate(selectedMonth, data.cycleStartDay) &&
                    it <= periodEnd(selectedMonth, data.cycleStartDay)
            }?.toString() ?: cycleStartDate(selectedMonth, data.cycleStartDay).toString(),
            onDismiss = { transactionDialog = false },
            onSave = { date, description, amount, category, account, paymentType ->
                val existing = editedTransaction
                val transaction = Transaction(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    date = date,
                    description = description.trim(),
                    category = category,
                    amount = amount,
                    account = account,
                    paymentType = paymentType,
                    isPaid = paymentType == "paid" || (existing?.paymentType == "credit" && existing.isPaid),
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                    billingPeriodStart = existing?.billingPeriodStart,
                )
                val transactions = if (existing == null) data.transactions + transaction else
                    data.transactions.map { if (it.id == existing.id) transaction else it }
                if (persist(data.copy(transactions = transactions))) transactionDialog = false
            },
            onDelete = editedTransaction?.let { item ->
                {
                    confirmation = "Delete \"${item.description}\"?" to {
                        if (persist(data.copy(transactions = data.transactions.filterNot { it.id == item.id }))) {
                            transactionDialog = false
                        }
                    }
                }
            },
        )
    }
    accountTotalsPaymentType?.let { paymentType ->
        val accountTotals = visiblePeriodTransactions
            .filter { it.paymentType == paymentType }
            .groupBy { it.account }
            .mapValues { (_, rows) -> rows.sumOf { it.amount } }
            .toList()
            .sortedBy { it.first.lowercase(Locale.ROOT) }
        AccountTotalsDialog(
            title = if (paymentType == "credit") "Credit used by account" else "Paid directly by account",
            totals = accountTotals,
            onDismiss = { accountTotalsPaymentType = null },
        )
    }
    if (budgetDialog) {
        BudgetEditor(
            initial = editedBudget,
            defaultPeriod = periodStartLabel(selectedMonth, data.cycleStartDay),
            onDismiss = { budgetDialog = false },
            onDelete = editedBudget?.let { item ->
                {
                    confirmation = "Delete the budget from ${item.person}?" to {
                        if (persist(data.copy(budgets = data.budgets.filterNot { it.id == item.id }))) {
                            budgetDialog = false
                        }
                    }
                }
            },
            onSave = { person, amount ->
                val existing = editedBudget
                val budget = Budget(existing?.id ?: UUID.randomUUID().toString(), existing?.periodStart ?: periodStartLabel(selectedMonth, data.cycleStartDay), person.trim(), amount)
                val budgets = if (existing == null) data.budgets + budget else data.budgets.map { if (it.id == existing.id) budget else it }
                if (persist(data.copy(budgets = budgets))) budgetDialog = false
            },
        )
    }
    if (budgetAccountDialog) {
        BudgetAccountExclusionDialog(
            accounts = (data.accounts + data.transactions.map { it.account }).distinct().sorted(),
            excludedAccounts = data.excludedAccounts.toSet(),
            title = "Exclude accounts",
            description = "Excluded accounts do not count toward budget remaining or total used and are hidden from overview charts and transaction history.",
            onDismiss = { budgetAccountDialog = false },
            onSave = { excludedAccounts ->
                if (persist(data.copy(excludedAccounts = excludedAccounts.sorted()))) {
                    budgetAccountDialog = false
                }
            },
        )
    }
    if (todoDialog) {
        TodoEditor(
            initial = editedTodo,
            onDismiss = { todoDialog = false },
            onDelete = editedTodo?.let { item ->
                {
                    confirmation = "Delete \"${item.title}\"?" to {
                        if (persist(data.copy(todos = data.todos.filterNot { it.id == item.id }))) {
                            todoDialog = false
                        }
                    }
                }
            },
            onSave = { title, amount ->
                val existing = editedTodo
                val todo = PeriodTodo(
                    existing?.id ?: UUID.randomUUID().toString(),
                    title.trim(),
                    existing?.completed ?: false,
                    existing?.periodStart ?: periodStartLabel(selectedMonth, data.cycleStartDay),
                    amount,
                )
                val todos = if (existing == null) data.todos + todo else data.todos.map { if (it.id == existing.id) todo else it }
                if (persist(data.copy(todos = todos))) todoDialog = false
            },
        )
    }
    if (showImportConfirmation) {
        AlertDialog(
            onDismissRequest = { showImportConfirmation = false; pendingImport = null },
            title = { Text("Replace tracker data?") },
            text = { Text("Importing this backup replaces all PawBudget data currently saved in this app. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport?.let { imported ->
                        if (persist(imported)) {
                            pendingBillingMoveUndo = null
                            selectedMonth = cycleMonth(LocalDate.now(), imported.cycleStartDay)
                            filter = null
                            selectedPendingIds = emptySet()
                            selectedTodoIds = emptySet()
                            page = Page.Overview
                            status = "Backup imported. This app now has the selected file's data."
                        }
                    }
                    showImportConfirmation = false
                    pendingImport = null
                }) { Text("Replace data") }
            },
            dismissButton = {
                TextButton(onClick = { showImportConfirmation = false; pendingImport = null }) { Text("Cancel") }
            },
        )
    }
}

private fun addSettingOption(
    value: String,
    existing: List<String>,
    label: String,
    update: (List<String>) -> TrackerData,
    persist: (TrackerData) -> Boolean,
) {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return
    if (existing.any { it.equals(trimmed, ignoreCase = true) }) return
    persist(update((existing + trimmed).sortedBy { it.lowercase(Locale.ROOT) }))
}

@Composable
private fun OverviewPage(
    data: TrackerData,
    transactions: List<Transaction>,
    month: YearMonth,
    onEditExcludedAccounts: () -> Unit,
    onPaidTotals: () -> Unit,
    onCreditTotals: () -> Unit,
    onCategory: (String) -> Unit,
    onAccount: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val chartColors = listOf(
        colors.primary,
        colors.secondary,
        colors.tertiary,
        Color(0xFFB88C3A),
        Color(0xFF6B9A8B),
    )
    val totalUsedAmount = totalUsed(transactions, data.excludedAccounts.toSet())
    val paid = transactions.filter { it.paymentType == "paid" }.sumOf { it.amount }
    val credit = transactions.filter { it.paymentType == "credit" }.sumOf { it.amount }
    val budgets = data.budgets.filter { it.periodStart == periodStartLabel(month, data.cycleStartDay) }
    val budgetTotal = budgets.sumOf { it.amount }
    val remaining = budgetRemaining(budgetTotal, transactions, data.excludedAccounts.toSet())
    val categoryTotals = transactions.groupBy { it.category }.mapValues { (_, rows) -> rows.sumOf { it.amount } }
        .toList().sortedByDescending { it.second }
    val accountTotals = transactions.groupBy { it.account }.mapValues { (_, rows) -> rows.sumOf { it.amount } }
        .toList().sortedByDescending { it.second }

    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 120.dp),
    ) {
        item {
            Column(Modifier.padding(bottom = 4.dp)) {
                Text("YOUR MONEY, IN FOCUS", style = MaterialTheme.typography.labelSmall, color = colors.primary, fontWeight = FontWeight.Bold)
                Text("Monthly overview", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text("A clear picture of where your money went this billing period.", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryCard(
                        "Budget remaining",
                        money(remaining),
                        "${money(budgetTotal)} total budget",
                        colors.primary,
                        colors.onPrimary,
                        Modifier.weight(1f),
                        onEdit = onEditExcludedAccounts,
                    )
                    SummaryCard(
                        "Total used",
                        money(totalUsedAmount),
                        "Paid and credit spending",
                        colors.secondary,
                        colors.onSecondary,
                        Modifier.weight(1f),
                        onEdit = onEditExcludedAccounts,
                        editDescription = "Edit excluded accounts",
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryCard(
                        "Paid directly",
                        money(paid),
                        "Debit, cash, and paid purchases",
                        colors.surface,
                        colors.onSurface,
                        Modifier.weight(1f),
                        onClick = onPaidTotals,
                    )
                    SummaryCard(
                        "Credit used",
                        money(credit),
                        "Charged to your credit accounts",
                        colors.tertiary,
                        colors.onTertiary,
                        Modifier.weight(1f),
                        onClick = onCreditTotals,
                    )
                }
            }
        }
        item {
            CardBlock {
                SectionTitle("Spending by category")
                if (categoryTotals.isEmpty()) {
                    Text("No spending for this billing period yet.", color = colors.onSurfaceVariant)
                } else {
                    categoryTotals.forEachIndexed { index, (name, amount) ->
                        ChartBar(name, amount, categoryTotals.maxOf { it.second }, chartColors[index % chartColors.size], onClick = { onCategory(name) })
                    }
                }
            }
        }
        item {
            CardBlock {
                SectionTitle("Spending by account")
                if (accountTotals.isEmpty()) {
                    Text("No account activity for this billing period yet.", color = colors.onSurfaceVariant)
                } else {
                    accountTotals.forEachIndexed { index, (name, amount) ->
                        ChartBar(name, amount, accountTotals.maxOf { it.second }, chartColors[(index + 1) % chartColors.size], onClick = { onAccount(name) })
                    }
                }
            }
        }
        item {
            val year = LocalDate.now().year
            val monthly = (1..12).map { monthNumber ->
                val chartMonth = YearMonth.of(year, monthNumber).let { if (data.cycleStartDay == 1) it else it.minusMonths(1) }
                transactionsForYearPeriod(
                    data.transactions,
                    chartMonth,
                    data.cycleStartDay,
                    data.excludedAccounts.toSet(),
                ).sumOf { it.amount }
            }
            CardBlock {
                SectionTitle("Spending this year $year")
                Row(Modifier.fillMaxWidth().height(126.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                    monthly.forEachIndexed { index, amount ->
                        val barFraction = if (monthly.maxOrNull() == 0.0) 0.03f else (amount / monthly.maxOrNull()!!).toFloat().coerceAtLeast(0.03f)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
                                Box(Modifier.fillMaxWidth(0.66f).fillMaxHeight(barFraction).clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)).background(if (index % 2 == 0) colors.primary else colors.secondary))
                            }
                            Text(
                                YearMonth.of(year, index + 1).month.name.take(3),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun transactionsForYearPeriod(
    transactions: List<Transaction>,
    month: YearMonth,
    day: Int,
    excludedAccounts: Set<String>,
): List<Transaction> {
    return transactionsExcludingAccounts(transactionsForPeriod(transactions, month, day), excludedAccounts)
}

@Composable
private fun SummaryCard(
    title: String,
    amount: String,
    caption: String,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    editDescription: String = "Edit excluded accounts",
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Card(
        modifier.fillMaxWidth().height(124.dp)
            .border(BorderStroke(1.dp, colors.outline.copy(alpha = 0.38f)), shape)
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = background,
            contentColor = contentColor,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                if (onEdit != null) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = editDescription, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Text(amount, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp), maxLines = 1, softWrap = false)
            Text(caption, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp), color = contentColor.copy(alpha = 0.78f), maxLines = 2)
        }
    }
}

@Composable
private fun AccountTotalsDialog(
    title: String,
    totals: List<Pair<String, Double>>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (totals.isEmpty()) {
                Text("No matching transactions for this billing period.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(
                    Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    totals.forEach { (account, amount) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(account, modifier = Modifier.weight(1f))
                            Text(money(amount), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun CompactAddFabContent(label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.dp)) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(label)
    }
}

@Composable
private fun BillingCycleExportDialog(
    startMonth: YearMonth,
    endMonth: YearMonth,
    cycleStartDay: Int,
    onStartMonthChange: (YearMonth) -> Unit,
    onEndMonthChange: (YearMonth) -> Unit,
    onDismiss: () -> Unit,
    onExport: (YearMonth, YearMonth) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export billing cycles") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "Choose the first and last billing cycles to include. Each cycle will start on the billing day set in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                BillingCycleMonthSelector(
                    label = "From",
                    month = startMonth,
                    cycleStartDay = cycleStartDay,
                    onPrevious = { onStartMonthChange(startMonth.minusMonths(1)) },
                    onNext = {
                        val next = startMonth.plusMonths(1)
                        onStartMonthChange(next)
                        if (next > endMonth) onEndMonthChange(next)
                    },
                )
                BillingCycleMonthSelector(
                    label = "Through",
                    month = endMonth,
                    cycleStartDay = cycleStartDay,
                    canGoPrevious = endMonth > startMonth,
                    onPrevious = { onEndMonthChange(endMonth.minusMonths(1)) },
                    onNext = { onEndMonthChange(endMonth.plusMonths(1)) },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onExport(startMonth, endMonth) },
                enabled = endMonth >= startMonth,
            ) {
                Text("Choose save location")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun BillingCycleMonthSelector(
    label: String,
    month: YearMonth,
    cycleStartDay: Int,
    canGoPrevious: Boolean = true,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, enabled = canGoPrevious, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous $label billing cycle")
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    month.format(DateTimeFormatter.ofPattern("MMM yyyy", PhilippinesLocale)),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${cycleStartDate(month, cycleStartDay).format(DateFormat)} – ${periodEnd(month, cycleStartDay).format(DateFormat)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next $label billing cycle")
            }
        }
    }
}

private fun createBillingCyclesPdf(request: PdfExportRequest): ByteArray {
    require(request.endMonth >= request.startMonth) { "The last billing cycle must not be before the first." }
    val document = PdfDocument()
    val output = ByteArrayOutputStream()
    var pageNumber = 0
    try {
        var month = request.startMonth
        while (month <= request.endMonth) {
            val transactions = transactionsForStatementPeriod(
                request.data.transactions,
                month,
                request.data.cycleStartDay,
            ).sortedWith(compareBy<Transaction> { it.date }.thenBy { it.createdAt })
            var transactionIndex = 0
            var continuation = false
            do {
                pageNumber += 1
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                val ink = AndroidColor.rgb(31, 41, 58)
                val muted = AndroidColor.rgb(91, 105, 127)
                val line = AndroidColor.rgb(222, 228, 237)
                val accent = AndroidColor.rgb(66, 105, 200)
                val regular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ink
                    textSize = 10f
                    typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                }
                val small = Paint(regular).apply {
                    color = muted
                    textSize = 8.5f
                }
                val heading = Paint(regular).apply {
                    textSize = 19f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                }
                val subheading = Paint(regular).apply {
                    textSize = 11f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                }
                val amountPaint = Paint(subheading).apply {
                    textAlign = Paint.Align.RIGHT
                }

                canvas.drawText("PawBudget", 40f, 42f, heading)
                val cycleLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", PhilippinesLocale))
                canvas.drawText(
                    if (continuation) "$cycleLabel · continued" else cycleLabel,
                    40f,
                    63f,
                    subheading,
                )
                canvas.drawText(
                    "${cycleStartDate(month, request.data.cycleStartDay).format(DateFormat)} – " +
                        periodEnd(month, request.data.cycleStartDay).format(DateFormat),
                    40f,
                    79f,
                    small,
                )
                canvas.drawLine(40f, 92f, 555f, 92f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = line
                    strokeWidth = 1f
                })

                var y = 112f
                if (!continuation) {
                    val credit = transactions.filter { it.paymentType == "credit" }
                    val metrics = listOf(
                        "Total spending" to transactions.sumOf { it.amount },
                        "Paid directly" to transactions.filter { it.paymentType != "credit" }.sumOf { it.amount },
                        "Credit paid" to credit.filter { it.isPaid }.sumOf { it.amount },
                        "Credit pending" to credit.filterNot { it.isPaid }.sumOf { it.amount },
                    )
                    canvas.drawText("Summary", 40f, y, subheading)
                    y += 12f
                    val cellWidth = 250f
                    metrics.forEachIndexed { index, (label, amount) ->
                        val column = index % 2
                        val row = index / 2
                        val left = 40f + column * 265f
                        val top = y + row * 42f
                        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.rgb(243, 246, 251)
                        }
                        canvas.drawRoundRect(left, top, left + cellWidth, top + 36f, 6f, 6f, fill)
                        canvas.drawText(label, left + 10f, top + 14f, small)
                        canvas.drawText(money(amount), left + 10f, top + 29f, subheading)
                    }
                    y += 88f
                } else {
                    y += 8f
                }

                canvas.drawText("Transactions", 40f, y, subheading)
                y += 18f
                canvas.drawText("Date", 40f, y, small)
                canvas.drawText("Description", 125f, y, small)
                canvas.drawText("Amount", 555f, y, amountPaint.apply { color = muted })
                y += 8f
                canvas.drawLine(40f, y, 555f, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = line
                    strokeWidth = 0.8f
                })
                y += 5f

                if (transactions.isEmpty() && !continuation) {
                    canvas.drawText("No transactions in this billing cycle.", 40f, y + 18f, small)
                } else {
                    while (transactionIndex < transactions.size && y + 43f <= 790f) {
                        val transaction = transactions[transactionIndex]
                        canvas.drawText(displayDate(transaction.date), 40f, y + 14f, small)
                        canvas.drawText(
                            fitPdfText(transaction.description, regular, 315f),
                            125f,
                            y + 14f,
                            regular,
                        )
                        canvas.drawText(money(transaction.amount), 555f, y + 14f, amountPaint.apply { color = ink })
                        val paymentStatus = if (transaction.paymentType == "credit") {
                            if (transaction.isPaid) "Credit · Paid" else "Credit · Pending"
                        } else {
                            "Paid directly"
                        }
                        val details = "${transaction.category} · ${transaction.account} · $paymentStatus"
                        canvas.drawText(fitPdfText(details, small, 410f), 125f, y + 29f, small)
                        y += 38f
                        canvas.drawLine(40f, y, 555f, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = line
                            strokeWidth = 0.5f
                        })
                        y += 5f
                        transactionIndex += 1
                    }
                }
                canvas.drawText("PawBudget · Page $pageNumber", 40f, 820f, small)
                document.finishPage(page)
                continuation = true
            } while (transactionIndex < transactions.size)
            month = month.plusMonths(1)
        }
        document.writeTo(output)
        return output.toByteArray()
    } finally {
        document.close()
    }
}

private fun fitPdfText(value: String, paint: Paint, maxWidth: Float): String {
    if (paint.measureText(value) <= maxWidth) return value
    var end = value.length
    while (end > 0 && paint.measureText(value.substring(0, end) + "…") > maxWidth) end--
    return if (end == 0) "" else value.substring(0, end) + "…"
}

@Composable
private fun FloatingNavigationItem(
    item: Page,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxHeight().clickable(
            interactionSource = null,
            indication = null,
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            item.symbol,
            color = if (selected) colors.primary else colors.onSurface,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
        Text(
            item.label,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            maxLines = 1,
        )
    }
}

@Composable
private fun BudgetAccountExclusionDialog(
    accounts: List<String>,
    excludedAccounts: Set<String>,
    title: String,
    description: String,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit,
) {
    var selected by remember(excludedAccounts) { mutableStateOf(excludedAccounts) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (accounts.isEmpty()) {
                Text("Add an account or transaction first to exclude it.")
            } else {
                Column(
                    Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(description)
                    accounts.forEach { account ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                selected = if (account in selected) selected - account else selected + account
                            }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = account in selected,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + account else selected - account
                                },
                            )
                            Text(account, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ChartBar(name: String, amount: Double, maximum: Double, color: Color, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(vertical = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text(money(amount), style = MaterialTheme.typography.bodySmall)
        }
        Box(Modifier.fillMaxWidth().padding(top = 5.dp).height(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth((amount / maximum).toFloat().coerceIn(0f, 1f)).height(7.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun TransactionsPage(
    transactions: List<Transaction>,
    filter: TransactionFilter?,
    paymentTypeFilter: String?,
    onPaymentTypeFilter: (String?) -> Unit,
    onClearFilter: () -> Unit,
    onEdit: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = transactions.filter { transaction ->
        (filter == null || filter.matches(transaction)) &&
            (paymentTypeFilter == null || transaction.paymentType == paymentTypeFilter)
    }
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 120.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SectionTitle(
                    "All Transactions",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                )
                FilterChip(
                    selected = paymentTypeFilter == "paid",
                    onClick = { onPaymentTypeFilter(if (paymentTypeFilter == "paid") null else "paid") },
                    label = { Text("Cash") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = Color.White,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                )
                FilterChip(
                    selected = paymentTypeFilter == "credit",
                    onClick = { onPaymentTypeFilter(if (paymentTypeFilter == "credit") null else "credit") },
                    label = { Text("Credit") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = Color.White,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
            filter?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Filtered: ${it.label}", color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClearFilter) { Text("Clear") }
                }
            }
        }
        if (visible.isEmpty()) {
            item {
                EmptyMessage(
                    if (filter == null && paymentTypeFilter == null) "No transactions in this billing period."
                    else "No matching transactions.",
                )
            }
        }
        items(visible, key = { it.id }) { transaction ->
            TransactionCard(transaction) { onEdit(transaction) }
        }
    }
}

@Composable
private fun TransactionCard(transaction: Transaction, onClick: () -> Unit) {
    CardBlock(modifier = Modifier.clickable(interactionSource = null, indication = null, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(transaction.description, fontWeight = FontWeight.SemiBold)
                Text("${transaction.category} · ${transaction.account}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${displayDate(transaction.date)} · ${if (transaction.paymentType == "credit") "Credit${if (transaction.isPaid) " · Paid" else " · Pending"}" else "Paid"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(money(transaction.amount), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PendingPage(
    transactions: List<Transaction>,
    selectedIds: Set<String>,
    onSelect: (String, Boolean) -> Unit,
    onEdit: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unpaid = transactions.filter { it.paymentType == "credit" && !it.isPaid }
    val paid = transactions.filter { it.paymentType == "credit" && it.isPaid }
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 120.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionTitle(
                    "Pending Payments",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    "${unpaid.size} unpaid · ${money(unpaid.sumOf { it.amount })}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
        if (unpaid.isEmpty()) item { EmptyMessage("No pending credit payments for this billing period.") }
        items(unpaid, key = { "unpaid-${it.id}" }) { item ->
            CreditPaymentCard(item, selectedIds.contains(item.id), { onSelect(item.id, it) }) { onEdit(item) }
        }
        if (paid.isNotEmpty()) item { SectionTitle("Paid credit transactions") }
        items(paid, key = { "paid-${it.id}" }) { item ->
            CreditPaymentCard(item, selectedIds.contains(item.id), { onSelect(item.id, it) }) { onEdit(item) }
        }
    }
}

@Composable
private fun CreditPaymentCard(item: Transaction, selected: Boolean, onSelect: (Boolean) -> Unit, onClick: () -> Unit) {
    CardBlock(
        background = if (item.isPaid) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        contentPadding = 10.dp,
        spacing = 2.dp,
        modifier = Modifier.clickable(interactionSource = null, indication = null, onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = selected, onCheckedChange = onSelect)
            Column(
                Modifier.weight(1f).padding(start = 4.dp, end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    item.description,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (item.isPaid) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (item.isPaid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    "${item.category} · ${item.account}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    displayDate(item.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            Text(money(item.amount), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun BudgetsPage(
    budgets: List<Budget>,
    onEdit: (Budget) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 120.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Budgets", modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${budgets.size} · ${money(budgets.sumOf { it.amount })}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
        if (budgets.isEmpty()) item { EmptyMessage("No budgets for this billing period yet.") }
        items(budgets, key = { it.id }) { budget ->
            CardBlock(modifier = Modifier.clickable { onEdit(budget) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(budget.person, fontWeight = FontWeight.SemiBold)
                        Text("Budget for ${displayDate(budget.periodStart)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(money(budget.amount), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TodoPage(
    todos: List<PeriodTodo>,
    selectedIds: Set<String>,
    onSelect: (String, Boolean) -> Unit,
    onEdit: (PeriodTodo) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 120.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionTitle(
                    "To-do List",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    "${todos.count { !it.completed }} remaining · ${todos.count { it.completed }} completed",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
        if (todos.isEmpty()) item { EmptyMessage("No tasks for this billing period yet. Add one to get started.") }
        items(todos.sortedBy { it.completed }, key = { it.id }) { todo ->
            CardBlock(
                background = if (todo.completed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                contentPadding = 10.dp,
                spacing = 2.dp,
                modifier = Modifier.clickable { onEdit(todo) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = todo.id in selectedIds, onCheckedChange = { onSelect(todo.id, it) })
                    Text(
                        todo.title,
                        color = if (todo.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    todo.amount?.let { Text(money(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(
    data: TrackerData,
    status: String,
    onCycleDay: (Int) -> Unit,
    onAddCategory: (String) -> Unit,
    onRemoveCategory: (String) -> Unit,
    onAddAccount: (String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onExport: () -> Unit,
    onExportPdf: () -> Unit,
    onShare: () -> Unit,
    onImport: () -> Unit,
    currentVersion: String,
    updateMessage: String,
    availableUpdate: NativeUpdate?,
    isCheckingUpdate: Boolean,
    isDownloadingUpdate: Boolean,
    downloadProgress: UpdateDownloadProgress?,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var categoryText by remember { mutableStateOf("") }
    var accountText by remember { mutableStateOf("") }
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 24.dp),
    ) {
        item {
            CardBlock {
                SectionTitle("Android updates")
                val versionStatus = when {
                    availableUpdate != null -> "(Update available)"
                    isCheckingUpdate -> "(Checking…)"
                    updateMessage == "(Up-to-date)" || updateMessage == "This app is up to date." -> "(Up-to-date)"
                    else -> updateMessage
                }
                Text("Current Version: $currentVersion $versionStatus", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                Text("Vibe Coded by: Gabriel Royo Jr.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                downloadProgress?.let { progress ->
                    if (progress.percent == null) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(
                            progress = { progress.percent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(
                        "Downloading update · ${formatMegabytes(progress.downloadedBytes)}" +
                            if (progress.totalBytes > 0) " of ${formatMegabytes(progress.totalBytes)} (${progress.percent ?: 0}%)"
                            else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCheckUpdates,
                        enabled = !isCheckingUpdate && !isDownloadingUpdate,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (isCheckingUpdate) "Checking…" else "Check for updates")
                    }
                    if (availableUpdate != null) {
                        Button(
                            onClick = onInstallUpdate,
                            enabled = !isDownloadingUpdate,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (isDownloadingUpdate) "Downloading…" else "Install ${availableUpdate.version}")
                        }
                    }
                }
            }
        }
        item {
                CardBlock {
                    SectionTitle("Billing cycle")
                    Text("Choose the day each monthly billing period starts. Short months use their last day.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                            Text("Starts on the ${ordinal(data.cycleStartDay)} of each month")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 360.dp)) {
                            (1..31).forEach { day ->
                                DropdownMenuItem(
                                    text = { Text(if (day == 31) "31st (last day in short months)" else "${ordinal(day)} of each month") },
                                    onClick = { onCycleDay(day); expanded = false },
                                )
                            }
                        }
                    }
                }
        }
        item {
                CardBlock {
                    SectionTitle("Backup and restore")
                    Text("Export a .pawbudget backup or share it through a messaging app. Imports support PawBudget backups and older JSON files.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Export") }
                        OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) { Text("Share") }
                        OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Import") }
                    }
                    OutlinedButton(
                        onClick = onExportPdf,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        Text("Export PDF")
                    }
                    Text(status, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                }
        }
        item {
                SettingsListCard("Categories", data.categories, categoryText, { categoryText = it }, onAddCategory, onRemoveCategory) {
                    categoryText = ""
                }
        }
        item {
                SettingsListCard("Accounts", data.accounts, accountText, { accountText = it }, onAddAccount, onRemoveAccount) {
                    accountText = ""
                }
        }
        item {
                Column(Modifier.padding(horizontal = 4.dp)) {
                Text("PawBudget saves your data only on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                Text("Keep a backup before uninstalling.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SettingsListCard(
    title: String,
    values: List<String>,
    input: String,
    onInput: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    afterAdd: () -> Unit,
) {
    CardBlock {
        SectionTitle(title)
        val itemLabel = if (title == "Categories") "Category" else "Account"
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, onInput, modifier = Modifier.weight(1f), label = { Text("Add $itemLabel") }, singleLine = true)
            IconButton(onClick = { onAdd(input); afterAdd() }, enabled = input.isNotBlank()) {
                Icon(Icons.Default.Add, "Add $itemLabel")
            }
        }
        if (values.isEmpty()) Text("No ${title.lowercase()} yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        values.forEach { item ->
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(item, Modifier.weight(1f))
                IconButton(onClick = { onRemove(item) }) {
                    Icon(Icons.Default.Delete, "Remove $item", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionEditor(
    initial: Transaction?,
    categories: List<String>,
    accounts: List<String>,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String, String, String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var date by remember(initial) { mutableStateOf(initial?.date ?: defaultDate) }
    var amountText by remember(initial) { mutableStateOf(initial?.amount?.toString().orEmpty()) }
    var category by remember(initial, categories) { mutableStateOf(initial?.category ?: categories.firstOrNull().orEmpty()) }
    var account by remember(initial, accounts) { mutableStateOf(initial?.account ?: accounts.firstOrNull().orEmpty()) }
    var paymentType by remember(initial) { mutableStateOf(initial?.paymentType ?: "paid") }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add transaction" else "Edit transaction") },
        text = {
            Column(Modifier.heightIn(max = 570.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    date,
                    { date = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Date") },
                    trailingIcon = {
                        TextButton(onClick = { showDatePicker = true }) { Text("Choose") }
                    },
                    singleLine = true,
                )
                OutlinedTextField(
                    description,
                    { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Description") },
                    singleLine = true,
                )
                OutlinedTextField(
                    amountText,
                    { amountText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Amount (PHP)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                SelectionField("Category", category, categories, { category = it })
                SelectionField("Account Used", account, accounts, { account = it })
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Payment Type")
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Paid", "Credit").forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = paymentType == label.lowercase(),
                                onClick = { paymentType = label.lowercase() },
                                shape = SegmentedButtonDefaults.itemShape(index, 2),
                            ) {
                                Text(label)
                            }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = {
                    val amount = amountText.toDoubleOrNull()
                    val validDate = runCatching { LocalDate.parse(date) }.isSuccess
                    if (description.isBlank() || !validDate || amount == null || !amount.isFinite() || amount <= 0 || category.isBlank() || account.isBlank()) {
                        error = "Enter a valid date, description, category, account, and amount greater than zero."
                    } else {
                        onSave(date, description, amount, category, account, paymentType)
                    }
                }) { Text("Save") }
            }
        },
        dismissButton = {},
    )
    if (showDatePicker) {
        val initialDate = runCatching { LocalDate.parse(date) }.getOrDefault(LocalDate.now())
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        date = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text("Select date") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun BudgetEditor(
    initial: Budget?,
    defaultPeriod: String,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (String, Double) -> Unit,
) {
    var person by remember(initial) { mutableStateOf(initial?.person.orEmpty()) }
    var amountText by remember(initial) { mutableStateOf(initial?.amount?.toString().orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add budget" else "Edit budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Billing period starting ${displayDate(initial?.periodStart ?: defaultPeriod)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(person, { person = it }, label = { Text("Person") }, singleLine = true)
                OutlinedTextField(amountText, { amountText = it }, label = { Text("Amount (PHP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (person.isBlank() || amount == null || !amount.isFinite() || amount <= 0) error = "Enter a name and a budget amount greater than zero."
                    else onSave(person, amount)
                }) { Text("Save") }
            }
        },
        dismissButton = {},
    )
}

@Composable
private fun TodoEditor(
    initial: PeriodTodo?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (String, Double?) -> Unit,
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by remember(initial) { mutableStateOf(initial?.amount?.toString().orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add task" else "Edit task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it.take(120) }, label = { Text("Task") }, singleLine = true)
                OutlinedTextField(
                    amountText,
                    { amountText = it },
                    label = { Text("Amount (optional, PHP)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (title.isBlank()) {
                        error = "A task cannot have an empty title."
                    } else if (amountText.isNotBlank() && (amount == null || !amount.isFinite() || amount <= 0)) {
                        error = "Enter an amount greater than zero, or leave it blank."
                    } else {
                        onSave(title, amount)
                    }
                }) { Text("Save") }
            }
        },
        dismissButton = {},
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionField(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            enabled = options.isNotEmpty(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false })
            }
        }
    }
}

@Composable
private fun CardBlock(
    background: Color? = null,
    contentPadding: androidx.compose.ui.unit.Dp = 14.dp,
    spacing: androidx.compose.ui.unit.Dp = 6.dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Card(
        modifier = modifier.fillMaxWidth().border(
            BorderStroke(1.dp, colors.outline.copy(alpha = 0.38f)),
            shape,
        ),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = background ?: colors.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(Modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}

@Composable
private fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
) {
    Text(title, modifier = modifier, style = style, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun SelectionActionBar(
    modifier: Modifier = Modifier,
    selectedCount: Int,
    totalAmount: Double,
    secondaryInfo: String?,
    primaryAction: String,
    onPrimaryAction: () -> Unit,
    secondaryAction: String?,
    onSecondaryAction: (() -> Unit)?,
    onClearSelection: () -> Unit,
    onUndoMove: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val isDarkTheme = isSystemInDarkTheme()
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface.copy(alpha = if (isDarkTheme) 0.94f else 0.82f),
        contentColor = colors.onSurface,
        shadowElevation = 10.dp,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.48f)),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("$selectedCount selected", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("Total · ${money(totalAmount)}", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            secondaryInfo?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TextButton(
                    onClick = onPrimaryAction,
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                ) {
                    Text(primaryAction, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                if (secondaryAction != null && onSecondaryAction != null) {
                    TextButton(
                        onClick = onSecondaryAction,
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                    ) {
                        Text(secondaryAction, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                TextButton(
                    onClick = onClearSelection,
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                ) {
                    Text("Deselect all", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
            onUndoMove?.let {
                UndoMoveButton(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    onClick = it,
                )
            }
        }
    }
}

@Composable
private fun UndoMoveButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    FilterChip(
        selected = true,
        onClick = onClick,
        label = { Text("Undo Move") },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = modifier,
    )
}

@Composable
private fun EmptyMessage(text: String) {
    CardBlock { Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun ErrorScreen(message: String) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("PawBudget could not open", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(message, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun money(value: Double): String = Currency.format(value)

private fun formatMegabytes(bytes: Long): String =
    String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))

private fun displayDate(value: String): String =
    runCatching { LocalDate.parse(value).format(DateFormat) }.getOrDefault(value)

private fun ordinal(value: Int): String {
    val remainder = value % 100
    if (remainder in 11..13) return "${value}th"
    return when (value % 10) {
        1 -> "${value}st"
        2 -> "${value}nd"
        3 -> "${value}rd"
        else -> "${value}th"
    }
}
