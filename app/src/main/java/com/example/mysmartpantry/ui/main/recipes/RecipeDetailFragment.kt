package com.example.mysmartpantry.ui.main.recipes

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mysmartpantry.R

class RecipeDetailFragment : Fragment(R.layout.fragment_recipe_detail) {

    private val viewModel by activityViewModels<RecipesViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvTitle: TextView = view.findViewById(R.id.tvDetailTitle)
        val tvIngredients: TextView = view.findViewById(R.id.tvDetailIngredients)
        val tvInstructions: TextView = view.findViewById(R.id.tvDetailInstructions)
        val btnDelete: Button = view.findViewById(R.id.btnDelete)

        viewModel.selectedRecipe.observe(viewLifecycleOwner) { recipe ->
            if (recipe != null) {
                tvTitle.text = recipe.name
                tvIngredients.text = recipe.ingredients
                tvInstructions.text = recipe.instructions

                btnDelete.setOnClickListener {
                    if (recipe.id.isNotEmpty()) {
                        viewModel.deleteRecipe(recipe.id)
                        parentFragmentManager.popBackStack()
                    }
                }
            }
        }
    }
}