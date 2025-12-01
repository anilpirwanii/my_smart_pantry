package com.example.mysmartpantry.ui.main.budget

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.example.mysmartpantry.databinding.BottomsheetAddPurchaseBinding
import com.example.mysmartpantry.domain.Purchase
import com.example.mysmartpantry.data.remote.FirestorePurchaseRepository
import androidx.lifecycle.lifecycleScope
import androidx.fragment.app.setFragmentResult
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import com.google.firebase.auth.FirebaseAuth

class AddPurchaseBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomsheetAddPurchaseBinding? = null
    private val binding get() = _binding!!
    private val repo = FirestorePurchaseRepository()
    private val auth = FirebaseAuth.getInstance()
    private var selectedDate: Long = System.currentTimeMillis()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomsheetAddPurchaseBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        val isEditing = arguments?.getBoolean("edit_mode") ?: false

        if (isEditing) {
            // prefill fields
            binding.etStore.setText(arguments?.getString("store") ?: "")
            binding.etCategory.setText(arguments?.getString("category") ?: "")
            binding.etAmount.setText(arguments?.getDouble("amount").toString())
            selectedDate = arguments?.getLong("date") ?: System.currentTimeMillis()
            binding.tvDate.text = formatDate(selectedDate)

            binding.btnSave.text = "Update Purchase"
        } else {
            // normal create mode
            binding.tvDate.text = formatDate(selectedDate)
        }

        binding.btnChangeDate.setOnClickListener {
            openDatePicker()
        }

        binding.btnSave.setOnClickListener {
            if (isEditing) updatePurchase()
            else savePurchase()
        }
    }

    private fun openDatePicker() {
        val c = Calendar.getInstance()
        c.timeInMillis = selectedDate

        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                val cal = Calendar.getInstance()
                cal.set(year, month, day, 0, 0)
                selectedDate = cal.timeInMillis
                binding.tvDate.text = formatDate(selectedDate)
            },
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updatePurchase() {
        val store = binding.etStore.text.toString().trim()
        val amountStr = binding.etAmount.text.toString().trim()
        val category = binding.etCategory.text.toString().trim()
        val uid = auth.currentUser?.uid ?: return

        if (store.isEmpty() || amountStr.isEmpty()) {
            return
        }

        val amount = amountStr.toDouble()

        val pantryId = arguments?.getString("pantryId")
        val id = arguments?.getString("id") ?: return

        val updated = Purchase(
            userId = uid,
            store = store,
            category = category,
            amount = amount,
            date = selectedDate,
            pantryId = pantryId
        )

        lifecycleScope.launch {
            repo.updatePurchase(id, updated)
            setFragmentResult("purchase_updated", Bundle())
            dismiss()
        }
    }


    private fun savePurchase() {
        val store = binding.etStore.text.toString().trim()
        val amountStr = binding.etAmount.text.toString().trim()
        val category = binding.etCategory.text.toString().trim()
        val uid = auth.currentUser?.uid ?: return

        if (store.isEmpty() || amountStr.isEmpty()) {
            return
        }

        val amount = amountStr.toDouble()

        val purchase = Purchase(
            userId = uid,
            store = store,
            category = category,
            amount = amount,
            date = selectedDate
        )

        lifecycleScope.launch {
            repo.addPurchase(purchase)

            setFragmentResult("purchase_added", Bundle())

            dismiss()
        }
    }

    private fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
