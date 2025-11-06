package com.example.mysmartpantry.ui.main.recipes

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R

data class RecipeItem(
    val name: String,
    val ingredients: String,
    val instructions: String
)

class RecipesAdapter : RecyclerView.Adapter<RecipesAdapter.ViewHolder>() {

    private val items = mutableListOf<RecipeItem>()

    fun submitList(list: List<RecipeItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvRecipeName)
        val tvIngredients: TextView = view.findViewById(R.id.tvIngredients)
        val tvInstructions: TextView = view.findViewById(R.id.tvInstructions)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recipe, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvName.text = item.name
        holder.tvIngredients.text = item.ingredients
        holder.tvInstructions.text = item.instructions
    }

    override fun getItemCount(): Int = items.size
}
