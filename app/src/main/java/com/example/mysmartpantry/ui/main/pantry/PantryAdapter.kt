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
import java.util.Locale

class PantryAdapter(
    private val onItemClicked: (PantryItem) -> Unit
) : ListAdapter<PantryItem, PantryAdapter.PantryViewHolder>(PantryComparator()) {

    // Full list from Firestore (may contain duplicates)
    private var fullList: List<PantryItem> = emptyList()

    override fun submitList(list: List<PantryItem>?) {
        fullList = list ?: emptyList()

        val today = System.currentTimeMillis()

        // Only keep items whose expiry is >= today OR no expiry (0/null)
        val activeItems = fullList.filter { item ->
            val expiry = item.expirationDate ?: 0L
            expiry == 0L || expiry >= today
        }

        // Group by (name, category) and compute total count in each group
        // Now case-insensitive for both name and category
        val groupedForDisplay: List<PantryItem> = activeItems
            .groupBy { item ->
                val keyName = item.name
                    ?.trim()
                    ?.lowercase(Locale.ROOT)
                    .orEmpty()

                val keyCategory = item.category
                    ?.trim()
                    ?.lowercase(Locale.ROOT)
                    .orEmpty()

                keyName to keyCategory
            }
            .map { (_, group) ->
                val representative = group.first()

                // Sum quantities of all items in the group, null treated as 1
                val totalCount = group.sumOf { it.quantity ?: 1 }

                // Create a new PantryItem with quantity = totalCount.
                // This way DiffUtil sees changes when the count changes.
                representative.copy(quantity = totalCount)
            }

        // Now the list items themselves reflect the aggregated count.
        super.submitList(groupedForDisplay)
    }

    // adapter creates a new row view for the RecyclerView
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PantryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.pantry_layout_adapter, parent, false)
        return PantryViewHolder(view)
    }

    // adapter fills a row with data for a specific position in the list.
    override fun onBindViewHolder(holder: PantryViewHolder, position: Int) {
        val displayItem = getItem(position)
        holder.bind(displayItem, onItemClicked)
    }

    // row controller for each item in the recycler view, it knows which views are in the layout and how to fill them
    class PantryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val foodItemView: TextView = itemView.findViewById(R.id.foodItem)
        private val countView: TextView = itemView.findViewById(R.id.tvCount)

        fun bind(item: PantryItem, onItemClicked: (PantryItem) -> Unit) {
            foodItemView.text = item.name

            // quantity is now the *grouped* count prepared in submitList()
            val count = item.quantity ?: 1
            countView.text = "x$count"

            itemView.setOnClickListener {
                onItemClicked(item)
            }
        }
    }

    // let RecyclerView update only the rows that need it when you call submitList()
    class PantryComparator : DiffUtil.ItemCallback<PantryItem>() {
        override fun areItemsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            // PantryItem is a data class, so if quantity (the aggregated count)
            // or any other field is different, this will be false.
            return oldItem == newItem
        }
    }
}
