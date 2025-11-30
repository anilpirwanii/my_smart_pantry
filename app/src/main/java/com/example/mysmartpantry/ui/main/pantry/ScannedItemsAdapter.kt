package com.example.mysmartpantry.ui.main.pantry

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.ReceiptItem

class ScannedItemsAdapter : RecyclerView.Adapter<ScannedItemsAdapter.ItemViewHolder>() {

    private val items = mutableListOf<ReceiptItem>()

    fun setItems(newItems: List<ReceiptItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tvItemName)
        val tvPrice: TextView = itemView.findViewById(R.id.tvItemPrice)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_scanned_receipt, parent, false)
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        val item = items[position]
        holder.tvName.text = item.name
        holder.tvPrice.text = String.format("$%.2f", item.price)
    }

    override fun getItemCount(): Int = items.size
}
