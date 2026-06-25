package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

enum class TimePeriodFilter {
    ALL,
    TODAY,
    WEEK,
    MONTH,
    YEAR,
    CUSTOM
}

sealed class BackupStatus {
    object Idle : BackupStatus()
    object BackingUp : BackupStatus()
    data class BackupSuccess(val timestamp: Long, val payloadSize: Int, val recordCount: Int) : BackupStatus()
    data class BackupError(val message: String) : BackupStatus()
    object Restoring : BackupStatus()
    data class RestoreSuccess(val recordCount: Int) : BackupStatus()
    data class RestoreError(val message: String) : BackupStatus()
}

data class CategorySummary(
    val category: CategoryEntity,
    val totalSpent: Double,
    val progress: Float, // 0.0f .. 1.0f or more
    val recurringSpent: Double,
    val variableSpent: Double,
    val statusColorHex: String, // 3 colors: under, at, over
    val activeAlertText: String? = null
)

data class OverallSummary(
    val totalBudget: Double,
    val totalSpent: Double,
    val progress: Float,
    val recurringSpent: Double,
    val variableSpent: Double,
    val statusColorHex: String,
    val alertText: String? = null
)

data class FrequentSpend(
    val description: String,
    val categoryName: String,
    val amount: Double,
    val isRecurring: Boolean,
    val label: String,
    val frequency: Int
)

data class ListKey(
    val desc: String,
    val cat: String,
    val amount: Double,
    val isRecurring: Boolean,
    val label: String
)

class BudgetViewModel(application: Application) : AndroidViewModel(application) {
    private val database = BudgetDatabase.getDatabase(application)
    private val repository = BudgetRepository(database.budgetDao())

    // Currency Preference settings
    private val _selectedCurrency = MutableStateFlow("USD")
    val selectedCurrency: StateFlow<String> = _selectedCurrency.asStateFlow()

    // User Profile settings
    private val _userName = MutableStateFlow("Spenny Guest")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userEmail = MutableStateFlow("")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _userAuthType = MutableStateFlow("Guest")
    val userAuthType: StateFlow<String> = _userAuthType.asStateFlow()

