package com.example.mysmartpantry.ui.main.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.mysmartpantry.domain.BudgetRepository
import com.example.mysmartpantry.domain.PurchaseRepository

class BudgetViewModelFactory(
    private val budgetRepo: BudgetRepository,
    private val purchaseRepo: PurchaseRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BudgetViewModel::class.java)) {
            return BudgetViewModel(budgetRepo, purchaseRepo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
