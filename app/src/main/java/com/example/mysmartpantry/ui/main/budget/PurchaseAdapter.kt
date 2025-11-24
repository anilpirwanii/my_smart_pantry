package com.example.mysmartpantry.ui.main.budget

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import com.example.mysmartpantry.domain.Purchase
import java.text.SimpleDateFormat
import java.util.*

class PurchaseAdapter : RecyclerView.Adapter<PurchaseAdapter.PurchaseViewHolder>() {

    private var items: List<Purchase> = emptyList()

    fun submitList(list: List<Purchase>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PurchaseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_purchase, parent, false)
        return PurchaseViewHolder(view)
    }

    override fun onBindViewHolder(holder: PurchaseViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class PurchaseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val tvStore: TextView = itemView.findViewById(R.id.tvStore)
        private val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
        private val tvCategoryDate: TextView = itemView.findViewById(R.id.tvCategoryDate)

        fun bind(p: Purchase) {
            tvStore.text = p.store
            tvAmount.text = "$" + String.format("%.2f", p.amount)
            tvCategoryDate.text = "${p.category} • ${formatDate(p.date)}"
        }

        private fun formatDate(millis: Long): String {
            val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
            return sdf.format(Date(millis))
        }
    }
}