    val currencySymbol: StateFlow<String> = _selectedCurrency.map { code ->
        when (code) {
            "USD" -> "$"
            "CAD" -> "C$"
            "EUR" -> "€"
            "INR" -> "₹"
            "JPY" -> "¥"
            else -> "$"
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "$")

    fun setSelectedCurrency(currency: String) {
        _selectedCurrency.value = currency
        getApplication<Application>().getSharedPreferences("budget_tracker_prefs", Context.MODE_PRIVATE)
            .edit().putString("selected_currency", currency).apply()
    }



    // UI Input / Interactive filter state
    // Selected category ID for the trend chart. null means show "Overall" budget trend.
    private val _selectedCategoryIdForTrend = MutableStateFlow<Int?>(null)
    val selectedCategoryIdForTrend: StateFlow<Int?> = _selectedCategoryIdForTrend.asStateFlow()

    // Threshold config in progress: Category ID being edited
    private val _editingCategoryThreshold = MutableStateFlow<CategoryEntity?>(null)
    val editingCategoryThreshold: StateFlow<CategoryEntity?> = _editingCategoryThreshold.asStateFlow()

    // Master flows from repository
    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Predictive / Frequent spends generated weight-free on device
    val frequentSpends: StateFlow<List<FrequentSpend>> = transactions.map { txList ->
        txList.groupBy { tx ->
            ListKey(
                desc = tx.description.trim().lowercase(),
                cat = tx.categoryName.trim().lowercase(),
                amount = tx.amount,
                isRecurring = tx.isRecurring,
                label = tx.label.trim().lowercase()
            )
        }
        .map { (_, group) ->
            val rep = group.first()
            FrequentSpend(
                description = rep.description,
                categoryName = rep.categoryName,
                amount = rep.amount,
                isRecurring = rep.isRecurring,
                label = rep.label,
                frequency = group.size
            )
        }
        .sortedByDescending { it.frequency }
        .take(6) // offer top 6 rapid quick adds
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repository.savingsGoals
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Search and Filter States (Optimized background streams)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("All")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _selectedTimePeriod = MutableStateFlow(TimePeriodFilter.ALL)
    val selectedTimePeriod: StateFlow<TimePeriodFilter> = _selectedTimePeriod.asStateFlow()

    private val _customStartDate = MutableStateFlow<Long?>(null)
    val customStartDate: StateFlow<Long?> = _customStartDate.asStateFlow()

    private val _customEndDate = MutableStateFlow<Long?>(null)
    val customEndDate: StateFlow<Long?> = _customEndDate.asStateFlow()

    // Backup state
    private val _backupStatus = MutableStateFlow<BackupStatus>(BackupStatus.Idle)
    val backupStatus: StateFlow<BackupStatus> = _backupStatus.asStateFlow()

    // Real-time processed filtered transactions (highly reactive, keeps main thread smooth)
    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        transactions,
        _searchQuery,
        _selectedCategoryFilter,
        _selectedTimePeriod,
        _customStartDate,
        _customEndDate
    ) { array ->
        @Suppress("UNCHECKED_CAST")
        val txList = array[0] as List<TransactionEntity>
        val query = array[1] as String
        val catFilter = array[2] as String
        val timePeriod = array[3] as TimePeriodFilter
        val start = array[4] as Long?
        val end = array[5] as Long?

        txList.filter { tx ->
            val matchesQuery = query.isBlank() || 
                tx.description.contains(query, ignoreCase = true) ||
                tx.categoryName.contains(query, ignoreCase = true) ||
                tx.label.contains(query, ignoreCase = true)

            val matchesCategory = catFilter == "All" || tx.categoryName.equals(catFilter, ignoreCase = true)

            val matchesTime = when (timePeriod) {
                TimePeriodFilter.ALL -> true
                TimePeriodFilter.TODAY -> {
                    val cal = Calendar.getInstance()
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    tx.dateTimestamp >= cal.timeInMillis
                }
                TimePeriodFilter.WEEK -> {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.DAY_OF_YEAR, -7)
                    tx.dateTimestamp >= cal.timeInMillis
                }
                TimePeriodFilter.MONTH -> {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.MONTH, -1)
                    tx.dateTimestamp >= cal.timeInMillis
                }
                TimePeriodFilter.YEAR -> {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.YEAR, -1)
                    tx.dateTimestamp >= cal.timeInMillis
                }
                TimePeriodFilter.CUSTOM -> {
                    val matchesStart = start == null || tx.dateTimestamp >= start
                    val matchesEnd = end == null || tx.dateTimestamp <= end
                    matchesStart && matchesEnd
                }
            }

