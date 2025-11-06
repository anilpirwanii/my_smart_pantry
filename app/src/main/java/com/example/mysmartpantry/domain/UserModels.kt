package com.example.mysmartpantry.domain

data class DietaryPrefs(
    val vegetarian: Boolean = false,
    val vegan: Boolean = false,
    val glutenFree: Boolean = false,
    val nutAllergy: Boolean = false,
    val halal: Boolean = false,
    val kosher: Boolean = false,
    val lowCarb: Boolean = false
)

data class DomainPrefs(
    val units: String = "metric",      // "metric" | "us"
)

data class UserProfile(
    val displayName: String = "",
    val email: String = "",
    val age: Int? = null,
    val phone: String = "",
    val gender: String = "",
    val photoUrl: String = "",
    val dietary: DietaryPrefs = DietaryPrefs(),
    val domainPrefs: DomainPrefs = DomainPrefs()
)