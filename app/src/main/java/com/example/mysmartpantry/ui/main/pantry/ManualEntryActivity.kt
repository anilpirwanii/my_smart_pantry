package com.example.mysmartpantry.ui.main.pantry

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.data.remote.ApiClient
import com.example.mysmartpantry.data.remote.FirestorePantryRepository
import com.example.mysmartpantry.data.remote.OpenFoodProduct
import com.example.mysmartpantry.data.remote.PantryItem
import com.example.mysmartpantry.databinding.ActivityPantryItemBinding
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class ManualEntryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPantryItemBinding

    // Firestore repository (no Room / ViewModel here)
    private val pantryRepo = FirestorePantryRepository()

    private val tempImageName = "temp_barcode_photo.jpg"
    private var tempImageUri: Uri? = null
    private var scannedBarcode: String? = null
    private val purchaseCalendar = java.util.Calendar.getInstance()
    private val expiryCalendar = java.util.Calendar.getInstance()

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempImageUri != null) {
            parseBarcode()
        } else {
            Toast.makeText(this, "Picture not taken", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPantryItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Add New Item"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.btnSaveItem.setOnClickListener {
            saveItem()
        }

        binding.btnCancelItem.setOnClickListener {
            finish()
        }

        setupDatePicker(binding.etPurchaseDate, purchaseCalendar, restrictToFuture = false)
        setupDatePicker(binding.etExpiryDate, expiryCalendar, restrictToFuture = true)

        binding.btnScanBarcode.setOnClickListener {
            if (pantryUtils.hasPermission(this, android.Manifest.permission.CAMERA)) {
                startCamera()
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show()
                pantryUtils.checkPermissions(this)
            }
        }
    }

    private fun startCamera() {
        val file = File(getExternalFilesDir(null), tempImageName)
        tempImageUri = FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            file
        )

        val uri = tempImageUri
        if (uri != null) {
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(this, "Unable to create image file", Toast.LENGTH_SHORT).show()
        }
    }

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

    private fun parseBarcode() {
        val uri = tempImageUri
        if (uri == null) {
            Toast.makeText(this, "Image not available", Toast.LENGTH_SHORT).show()
            return
        }

        pantryUtils.scanBarcodeFromUri(
            context = this,
            imageUri = uri,
            onResult = { value ->
                scannedBarcode = value
                binding.etBarcode.setText(value ?: "")

                if (value == null) {
                    Toast.makeText(this, "No barcode found", Toast.LENGTH_SHORT).show()
                } else {
                    fillInText()
                }
            },
            onError = { e ->
                Toast.makeText(this, "Error scanning barcode", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        )
    }

    private fun fillInText() {
        val barcode = scannedBarcode ?: return

        lifecycleScope.launch {
            try {
                val response = ApiClient.openFoodFactsApi.getProductByBarcode(barcode)
                val product: OpenFoodProduct? = response.product

                if (product != null) {
                    val firstCategory = product.categories
                        ?.split(",")
                        ?.map { it.trim() }
                        ?.firstOrNull()
                        ?: ""

                    binding.etItemName.setText(product.product_name ?: "")
                    binding.etBrand.setText(product.brands ?: "")
                    binding.etCategory.setText(firstCategory)
                    binding.etWeight.setText(product.quantity ?: "")
                } else {
                    Toast.makeText(
                        this@ManualEntryActivity,
                        "Product not found",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Log.e("OFF", "Error fetching product for barcode=$barcode", e)
                Toast.makeText(
                    this@ManualEntryActivity,
                    "Error: ${e.localizedMessage ?: "unknown"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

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

    private fun parseDateToLong(dateString: String): Long {
        return try {
            val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            format.parse(dateString)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