            matchesQuery && matchesCategory && matchesTime
        }.sortedByDescending { it.dateTimestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategoryFilter(category: String) {
        _selectedCategoryFilter.value = category
    }

    fun setSelectedTimePeriod(period: TimePeriodFilter) {
        _selectedTimePeriod.value = period
    }

    fun setCustomDateRange(start: Long?, end: Long?) {
        _customStartDate.value = start
        _customEndDate.value = end
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _selectedCategoryFilter.value = "All"
        _selectedTimePeriod.value = TimePeriodFilter.ALL
        _customStartDate.value = null
        _customEndDate.value = null
    }

    // Category Summaries: calculated by combining categories and transactions
    val categorySummaries: StateFlow<List<CategorySummary>> = combine(categories, transactions, _selectedCurrency) { cats, txs, code ->
        val symb = when (code) {
            "USD" -> "$"
            "CAD" -> "C$"
            "EUR" -> "€"
            "INR" -> "₹"
            "JPY" -> "¥"
            else -> "$"
        }
        cats.map { cat ->
            val catTxs = txs.filter { it.categoryName.equals(cat.name, ignoreCase = true) }
            val total = catTxs.sumOf { it.amount }
            val rec = catTxs.filter { it.isRecurring }.sumOf { it.amount }
            val variable = catTxs.filter { !it.isRecurring }.sumOf { it.amount }
            val progress = if (cat.monthlyBudget > 0) (total / cat.monthlyBudget).toFloat() else 0f

            // Color state determination: 3 colors
            // Under budget (e.g. spent < threshold * budget) -> Green (#1DB954)
            // At/Alert budget (e.g. spent between threshold * budget and <= budget) -> Orange (#FF9500)
            // Over budget (e.g. spent > budget) -> Red (#FF453A)
            val statusColor = when {
                progress > 1f -> "#FF453A" // Red
                progress >= cat.warnThreshold -> "#FF9500" // Orange
                else -> "#1DB954" // Spotify Green
            }

            // Customizable alert messages
            val alert = when {
                progress > 1f -> "🚨 Exceeded: ${cat.name} budget by ${symb}${String.format("%.2f", total - cat.monthlyBudget)}!"
                progress >= cat.warnThreshold -> "⚠️ Warning: ${cat.name} is at ${String.format("%.0f", progress * 100)}% of limit (Threshold: ${String.format("%.0f", cat.warnThreshold * 100)}%)"
                else -> null
            }

            CategorySummary(
                category = cat,
                totalSpent = total,
                progress = progress,
                recurringSpent = rec,
                variableSpent = variable,
                statusColorHex = statusColor,
                activeAlertText = alert
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Custom warning threshold for overall budget (default 85%)
    private val _overallWarnThresholdSec = MutableStateFlow(0.85f)
    val overallWarnThresholdSec: StateFlow<Float> = _overallWarnThresholdSec.asStateFlow()

    // Overall summary: aggregation of everything
    val overallSummary: StateFlow<OverallSummary> = combine(categorySummaries, overallWarnThresholdSec, _selectedCurrency) { summaries, threshold, code ->
        val totalBudget = summaries.sumOf { it.category.monthlyBudget }
        val totalSpent = summaries.sumOf { it.totalSpent }
        val recSpent = summaries.sumOf { it.recurringSpent }
        val varSpent = summaries.sumOf { it.variableSpent }
        val progress = if (totalBudget > 0) (totalSpent / totalBudget).toFloat() else 0f

        val symb = when (code) {
            "USD" -> "$"
            "CAD" -> "C$"
            "EUR" -> "€"
            "INR" -> "₹"
            "JPY" -> "¥"
            else -> "$"
        }

        val color = when {
            progress > 1f -> "#FF453A"
            progress >= threshold -> "#FF9500"
            else -> "#1DB954"
        }

        val alertText = when {
            progress > 1f -> "🚨 Extreme Alert: Overall Monthly Budget exceeded by ${symb}${String.format("%.2f", totalSpent - totalBudget)}!"
            progress >= threshold -> "⚠️ overall Alert: Total expenses reached ${String.format("%.0f", progress * 100)}% of threshold (${String.format("%.0f", threshold * 100)}%)!"
            else -> null
        }

        OverallSummary(
            totalBudget = totalBudget,
            totalSpent = totalSpent,
            progress = progress,
            recurringSpent = recSpent,
            variableSpent = varSpent,
            statusColorHex = color,
            alertText = alertText
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverallSummary(0.0, 0.0, 0f, 0.0, 0.0, "#1DB954"))

    // Filtered transaction list based on trend selection
    val trendChartPoints: StateFlow<List<TransactionEntity>> = combine(transactions, _selectedCategoryIdForTrend, categories) { txs, selId, cats ->
        val sortedTxs = txs.sortedBy { it.dateTimestamp }
        if (selId == null) {
            sortedTxs // return all transactions for overall budget trend
        } else {
            val targetCategoryName = cats.find { it.id == selId }?.name ?: ""
            sortedTxs.filter { it.categoryName.equals(targetCategoryName, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Load on-device currency and user profile preferences
        val prefs = getApplication<Application>().getSharedPreferences("budget_tracker_prefs", Context.MODE_PRIVATE)
        val savedCurrency = prefs.getString("selected_currency", "USD") ?: "USD"
        _selectedCurrency.value = savedCurrency

        _userName.value = prefs.getString("user_name", "Spenny Guest") ?: "Spenny Guest"
        _userEmail.value = prefs.getString("user_email", "") ?: ""
        _userAuthType.value = prefs.getString("user_auth_type", "Guest") ?: "Guest"

        // Seeding database with pre-populated values for a rich first start
        viewModelScope.launch {
            val existingCats = repository.getAllCategories()
            if (existingCats.isEmpty()) {
                seedSampleData()
            }
            // Seed savings goals if empty
            val goals = repository.savingsGoals.first()
            if (goals.isEmpty()) {
                repository.insertSavingsGoal(SavingsGoalEntity(title = "Emergency Fund", targetAmount = 10000.0, currentSaved = 6400.0, milestoneRatio = 0.8f))
                repository.insertSavingsGoal(SavingsGoalEntity(title = "Tokyo Trip 2027", targetAmount = 5000.0, currentSaved = 2750.0, milestoneRatio = 0.7f))
                repository.insertSavingsGoal(SavingsGoalEntity(title = "MacBook Pro M4 Max", targetAmount = 3500.0, currentSaved = 1050.0, milestoneRatio = 0.5f))
            }
        }
    }

    fun updateUserProfile(name: String, email: String, authType: String) {
        _userName.value = name
        _userEmail.value = email
        _userAuthType.value = authType
        getApplication<Application>().getSharedPreferences("budget_tracker_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("user_name", name)
            .putString("user_email", email)
            .putString("user_auth_type", authType)
            .apply()
    }

    fun selectCategoryForTrend(catId: Int?) {
        _selectedCategoryIdForTrend.value = catId
    }

    fun startEditingThreshold(category: CategoryEntity) {
        _editingCategoryThreshold.value = category
    }

    fun finishEditingThreshold() {
        _editingCategoryThreshold.value = null
    }

    fun updateCategoryThreshold(category: CategoryEntity, newWarn: Float) {
        viewModelScope.launch {
            val updated = category.copy(warnThreshold = newWarn)
            repository.updateCategory(updated)
            // If editing current, update flow
            if (_editingCategoryThreshold.value?.id == category.id) {
                _editingCategoryThreshold.value = updated
            }
        }
    }

    fun updateCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.updateCategory(category)
        }
    }

    fun cancelEditingThreshold() {
        finishEditingThreshold()
    }

    fun updateOverallThreshold(newWarn: Float) {
        _overallWarnThresholdSec.value = newWarn
    }

    fun addCategory(name: String, budget: Double, warnThreshold: Float = 0.8f, colorHex: String = "#1DB954") {
        viewModelScope.launch {
            val newCat = CategoryEntity(
                name = name,
                monthlyBudget = budget,
                warnThreshold = warnThreshold,
                colorHex = colorHex
            )
            repository.insertCategory(newCat)
        }
    }

    fun deleteCategory(id: Int) {
        viewModelScope.launch {
            repository.deleteCategory(id)
        }
    }

    fun addTransaction(amount: Double, description: String, categoryName: String, isRecurring: Boolean = false, customDate: Long = System.currentTimeMillis(), label: String = "") {
        viewModelScope.launch {
            val tx = TransactionEntity(
                amount = amount,
                description = description,
                categoryName = categoryName,
                dateTimestamp = customDate,
                isRecurring = isRecurring,
                label = label
            )
            repository.insertTransaction(tx)
        }
    }

    fun deleteTransaction(id: Int) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun addSavingsGoal(title: String, targetAmount: Double, currentSaved: Double, milestoneRatio: Float = 0.8f) {
        viewModelScope.launch {
            repository.insertSavingsGoal(
                SavingsGoalEntity(
                    title = title,
                    targetAmount = targetAmount,
                    currentSaved = currentSaved,
                    milestoneRatio = milestoneRatio
                )
            )
        }
    }

    fun updateSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.updateSavingsGoal(goal)
        }
    }

    fun updateSavingsGoalProgress(id: Int, incrementAmount: Double) {
        viewModelScope.launch {
            val goal = savingsGoals.value.find { it.id == id }
            if (goal != null) {
                val newAmount = (goal.currentSaved + incrementAmount).coerceAtLeast(0.0)
                repository.updateSavingsGoal(goal.copy(currentSaved = newAmount))
            }
        }
    }

    fun deleteSavingsGoal(id: Int) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(id)
        }
    }

    fun backupToCloud() {
        viewModelScope.launch {
            _backupStatus.value = BackupStatus.BackingUp
            delay(1200) // Realistic cloud latency simulation
            try {
                val dbCategories = repository.getAllCategories()
                val dbTransactions = transactions.value
                val dbGoals = savingsGoals.value

                // Construct robust JSON representation
                val root = JSONObject()
                root.put("backup_version", 2)
                root.put("timestamp", System.currentTimeMillis())

                val jsonCats = JSONArray()
                for (cat in dbCategories) {
                    val obj = JSONObject()
                    obj.put("id", cat.id)
                    obj.put("name", cat.name)
                    obj.put("monthlyBudget", cat.monthlyBudget)
                    obj.put("warnThreshold", cat.warnThreshold.toDouble())
                    obj.put("colorHex", cat.colorHex)
                    jsonCats.put(obj)
                }
                root.put("categories", jsonCats)

                val jsonTxs = JSONArray()
                for (tx in dbTransactions) {
                    val obj = JSONObject()
                    obj.put("id", tx.id)
                    obj.put("amount", tx.amount)
                    obj.put("description", tx.description)
                    obj.put("categoryName", tx.categoryName)
                    obj.put("dateTimestamp", tx.dateTimestamp)
                    obj.put("isRecurring", tx.isRecurring)
                    jsonTxs.put(obj)
                }
                root.put("transactions", jsonTxs)

                val jsonGoals = JSONArray()
                for (g in dbGoals) {
                    val obj = JSONObject()
                    obj.put("id", g.id)
                    obj.put("title", g.title)
                    obj.put("targetAmount", g.targetAmount)
                    obj.put("currentSaved", g.currentSaved)
                    obj.put("milestoneRatio", g.milestoneRatio.toDouble())
                    jsonGoals.put(obj)
                }
                root.put("savings_goals", jsonGoals)

                val jsonStr = root.toString()
                val sharedPrefs = getApplication<Application>().getSharedPreferences("budget_tracker_prefs", Context.MODE_PRIVATE)
                sharedPrefs.edit()
                    .putString("cloud_backup_payload", jsonStr)
                    .putLong("last_backup_time", System.currentTimeMillis())
                    .apply()

                val recordCount = dbCategories.size + dbTransactions.size + dbGoals.size
                _backupStatus.value = BackupStatus.BackupSuccess(
                    timestamp = System.currentTimeMillis(),
                    payloadSize = jsonStr.length,
                    recordCount = recordCount
                )
            } catch (e: Exception) {
                _backupStatus.value = BackupStatus.BackupError(e.localizedMessage ?: "Unknown cloud delivery error")
            }
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            _backupStatus.value = BackupStatus.Restoring
            delay(1500) // Realistic cloud latency simulation
            try {
                val sharedPrefs = getApplication<Application>().getSharedPreferences("budget_tracker_prefs", Context.MODE_PRIVATE)
                val jsonStr = sharedPrefs.getString("cloud_backup_payload", null)
                if (jsonStr.isNullOrEmpty()) {
                    _backupStatus.value = BackupStatus.RestoreError("No cloud backup record detected on-file.")
                    return@launch
                }

                val root = JSONObject(jsonStr)
                val jsonCats = root.optJSONArray("categories")
                val jsonTxs = root.optJSONArray("transactions")
                val jsonGoals = root.optJSONArray("savings_goals")

                // Replicate database records
                // 1. Categories
                if (jsonCats != null) {
                    for (i in 0 until jsonCats.length()) {
                        val obj = jsonCats.getJSONObject(i)
                        val catName = obj.getString("name")
                        val existing = repository.getAllCategories().find { it.name.equals(catName, ignoreCase = true) }
                        if (existing == null) {
                            repository.insertCategory(
                                CategoryEntity(
                                    name = catName,
                                    monthlyBudget = obj.getDouble("monthlyBudget"),
                                    warnThreshold = obj.optDouble("warnThreshold", 0.8).toFloat(),
                                    colorHex = obj.optString("colorHex", "#1DB954")
                                )
                            )
                        }
                    }
                }

                // 2. Transactions
                var restoredTxsCount = 0
                if (jsonTxs != null) {
                    for (i in 0 until jsonTxs.length()) {
                        val obj = jsonTxs.getJSONObject(i)
                        repository.insertTransaction(
                            TransactionEntity(
                                amount = obj.getDouble("amount"),
                                description = obj.getString("description"),
                                categoryName = obj.getString("categoryName"),
                                dateTimestamp = obj.getLong("dateTimestamp"),
                                isRecurring = obj.optBoolean("isRecurring", false)
                            )
                        )
                        restoredTxsCount++
                    }
                }

                // 3. Savings Goals
                var restoredGoalsCount = 0
                if (jsonGoals != null) {
                    for (i in 0 until jsonGoals.length()) {
                        val obj = jsonGoals.getJSONObject(i)
                        val title = obj.getString("title")
                        val existing = repository.savingsGoals.first().find { it.title.equals(title, ignoreCase = true) }
                        if (existing != null) {
                            repository.updateSavingsGoal(
                                existing.copy(
                                    targetAmount = obj.getDouble("targetAmount"),
                                    currentSaved = obj.getDouble("currentSaved"),
                                    milestoneRatio = obj.optDouble("milestoneRatio", 0.8).toFloat()
                                )
                            )
                        } else {
                            repository.insertSavingsGoal(
                                SavingsGoalEntity(
                                    title = title,
                                    targetAmount = obj.getDouble("targetAmount"),
                                    currentSaved = obj.getDouble("currentSaved"),
                                    milestoneRatio = obj.optDouble("milestoneRatio", 0.8).toFloat()
                                )
                            )
                        }
                        restoredGoalsCount++
                    }
                }

                _backupStatus.value = BackupStatus.RestoreSuccess(restoredTxsCount + restoredGoalsCount)
            } catch (e: Exception) {
                _backupStatus.value = BackupStatus.RestoreError(e.localizedMessage ?: "Sync parsing exception")
            }
        }
    }

    private suspend fun seedSampleData() {
        // Pre-loaded custom categories
        val defaultCategories = listOf(
            CategoryEntity(name = "Rent & Bills", monthlyBudget = 1400.0, warnThreshold = 0.90f, colorHex = "#1DB954"),
            CategoryEntity(name = "Groceries", monthlyBudget = 450.0, warnThreshold = 0.80f, colorHex = "#34C759"),
            CategoryEntity(name = "Dining & Drinks", monthlyBudget = 250.0, warnThreshold = 0.70f, colorHex = "#FF9500"),
            CategoryEntity(name = "Entertainment", monthlyBudget = 180.0, warnThreshold = 0.75f, colorHex = "#9B51E0"),
            CategoryEntity(name = "Shopping", monthlyBudget = 300.0, warnThreshold = 0.80f, colorHex = "#FF2D55")
        )

        for (cat in defaultCategories) {
            repository.insertCategory(cat)
        }

        // Generate timestamps spanning the last 10 days for historical graphics
        val calendar = Calendar.getInstance()
        val now = System.currentTimeMillis()

        // 1. Rent (Committed / Recurring)
        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -9)
        repository.insertTransaction(TransactionEntity(amount = 1200.0, description = "Monthly House Rent", categoryName = "Rent & Bills", dateTimestamp = calendar.timeInMillis, isRecurring = true))
        
        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -8)
        repository.insertTransaction(TransactionEntity(amount = 120.0, description = "Electricity Utility Bill", categoryName = "Rent & Bills", dateTimestamp = calendar.timeInMillis, isRecurring = true))

        // 2. Groceries (Variable)
        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -7)
        repository.insertTransaction(TransactionEntity(amount = 95.50, description = "Weekly Grocery Haul", categoryName = "Groceries", dateTimestamp = calendar.timeInMillis, isRecurring = false))

        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -4)
        repository.insertTransaction(TransactionEntity(amount = 82.20, description = "Groceries & Kitchen supplies", categoryName = "Groceries", dateTimestamp = calendar.timeInMillis, isRecurring = false))

        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -1)
        repository.insertTransaction(TransactionEntity(amount = 45.10, description = "Fresh vegetables & organic food", categoryName = "Groceries", dateTimestamp = calendar.timeInMillis, isRecurring = false))

        // 3. Dining & Drinks (Variable - Over-budgeted alert demo!)
        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -6)
        repository.insertTransaction(TransactionEntity(amount = 45.00, description = "Italian dinner with colleagues", categoryName = "Dining & Drinks", dateTimestamp = calendar.timeInMillis, isRecurring = false))

        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -3)
        repository.insertTransaction(TransactionEntity(amount = 115.00, description = "Birthday celebration dinner", categoryName = "Dining & Drinks", dateTimestamp = calendar.timeInMillis, isRecurring = false))

        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -2)
        repository.insertTransaction(TransactionEntity(amount = 40.00, description = "Weekend brunch cocktails", categoryName = "Dining & Drinks", dateTimestamp = calendar.timeInMillis, isRecurring = false))

        calendar.timeInMillis = now
        repository.insertTransaction(TransactionEntity(amount = 65.00, description = "Sushi gourmet delivery", categoryName = "Dining & Drinks", dateTimestamp = now, isRecurring = false)) // This pushes it to $265 / $250 -> Red circle!

        // 4. Entertainment (subscriptions & variable)
        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -9)
        repository.insertTransaction(TransactionEntity(amount = 15.99, description = "Spotify Family App", categoryName = "Entertainment", dateTimestamp = calendar.timeInMillis, isRecurring = true))

        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -8)
        repository.insertTransaction(TransactionEntity(amount = 19.99, description = "Netflix UHD Subscription", categoryName = "Entertainment", dateTimestamp = calendar.timeInMillis, isRecurring = true))

        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -5)
        repository.insertTransaction(TransactionEntity(amount = 85.00, description = "Live concert ticket show", categoryName = "Entertainment", dateTimestamp = calendar.timeInMillis, isRecurring = false))

        // 5. Shopping (Variable)
        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -5)
        repository.insertTransaction(TransactionEntity(amount = 110.00, description = "Leather jacket autumn apparel", categoryName = "Shopping", dateTimestamp = calendar.timeInMillis, isRecurring = false))

        calendar.timeInMillis = now
        calendar.add(Calendar.DATE, -2)
        repository.insertTransaction(TransactionEntity(amount = 85.00, description = "Running shoes sportswear", categoryName = "Shopping", dateTimestamp = calendar.timeInMillis, isRecurring = false))
    }
}
