package com.example.mysmartpantry.domain

import kotlinx.coroutines.flow.StateFlow

interface PurchaseRepository {
    suspend fun addPurchase(purchase: Purchase)
    suspend fun getPurchasesForCurrentMonth(): List<PurchaseItem>
    suspend fun getAllPurchases(): List<Purchase>
    suspend fun getPurchasesByStore(storeName: String): List<Purchase>
    suspend fun deletePurchase(id: String)
    suspend fun updatePurchase(id: String, purchase: Purchase)
}
