package com.example.mysmartpantry.domain

interface BudgetRepository {
    suspend fun getBudget(): Double
    suspend fun setBudget(limit: Double)
}
