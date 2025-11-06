package com.example.mysmartpantry.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.mysmartpantry.domain.SettingsRepository
import com.example.mysmartpantry.domain.UserRepository

class SettingsVmFactory(
    private val userRepo: UserRepository,
    private val settingsRepo: SettingsRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SettingsViewModel(userRepo, settingsRepo) as T
    }
}