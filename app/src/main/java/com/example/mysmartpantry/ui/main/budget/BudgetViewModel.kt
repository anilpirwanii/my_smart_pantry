package com.example.mysmartpantry.ui.main.budget

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mysmartpantry.domain.BudgetRepository
import com.example.mysmartpantry.domain.Purchase
import com.example.mysmartpantry.domain.PurchaseItem
import com.example.mysmartpantry.domain.PurchaseRepository
import kotlinx.coroutines.launch

class BudgetViewModel(
    private val budgetRepo: BudgetRepository,
    private val purchaseRepo: PurchaseRepository
) : ViewModel() {

    val remaining = MutableLiveData<Double>()
    val spent = MutableLiveData<Double>()
    val limit = MutableLiveData<Double>()
    val purchases = MutableLiveData<List<PurchaseItem>>()
    private val _sortMode = MutableLiveData(SortMode.DATE_DESC)
    val monthlyTotals = MutableLiveData<List<Double>>()

    fun loadMonthlyTotals() = viewModelScope.launch {
        monthlyTotals.value = purchaseRepo.getMonthlyTotals()
    }


    fun loadBudget() = viewModelScope.launch {
        val budgetLimit = budgetRepo.getBudget()
        val purchaseList = purchaseRepo.getPurchasesForCurrentMonth()

        val sorted = when (_sortMode.value) {
            SortMode.DATE_DESC -> purchaseList.sortedByDescending { it.purchase.date }
            SortMode.DATE_ASC -> purchaseList.sortedBy { it.purchase.date }
            SortMode.AMOUNT_DESC -> purchaseList.sortedByDescending { it.purchase.amount }
            SortMode.AMOUNT_ASC -> purchaseList.sortedBy { it.purchase.amount }
            SortMode.CATEGORY_ASC -> purchaseList.sortedBy { it.purchase.store?.lowercase() }
            SortMode.CATEGORY_DESC -> purchaseList.sortedByDescending { it.purchase.store?.lowercase() }
        }

        val spentTotal = sorted.sumOf { it.purchase.amount ?: 0.0 }

        limit.value = budgetLimit
        spent.value = spentTotal
        remaining.value = budgetLimit - spentTotal
        purchases.value = sorted
    }


    fun deletePurchase(id: String) {
        viewModelScope.launch {
            purchaseRepo.deletePurchase(id)
        }
    }

    fun updateBudget(newLimit: Double) = viewModelScope.launch {
        budgetRepo.setBudget(newLimit)
        loadBudget()
    }

    fun setSortMode(mode: SortMode) {
        _sortMode.value = mode
        loadBudget()
    }
}
