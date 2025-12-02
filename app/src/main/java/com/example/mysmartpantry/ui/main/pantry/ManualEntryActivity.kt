package com.example.mysmartpantry.ui.main.pantry

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.CameraActivity
import com.example.mysmartpantry.data.remote.ApiClient
import com.example.mysmartpantry.data.remote.FirestorePantryRepository
import com.example.mysmartpantry.data.remote.OpenFoodProduct
import com.example.mysmartpantry.data.remote.PantryItem
import com.example.mysmartpantry.databinding.ActivityPantryItemBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class ManualEntryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPantryItemBinding

    // Firestore repository
    private val pantryRepo = FirestorePantryRepository()

    // Scanned barcode saved as string to pass to the API
    private var scannedBarcode: String? = null
    private val purchaseCalendar = java.util.Calendar.getInstance()
    private val expiryCalendar = java.util.Calendar.getInstance()

    // Activity result launcher for CameraActivity (CameraX) barcode scanning
    private val cameraActivityLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val barcodeValue = result.data?.getStringExtra(CameraActivity.EXTRA_BARCODE_VALUE)
            if (barcodeValue != null) {
                scannedBarcode = barcodeValue
                binding.etBarcode.setText(barcodeValue)
                fillInText()
            } else {
                Toast.makeText(this, "No barcode found", Toast.LENGTH_SHORT).show()
            }
        }
    }


    // oncreate for the activity
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // bind the activity to correct xml code
        binding = ActivityPantryItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // bind the toolbar to the activity
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Add New Item"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // save button to save the item entry
        binding.btnSaveItem.setOnClickListener {
            saveItem()
        }

        // Do not save and finish the current activity
        binding.btnCancelItem.setOnClickListener {
            finish()
        }

        setupDatePicker(binding.etPurchaseDate, purchaseCalendar, restrictToFuture = false)
        setupDatePicker(binding.etExpiryDate, expiryCalendar, restrictToFuture = true)


        // Button to scan the barcode - launch CameraActivity (CameraX) for barcode scanning
        binding.btnScanBarcode.setOnClickListener {
            val intent = Intent(this, CameraActivity::class.java).apply {
                putExtra(CameraActivity.EXTRA_MODE, CameraActivity.MODE_BARCODE)
            }
            cameraActivityLauncher.launch(intent)
        }
    }


    @RequiresApi(Build.VERSION_CODES.O)
    private fun setupDatePicker(
        editText: android.widget.EditText,
        calendar: java.util.Calendar,
        restrictToFuture: Boolean = false // <--- New Parameter
    ) {
        editText.focusable = android.view.View.NOT_FOCUSABLE
        editText.isClickable = true
        editText.isFocusable = false

        editText.setOnClickListener {
            // Create the dialog
            val dialog = android.app.DatePickerDialog(
                this,
                { _, year, month, day ->
                    calendar.set(java.util.Calendar.YEAR, year)
                    calendar.set(java.util.Calendar.MONTH, month)
                    calendar.set(java.util.Calendar.DAY_OF_MONTH, day)
                    val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
                    editText.setText(sdf.format(calendar.time))
                },
                calendar.get(java.util.Calendar.YEAR),
                calendar.get(java.util.Calendar.MONTH),
                calendar.get(java.util.Calendar.DAY_OF_MONTH)
            )

            if (restrictToFuture) {
                dialog.datePicker.minDate = System.currentTimeMillis() - 1000
            }

            dialog.show()
        }
    }



    // after using the API to get the product info from barcode fill in the text of the UI with the response info
    private fun fillInText() {
        // if barcode not null
        val barcode = scannedBarcode ?: return

        // use a coroutine to send a request to API for info
        lifecycleScope.launch {
            try {
                val response = ApiClient.openFoodFactsApi.getProductByBarcode(barcode)
                val product: OpenFoodProduct? = response.product

                // if the response product Json file is not null then extract info from that
                if (product != null) {
                    val firstCategory = product.categories
                        ?.split(",")
                        ?.map { it.trim() }
                        ?.firstOrNull()
                        ?: ""

                    // fill the text fields with the indo recieved
                    binding.etItemName.setText(product.product_name ?: "")
                    binding.etBrand.setText(product.brands ?: "")
                    binding.etCategory.setText(firstCategory)
                    binding.etWeight.setText(product.quantity ?: "")

                    //else mention that the product is not found
                } else {
                    Toast.makeText(
                        this@ManualEntryActivity,
                        "Product not found in the collection",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                // if the API is not working properly show the error
            } catch (e: Exception) {
                Log.e("OFF", "API Error fetching product for barcode=$barcode", e)
                Toast.makeText(
                    this@ManualEntryActivity,
                    "Error: ${e.localizedMessage ?: "unknown"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // on pressing the save button you call this function to save the item by using the info in the UI text fields
    private fun saveItem() {
        val name = binding.etItemName.text.toString().trim()

        if (name.isBlank()) {
            binding.etItemName.error = "Item name is required"
            return
        }

        val price = binding.etPrice.text.toString().toDoubleOrNull() ?: 0.0
        val count = binding.etCount.text.toString().toIntOrNull() ?: 1

        val purchaseDate = if (binding.etPurchaseDate.text.toString().isBlank()) 0L else purchaseCalendar.timeInMillis
        val expiryDate = if (binding.etExpiryDate.text.toString().isBlank()) 0L else expiryCalendar.timeInMillis

        val barcode = binding.etBarcode.text.toString()
        val category = binding.etCategory.text.toString()
        val brand = binding.etBrand.text.toString()
        val weight = binding.etWeight.text.toString()
        val notes = binding.etNote.text.toString()

        val item = PantryItem(
            name = name,
            quantity = count,
            expirationDate = expiryDate,
            purchaseDate = purchaseDate,
            price = price,
            category = category,
            brand = brand,
            weight = weight,
            notes = notes,
            barcode = barcode,
            receiptId = ""
        )

        // using coroutine add the item in the firestore pantry collection
        lifecycleScope.launch {
            try {
                pantryRepo.addItem(item)
                Toast.makeText(this@ManualEntryActivity, "Saved ${item.name}!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Log.e("Firestore", "Error saving item", e)
                Toast.makeText(
                    this@ManualEntryActivity,
                    "Failed to save item: ${e.localizedMessage ?: "unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // parse date to save long in the firestore
    private fun parseDateToLong(dateString: String): Long {
        return try {
            val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            format.parse(dateString)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }

    // upon pressing back arrow in toolbar finish the activity
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
