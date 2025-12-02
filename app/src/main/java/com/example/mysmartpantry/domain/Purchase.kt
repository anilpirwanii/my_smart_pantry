package com.example.mysmartpantry.domain

data class Purchase(
    val store: String? = "Unknown Store",
    val category: String = "Uncategorized",
    val date: Long? = 0L,
    val amount: Double? = 0.0,
    val userId: String = "",
    val pantryId: String? = null
)

data class PurchaseItem(
    val id: String,
    val purchase: Purchase
)

