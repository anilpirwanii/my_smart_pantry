package com.example.mysmartpantry.ui.main.recipes

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import com.example.mysmartpantry.domain.SavedRecipe

class SavedRecipesAdapter(
    private val onItemClick: (SavedRecipe) -> Unit
) : ListAdapter<SavedRecipe, SavedRecipesAdapter.ViewHolder>(RecipeComparator()) {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvRecipeTitle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_saved_row, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.tvTitle.text = item.name

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    class RecipeComparator : DiffUtil.ItemCallback<SavedRecipe>() {
        override fun areItemsTheSame(oldItem: SavedRecipe, newItem: SavedRecipe) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: SavedRecipe, newItem: SavedRecipe) = oldItem == newItem
    }
}