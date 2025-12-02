package com.example.mysmartpantry.ui.main.pantry

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.PantryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// RecyclerView adapter to show individual PantryItem entries
class PantryIndividualAdapter(
    private val onItemClicked: (PantryItem) -> Unit
) : ListAdapter<PantryItem, PantryIndividualAdapter.PantryIndividualViewHolder>(DiffCallback) {

    // Called when RecyclerView needs a new ViewHolder, inflate the row layout and wrap it in a PantryIndividualViewHolder.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PantryIndividualViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.pantry_adapter2, parent, false)
        return PantryIndividualViewHolder(view)
    }

    // Called when RecyclerView wants to display data at a given position, get the PantryItem for that position and bind it to the ViewHolder.
    override fun onBindViewHolder(holder: PantryIndividualViewHolder, position: Int) {
        val item = getItem(position)          // Item from the current list
        holder.bind(item, onItemClicked)      // Fill views + set click listener
    }

    // row controller for each item in the recycler view, it knows which views are in the layout and how to fill them
    class PantryIndividualViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        // TextView for the item name
        private val foodItemView: TextView = itemView.findViewById(R.id.foodItem)

        // TextView for the brand name
        private val brandView: TextView = itemView.findViewById(R.id.brandName)

        // TextView for expiry date (using TextView instead of EditText)
        private val expiryView: TextView = itemView.findViewById(R.id.etExpiryDate)


        // Bind a PantryItem to the row views and attach the click listener.

        fun bind(item: PantryItem, onItemClicked: (PantryItem) -> Unit) {
            foodItemView.text = item.name ?: ""
            brandView.text = item.brand ?: ""

            expiryView.text = formatExpiry(item.expirationDate)

            // Handle row click by forwarding the clicked item to the caller
            itemView.setOnClickListener {
                onItemClicked(item)
            }
        }

        // Convert a nullable expiry timestamp (millis) into a human-readable
        private fun formatExpiry(expiryMillis: Long?): String {
            return if (expiryMillis != null && expiryMillis > 0L) {
                val date = Date(expiryMillis)
                val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                format.format(date)
            } else {
                "No expiry"
            }
        }
    }

    // to figure out the minimal set of changes between old and new lists
    companion object DiffCallback : DiffUtil.ItemCallback<PantryItem>() {

        // Check if two PantryItem objects represent the same item
        override fun areItemsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            return oldItem.id == newItem.id
        }

        // Check if everything inside the two items is equal.
        override fun areContentsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            return oldItem == newItem
        }
    }
}
