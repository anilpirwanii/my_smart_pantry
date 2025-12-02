package com.example.mysmartpantry.ui.main.pantry

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.ReceiptItem


//  RecyclerView.Adapter to display the list of items parsed from a receipt.
class ScannedItemsAdapter :
    RecyclerView.Adapter<ScannedItemsAdapter.ItemViewHolder>() {

    // list for the adapter including all items currently displayed
    private val items = mutableListOf<ReceiptItem>()

    // Replace the existing list of items with a new list and refresh the UI.
    fun setItems(newItems: List<ReceiptItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    // ViewHolder for a single scanned receipt item row. Fills the name and price view for each row of item
    inner class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvName: TextView = itemView.findViewById(R.id.etItemName)
        private val tvPrice: TextView = itemView.findViewById(R.id.etItemPrice)

        // Bind a ReceiptItem to the row views.
        fun bind(item: ReceiptItem) {
            tvName.text = item.name
            tvPrice.text = if (item.price != 0.0) {
                String.format("%.2f", item.price)
            } else {
                ""
            }
        }
    }

    // Called when RecyclerView needs a new ViewHolder.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_scanned_receipt, parent, false)
        return ItemViewHolder(view)
    }

    // Called when a row is about to be displayed.
    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        holder.bind(items[position])
    }

    // Return how many items we currently have in the list
    override fun getItemCount(): Int = items.size
}
