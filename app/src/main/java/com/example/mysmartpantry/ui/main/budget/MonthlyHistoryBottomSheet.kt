package com.example.mysmartpantry.ui.main.budget

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mysmartpantry.data.remote.FirestoreBudgetRepository
import com.example.mysmartpantry.data.remote.FirestorePurchaseRepository
import com.example.mysmartpantry.databinding.BottomsheetHistoryBinding

class MonthlyHistoryBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomsheetHistoryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BudgetViewModel by viewModels {
        BudgetViewModelFactory(FirestoreBudgetRepository(), FirestorePurchaseRepository())
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = BottomsheetHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.recyclerHistory.layoutManager = LinearLayoutManager(requireContext())
        val adapter = MonthlyHistoryAdapter()
        binding.recyclerHistory.adapter = adapter

        viewModel.monthlyTotals.observe(viewLifecycleOwner) { totals ->
            adapter.submitList(totals)
        }

        viewModel.loadMonthlyTotals()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
