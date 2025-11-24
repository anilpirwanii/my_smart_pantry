package com.example.mysmartpantry.ui.main.pantry

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.PantryApplication
import com.example.mysmartpantry.database.PantryItem
import com.example.mysmartpantry.databinding.ActivityEditPantryItemBinding
import com.example.mysmartpantry.viewmodel.PantryViewModel
import com.example.mysmartpantry.viewmodel.PantryViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class EditPantryItemActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditPantryItemBinding

    private val pantryViewModel: PantryViewModel by viewModels {
        PantryViewModelFactory((application as PantryApplication).repository)
    }

    private var itemId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditPantryItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Edit Item"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Read extras from Intent
        itemId = intent.getLongExtra("item_id", -1L)
        val initialName = intent.getStringExtra("item_name") ?: ""
        val initialExpiryMillis = intent.getLongExtra("expiry_millis", 0L)
        val initialPurchaseMillis = intent.getLongExtra("purchase_millis", 0L)
        val initialBarcode = intent.getStringExtra("barcode") ?: ""
        val initialPrice = intent.getDoubleExtra("price", 0.0)
        val initialQuantity = intent.getIntExtra("quantity", 1)
        val initialCategory = intent.getStringExtra("category") ?: ""
        val initialBrand = intent.getStringExtra("brand") ?: ""
        val initialWeight = intent.getStringExtra("weight") ?: ""
        val initialNotes = intent.getStringExtra("notes") ?: ""

        if (itemId == -1L) {
            Toast.makeText(this, "Missing item id", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Prefill UI
        binding.etItemName.setText(initialName)
        if (initialPurchaseMillis != 0L) {
            binding.etPurchaseDate.setText(formatDate(initialPurchaseMillis))
        }
        if (initialExpiryMillis != 0L) {
            binding.etExpiryDate.setText(formatDate(initialExpiryMillis))
        }
        binding.etBarcode.setText(initialBarcode)
        binding.etPrice.setText(if (initialPrice != 0.0) initialPrice.toString() else "")
        binding.etCount.setText(initialQuantity.toString())
        binding.etCategory.setText(initialCategory)
        binding.etBrand.setText(initialBrand)
        binding.etWeight.setText(initialWeight)
        binding.etNote.setText(initialNotes)

        // DELETE
        binding.btnDelete.setOnClickListener {
            lifecycleScope.launch {
                pantryViewModel.delete(itemId)
                Toast.makeText(this@EditPantryItemActivity, "Item deleted", Toast.LENGTH_SHORT).show()
                finish()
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

    private fun saveEditedItem() {
        if (itemId == -1L) {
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
            id = itemId,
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
            // assumes @Insert(onConflict = REPLACE) in DAO OR you have an update(...) method
            pantryViewModel.insert(updatedItem)
            Toast.makeText(this@EditPantryItemActivity, "Saved ${updatedItem.name}", Toast.LENGTH_SHORT).show()
            finish()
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
