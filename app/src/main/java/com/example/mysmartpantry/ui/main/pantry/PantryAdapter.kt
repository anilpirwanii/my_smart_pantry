package com.example.mysmartpantry.ui.main.pantry

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import com.example.mysmartpantry.database.PantryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PantryAdapter(private val onItemClicked: (PantryItem) -> Unit) :
    ListAdapter<PantryItem, PantryAdapter.PantryViewHolder>(PantryComparator()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PantryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.pantry_layout_adapter, parent, false)
        return PantryViewHolder(view)
    }

    override fun onBindViewHolder(holder: PantryViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current, onItemClicked)
    }

    class PantryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val foodItemView: TextView = itemView.findViewById(R.id.foodItem)
        private val expiryDateView: TextView = itemView.findViewById(R.id.expiryDate)

        fun bind(item: PantryItem, onItemClicked: (PantryItem) -> Unit) {
            foodItemView.text = item.name

            // Format date from Long timestamp to readable string
            val date = Date(item.expirationDate)
            val format = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            val dateString = format.format(date)

            expiryDateView.text = dateString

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