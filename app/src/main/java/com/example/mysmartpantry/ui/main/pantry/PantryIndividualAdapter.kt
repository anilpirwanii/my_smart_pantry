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

class PantryIndividualAdapter(
    private val onItemClicked: (PantryItem) -> Unit
) : ListAdapter<PantryItem, PantryIndividualAdapter.PantryIndividualViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PantryIndividualViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.pantry_adapter2, parent, false)
        return PantryIndividualViewHolder(view)
    }

    override fun onBindViewHolder(holder: PantryIndividualViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item, onItemClicked)
    }

    class PantryIndividualViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val foodItemView: TextView = itemView.findViewById(R.id.foodItem)
        private val brandView: TextView = itemView.findViewById(R.id.brandName)
        // 👇 use TextView here, not EditText
        private val expiryView: TextView = itemView.findViewById(R.id.etExpiryDate)

        fun bind(item: PantryItem, onItemClicked: (PantryItem) -> Unit) {
            foodItemView.text = item.name ?: ""
            brandView.text = item.brand ?: ""
            expiryView.text = formatExpiry(item.expirationDate)

            itemView.setOnClickListener {
                onItemClicked(item)
            }
        }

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

    companion object DiffCallback : DiffUtil.ItemCallback<PantryItem>() {
        override fun areItemsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            return oldItem == newItem
        }
    }
}
