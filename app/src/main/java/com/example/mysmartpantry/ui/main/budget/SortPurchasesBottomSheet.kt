package com.example.mysmartpantry.ui.main.budget

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import com.example.mysmartpantry.databinding.BottomsheetSortPurchasesBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class SortPurchasesBottomSheet : BottomSheetDialogFragment() {

    private lateinit var binding: BottomsheetSortPurchasesBinding

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = BottomsheetSortPurchasesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        binding.radioDateDesc.setOnClickListener { choose(SortMode.DATE_DESC) }
        binding.radioDateAsc.setOnClickListener { choose(SortMode.DATE_ASC) }
        binding.radioAmountDesc.setOnClickListener { choose(SortMode.AMOUNT_DESC) }
        binding.radioAmountAsc.setOnClickListener { choose(SortMode.AMOUNT_ASC) }
        binding.radioCategoryAsc.setOnClickListener { choose(SortMode.CATEGORY_ASC) }
        binding.radioCategoryDesc.setOnClickListener { choose(SortMode.CATEGORY_DESC) }
    }

    private fun choose(mode: SortMode) {
        parentFragmentManager.setFragmentResult("sort_selected", bundleOf("mode" to mode.name))
        dismiss()
    }
}
