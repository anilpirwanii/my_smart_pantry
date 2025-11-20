package com.example.mysmartpantry.utils

import com.example.mysmartpantry.domain.AppPreferences
import com.example.mysmartpantry.domain.DietaryPrefs
import com.example.mysmartpantry.domain.UserProfile
import kotlinx.coroutines.flow.StateFlow

/**
 * Centralized settings manager that provides easy access to all app settings.
 * Use this from any fragment or activity to check settings and apply them.
 */
class AppSettingsManager(
    private val preferencesFlow: StateFlow<AppPreferences>,
    private val profileFlow: StateFlow<UserProfile>
) {
    
    private val preferences: AppPreferences get() = preferencesFlow.value
    private val profile: UserProfile get() = profileFlow.value
    
    // Checks if user prefers metric units
    fun isMetric(): Boolean = preferences.units == "metric"
    
    // Formats weight with appropriate unit
    fun formatWeight(weightKg: Double): String {
        return UnitConverter.formatWeight(weightKg, preferences)
    }
    
    // Formats volume with appropriate unit
    fun formatVolume(volumeL: Double): String {
        return UnitConverter.formatVolume(volumeL, preferences)
    }
    
    // Gets weight unit symbol
    fun getWeightUnit(): String = UnitConverter.getWeightUnit(preferences)
    
    // Gets volume unit symbol
    fun getVolumeUnit(): String = UnitConverter.getVolumeUnit(preferences)
    
    
    // Gets current dietary preferences
    fun getDietaryPreferences(): DietaryPrefs = profile.dietary
    
    // Checks if a recipe matches user's dietary preferences
    fun matchesDietaryPreferences(recipeTags: List<String>): Boolean {
        return DietaryFilter.matchesDietaryPreferences(recipeTags, profile.dietary)
    }
    
    // Filters recipes based on dietary preferences
    fun <T> filterRecipes(
        recipes: List<T>,
        getTags: (T) -> List<String>
    ): List<T> {
        return DietaryFilter.filterRecipes(recipes, profile.dietary, getTags)
    }
    
    // Checks if user has any dietary preferences set
    fun hasDietaryPreferences(): Boolean {
        return DietaryFilter.hasAnyDietaryPreference(profile.dietary)
    }
    
    
    // Checks if notifications are enabled
    fun areNotificationsEnabled(): Boolean = preferences.notificationsEnabled
    
    // Should show notification (checks if enabled)
    fun shouldShowNotification(): Boolean = preferences.notificationsEnabled
    
    
    // Gets expiry warning days setting
    fun getWarnDaysBeforeExpiry(): Int = preferences.warnDaysBeforeExpiry
    
    // Gets low stock threshold setting
    fun getLowStockThreshold(): Int = preferences.lowStockThreshold
    
    // Checks if item is low stock based on threshold
    fun isLowStock(quantity: Int): Boolean = quantity <= preferences.lowStockThreshold
    
    // Checks if item should show expiry warning
    fun shouldWarnAboutExpiry(daysUntilExpiry: Int): Boolean {
        return daysUntilExpiry <= preferences.warnDaysBeforeExpiry
    }
    
    //Gets default sort preference
    fun getDefaultSort(): String = preferences.sortDefault
    
    //Checks if sort is by expiry
    fun isSortByExpiry(): Boolean = preferences.sortDefault == "expiry"
    
    // Checks if sort is by name
    fun isSortByName(): Boolean = preferences.sortDefault == "name"
    
    // Checks if sort is by category
    fun isSortByCategory(): Boolean = preferences.sortDefault == "category"
    
    // Gets current theme preference
    fun getTheme(): String = preferences.theme
    
    // Checks if dark theme is enabled
    fun isDarkTheme(): Boolean = preferences.theme == "dark"
    
    // Checks if light theme is enabled
    fun isLightTheme(): Boolean = preferences.theme == "light"
    
    // Checks if system theme is enabled
    fun isSystemTheme(): Boolean = preferences.theme == "system"
    
    //Gets user's display name
    fun getUserName(): String = profile.displayName
    
    // gets user's profile photo URL
    fun getProfilePhotoUrl(): String = profile.photoUrl
}

