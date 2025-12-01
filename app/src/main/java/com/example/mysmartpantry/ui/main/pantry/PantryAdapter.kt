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

class PantryAdapter(private val onItemClicked: (PantryItem) -> Unit) :
    ListAdapter<PantryItem, PantryAdapter.PantryViewHolder>(PantryComparator()) {

    // Keep the full list from Firestore here (may contain duplicates)
    private var fullList: List<PantryItem> = emptyList()

    /**
     * Intercept submitList so we can:
     * - Store the full list (with duplicates)
     * - Build a grouped list with unique (name, brand, category)
     *   that we actually display.
     */
    override fun submitList(list: List<PantryItem>?) {
        fullList = list ?: emptyList()

        // Group by (name, brand, category)
        val grouped = fullList
            .groupBy { item ->
                Triple(
                    item.name.orEmpty(),
                    item.brand.orEmpty(),
                    item.category.orEmpty()
                )
            }
            .map { (_, group) ->
                // Just keep the first item in the group to display;
                // count will be computed from fullList.
                group.first()
            }

        // Display only the grouped list
        super.submitList(grouped)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PantryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.pantry_layout_adapter, parent, false)
        return PantryViewHolder(view)
    }

    override fun onBindViewHolder(holder: PantryViewHolder, position: Int) {
        val displayItem = getItem(position)
        val count = calculateCountFor(displayItem)
        holder.bind(displayItem, count, onItemClicked)
    }

    /**
     * Count how many items in fullList share:
     *  - same name, category, brand
     *  - AND have expiry >= today OR no expiry (null/0).
     */
    private fun calculateCountFor(item: PantryItem): Int {
        val today = System.currentTimeMillis()

        return fullList.count { other ->
            other.name == item.name &&
                    other.category == item.category &&
                    other.brand == item.brand &&
                    run {
                        val expiry = other.expirationDate ?: 0L
                        expiry == 0L || expiry >= today
                    }
        }
    }

    class PantryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val foodItemView: TextView = itemView.findViewById(R.id.foodItem)
        private val brandView: TextView = itemView.findViewById(R.id.brandName)
        private val countView: TextView = itemView.findViewById(R.id.tvCount)

        fun bind(item: PantryItem, count: Int, onItemClicked: (PantryItem) -> Unit) {
            foodItemView.text = item.name
            brandView.text = item.brand ?: ""
            countView.text = "x$count"

            itemView.setOnClickListener {
                onItemClicked(item)
            }
        }
    }

    class PantryComparator : DiffUtil.ItemCallback<PantryItem>() {
        override fun areItemsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            // If your Firestore PantryItem has an id/docId field, use that here.
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PantryItem, newItem: PantryItem): Boolean {
            return oldItem == newItem
        }
    }
}
