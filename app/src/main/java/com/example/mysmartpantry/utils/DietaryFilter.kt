package com.example.mysmartpantry.utils

import com.example.mysmartpantry.domain.DietaryPrefs


object DietaryFilter {
    
    // Checks if a recipe/item matches the user's dietary preferences.
    fun matchesDietaryPreferences(
        recipeTags: List<String>,
        dietaryPrefs: DietaryPrefs
    ): Boolean {
        // If no dietary preferences are set, show all recipes
        if (!hasAnyDietaryPreference(dietaryPrefs)) {
            return true
        }
        
        // Check each dietary preference
        if (dietaryPrefs.vegetarian && !recipeTags.contains("vegetarian")) {
            return false
        }
        
        if (dietaryPrefs.vegan && !recipeTags.contains("vegan")) {
            return false
        }
        
        if (dietaryPrefs.glutenFree && !recipeTags.contains("gluten-free")) {
            return false
        }
        
        if (dietaryPrefs.nutAllergy && recipeTags.contains("nuts") || recipeTags.contains("contains-nuts")) {
            return false
        }
        
        if (dietaryPrefs.halal && !recipeTags.contains("halal")) {
            return false
        }
        
        if (dietaryPrefs.kosher && !recipeTags.contains("kosher")) {
            return false
        }
        
        if (dietaryPrefs.lowCarb && !recipeTags.contains("low-carb")) {
            return false
        }
        
        return true
    }
    
    //Checks if user has any dietary preferences set
    fun hasAnyDietaryPreference(dietaryPrefs: DietaryPrefs): Boolean {
        return dietaryPrefs.vegetarian ||
                dietaryPrefs.vegan ||
                dietaryPrefs.glutenFree ||
                dietaryPrefs.nutAllergy ||
                dietaryPrefs.halal ||
                dietaryPrefs.kosher ||
                dietaryPrefs.lowCarb
    }
    
    // Gets a list of active dietary preference names
    fun getActivePreferences(dietaryPrefs: DietaryPrefs): List<String> {
        val active = mutableListOf<String>()
        if (dietaryPrefs.vegetarian) active.add("Vegetarian")
        if (dietaryPrefs.vegan) active.add("Vegan")
        if (dietaryPrefs.glutenFree) active.add("Gluten Free")
        if (dietaryPrefs.nutAllergy) active.add("Nut Allergy")
        if (dietaryPrefs.halal) active.add("Halal")
        if (dietaryPrefs.kosher) active.add("Kosher")
        if (dietaryPrefs.lowCarb) active.add("Low Carb")
        return active
    }
    
    // Filters a list of recipes based on dietary preferences
    fun <T> filterRecipes(
        recipes: List<T>,
        dietaryPrefs: DietaryPrefs,
        getTags: (T) -> List<String>
    ): List<T> {
        if (!hasAnyDietaryPreference(dietaryPrefs)) {
            return recipes
        }
        
        return recipes.filter { recipe ->
            matchesDietaryPreferences(getTags(recipe), dietaryPrefs)
        }
    }
}



