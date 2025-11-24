package com.example.mysmartpantry.ui.main.budget

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mysmartpantry.data.remote.FirestoreBudgetRepository
import com.example.mysmartpantry.data.remote.FirestorePurchaseRepository
import com.example.mysmartpantry.databinding.FragmentBudgetBinding

class BudgetFragment : Fragment() {

    private var _binding: FragmentBudgetBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BudgetViewModel by viewModels {
        BudgetViewModelFactory(
            FirestoreBudgetRepository(),
            FirestorePurchaseRepository()
        )
    }

    private lateinit var adapter: PurchaseAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBudgetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupObservers()
        setupFAB()

        binding.btnSetBudget.setOnClickListener {
            val sheet = SetBudgetBottomSheet()
            sheet.show(parentFragmentManager, "SetBudgetBottomSheet")
        }

        parentFragmentManager.setFragmentResultListener(
            "budget_updated",
            viewLifecycleOwner
        ) { _, _ ->
            viewModel.loadBudget()
        }

        parentFragmentManager.setFragmentResultListener(
            "purchase_added",
            viewLifecycleOwner
        ) { _, _ ->
            viewModel.loadBudget()
        }
        viewModel.loadBudget()
    }

    private fun setupRecyclerView() {
        adapter = PurchaseAdapter()
        binding.recyclerViewPurchases.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewPurchases.adapter = adapter
    }

    private fun setupObservers() {

        viewModel.limit.observe(viewLifecycleOwner) { limit ->
            binding.tvLimit.text = "$${limit} Limit"
        }

        viewModel.spent.observe(viewLifecycleOwner) { spent ->
            binding.tvSpent.text = "$${spent} Spent"
        }

        viewModel.remaining.observe(viewLifecycleOwner) { remaining ->
            binding.tvRemaining.text = "$${remaining} Remaining"
            binding.budgetProgress.max = viewModel.limit.value?.toInt() ?: 2000
            binding.budgetProgress.progress = viewModel.spent.value?.toInt() ?: 0
        }

        viewModel.purchases.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
        }
    }

    private fun setupFAB() {
        binding.fabAddPurchase.setOnClickListener {
            val sheet = AddPurchaseBottomSheet()
            sheet.show(parentFragmentManager, "AddPurchaseBottomSheet")
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
