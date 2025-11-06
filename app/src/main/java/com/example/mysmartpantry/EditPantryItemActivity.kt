package com.example.mysmartpantry

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity

class EditPantryItemActivity: AppCompatActivity() {

    private lateinit var etItemName: EditText
    private lateinit var etExpiryDate: EditText
    private lateinit var btnSaveItem: Button
    private lateinit var btnCancelItem: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pantry_item)
        etItemName = findViewById(R.id.etItemName)
        etExpiryDate = findViewById(R.id.etExpiryDate)
        btnSaveItem = findViewById(R.id.btnSaveItem)
        btnCancelItem = findViewById(R.id.btnCancelItem)

        val itemName = intent.getStringExtra("item_name")
        val expiryDate = intent.getStringExtra("expiry_date")

        etItemName.setText(itemName)
        etExpiryDate.setText(expiryDate)

        // Save button
        btnSaveItem.setOnClickListener {
            finish()
        }

        // Cancel button
        btnCancelItem.setOnClickListener {
            finish()
        }
    }
}