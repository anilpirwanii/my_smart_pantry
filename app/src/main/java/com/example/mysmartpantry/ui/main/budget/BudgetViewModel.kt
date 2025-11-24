package com.example.mysmartpantry.ui.main.budget

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mysmartpantry.domain.BudgetRepository
import com.example.mysmartpantry.domain.Purchase
import com.example.mysmartpantry.domain.PurchaseRepository
import kotlinx.coroutines.launch

class BudgetViewModel(
    private val budgetRepo: BudgetRepository,
    private val purchaseRepo: PurchaseRepository
) : ViewModel() {

    val remaining = MutableLiveData<Double>()
    val spent = MutableLiveData<Double>()
    val limit = MutableLiveData<Double>()
    val purchases = MutableLiveData<List<Purchase>>()

    fun loadBudget() = viewModelScope.launch {
        val budgetLimit = budgetRepo.getBudget()
        val purchaseList = purchaseRepo.getPurchasesForCurrentMonth().sortedByDescending { it.date }

        val spentTotal = purchaseList.sumOf { it.amount }

        limit.value = budgetLimit
        spent.value = spentTotal
        remaining.value = budgetLimit - spentTotal
        purchases.value = purchaseList
    }

    fun updateBudget(newLimit: Double) = viewModelScope.launch {
        budgetRepo.setBudget(newLimit)
        loadBudget()
    }
}
