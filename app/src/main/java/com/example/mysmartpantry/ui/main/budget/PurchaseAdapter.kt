package com.example.mysmartpantry.ui.main.budget

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import com.example.mysmartpantry.domain.Purchase
import java.text.SimpleDateFormat
import java.util.*

class PurchaseAdapter : ListAdapter<Purchase, PurchaseAdapter.PurchaseViewHolder>(PurchaseComparator()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PurchaseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_purchase, parent, false)
        return PurchaseViewHolder(view)
    }

    override fun onBindViewHolder(holder: PurchaseViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class PurchaseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val textStore: TextView = itemView.findViewById(R.id.textStore)
        private val textAmount: TextView = itemView.findViewById(R.id.textAmount)
        private val textCategoryDate: TextView = itemView.findViewById(R.id.textCategoryDate)

        fun bind(p: Purchase) {
            textStore.text = p.store
            textAmount.text = "$" + String.format("%.2f", p.amount)
            textCategoryDate.text = "${p.category} • ${formatDate(p.date)}"
        }

        private fun formatDate(millis: Long): String {
            val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
            return sdf.format(Date(millis))
        }
    }

    class PurchaseComparator : DiffUtil.ItemCallback<Purchase>() {
        override fun areItemsTheSame(oldItem: Purchase, newItem: Purchase): Boolean {
            // Use combination of fields that uniquely identify a purchase
            return oldItem.store == newItem.store &&
                    oldItem.date == newItem.date &&
                    oldItem.amount == newItem.amount
        }

        override fun areContentsTheSame(oldItem: Purchase, newItem: Purchase): Boolean {
            return oldItem == newItem
        }
    }
}
