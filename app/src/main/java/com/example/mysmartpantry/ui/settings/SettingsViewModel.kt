package com.example.mysmartpantry.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mysmartpantry.domain.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val userRepo: UserRepository, private val settingsRepo: SettingsRepository) : ViewModel() {
    // Use WhileSubscribed to ensure Flow starts collecting when needed
    val profile: StateFlow<UserProfile> =
        userRepo.profile().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())
    val prefs: StateFlow<AppPreferences> =
        settingsRepo.prefs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    fun saveProfile(p: UserProfile) = viewModelScope.launch { userRepo.updateProfile(p) }
    fun setTheme(v: String) = viewModelScope.launch { settingsRepo.setTheme(v) }
    fun setUnits(v: String) = viewModelScope.launch { settingsRepo.setUnits(v) }
    fun setSort(v: String) = viewModelScope.launch { settingsRepo.setSortDefault(v) }
    fun setNotif(on: Boolean) = viewModelScope.launch {
        settingsRepo.setNotificationsEnabled(on)
    }
    fun setWarnDays(days: Int) = viewModelScope.launch { settingsRepo.setWarnDays(days) }
    fun setLowStock(threshold: Int) = viewModelScope.launch { settingsRepo.setLowStock(threshold) }
}