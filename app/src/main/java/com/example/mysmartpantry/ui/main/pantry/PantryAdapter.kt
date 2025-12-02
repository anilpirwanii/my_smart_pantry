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



    // list of grouped items based on item name, brand and expiry date >= today or null
    override fun submitList(list: List<PantryItem>?) {
        fullList = list ?: emptyList()

        val today = System.currentTimeMillis()

        // Only keep items whose expiry is >= today OR no expiry (0/null)
        val activeItems = fullList.filter { item ->
            val expiry = item.expirationDate ?: 0L
            expiry == 0L || expiry >= today
        }

        // Group by (name, category) only
        val grouped = activeItems
            .groupBy { item ->
                Pair(
                    item.name.orEmpty(),
                    item.category.orEmpty()
                )
            }
            .map { (_, group) ->
                // display the first item from each group
                group.first()
            }

        // Show only grouped, non-expired items
        super.submitList(grouped)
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
        val count = calculateCountFor(displayItem)
        holder.bind(displayItem, count, onItemClicked)
    }

    // keep count of how many items are in 1 group (name, category and expiry date)
    private fun calculateCountFor(item: PantryItem): Int {
        val today = System.currentTimeMillis()

        return fullList
            .filter { other ->
                val expiry = other.expirationDate ?: 0L
                other.name == item.name &&
                        other.category == item.category &&
                        (expiry == 0L || expiry >= today)
            }
            .sumOf { other ->
                // handle possible null quantity: treat null as 1
                other.quantity ?: 1
            }
    }


    // row controller for each item in the recycler view, it knows which views are in the layout and how to fill them
    class PantryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val foodItemView: TextView = itemView.findViewById(R.id.foodItem)
        private val countView: TextView = itemView.findViewById(R.id.tvCount)

        fun bind(item: PantryItem, count: Int, onItemClicked: (PantryItem) -> Unit) {
            foodItemView.text = item.name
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
            return oldItem == newItem
        }
    }
}
