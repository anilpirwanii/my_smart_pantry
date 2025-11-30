package com.example.mysmartpantry.domain

data class Store(
    val name: String,
    val totalSpent: Double = 0.0,
    val purchaseCount: Int = 0,
    val averageAmount: Double = 0.0,
    val lastVisitDate: Long = 0L,
    val isFavorite: Boolean = false,
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val placeId: String = "" // Google Places ID for future reference
) {
    val averageAmountFormatted: String
        get() = String.format("%.2f", averageAmount)
    
    val totalSpentFormatted: String
        get() = String.format("%.2f", totalSpent)
    
    val hasLocation: Boolean
        get() = latitude != 0.0 && longitude != 0.0
}

