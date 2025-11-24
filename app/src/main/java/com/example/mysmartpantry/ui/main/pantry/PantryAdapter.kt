package com.example.mysmartpantry.ui.main.pantry

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.database.PantryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PantryAdapter(private val onItemClicked: (PantryItem) -> Unit) :
    ListAdapter<PantryItem, PantryAdapter.PantryViewHolder>(PantryComparator()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PantryViewHolder {
        // Using a standard android list item layout for simplicity.
        // You can create a custom layout resource (e.g., item_pantry.xml) later for better UI.
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return PantryViewHolder(view)
    }

    override fun onBindViewHolder(holder: PantryViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current, onItemClicked)
    }

    class PantryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleView: TextView = itemView.findViewById(android.R.id.text1)
        private val subtitleView: TextView = itemView.findViewById(android.R.id.text2)

        fun bind(item: PantryItem, onItemClicked: (PantryItem) -> Unit) {
            titleView.text = item.name

            // Format date from Long timestamp to readable string
            val date = Date(item.expirationDate)
            val format = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            val dateString = format.format(date)

            subtitleView.text = "Qty: ${item.quantity} | Exp: $dateString"

            itemView.setOnClickListener {
                onItemClicked(item)
            }
        }
    }

    class PantryComparator : DiffUtil.ItemCallback<PantryItem>() {
        override fun areItemsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            return oldItem == newItem
        }
    }
}