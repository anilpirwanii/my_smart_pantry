package com.example.mysmartpantry.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.mysmartpantry.database.PantryItem
import com.example.mysmartpantry.repository.PantryRepository
import kotlinx.coroutines.launch

class PantryViewModel(private val repository: PantryRepository) : ViewModel() {

    val allPantryItems: LiveData<List<PantryItem>> = repository.allPantryItems.asLiveData()

    // LiveData to communicate sync status to the UI (optional but good for Toast messages)
    private val _syncStatus = MutableLiveData<String>()
    val syncStatus: LiveData<String> = _syncStatus

    fun insert(pantryItem: PantryItem) = viewModelScope.launch {
        repository.insert(pantryItem)
    }

    fun delete(id: Long) = viewModelScope.launch {
        repository.delete(id)
    }

    fun deleteAll() = viewModelScope.launch {
        repository.deleteAll()
    }

    // --- SYNC FUNCTIONS (New) ---

    fun uploadData() = viewModelScope.launch {
        _syncStatus.value = "Syncing to Cloud..."
        try {
            repository.syncToCloud()
            _syncStatus.value = "Upload Complete!"
        } catch (e: Exception) {
            _syncStatus.value = "Upload Failed: ${e.localizedMessage}"
        }
    }

    fun downloadData() = viewModelScope.launch {
        _syncStatus.value = "Restoring from Cloud..."
        try {
            repository.restoreFromCloud()
            _syncStatus.value = "Restore Complete!"
        } catch (e: Exception) {
            _syncStatus.value = "Restore Failed: ${e.localizedMessage}"
        }
    }
}

class PantryViewModelFactory(private val repository: PantryRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PantryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PantryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}