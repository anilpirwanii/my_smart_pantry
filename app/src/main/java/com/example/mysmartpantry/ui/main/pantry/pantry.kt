package com.example.mysmartpantry.ui.main.pantry

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import com.example.mysmartpantry.EditPantryItemActivity
import com.example.mysmartpantry.ManualEntryActivity
import com.example.mysmartpantry.R

data class PantryItem(
    val name: String,
    val expiryDate: String
)


class pantry : Fragment(R.layout.fragment_pantry) {
    val pantryItems = listOf(
        PantryItem("Eggs", "12 Nov 2025"),
        PantryItem("Milk", "10 Nov 2025"),
        PantryItem("Bread", "08 Nov 2025")
    )
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val pantryListView = view.findViewById<ListView>(R.id.pantryList)
        val addButton = view.findViewById<Button>(R.id.manualBtn)
        val scanButton = view.findViewById<Button>(R.id.scanBtn)
        // Create a simple display list: "Item Name - Expiry Date"
        val displayList = pantryItems.map { "${it.name} - Expiry: ${it.expiryDate}" }

        // Use a simple ArrayAdapter
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            displayList
        )

        pantryListView.adapter = adapter

        // Make list items clickable
        pantryListView.setOnItemClickListener { parent, view, position, id ->
            val selectedItem = pantryItems[position]

            val intent = Intent(requireContext(), EditPantryItemActivity::class.java)
            intent.putExtra("item_name", selectedItem.name)
            intent.putExtra("expiry_date", selectedItem.expiryDate)
            startActivity(intent)
        }
        addButton.setOnClickListener {
            val intent = Intent(requireContext(), ManualEntryActivity::class.java)
            startActivity(intent)
        }

    }
}