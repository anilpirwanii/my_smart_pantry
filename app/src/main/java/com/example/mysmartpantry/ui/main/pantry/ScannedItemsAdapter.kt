package com.example.mysmartpantry.ui.main.pantry

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.ReceiptItem

class ScannedItemsAdapter :
    RecyclerView.Adapter<ScannedItemsAdapter.ItemViewHolder>() {

    private val items = mutableListOf<ReceiptItem>()

    fun setItems(newItems: List<ReceiptItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    inner class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvName: TextView = itemView.findViewById(R.id.etItemName)
        private val tvPrice: TextView = itemView.findViewById(R.id.etItemPrice)

        fun bind(item: ReceiptItem) {
            tvName.text = item.name
            tvPrice.text = if (item.price != 0.0) {
                String.format("%.2f", item.price)
            } else {
                ""
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_scanned_receipt, parent, false)
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size
}
