package com.example.mysmartpantry.ui.main.budget

import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.data.remote.FirestoreBudgetRepository
import com.example.mysmartpantry.data.remote.FirestorePurchaseRepository
import com.example.mysmartpantry.databinding.FragmentBudgetBinding
import com.example.mysmartpantry.domain.Purchase
import androidx.core.graphics.toColorInt
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.EventBootstrap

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
        setupSwipeGestures()

        EventBootstrap.setOnPurchaseCreatedCallback {
            viewModel.loadBudget()
        }

        binding.btnSetBudget.setOnClickListener {
            val sheet = SetBudgetBottomSheet()
            sheet.show(parentFragmentManager, "SetBudgetBottomSheet")
        }

        binding.btnSort.setOnClickListener {
            SortPurchasesBottomSheet().show(parentFragmentManager, "SortPurchases")
        }

        binding.btnPurchaseHistory.setOnClickListener {
            val sheet = MonthlyHistoryBottomSheet()
            sheet.show(parentFragmentManager, "HistorySheet")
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

        parentFragmentManager.setFragmentResultListener(
            "purchase_updated",
            viewLifecycleOwner
        ) { _, _ ->
            viewModel.loadBudget()
        }

        parentFragmentManager.setFragmentResultListener("sort_selected", viewLifecycleOwner) { _, bundle ->
            val mode = SortMode.valueOf(bundle.getString("mode")!!)
            viewModel.setSortMode(mode)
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

    private fun setupSwipeGestures() {
        val swipeCallback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                val item = adapter.currentList[position]
                val purchase = item.purchase
                val id = item.id

                when (direction) {
                    ItemTouchHelper.LEFT -> {
                        viewModel.deletePurchase(id)
                        viewModel.loadBudget()
                    }
                    ItemTouchHelper.RIGHT -> {
                        openEditBottomSheet(id, purchase)
                        adapter.notifyItemChanged(position)
                    }
                }
            }

            override fun onChildDraw(
                c: android.graphics.Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                val itemView = viewHolder.itemView
                val paint = Paint()

                if (dX > 0) {
                    paint.color = "#1976D2".toColorInt()
                    c.drawRect(
                        itemView.left.toFloat(),
                        itemView.top.toFloat(),
                        itemView.left + dX,
                        itemView.bottom.toFloat(),
                        paint
                    )

                    val icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_edit)!!
                    val iconMargin = (itemView.height - icon.intrinsicHeight) / 2
                    val iconTop = itemView.top + (itemView.height - icon.intrinsicHeight) / 2
                    val iconBottom = iconTop + icon.intrinsicHeight
                    val iconLeft = itemView.left + iconMargin
                    val iconRight = iconLeft + icon.intrinsicWidth

                    icon.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                    icon.draw(c)
                }

                if (dX < 0) {
                    paint.color = "#D32F2F".toColorInt()
                    c.drawRect(
                        itemView.right + dX,
                        itemView.top.toFloat(),
                        itemView.right.toFloat(),
                        itemView.bottom.toFloat(),
                        paint
                    )

                    val icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_delete)!!
                    val iconMargin = (itemView.height - icon.intrinsicHeight) / 2
                    val iconTop = itemView.top + (itemView.height - icon.intrinsicHeight) / 2
                    val iconBottom = iconTop + icon.intrinsicHeight
                    val iconRight = itemView.right - iconMargin
                    val iconLeft = iconRight - icon.intrinsicWidth

                    icon.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                    icon.draw(c)
                }

                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }

        ItemTouchHelper(swipeCallback).attachToRecyclerView(binding.recyclerViewPurchases)
    }


    private fun openEditBottomSheet(id: String, purchase: Purchase) {
        val sheet = AddPurchaseBottomSheet()

        sheet.arguments = Bundle().apply {
            putBoolean("edit_mode", true)
            putString("id", id)
            putString("store", purchase.store ?: "")
            putString("category", purchase.category)
            putDouble("amount", purchase.amount ?: 0.0)
            putLong("date", purchase.date ?: System.currentTimeMillis())
            putString("pantryId", purchase.pantryId ?: "")
        }

        sheet.show(parentFragmentManager, "EditPurchaseBottomSheet")
    }



    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
