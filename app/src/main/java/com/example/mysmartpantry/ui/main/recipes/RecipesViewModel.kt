package com.example.mysmartpantry.ui.main.recipes

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mysmartpantry.data.remote.FirestoreRecipeRepository
import com.example.mysmartpantry.domain.SavedRecipe
import kotlinx.coroutines.launch

class RecipesViewModel : ViewModel() {

    private val repository = FirestoreRecipeRepository()

    private val _savedRecipes = MutableLiveData<List<SavedRecipe>>()
    val savedRecipes: LiveData<List<SavedRecipe>> = _savedRecipes

    private val _statusMessage = MutableLiveData<String>()
    val statusMessage: LiveData<String> = _statusMessage
    val selectedRecipe = MutableLiveData<SavedRecipe>()
    fun loadRecipes() {
        viewModelScope.launch {
            try {
                val list = repository.getAllSavedRecipes()
                _savedRecipes.value = list
            } catch (e: Exception) {
                e.printStackTrace()
                _statusMessage.value = "Failed to load cookbook"
            }
        }
    }

    fun saveRecipe(recipe: SavedRecipe) {
        viewModelScope.launch {
            try {
                val newEntry = recipe.copy(id = "")
                repository.saveRecipe(newEntry)
                _statusMessage.value = "Recipe saved to Cookbook!"
            } catch (e: Exception) {
                e.printStackTrace()
                _statusMessage.value = "Error saving recipe"
            }
        }
    }

    fun deleteRecipe(recipeId: String) {
        viewModelScope.launch {
            try {
                repository.deleteRecipe(recipeId)
                _statusMessage.value = "Recipe removed"
                loadRecipes()
            } catch (e: Exception) {
                _statusMessage.value = "Error deleting recipe"
            }
        }
    }
    fun selectRecipe(recipe: SavedRecipe) {
        selectedRecipe.value = recipe
    }
}