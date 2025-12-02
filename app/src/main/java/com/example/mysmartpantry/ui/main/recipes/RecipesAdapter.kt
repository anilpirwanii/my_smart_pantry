package com.example.mysmartpantry.ui.main.recipes

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import com.example.mysmartpantry.domain.SavedRecipe

class RecipesAdapter(
    private val isSavedList: Boolean, // false = "Save" icon, true = "Delete" icon
    private val onActionClick: (SavedRecipe) -> Unit
) : ListAdapter<SavedRecipe, RecipesAdapter.ViewHolder>(RecipeComparator()) {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvRecipeName)
        val tvIngredients: TextView = view.findViewById(R.id.tvIngredients)
        val tvInstructions: TextView = view.findViewById(R.id.tvInstructions)
        val btnAction: ImageButton = view.findViewById(R.id.btnAction)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_recipe, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.tvName.text = item.name
        holder.tvIngredients.text = item.ingredients
        holder.tvInstructions.text = item.instructions

        val iconRes = if (isSavedList) android.R.drawable.ic_menu_delete else android.R.drawable.ic_menu_save
        holder.btnAction.setImageResource(iconRes)

        holder.btnAction.setOnClickListener { onActionClick(item) }
    }

    class RecipeComparator : DiffUtil.ItemCallback<SavedRecipe>() {
        override fun areItemsTheSame(oldItem: SavedRecipe, newItem: SavedRecipe): Boolean = oldItem.name == newItem.name
        override fun areContentsTheSame(oldItem: SavedRecipe, newItem: SavedRecipe): Boolean = oldItem == newItem
    }
}