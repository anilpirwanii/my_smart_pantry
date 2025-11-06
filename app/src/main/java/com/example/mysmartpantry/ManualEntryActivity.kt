package com.example.mysmartpantry

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ManualEntryActivity : AppCompatActivity() {

    // Declare EditTexts and Button
    private lateinit var etItemName: EditText
    private lateinit var etExpiryDate: EditText
    private lateinit var etPrice: EditText
    private lateinit var etCount: EditText
    private lateinit var etWeight: EditText
    private lateinit var etCategory: EditText
    private lateinit var etBrand: EditText
    private lateinit var etBarcode: EditText
    private lateinit var btnSaveItem: Button
    private lateinit var btnCancelItem: Button
    private lateinit var btnScanBarcode: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set the layout
        setContentView(R.layout.activity_pantry_item)

        // Initialize EditTexts
        etItemName = findViewById(R.id.etItemName)
        etExpiryDate = findViewById(R.id.etExpiryDate)
        etPrice = findViewById(R.id.etPrice)
        etCount = findViewById(R.id.etCount)
        etWeight = findViewById(R.id.etWeight)
        etCategory = findViewById(R.id.etCategory)
        etBrand = findViewById(R.id.etBrand)
        etBarcode = findViewById(R.id.etBarcode)

        btnSaveItem = findViewById(R.id.btnSaveItem)
        btnCancelItem = findViewById(R.id.btnCancelItem)
        btnScanBarcode = findViewById(R.id.btnScanBarcode)

        // Save button click listener
        btnSaveItem.setOnClickListener {
            finish()

        }

        // Scan Barcode button click listener
        btnScanBarcode.setOnClickListener {
            // TODO: Implement barcode scanner
            Toast.makeText(this, "Scan barcode clicked", Toast.LENGTH_SHORT).show()
        }
        btnCancelItem.setOnClickListener {
            // Close the activity without saving
            Toast.makeText(this, "Cancelled", Toast.LENGTH_SHORT).show()
            finish()
        }

    }
}
