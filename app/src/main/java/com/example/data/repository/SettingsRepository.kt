package com.example.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("oil_price_thailand_pro_prefs", Context.MODE_PRIVATE)

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean("notifications_enabled", true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _darkMode = MutableStateFlow(prefs.getBoolean("dark_mode", false))
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _language = MutableStateFlow(prefs.getString("language", "th") ?: "th")
    val language: StateFlow<String> = _language.asStateFlow()

    private val _refreshInterval = MutableStateFlow(prefs.getString("refresh_interval", "15 min") ?: "15 min")
    val refreshInterval: StateFlow<String> = _refreshInterval.asStateFlow()

    private val _priceAlertThreshold = MutableStateFlow(prefs.getString("price_alert_threshold", "0.00") ?: "0.00")
    val priceAlertThreshold: StateFlow<String> = _priceAlertThreshold.asStateFlow()

    private val defaultFuels = setOf(
        "Gasohol 95", "Gasohol 91", "E20", "Diesel"
    )
    private val _favoriteFuels = MutableStateFlow(
        prefs.getStringSet("favorite_fuels", defaultFuels) ?: defaultFuels
    )
    val favoriteFuels: StateFlow<Set<String>> = _favoriteFuels.asStateFlow()

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
        _notificationsEnabled.value = enabled
    }

    fun setDarkMode(dark: Boolean) {
        prefs.edit().putBoolean("dark_mode", dark).apply()
        _darkMode.value = dark
    }

    fun setLanguage(lang: String) {
        prefs.edit().putString("language", lang).apply()
        _language.value = lang
    }

    fun setRefreshInterval(interval: String) {
        prefs.edit().putString("refresh_interval", interval).apply()
        _refreshInterval.value = interval
    }

    fun setPriceAlertThreshold(threshold: String) {
        prefs.edit().putString("price_alert_threshold", threshold).apply()
        _priceAlertThreshold.value = threshold
    }

    fun toggleFavoriteFuel(fuel: String) {
        val current = _favoriteFuels.value.toMutableSet()
        if (current.contains(fuel)) {
            // Keep at least one favorite
            if (current.size > 1) {
                current.remove(fuel)
            }
        } else {
            current.add(fuel)
        }
        prefs.edit().putStringSet("favorite_fuels", current).apply()
        _favoriteFuels.value = current
    }
}
