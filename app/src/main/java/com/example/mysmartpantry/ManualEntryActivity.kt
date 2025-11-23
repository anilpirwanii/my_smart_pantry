package com.example.mysmartpantry

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.mysmartpantry.database.PantryItem
import com.example.mysmartpantry.databinding.ActivityPantryItemBinding
import com.example.mysmartpantry.viewmodel.PantryViewModel
import com.example.mysmartpantry.viewmodel.PantryViewModelFactory
import java.text.SimpleDateFormat
import java.util.Locale

class ManualEntryActivity : AppCompatActivity() {

    // Binding matches your XML file name: activity_pantry_item.xml -> ActivityPantryItemBinding
    private lateinit var binding: ActivityPantryItemBinding

    private val pantryViewModel: PantryViewModel by viewModels {
        PantryViewModelFactory((application as PantryApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPantryItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set up Toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Add New Item"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Handle Save Button
        binding.btnSaveItem.setOnClickListener {
            saveItem()
        }

        // Handle Cancel Button
        binding.btnCancelItem.setOnClickListener {
            finish()
        }

        // Handle Scan Button (Placeholder for now)
        binding.btnScanBarcode.setOnClickListener {
            Toast.makeText(this, "Scanner coming in S&T 2!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveItem() {
        val name = binding.etItemName.text.toString()

        // Basic validation
        if (name.isBlank()) {
            binding.etItemName.error = "Item name is required"
            return
        }

        // Helper function to parse numbers safely (defaults to 0 if empty)
        val price = binding.etPrice.text.toString().toDoubleOrNull() ?: 0.0
        val count = binding.etCount.text.toString().toIntOrNull() ?: 1

        // Helper function to parse dates safely
        val purchaseDate = parseDateToLong(binding.etPurchaseDate.text.toString())
        val expiryDate = parseDateToLong(binding.etExpiryDate.text.toString())

        // Create the PantryItem object
        val item = PantryItem(
            name = name,
            purchaseDate = purchaseDate,
            expirationDate = expiryDate,
            barcode = binding.etBarcode.text.toString(),
            price = price,
            quantity = count,
            category = binding.etCategory.text.toString(),
            brand = binding.etBrand.text.toString(),
            weight = binding.etWeight.text.toString(),
            notes = binding.etNote.text.toString()
        )

        // Save to Database
        pantryViewModel.insert(item)

        Toast.makeText(this, "Saved ${item.name}!", Toast.LENGTH_SHORT).show()
        finish()
    }

    // Helper to convert "DD/MM/YYYY" string to a timestamp
    private fun parseDateToLong(dateString: String): Long {
        return try {
            val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            format.parse(dateString)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis() // Default to "now" if format is wrong
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}