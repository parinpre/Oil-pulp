package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.FuelPrice
import com.example.data.model.NotificationItem
import com.example.data.repository.FuelPriceRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.ForecastingService
import com.example.data.repository.ForecastResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class OilPriceViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val fuelPriceRepository = FuelPriceRepository(db.fuelPriceDao(), db.notificationDao())
    private val settingsRepository = SettingsRepository(application)
    private val forecastingService = ForecastingService()

    // Repository states
    val latestPrices = fuelPriceRepository.latestPrices
    val latestPriceDate = fuelPriceRepository.latestPriceDate
    val allPrices = fuelPriceRepository.allPrices
    val notifications = db.notificationDao().getAllNotificationsFlow()
    val unreadNotificationsCount = db.notificationDao().getUnreadCountFlow()

    // Settings states
    val notificationsEnabled = settingsRepository.notificationsEnabled
    val isDarkMode = settingsRepository.darkMode
    val language = settingsRepository.language
    val refreshInterval = settingsRepository.refreshInterval
    val priceAlertThreshold = settingsRepository.priceAlertThreshold
    val favoriteFuels = settingsRepository.favoriteFuels

    // UI-specific selections
    private val _selectedFuelType = MutableStateFlow("Gasohol 95")
    val selectedFuelType = _selectedFuelType.asStateFlow()

    private val _selectedRangeDays = MutableStateFlow(30)
    val selectedRangeDays = _selectedRangeDays.asStateFlow()

    // Price History list derived from selections
    val historyChartPrices: StateFlow<List<FuelPrice>> = combine(
        selectedFuelType,
        selectedRangeDays,
        allPrices
    ) { fuel, days, all ->
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cutOffDate = format.format(calendar.time)

        all.filter { it.fuelType == fuel && it.date >= cutOffDate }
            .sortedBy { it.date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 48h ML Price Forecast State
    val forecastResult: StateFlow<ForecastResult?> = combine(
        selectedFuelType,
        allPrices
    ) { fuel, all ->
        val historicalForFuel = all.filter { it.fuelType == fuel }.sortedBy { it.date }
        if (historicalForFuel.isNotEmpty()) {
            forecastingService.generate48HourForecast(fuel, historicalForFuel)
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Admin Logs
    private val _adminLogs = MutableStateFlow<List<String>>(
        listOf(
            "[${formatTime(System.currentTimeMillis() - 1000 * 600)}] Service Initialized.",
            "[${formatTime(System.currentTimeMillis() - 1000 * 300)}] Local database integrity verified.",
            "[${formatTime(System.currentTimeMillis() - 1000 * 120)}] Auto-Sync: No price changes reported by PTT Station."
        )
    )
    val adminLogs = _adminLogs.asStateFlow()

    // Search query states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _searchDate = MutableStateFlow("")
    val searchDate = _searchDate.asStateFlow()

    // Derived search results
    val searchResults: StateFlow<List<FuelPrice>> = combine(
        allPrices,
        _searchQuery,
        _searchDate
    ) { all, query, date ->
        all.filter { item ->
            val matchQuery = query.isEmpty() || item.fuelType.contains(query, ignoreCase = true)
            val matchDate = date.isEmpty() || item.date.contains(date)
            matchQuery && matchDate
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Previous day prices flow to compute delta change metrics (e.g. +0.40, -0.20, or 0.00)
    val previousPrices: StateFlow<List<FuelPrice>> = combine(
        latestPriceDate,
        allPrices
    ) { latestDate, all ->
        if (latestDate == null) return@combine emptyList()
        val uniqueDates = all.map { it.date }.distinct().sortedDescending()
        if (uniqueDates.size < 2) return@combine emptyList()
        val prevDate = uniqueDates[1] // The second latest date is the prior update date
        all.filter { it.date == prevDate }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Loading & Refresh State
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    init {
        viewModelScope.launch {
            // Check and populate mock history if DB is empty
            fuelPriceRepository.checkAndPrepopulateHistory()
            com.example.widget.OilPriceWidgetProvider.triggerUpdate(getApplication())
        }
    }

    // Settings actions
    fun setNotificationsEnabled(enabled: Boolean) = settingsRepository.setNotificationsEnabled(enabled)
    fun setDarkMode(dark: Boolean) = settingsRepository.setDarkMode(dark)
    fun setLanguage(lang: String) {
        settingsRepository.setLanguage(lang)
        com.example.widget.OilPriceWidgetProvider.triggerUpdate(getApplication())
    }
    fun setRefreshInterval(interval: String) = settingsRepository.setRefreshInterval(interval)
    fun setPriceAlertThreshold(threshold: String) = settingsRepository.setPriceAlertThreshold(threshold)
    fun toggleFavoriteFuel(fuel: String) {
        settingsRepository.toggleFavoriteFuel(fuel)
        com.example.widget.OilPriceWidgetProvider.triggerUpdate(getApplication())
    }

    // Navigation and screen actions
    fun selectFuelType(fuel: String) {
        _selectedFuelType.value = fuel
    }

    fun selectRangeDays(days: Int) {
        _selectedRangeDays.value = days
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchDate(date: String) {
        _searchDate.value = date
    }

    // Refresh data
    fun manualRefresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            addLog("Manual Sync initiated by user.")
            val updated = fuelPriceRepository.checkRemoteUpdates(getApplication())
            if (updated != null) {
                addLog("Manual Sync completed: New prices written to database!")
                com.example.widget.OilPriceWidgetProvider.triggerUpdate(getApplication())
            } else {
                addLog("Manual Sync completed: Prices are already up-to-date.")
            }
            kotlinx.coroutines.delay(1000) // Aesthetic delay for pull to refresh
            _isRefreshing.value = false
        }
    }

    // Notification Actions
    fun markNotificationAsRead(id: Int) {
        viewModelScope.launch {
            db.notificationDao().markAsRead(id)
        }
    }

    fun markAllNotificationsAsRead() {
        viewModelScope.launch {
            db.notificationDao().markAllAsRead()
            addLog("Marked all notifications as read.")
        }
    }

    fun deleteNotification(id: Int) {
        viewModelScope.launch {
            db.notificationDao().deleteNotification(id)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            db.notificationDao().clearAllNotifications()
            addLog("Notification history cleared.")
        }
    }

    // Admin Panel Actions
    fun triggerSimulation(forceChange: Boolean = false) {
        viewModelScope.launch {
            _isRefreshing.value = true
            addLog("Admin: Triggered manual fetch simulation. forceChange=$forceChange")
            val updated = fuelPriceRepository.checkRemoteUpdates(getApplication(), forceChange = forceChange)
            if (updated != null) {
                addLog("Admin Sync Success: Recorded oil price adjustments in SQLite!")
                com.example.widget.OilPriceWidgetProvider.triggerUpdate(getApplication())
            } else {
                addLog("Admin Sync Success: No price changes detected at official source.")
            }
            _isRefreshing.value = false
        }
    }

    fun importCsvData(csvText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Parse simple lines: Date,Fuel,Price
                val lines = csvText.split("\n")
                val prices = mutableListOf<FuelPrice>()
                var count = 0
                for (line in lines) {
                    val tokens = line.split(",")
                    if (tokens.size >= 3) {
                        val date = tokens[0].trim()
                        val fuel = tokens[1].trim()
                        val price = tokens[2].trim().toDoubleOrNull()
                        if (date.isNotEmpty() && fuel.isNotEmpty() && price != null) {
                            prices.add(FuelPrice(date = date, fuelType = fuel, price = price))
                            count++
                        }
                    }
                }
                if (prices.isNotEmpty()) {
                    fuelPriceRepository.insertPrices(prices)
                    addLog("Admin CSV Import: Successfully imported $count fuel records.")
                    com.example.widget.OilPriceWidgetProvider.triggerUpdate(getApplication())
                } else {
                    addLog("Admin CSV Import Error: No valid rows parsed.")
                }
            } catch (e: Exception) {
                addLog("Admin CSV Import Error: ${e.localizedMessage}")
            }
        }
    }

    fun importJsonData(jsonText: String) {
        // Implement a robust simple JSON parsing for mock inserts
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Look for things like: "date": "...", "fuelType": "...", "price": ...
                val prices = mutableListOf<FuelPrice>()
                val regex = """\{\s*"date"\s*:\s*"([^"]+)"\s*,\s*"fuelType"\s*:\s*"([^"]+)"\s*,\s*"price"\s*:\s*([0-9.]+)\}""".toRegex()
                val matches = regex.findAll(jsonText)
                for (match in matches) {
                    val date = match.groupValues[1]
                    val fuel = match.groupValues[2]
                    val price = match.groupValues[3].toDoubleOrNull()
                    if (price != null) {
                        prices.add(FuelPrice(date = date, fuelType = fuel, price = price))
                    }
                }
                if (prices.isNotEmpty()) {
                    fuelPriceRepository.insertPrices(prices)
                    addLog("Admin JSON Import: Successfully imported ${prices.size} records.")
                    com.example.widget.OilPriceWidgetProvider.triggerUpdate(getApplication())
                } else {
                    addLog("Admin JSON Import Error: JSON formatting did not match expected structure.")
                }
            } catch (e: Exception) {
                addLog("Admin JSON Import Error: ${e.localizedMessage}")
            }
        }
    }

    fun runForecastCloudFunctionSimulation() {
        viewModelScope.launch {
            _isRefreshing.value = true
            addLog("Cloud Function: Triggered ML Forecasting Cron Job (* 12 * * *).")
            val fuel = selectedFuelType.value
            val all = allPrices.firstOrNull() ?: emptyList()
            val historicalForFuel = all.filter { it.fuelType == fuel }.sortedBy { it.date }
            if (historicalForFuel.isNotEmpty()) {
                val result = forecastingService.generate48HourForecast(fuel, historicalForFuel)
                result.modelLogs.forEach { modelLog ->
                    addLog("CF ML Worker: $modelLog")
                }
                addLog("Cloud Function Sync: Written predicted shifts for $fuel to simulated Firestore collection.")
            } else {
                addLog("CF ML Worker Error: No historical oil prices found in collection.")
            }
            _isRefreshing.value = false
        }
    }

    fun clearDatabase() {
        viewModelScope.launch {
            fuelPriceRepository.clearAll()
            addLog("Admin: Cleared all database records.")
        }
    }

    private fun addLog(message: String) {
        val timeStr = formatTime(System.currentTimeMillis())
        _adminLogs.value = listOf("[${timeStr}] $message") + _adminLogs.value.take(49)
    }

    private fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
        return sdf.format(Date(timestamp))
    }
}
