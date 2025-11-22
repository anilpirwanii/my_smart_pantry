package com.example.mysmartpantry.viewmodel
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.mysmartpantry.database.PantryItem
import com.example.mysmartpantry.repository.PantryRepository
import kotlinx.coroutines.launch

class PantryViewModel(private val repository: PantryRepository) : ViewModel() {

    val allPantryItems: LiveData<List<PantryItem>> = repository.allPantryItems.asLiveData()

    fun insert(pantryItem: PantryItem) = viewModelScope.launch {
        repository.insert(pantryItem)
    }

    fun delete(id: Long) = viewModelScope.launch {
        repository.delete(id)
    }

    fun deleteAll() = viewModelScope.launch {
        repository.deleteAll()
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