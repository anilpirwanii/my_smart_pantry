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
import com.example.mysmartpantry.domain.PurchaseItem
import java.text.SimpleDateFormat
import java.util.*

class PurchaseAdapter :
    ListAdapter<PurchaseItem, PurchaseAdapter.PurchaseViewHolder>(PurchaseComparator()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PurchaseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_purchase, parent, false)
        return PurchaseViewHolder(view)
    }

    override fun onBindViewHolder(holder: PurchaseViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item.purchase)
    }

    class PurchaseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val textStore: TextView = itemView.findViewById(R.id.textStore)
        private val textAmount: TextView = itemView.findViewById(R.id.textAmount)
        private val textCategoryDate: TextView = itemView.findViewById(R.id.textCategoryDate)

        fun bind(p: Purchase) {
            val store = p.store?.ifBlank { "Unknown Store" }
            val category = p.category.ifBlank { "Uncategorized" }

            textStore.text = store
            textAmount.text = "$" + String.format("%.2f", p.amount)

            val dateText = p.date?.let { if (it > 0) formatDate(p.date ?: 0L) else "No Date" }

            textCategoryDate.text = "$category • $dateText"
        }

        private fun formatDate(millis: Long): String {
            val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
            return sdf.format(Date(millis))
        }
    }

    class PurchaseComparator : DiffUtil.ItemCallback<PurchaseItem>() {
        override fun areItemsTheSame(old: PurchaseItem, new: PurchaseItem): Boolean {
            return old.id == new.id
        }

        override fun areContentsTheSame(old: PurchaseItem, new: PurchaseItem): Boolean {
            return old == new
        }
    }
}

