package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CategoryEntity
import com.example.data.TransactionEntity
import com.example.ui.theme.*
import com.example.viewmodel.BudgetViewModel
import com.example.viewmodel.TimePeriodFilter
import com.example.viewmodel.CategorySummary
import com.example.viewmodel.OverallSummary
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

enum class MainScreen {
    DASHBOARD,
    SAVINGS_GOALS,
    TRANSACTIONS,
    SPENDING_TRENDS
}

data class NavigationItem(
    val screen: MainScreen,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainDashboard(
    viewModel: BudgetViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val categorySummaries by viewModel.categorySummaries.collectAsState()
    val overallSummary by viewModel.overallSummary.collectAsState()
    val trendPoints by viewModel.trendChartPoints.collectAsState()
    val selectedTrendCatId by viewModel.selectedCategoryIdForTrend.collectAsState()
    val editingCategory by viewModel.editingCategoryThreshold.collectAsState()
    val overallWarnThreshold by viewModel.overallWarnThresholdSec.collectAsState()
    
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsState()
    val selectedTimePeriod by viewModel.selectedTimePeriod.collectAsState()
    val customStartDate by viewModel.customStartDate.collectAsState()
    val customEndDate by viewModel.customEndDate.collectAsState()
    val filteredTransactions by viewModel.filteredTransactions.collectAsState()

    val selectedCurrency by viewModel.selectedCurrency.collectAsState()
    val currencySymbol by viewModel.currencySymbol.collectAsState()
    val frequentSpends by viewModel.frequentSpends.collectAsState()

    val userName by viewModel.userName.collectAsState()
    val userEmail by viewModel.userEmail.collectAsState()
    val userAuthType by viewModel.userAuthType.collectAsState()

    // Screen State and Navigation Drawer
    var currentScreen by remember { mutableStateOf(MainScreen.DASHBOARD) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Dialog triggering states
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showAddTransactionDialog by remember { mutableStateOf(false) }
    var showOverallThresholdDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Greet string based on time
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 0..11 -> "Good Morning"
            in 12..17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = DarkSurface,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DarkBackground)
                        .padding(vertical = 24.dp, horizontal = 16.dp)
                ) {
                    // Header (App Title & Brand)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(SpotifyGreen.copy(alpha = 0.12f), CircleShape)
                                .border(1.5.dp, SpotifyGreen, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Logo",
                                tint = SpotifyGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "FINANCIAL FLOW",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                text = "Real Time Budget Tracker",
                                color = TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Divider(color = NeutralGray.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))

                    // Navigation Items
                    val items = listOf(
                        NavigationItem(MainScreen.DASHBOARD, "Dashboard", Icons.Default.Home),
                        NavigationItem(MainScreen.SAVINGS_GOALS, "Savings Goals", Icons.Default.Star),
                        NavigationItem(MainScreen.TRANSACTIONS, "Transactions History", Icons.Default.List),
                        NavigationItem(MainScreen.SPENDING_TRENDS, "Spending Trends", Icons.Default.DateRange)
                    )

                    items.forEach { item ->
                        val isSelected = currentScreen == item.screen
                        NavigationDrawerItem(
                            icon = { Icon(item.icon, contentDescription = item.label, tint = if (isSelected) Color.Black else TextSecondary) },
                            label = { Text(item.label, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                            selected = isSelected,
                            onClick = {
                                currentScreen = item.screen
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = SpotifyGreen,
                                selectedTextColor = Color.Black,
                                unselectedContainerColor = Color.Transparent,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .height(48.dp)
                                .testTag("drawer_navigate_${item.screen.name.lowercase()}")
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Divider(color = NeutralGray.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))
                    
                    // Settings quick trigger
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                scope.launch { drawerState.close() }
                                showSettingsDialog = true
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        Text("Settings & Preference", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = DarkBackground,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = when(currentScreen) {
                                MainScreen.DASHBOARD -> "FINANCIAL DASHBOARD"
                                MainScreen.SAVINGS_GOALS -> "SAVINGS GOALS"
                                MainScreen.TRANSACTIONS -> "TRANSACTIONS HISTORY"
                                MainScreen.SPENDING_TRENDS -> "SPENDING TRENDS"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = TextPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(imageVector = Icons.Default.Menu, contentDescription = "MenuToggle", tint = TextPrimary)
                        }
                    },
                    actions = {
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(36.dp)
                                .background(SpotifyGreen.copy(alpha = 0.15f), CircleShape)
                                .border(1.dp, SpotifyGreen, CircleShape)
                                .clickable { showSettingsDialog = true }
                                .testTag("profile_badge"),
                            contentAlignment = Alignment.Center
                        ) {
                            val displayInitial = if (userName.isNotBlank()) userName.trim().take(1).uppercase() else "G"
                            Text(
                                text = displayInitial,
                                color = SpotifyGreen,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = DarkBackground,
                        titleContentColor = TextPrimary
                    )
                )
            },
            floatingActionButton = {
                // Keep the FAB functional everywhere, or specifically on relevant screen logs
                if (currentScreen == MainScreen.DASHBOARD || currentScreen == MainScreen.TRANSACTIONS) {
                    FloatingActionButton(
                        onClick = { showAddTransactionDialog = true },
                        containerColor = SpotifyGreen,
                        contentColor = Color.Black,
                        shape = CircleShape,
                        modifier = Modifier.padding(bottom = 16.dp).testTag("add_transaction_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Transaction",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Background ambient top glow
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(SpotifyGreen.copy(alpha = 0.1f), Color.Transparent)
                            )
                        )
                )

                Crossfade(targetState = currentScreen, label = "screen_navigation_fade") { screen ->
                    when (screen) {
                        MainScreen.DASHBOARD -> {
                            DashboardView(
                                viewModel = viewModel,
                                categorySummaries = categorySummaries,
                                overallSummary = overallSummary,
                                currencySymbol = currencySymbol,
                                frequentSpends = frequentSpends,
                                onAddCategoryClick = { showAddCategoryDialog = true },
                                onAddTransactionClick = { showAddTransactionDialog = true },
                                onOverallThresholdClick = { showOverallThresholdDialog = true }
                            )
                        }
                        MainScreen.SAVINGS_GOALS -> {
                            SavingsGoalView(viewModel = viewModel)
                        }
                        MainScreen.TRANSACTIONS -> {
                            TransactionsHistoryView(
                                viewModel = viewModel,
                                categories = categories,
                                filteredTransactions = filteredTransactions,
                                searchQuery = searchQuery,
                                selectedCategoryFilter = selectedCategoryFilter,
                                selectedTimePeriod = selectedTimePeriod,
                                currencySymbol = currencySymbol
                            )
                        }
                        MainScreen.SPENDING_TRENDS -> {
                            SpendingTrendsView(
                                viewModel = viewModel,
                                categories = categories,
                                trendPoints = trendPoints,
                                overallSummary = overallSummary,
                                currencySymbol = currencySymbol,
                                selectedTrendCatId = selectedTrendCatId
                            )
                        }
                    }
                }
            }
        }
    }

    // DIALOG 1: Category warn alert threshold customizer
    if (editingCategory != null) {
        var thresholdInput by remember { mutableStateOf(editingCategory!!.warnThreshold.toString()) }
        var budgetInput by remember { mutableStateOf(editingCategory!!.monthlyBudget.toString()) }

        AlertDialog(
            onDismissRequest = { viewModel.finishEditingThreshold() },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "${editingCategory!!.name.uppercase()} THRESHOLD",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    letterSpacing = 1.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Customize current warning limits and targets.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it },
                        label = { Text("Monthly Target (${currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = thresholdInput,
                        onValueChange = { thresholdInput = it },
                        label = { Text("Warning Spot Ratio (0.5 to 1.0)") },
                        placeholder = { Text("e.g. 0.8 for 80%") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val limit = budgetInput.toDoubleOrNull() ?: editingCategory!!.monthlyBudget
                        val ratio = thresholdInput.toFloatOrNull() ?: editingCategory!!.warnThreshold
                        val updated = editingCategory!!.copy(monthlyBudget = limit, warnThreshold = ratio)
                        viewModel.updateCategory(updated)
                        viewModel.finishEditingThreshold()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black)
                ) {
                    Text("Apply Limits", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.finishEditingThreshold() }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // DIALOG 2: Overall Warn alert budget customizable threshold
    if (showOverallThresholdDialog) {
        var thresholdOverrideInput by remember { mutableStateOf(overallWarnThreshold.toString()) }
        var overallTargetInput by remember { mutableStateOf(overallSummary.totalBudget.toString()) }

        AlertDialog(
            onDismissRequest = { showOverallThresholdDialog = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "OVERALL BUDGET ALERTS CONFIG",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    letterSpacing = 1.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Configure warning ratio and analyze spends dynamically.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    OutlinedTextField(
                        value = thresholdOverrideInput,
                        onValueChange = { thresholdOverrideInput = it },
                        label = { Text("Global Alert Ratio (0.0 to 1.0)") },
                        placeholder = { Text("e.g. 0.85 for 85%") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ratio = thresholdOverrideInput.toFloatOrNull() ?: 0.85f
                        viewModel.updateOverallThreshold(ratio)
                        showOverallThresholdDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black)
                ) {
                    Text("Apply Config", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverallThresholdDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    // DIALOG 3: Add Custom Category (With many more distinct color picker options!)
    if (showAddCategoryDialog) {
        var nameInput by remember { mutableStateOf("") }
        var budgetInput by remember { mutableStateOf("") }
        
        // Multi-color beautiful theme palette
        val colorOptions = remember {
            listOf(
                "#1DB954", // Spotify Green
                "#9B51E0", // Grape Purple
                "#FF9500", // Bright Orange
                "#FF453A", // Light Neon Red
                "#2D55FF", // Smart Blue
                "#00D2C4", // Smart Mint Green
                "#E02B90", // Cool Punch Pink
                "#EFCC00", // Soft Amber Yellow
                "#00C2FF", // Sky Cyan Blue
                "#A052DE", // Lavender Plum
                "#62D36F", // Soft Pea Green
                "#FF7E5B"  // Sunset Terracotta Coral
            )
        }
        var selectedColorHex by remember { mutableStateOf(colorOptions[0]) }

        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "CREATE CUSTOM BUDGET CATEGORY",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    letterSpacing = 1.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        placeholder = { Text("Category Name (e.g. Subscriptions, Gifts)") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceLight,
                            unfocusedContainerColor = DarkSurfaceLight,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = SpotifyGreen
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_category_name_input")
                    )

                    TextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it },
                        placeholder = { Text("Monthly Limit Target (${currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceLight,
                            unfocusedContainerColor = DarkSurfaceLight,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = SpotifyGreen
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_category_budget_input")
                    )

                    Text(
                        "SELECT BRAND THEME COLOR",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    // Display 2 neat rows of 6 color circles each
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            colorOptions.take(6).forEach { hex ->
                                val col = Color(android.graphics.Color.parseColor(hex))
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(col, CircleShape)
                                        .border(
                                            width = if (selectedColorHex == hex) 2.5.dp else 0.dp,
                                            color = if (selectedColorHex == hex) Color.White else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColorHex = hex }
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            colorOptions.drop(6).forEach { hex ->
                                val col = Color(android.graphics.Color.parseColor(hex))
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(col, CircleShape)
                                        .border(
                                            width = if (selectedColorHex == hex) 2.5.dp else 0.dp,
                                            color = if (selectedColorHex == hex) Color.White else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColorHex = hex }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val limit = budgetInput.toDoubleOrNull() ?: 300.0
                        if (nameInput.isNotBlank()) {
                            viewModel.addCategory(
                                name = nameInput.trim(),
                                budget = limit,
                                colorHex = selectedColorHex
                            )
                            showAddCategoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Discard", color = TextSecondary)
                }
            }
        )
    }

    // DIALOG 4: Record Transaction Spend Form
    if (showAddTransactionDialog) {
        var amountInput by remember { mutableStateOf("") }
        var tagInput by remember { mutableStateOf("") }
        var labelInput by remember { mutableStateOf("") }
        var isRecurringCommit by remember { mutableStateOf(false) }
        var selectedCatName by remember { mutableStateOf(categories.firstOrNull()?.name ?: "Rent & Bills") }
        var expandedDropdown by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddTransactionDialog = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "RECORD SPENT TRANSACTION",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    letterSpacing = 1.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Predictive quick chips from state history
                    if (frequentSpends.isNotEmpty()) {
                        Text(
                            "PREDICTIVE QUICK ADD PILLS",
                            color = SpotifyGreen,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(frequentSpends.take(4)) { spend ->
                                AssistChip(
                                    onClick = {
                                        amountInput = String.format("%.2f", spend.amount)
                                        tagInput = spend.description
                                        if (categories.any { it.name == spend.categoryName }) {
                                            selectedCatName = spend.categoryName
                                        }
                                        isRecurringCommit = spend.isRecurring
                                        labelInput = spend.label
                                    },
                                    label = {
                                        Text(
                                            text = "${spend.description} (${currencySymbol}${String.format("%.0f", spend.amount)})",
                                            fontSize = 10.sp,
                                            color = TextPrimary
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = DarkSurfaceLight,
                                        labelColor = TextPrimary
                                    ),
                                    border = BorderStroke(1.dp, SpotifyGreen.copy(alpha = 0.4f)),
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }
                        }
                    }

                    // Category dropdown select
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        Button(
                            onClick = { expandedDropdown = true },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceLight),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Category: $selectedCatName", color = TextPrimary, fontSize = 12.sp)
                        }

                        DropdownMenu(
                            expanded = expandedDropdown,
                            onDismissRequest = { expandedDropdown = false },
                            modifier = Modifier.background(DarkSurfaceLight)
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name, color = TextPrimary) },
                                    onClick = {
                                        selectedCatName = cat.name
                                        expandedDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Form text input fields
                    TextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        placeholder = { Text("Amount (${currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceLight,
                            unfocusedContainerColor = DarkSurfaceLight,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = SpotifyGreen
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_transaction_amount_input")
                    )

                    TextField(
                        value = tagInput,
                        onValueChange = { tagInput = it },
                        placeholder = { Text("Description (e.g. Whole Foods, Utility)") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceLight,
                            unfocusedContainerColor = DarkSurfaceLight,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = SpotifyGreen
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_transaction_desc_input")
                    )

                    TextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        placeholder = { Text("Custom tag / labels (e.g. Weekly, Gift, Urgent)") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceLight,
                            unfocusedContainerColor = DarkSurfaceLight,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = SpotifyGreen
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Presets tags (Optional helpers)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Wants", "Needs", "Savings", "Emergency").forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .background(DarkSurfaceLight, RoundedCornerShape(20.dp))
                                    .border(1.dp, NeutralGray.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                                    .clickable { labelInput = preset }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(preset, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Recurring checkbox type toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("COMMITTED RECURRING EXPENSE", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Mark bills, rent, installments etc.", color = TextMuted, fontSize = 9.sp)
                        }
                        Switch(
                            checked = isRecurringCommit,
                            onCheckedChange = { isRecurringCommit = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SpotifyGreen,
                                checkedTrackColor = SpotifyGreen.copy(alpha = 0.3f),
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = DarkSurfaceLight
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0 && tagInput.isNotBlank()) {
                            viewModel.addTransaction(
                                amount = amt,
                                description = tagInput.trim(),
                                categoryName = selectedCatName,
                                isRecurring = isRecurringCommit,
                                label = labelInput.trim()
                            )
                            showAddTransactionDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("confirm_add_transaction")
                ) {
                    Text("Add Transaction", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTransactionDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // DIALOG 5: Preference & Backup Settings Control (Enriched with Profile / Account Management)
    if (showSettingsDialog) {
        val currencies = remember { listOf("USD", "EUR", "INR", "CAD", "JPY") }
        
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "SETTINGS & USER PROFILE",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    letterSpacing = 1.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // UPPER PROFILE BADGE CARD
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceLight, RoundedCornerShape(12.dp))
                            .border(1.dp, NeutralGray.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(SpotifyGreen.copy(alpha = 0.15f), CircleShape)
                                    .border(1.2.dp, SpotifyGreen, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                val displayInitial = if (userName.isNotBlank()) userName.trim().take(1).uppercase() else "G"
                                Text(
                                    text = displayInitial,
                                    color = SpotifyGreen,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(
                                    text = userName,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (userAuthType != "Guest" && userEmail.isNotBlank()) "$userEmail • $userAuthType" else "Guest Account Player",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Divider(color = NeutralGray.copy(alpha = 0.15f))

                        Text(
                            text = "CHOOSE SIGN IN METHOD",
                            color = SpotifyGreen,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        var activeAuthSelection by remember { mutableStateOf(userAuthType) }
                        var nameInput by remember { mutableStateOf(userName) }
                        var emailInput by remember { mutableStateOf(userEmail) }
                        var passwordInput by remember { mutableStateOf("") }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Guest", "Email", "Google").forEach { method ->
                                val isSelected = activeAuthSelection == method
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(if (isSelected) SpotifyGreen else DarkSurface, RoundedCornerShape(8.dp))
                                        .border(1.dp, if (isSelected) SpotifyGreen else NeutralGray.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            activeAuthSelection = method
                                            if (method == "Guest" && nameInput.isBlank()) {
                                                nameInput = "Spenny Guest"
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = method,
                                        color = if (isSelected) Color.Black else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = { Text("Set Display Name", fontSize = 11.sp, color = TextSecondary) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SpotifyGreen,
                                    unfocusedBorderColor = NeutralGray,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedLabelColor = SpotifyGreen,
                                    unfocusedLabelColor = TextSecondary,
                                    focusedContainerColor = DarkSurface,
                                    unfocusedContainerColor = DarkSurface
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                            )

                            if (activeAuthSelection != "Guest") {
                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it },
                                    label = { Text(if (activeAuthSelection == "Google") "Google Account Gmail" else "Email Address", fontSize = 11.sp, color = TextSecondary) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = SpotifyGreen,
                                        unfocusedBorderColor = NeutralGray,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedLabelColor = SpotifyGreen,
                                        unfocusedLabelColor = TextSecondary,
                                        focusedContainerColor = DarkSurface,
                                        unfocusedContainerColor = DarkSurface
                                    ),
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                                )

                                if (activeAuthSelection == "Email") {
                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it },
                                        label = { Text("Secure Password", fontSize = 11.sp, color = TextSecondary) },
                                        singleLine = true,
                                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                        modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SpotifyGreen,
                                            unfocusedBorderColor = NeutralGray,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary,
                                            focusedLabelColor = SpotifyGreen,
                                            unfocusedLabelColor = TextSecondary,
                                            focusedContainerColor = DarkSurface,
                                            unfocusedContainerColor = DarkSurface
                                        ),
                                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    val finalName = if (nameInput.isBlank()) "Spenny Guest" else nameInput
                                    val finalEmail = if (activeAuthSelection == "Guest") "" else emailInput
                                    viewModel.updateUserProfile(finalName, finalEmail, activeAuthSelection)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("auth_submit_btn")
                            ) {
                                Text(
                                    text = when (activeAuthSelection) {
                                        "Google" -> "Sign In with Google"
                                        "Email" -> "Sign In with Email"
                                        else -> "Save Profile Details"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // ACTIVE WORLD CURRENCY ROW CHIPS (Highly responsive replaces dropdown overlays)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ACTIVE WORLD CURRENCY",
                            color = SpotifyGreen,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            currencies.forEach { cur ->
                                val isSelected = selectedCurrency == cur
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(if (isSelected) SpotifyGreen else DarkSurfaceLight, RoundedCornerShape(8.dp))
                                        .border(1.dp, if (isSelected) SpotifyGreen else NeutralGray.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            viewModel.setSelectedCurrency(cur)
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cur,
                                        color = if (isSelected) Color.Black else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Divider(color = NeutralGray.copy(alpha = 0.2f))

                    // Cloud Backup Control Block
                    CloudBackupComponent(viewModel = viewModel)
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSettingsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Close Preferences", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun DashboardView(
    viewModel: BudgetViewModel,
    categorySummaries: List<CategorySummary>,
    overallSummary: OverallSummary,
    currencySymbol: String,
    frequentSpends: List<com.example.viewmodel.FrequentSpend>,
    onAddCategoryClick: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onOverallThresholdClick: () -> Unit
) {
    var alertsMinimized by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // 1 Overall + Categories + 1 Add button
    val pagerState = rememberPagerState(pageCount = { categorySummaries.size + 2 })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // CATEGORY DROPDOWN SELECT
        var categoryDropdownExpanded by remember { mutableStateOf(false) }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "ACTIVE CATEGORY STATS",
                color = SpotifyGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            
            Box(modifier = Modifier.fillMaxWidth()) {
                val currentCategoryName = when (pagerState.currentPage) {
                    0 -> "Overall Budget Summary"
                    in 1..categorySummaries.size -> "${categorySummaries[pagerState.currentPage - 1].category.name} Budget"
                    else -> "Configure New Budget"
                }
                val currentCategoryColor = when (pagerState.currentPage) {
                    0 -> SpotifyGreen
                    in 1..categorySummaries.size -> {
                        val hex = categorySummaries[pagerState.currentPage - 1].statusColorHex
                        Color(android.graphics.Color.parseColor(hex))
                    }
                    else -> SpotifyGreen
                }
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurfaceLight, RoundedCornerShape(12.dp))
                        .border(1.dp, NeutralGray.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable { categoryDropdownExpanded = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("category_dropdown_trigger"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(currentCategoryColor, CircleShape)
                        )
                        Text(
                            text = currentCategoryName,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand select",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = categoryDropdownExpanded,
                    onDismissRequest = { categoryDropdownExpanded = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface)
                        .border(1.dp, NeutralGray.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(8.dp).background(SpotifyGreen, CircleShape))
                                Text("Overall Budget Summary", color = TextPrimary, fontWeight = FontWeight.Bold)
                            }
                        },
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(0)
                            }
                            categoryDropdownExpanded = false
                        }
                    )
                    categorySummaries.forEachIndexed { idx, catSum ->
                        val hexCol = Color(android.graphics.Color.parseColor(catSum.statusColorHex))
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(modifier = Modifier.size(8.dp).background(hexCol, CircleShape))
                                    Text(catSum.category.name, color = TextPrimary)
                                }
                            },
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(idx + 1)
                                }
                                categoryDropdownExpanded = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(8.dp).background(SpotifyGreen.copy(alpha = 0.5f), CircleShape))
                                Text("Configure New Category...", color = SpotifyGreen)
                            }
                        },
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(categorySummaries.size + 1)
                            }
                            categoryDropdownExpanded = false
                        }
                    )
                }
            }
        }

        // Active warning/alert header cards
        val activeWarnings = categorySummaries.mapNotNull { it.activeAlertText } + listOfNotNull(overallSummary.alertText)
        if (activeWarnings.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ColorOverBudget.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, ColorOverBudget.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { alertsMinimized = !alertsMinimized },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = "Alerts", tint = ColorOverBudget, modifier = Modifier.size(16.dp))
                            Text(
                                "LIMIT EXCEEDED ALERT CENTER (${activeWarnings.size})",
                                color = ColorOverBudget,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Icon(
                            imageVector = if (alertsMinimized) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                            contentDescription = "Toggle",
                            tint = ColorOverBudget,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (!alertsMinimized) {
                        Spacer(modifier = Modifier.height(8.dp))
                        activeWarnings.forEach { alertMsg ->
                            Text(
                                text = alertMsg,
                                color = ColorOverBudget,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // SWIPEABLE PROGRESS WHEELS (Given more vertical space, scaling up visually)
        Column {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp),
                contentPadding = PaddingValues(horizontal = 24.dp),
                pageSpacing = 12.dp
            ) { page ->
                when (page) {
                    0 -> {
                        // Overall wheel
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, NeutralGray),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { onOverallThresholdClick() }
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ProgressWheel(
                                    spent = overallSummary.totalSpent,
                                    budget = overallSummary.totalBudget,
                                    statusColorHex = overallSummary.statusColorHex,
                                    centerTitle = "Overall Budget",
                                    strokeWidth = 14.dp,
                                    currencySymbol = currencySymbol,
                                    modifier = Modifier.size(210.dp)
                                )
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Overall Settings",
                                    tint = TextMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                    }
                    in 1..categorySummaries.size -> {
                        val catSum = categorySummaries[page - 1]
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, NeutralGray),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { viewModel.startEditingThreshold(catSum.category) }
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ProgressWheel(
                                    spent = catSum.totalSpent,
                                    budget = catSum.category.monthlyBudget,
                                    statusColorHex = catSum.statusColorHex,
                                    centerTitle = catSum.category.name,
                                    strokeWidth = 14.dp,
                                    currencySymbol = currencySymbol,
                                    modifier = Modifier.size(210.dp)
                                )
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Category",
                                    tint = TextMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                    }
                    else -> {
                        // Add category wheel card at the end of swipe
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .clickable { onAddCategoryClick() },
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.5.dp, SpotifyGreen.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(SpotifyGreen.copy(alpha = 0.12f), CircleShape)
                                        .border(2.dp, SpotifyGreen, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Category",
                                        tint = SpotifyGreen,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "NEW BUDGET CATEGORY",
                                    color = SpotifyGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap here to configure a new monthly budget limit.",
                                    color = TextMuted,
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // DOT INDICATORS
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                repeat(categorySummaries.size + 2) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (isSelected) 8.dp else 6.dp)
                            .background(
                                color = if (isSelected) SpotifyGreen else NeutralGray.copy(alpha = 0.6f),
                                shape = CircleShape
                            )
                    )
                }
            }
        }

        // PREDICTIVE CHIPS QUICK ACTION SUMMARY
        if (frequentSpends.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PREDICTIVE QUICK SPEND TRIGGERS",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(frequentSpends.take(5)) { spend ->
                        Card(
                            modifier = Modifier
                                .clickable {
                                    viewModel.addTransaction(
                                        amount = spend.amount,
                                        description = spend.description,
                                        categoryName = spend.categoryName,
                                        isRecurring = spend.isRecurring,
                                        label = spend.label
                                    )
                                },
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceLight),
                            border = BorderStroke(1.dp, SpotifyGreen.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = SpotifyGreen, modifier = Modifier.size(11.dp))
                                Text(
                                    text = "${spend.description} (${currencySymbol}${String.format("%.0f", spend.amount)})",
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Spacer to cover bottom FAB area safely
        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
fun SavingsGoalView(viewModel: BudgetViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SavingsGoalComponent(viewModel = viewModel)
        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
fun TransactionsHistoryView(
    viewModel: BudgetViewModel,
    categories: List<CategoryEntity>,
    filteredTransactions: List<TransactionEntity>,
    searchQuery: String,
    selectedCategoryFilter: String,
    selectedTimePeriod: TimePeriodFilter,
    currencySymbol: String
) {
    val filterCategories = remember(categories) { listOf("All") + categories.map { it.name } }
    var filtersExpanded by remember { mutableStateOf(true) }
    val logFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    var customStartText by remember { mutableStateOf("") }
    var customEndText by remember { mutableStateOf("") }

    // Synchronize custom dates on resets
    LaunchedEffect(selectedTimePeriod) {
        if (selectedTimePeriod != TimePeriodFilter.CUSTOM) {
            customStartText = ""
            customEndText = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Bar Summary & Filter toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "TRANSACTIONS REGISTRY LOGS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SpotifyGreen,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = "Advanced Category Search",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = TextPrimary
                )
            }
            TextButton(
                onClick = {
                    viewModel.resetFilters()
                    customStartText = ""
                    customEndText = ""
                },
                colors = ButtonDefaults.textButtonColors(contentColor = ColorOverBudget)
            ) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reset", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Text Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            placeholder = { Text("Search description or category...", color = TextMuted, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextMuted) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedBorderColor = SpotifyGreen,
                unfocusedBorderColor = NeutralGray
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transaction_search_input")
        )

        // Collapsible Filter preference
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { filtersExpanded = !filtersExpanded }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Filters",
                    tint = SpotifyGreen,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "FILTER PREFERENCES",
                    color = SpotifyGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (filtersExpanded) "HIDE" else "SHOW",
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = if (filtersExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Toggle",
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = filtersExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Category Filter Pills
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Filter by Category", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(filterCategories) { catName ->
                            val isSelected = selectedCategoryFilter.equals(catName, ignoreCase = true)
                            FilterPill(
                                label = catName.uppercase(),
                                isSelected = isSelected,
                                onClick = { viewModel.setSelectedCategoryFilter(catName) }
                            )
                        }
                    }
                }

                // Time Filters
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Filter by Time Range", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val timeModes = listOf(
                            TimePeriodFilter.ALL to "ALL TIME",
                            TimePeriodFilter.TODAY to "TODAY",
                            TimePeriodFilter.WEEK to "LAST 7 DAYS",
                            TimePeriodFilter.MONTH to "LAST 30 DAYS",
                            TimePeriodFilter.YEAR to "CURRENT YEAR",
                            TimePeriodFilter.CUSTOM to "CUSTOM RANGE"
                        )
                        items(timeModes) { (filter, label) ->
                            val isSelected = selectedTimePeriod == filter
                            FilterPill(
                                label = label,
                                isSelected = isSelected,
                                onClick = { viewModel.setSelectedTimePeriod(filter) }
                            )
                        }
                    }
                }

                // Custom Date Select range
                if (selectedTimePeriod == TimePeriodFilter.CUSTOM) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceLight, RoundedCornerShape(10.dp))
                            .border(1.dp, NeutralGray, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customStartText,
                            onValueChange = {
                                customStartText = it
                                val startEpoch = parseDateToEpoch(it)
                                val endEpoch = parseDateToEpoch(customEndText)
                                viewModel.setCustomDateRange(startEpoch, endEpoch)
                            },
                            label = { Text("Start Date (YYYY-MM-DD)", fontSize = 8.sp) },
                            placeholder = { Text("e.g. 2026-06-15", fontSize = 10.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = SpotifyGreen,
                                unfocusedBorderColor = NeutralGray
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_date_start")
                        )

                        OutlinedTextField(
                            value = customEndText,
                            onValueChange = {
                                customEndText = it
                                val startEpoch = parseDateToEpoch(customStartText)
                                val endEpoch = parseDateToEpoch(it)
                                viewModel.setCustomDateRange(startEpoch, endEpoch)
                            },
                            label = { Text("End Date (YYYY-MM-DD)", fontSize = 8.sp) },
                            placeholder = { Text("e.g. 2026-06-21", fontSize = 10.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = SpotifyGreen,
                                unfocusedBorderColor = NeutralGray
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_date_end")
                        )
                    }
                }
            }
        }

        // Summary Statistics results
        val totalSum = filteredTransactions.sumOf { it.amount }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredTransactions.size} TRANSACTIONS REPORTED",
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Spent: ${currencySymbol}${String.format("%,.2f", totalSum)}",
                color = SpotifyGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Transactions list results
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filteredTransactions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Search, contentDescription = "Empty", tint = TextMuted, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No matching transactions logged.",
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                items(filteredTransactions) { tx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceLight, RoundedCornerShape(10.dp))
                            .border(1.dp, NeutralGray.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.description,
                                color = Color(0xFFEEEEEE),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tx.categoryName,
                                    color = Color(0xFF81C784),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = logFormatter.format(java.util.Date(tx.dateTimestamp)),
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Soft, low-contrast tag
                            Box(
                                modifier = Modifier
                                    .border(
                                        1.dp,
                                        (if (tx.isRecurring) Color(0xFFC59BFF) else Color(0xFF81C784)).copy(alpha = 0.4f),
                                        RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (tx.isRecurring) "Rec" else "Var",
                                    color = if (tx.isRecurring) Color(0xFFC59BFF) else Color(0xFF81C784),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Text(
                                text = "${currencySymbol}${String.format("%.2f", tx.amount)}",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )

                            IconButton(
                                onClick = { viewModel.deleteTransaction(tx.id) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = ColorOverBudget.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpendingTrendsView(
    viewModel: BudgetViewModel,
    categories: List<CategoryEntity>,
    trendPoints: List<TransactionEntity>,
    overallSummary: OverallSummary,
    currencySymbol: String,
    selectedTrendCatId: Int?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val activeLabel = remember(selectedTrendCatId, categories) {
            if (selectedTrendCatId == null) "Overall Budget"
            else categories.find { it.id == selectedTrendCatId }?.name ?: "Overall Budget"
        }

        Column {
            Text(
                text = "HISTORICAL SPENDING TRENDS • $activeLabel",
                color = SpotifyGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "Spending Timeline Trends",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, NeutralGray),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                TrendChart(
                    transactions = trendPoints,
                    budgetLimit = if (selectedTrendCatId == null) overallSummary.totalBudget else (categories.find { it.id == selectedTrendCatId }?.monthlyBudget ?: 300.0),
                    lineColor = if (selectedTrendCatId == null) SpotifyGreen else Color(android.graphics.Color.parseColor(categories.find { it.id == selectedTrendCatId }?.colorHex ?: "#1DB954")),
                    currencySymbol = currencySymbol,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "SELECT VIEW CATEGORY SCOPE",
            color = TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterPill(
                label = "OVERALL BUDGET",
                isSelected = selectedTrendCatId == null,
                onClick = { viewModel.selectCategoryForTrend(null) }
            )

            categories.forEach { cat ->
                FilterPill(
                    label = cat.name.uppercase(),
                    isSelected = selectedTrendCatId == cat.id,
                    onClick = { viewModel.selectCategoryForTrend(cat.id) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Polish summary layout cards
        if (selectedTrendCatId == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceLight),
                border = BorderStroke(1.dp, NeutralGray),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Overall Spend Progress Summary", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "You have currently spent a total of ${currencySymbol}${String.format("%,.2f", overallSummary.totalSpent)} against your overall budgets of ${currencySymbol}${String.format("%,.2f", overallSummary.totalBudget)}.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        } else {
            val cat = categories.find { it.id == selectedTrendCatId }
            if (cat != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceLight),
                    border = BorderStroke(1.dp, NeutralGray),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("${cat.name} Spending Analytics", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "This category has a monthly budget limit set at ${currencySymbol}${String.format("%,.2f", cat.monthlyBudget)}. Filter timeline points above to inspect curves details.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // Leave buffer space for bottom padding
        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
fun FilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(
                if (isSelected) SpotifyGreen else DarkSurfaceLight,
                RoundedCornerShape(20.dp)
            )
            .border(
                1.dp,
                if (isSelected) SpotifyGreen else NeutralGray,
                RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.Black else TextSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
    }
}

fun parseDateToEpoch(dateStr: String): Long? {
    return try {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        format.parse(dateStr)?.time
    } catch (e: Exception) {
        null
    }
}
