package com.example.mysmartpantry.ui.main.pantry

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.data.remote.FirestorePantryRepository
import com.example.mysmartpantry.data.remote.PantryItem
import com.example.mysmartpantry.databinding.ActivityEditPantryItemBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class EditPantryItemActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditPantryItemBinding

    // Firestore repository
    private val pantryRepo = FirestorePantryRepository()

    // Variable to store Firestore document id for this item
    private var docId: String? = null


    // oncreate of the activity lifecycle
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Bind the activity to the correct XML file
        binding = ActivityEditPantryItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Also bind the toolbar of the app
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Edit Item"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Get docId + optional name from intent that was passed in from the main activity
        docId = intent.getStringExtra("item_id")
        val initialName = intent.getStringExtra("item_name") ?: ""

        // If the doc ID is missing, show the below Toast to the user
        if (docId == null) {
            Toast.makeText(this, "Missing item id", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Set a quick placeholder name while we load from Firestore
        binding.etItemName.setText(initialName)

        // Load item from Firestore using the docID passed by the intent
        lifecycleScope.launch {
            try {
                // get the item instance from the firestore with all the fields
                val item = pantryRepo.getItemOnce(docId!!)
                if (item == null) {
                    Toast.makeText(this@EditPantryItemActivity, "Item not found", Toast.LENGTH_SHORT).show()
                    finish()
                    return@launch
                }
                // else if the item is not null use the prefillUi function to load info to the UI
                prefillUi(item)

                // if any exception is thrown use the below toast to show the error
            } catch (e: Exception) {
                Toast.makeText(
                    this@EditPantryItemActivity,
                    "Error loading item: ${e.localizedMessage ?: "unknown"}",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }

        // Delete Button to delete item form the pantry collection
        binding.btnDelete.setOnClickListener {
            val id = docId

            if (id == null){
                Toast.makeText(this, "Cannot delete: missing id", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Start a new coroutine.
            lifecycleScope.launch {
                // try deleting the item
                try {
                    pantryRepo.deleteItem(id)
                    Toast.makeText(this@EditPantryItemActivity, "Item deleted", Toast.LENGTH_SHORT).show()
                    finish()
                    // if error occurs while deleting use the below toast to let use know
                } catch (e: Exception) {
                    Toast.makeText(
                        this@EditPantryItemActivity,
                        "Failed to delete: ${e.localizedMessage ?: "unknown"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        // If cancel button is pressed finish and go back to previous activity
        binding.btnCancelItem.setOnClickListener {
            finish()
        }

        // If save Button us pressed then call the save edited item function to save the new changes to the firestore
        binding.btnSaveItem.setOnClickListener {
            saveEditedItem()
        }
    }


    // function to fill UI from the info saved in the firestore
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


    // save the changed fields
    private fun saveEditedItem() {
        val id = docId

        if (id == null){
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

        // use coroutine to update the item so that it does not block the main thread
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

    // convert date to long to save to firestore
    private fun parseDateToLong(dateString: String): Long {
        return try {
            val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            format.parse(dateString)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }

    // format of the date
    private fun formatDate(millis: Long): String {
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return format.format(millis)
    }

    // finish when toolbar back arrow is pressed
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
