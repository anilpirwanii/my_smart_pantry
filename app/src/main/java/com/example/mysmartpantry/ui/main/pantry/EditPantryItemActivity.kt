package com.example.mysmartpantry.ui.main.pantry

import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.data.remote.FirestorePantryRepository
import com.example.mysmartpantry.data.remote.PantryItem
import com.example.mysmartpantry.databinding.ActivityEditPantryItemBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class EditPantryItemActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditPantryItemBinding

    // 1. ARCHITECTURE: Use Firestore Repository (From Main File)
    private val pantryRepo = FirestorePantryRepository()
    private var docId: String? = null

    // 2. UI LOGIC: Calendars for the Date Picker (From Your File)
    private val purchaseCalendar = Calendar.getInstance()
    private val expiryCalendar = Calendar.getInstance()

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditPantryItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Edit Item"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // 3. SETUP: Initialize Date Pickers (From Your File)
        setupDatePicker(binding.etPurchaseDate, purchaseCalendar, restrictToFuture = false)
        setupDatePicker(binding.etExpiryDate, expiryCalendar, restrictToFuture = true)

        // Get docId + optional name from intent
        docId = intent.getStringExtra("item_id")
        val initialName = intent.getStringExtra("item_name") ?: ""

        if (docId == null) {
            Toast.makeText(this, "Missing item id", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Set a quick placeholder name while we load from Firestore
        binding.etItemName.setText(initialName)

        // Load full item from Firestore
        lifecycleScope.launch {
            try {
                val item = pantryRepo.getItemOnce(docId!!)
                if (item == null) {
                    Toast.makeText(this@EditPantryItemActivity, "Item not found", Toast.LENGTH_SHORT).show()
                    finish()
                    return@launch
                }
                prefillUi(item)
            } catch (e: Exception) {
                Toast.makeText(
                    this@EditPantryItemActivity,
                    "Error loading item: ${e.localizedMessage ?: "unknown"}",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }

        // DELETE BUTTON
        binding.btnDelete.setOnClickListener {
            val id = docId ?: run {
                Toast.makeText(this, "Cannot delete: missing id", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    pantryRepo.deleteItem(id)
                    Toast.makeText(this@EditPantryItemActivity, "Item deleted", Toast.LENGTH_SHORT).show()
                    finish()
                } catch (e: Exception) {
                    Toast.makeText(
                        this@EditPantryItemActivity,
                        "Failed to delete: ${e.localizedMessage ?: "unknown"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        // CANCEL BUTTON
        binding.btnCancelItem.setOnClickListener {
            finish()
        }

        // SAVE BUTTON
        binding.btnSaveItem.setOnClickListener {
            saveEditedItem()
        }
    }

    private fun prefillUi(item: PantryItem) {
        binding.etItemName.setText(item.name)

        // 4. SYNC DATES: Load data from Firestore AND update the Calendar objects
        val purchaseMillis = item.purchaseDate ?: 0L
        if (purchaseMillis != 0L) {
            purchaseCalendar.timeInMillis = purchaseMillis // Sync Calendar
            binding.etPurchaseDate.setText(formatDate(purchaseMillis))
        }

        val expiryMillis = item.expirationDate ?: 0L
        if (expiryMillis != 0L) {
            expiryCalendar.timeInMillis = expiryMillis // Sync Calendar
            binding.etExpiryDate.setText(formatDate(expiryMillis))
        }

        binding.etBarcode.setText(item.barcode)
        if (item.price != 0.0) {
            binding.etPrice.setText(item.price.toString())
        }
        binding.etCount.setText(item.quantity.toString())
        binding.etCategory.setText(item.category)
        binding.etBrand.setText(item.brand)
        binding.etWeight.setText(item.weight)
        binding.etNote.setText(item.notes)
    }

    private fun saveEditedItem() {
        val id = docId ?: run {
            Toast.makeText(this, "Cannot save: missing id", Toast.LENGTH_SHORT).show()
            return
        }

        val name = binding.etItemName.text.toString().trim()
        if (name.isBlank()) {
            binding.etItemName.error = "Item name is required"
            return
        }

        val price = binding.etPrice.text.toString().toDoubleOrNull() ?: 0.0
        val count = binding.etCount.text.toString().toIntOrNull() ?: 1

        // 5. SAVE LOGIC: Use the Calendar time IF text is present.
        // If text is blank, save as 0L (Fixes the 1969 bug)
        val purchaseDate = if (binding.etPurchaseDate.text.toString().isBlank()) 0L else purchaseCalendar.timeInMillis
        val expiryDate = if (binding.etExpiryDate.text.toString().isBlank()) 0L else expiryCalendar.timeInMillis

        val barcode = binding.etBarcode.text.toString()
        val category = binding.etCategory.text.toString()
        val brand = binding.etBrand.text.toString()
        val weight = binding.etWeight.text.toString()
        val notes = binding.etNote.text.toString()

        val updatedItem = PantryItem(
            id = id,
            name = name,
            quantity = count,
            expirationDate = expiryDate,
            purchaseDate = purchaseDate,
            price = price,
            category = category,
            brand = brand,
            weight = weight,
            notes = notes,
            barcode = barcode
        )

        lifecycleScope.launch {
            try {
                pantryRepo.updateItem(id, updatedItem)
                Toast.makeText(
                    this@EditPantryItemActivity,
                    "Saved ${updatedItem.name}",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(
                    this@EditPantryItemActivity,
                    "Failed to save: ${e.localizedMessage ?: "unknown"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun formatDate(millis: Long): String {
        // Fix 1969 bug: If 0, return empty string
        if (millis == 0L) return ""
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return format.format(millis)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    // 6. HELPER: The Date Picker Logic (From Your File)
    @RequiresApi(Build.VERSION_CODES.O)
    private fun setupDatePicker(
        editText: android.widget.EditText,
        calendar: Calendar,
        restrictToFuture: Boolean = false
    ) {
        editText.focusable = android.view.View.NOT_FOCUSABLE
        editText.isClickable = true
        editText.isFocusable = false

        editText.setOnClickListener {
            val dialog = DatePickerDialog(
                this,
                { _, year, month, day ->
                    calendar.set(Calendar.YEAR, year)
                    calendar.set(Calendar.MONTH, month)
                    calendar.set(Calendar.DAY_OF_MONTH, day)
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                    editText.setText(sdf.format(calendar.time))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            if (restrictToFuture) {
                // Ensure users can't pick a past date
                dialog.datePicker.minDate = System.currentTimeMillis() - 1000
            }
            dialog.show()
        }
    }
}