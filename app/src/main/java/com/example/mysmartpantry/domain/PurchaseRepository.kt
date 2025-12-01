package com.example.mysmartpantry.domain

interface PurchaseRepository {
    suspend fun addPurchase(purchase: Purchase)
    suspend fun getPurchasesForCurrentMonth(): List<Purchase>
    suspend fun getAllPurchases(): List<Purchase>
    suspend fun getPurchasesByStore(storeName: String): List<Purchase>
}
