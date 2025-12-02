package com.example.mysmartpantry.ui.main.recipes

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R

class SavedRecipesFragment : Fragment(R.layout.fragment_recipes) {

    private val viewModel by activityViewModels<RecipesViewModel>()
    private lateinit var adapter: SavedRecipesAdapter // Use the new Simple Adapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Hide unwanted UI elements from the reused layout
        view.findViewById<View>(R.id.btnGenerateRecipes).visibility = View.GONE
        view.findViewById<View>(R.id.btnSelectIngredients).visibility = View.GONE
        view.findViewById<View>(R.id.progressBar).visibility = View.GONE
        view.findViewById<View>(R.id.btnViewSaved).visibility = View.GONE

        val recyclerView = view.findViewById<RecyclerView>(R.id.rvRecipes)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        // Initialize the NEW Adapter
        adapter = SavedRecipesAdapter { clickedRecipe ->
            // 1. Tell ViewModel which recipe we picked
            viewModel.selectRecipe(clickedRecipe)

            // 2. Navigate to the Detail Screen
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(android.R.id.content, RecipeDetailFragment())
                .addToBackStack(null)
                .commit()
        }

        recyclerView.adapter = adapter

        // Load data
        viewModel.loadRecipes()
        viewModel.savedRecipes.observe(viewLifecycleOwner) { recipes ->
            if (recipes.isEmpty()) {
                Toast.makeText(context, "Your cookbook is empty!", Toast.LENGTH_SHORT).show()
            }
            adapter.submitList(recipes)
        }

        // Show status (e.g. "Deleted")
        viewModel.statusMessage.observe(viewLifecycleOwner) { msg ->
            // Simple check to avoid showing "Saved" toast when opening this screen
            if (msg.contains("removed", ignoreCase = true)) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }
}