package com.example.mysmartpantry.ui.main.budget

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.example.mysmartpantry.databinding.BottomsheetSetBudgetBinding
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.data.remote.FirestoreBudgetRepository
import kotlinx.coroutines.launch

class SetBudgetBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomsheetSetBudgetBinding? = null
    private val binding get() = _binding!!

    private val repo = FirestoreBudgetRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomsheetSetBudgetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        binding.btnSaveBudget.setOnClickListener {
            val budgetStr = binding.etBudget.text.toString().trim()

            if (budgetStr.isNotEmpty()) {
                val limit = budgetStr.toDouble()

                lifecycleScope.launch {
                    repo.setBudget(limit)
                    parentFragmentManager.setFragmentResult("budget_updated", Bundle())
                    dismiss()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
