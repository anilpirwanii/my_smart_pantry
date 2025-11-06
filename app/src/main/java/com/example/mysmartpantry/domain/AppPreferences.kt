package com.example.mysmartpantry.domain
import kotlinx.coroutines.flow.Flow
data class AppPreferences(
    val theme: String = "system",    // system|light|dark
    val units: String = "metric",    // metric|us
    val sortDefault: String = "expiry",
    val notificationsEnabled: Boolean = true,
    val warnDaysBeforeExpiry: Int = 3,
    val lowStockThreshold: Int = 1
)
interface SettingsRepository {
    val prefs: Flow<AppPreferences>
    suspend fun setTheme(v: String)
    suspend fun setUnits(v: String)
    suspend fun setSortDefault(v: String)
    suspend fun setNotificationsEnabled(v: Boolean)
    suspend fun setWarnDays(v: Int)
    suspend fun setLowStock(v: Int)
}