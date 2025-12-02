package com.example.mysmartpantry.ui.main.pantry

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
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

    // Firestore repo instead of Room/ViewModel
    private val pantryRepo = FirestorePantryRepository()

    // Firestore document id for this item
    private var docId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditPantryItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Edit Item"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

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

        // DELETE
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

        // CANCEL
        binding.btnCancelItem.setOnClickListener {
            finish()
        }

        // SAVE
        binding.btnSaveItem.setOnClickListener {
            saveEditedItem()
        }
    }

    private fun prefillUi(item: PantryItem) {
        binding.etItemName.setText(item.name)

        val purchaseMillis = item.purchaseDate ?: 0L
        if (purchaseMillis != 0L) {
            binding.etPurchaseDate.setText(formatDate(purchaseMillis))
        }

        val expiryMillis = item.expirationDate ?: 0L
        if (expiryMillis != 0L) {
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

        val purchaseDate = binding.etPurchaseDate.text.toString()
            .takeIf { it.isNotBlank() }
            ?.let { parseDateToLong(it) } ?: 0L

        val expiryDate = binding.etExpiryDate.text.toString()
            .takeIf { it.isNotBlank() }
            ?.let { parseDateToLong(it) } ?: 0L

        val barcode = binding.etBarcode.text.toString()
        val category = binding.etCategory.text.toString()
        val brand = binding.etBrand.text.toString()
        val weight = binding.etWeight.text.toString()
        val notes = binding.etNote.text.toString()

        val updatedItem = PantryItem(
            id = id,                     // Firestore doc id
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

    private fun parseDateToLong(dateString: String): Long {
        return try {
            val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            format.parse(dateString)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }

    private fun formatDate(millis: Long): String {
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return format.format(millis)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
