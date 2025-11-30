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
    private lateinit var adapter: RecipesAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Hide the "Generate" UI elements since we are reusing the layout
        view.findViewById<View>(R.id.btnGenerateRecipes).visibility = View.GONE
        view.findViewById<View>(R.id.btnSelectIngredients).visibility = View.GONE
        view.findViewById<View>(R.id.progressBar).visibility = View.GONE

        val recyclerView = view.findViewById<RecyclerView>(R.id.rvRecipes)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = RecipesAdapter(isSavedList = true) { recipe ->
            if (recipe.id.isNotEmpty()) {
                viewModel.deleteRecipe(recipe.id)
            }
        }
        recyclerView.adapter = adapter

        viewModel.loadRecipes()

        viewModel.savedRecipes.observe(viewLifecycleOwner) { recipes ->
            if (recipes.isEmpty()) {
                Toast.makeText(context, "Your cookbook is empty!", Toast.LENGTH_SHORT).show()
            }
            adapter.submitList(recipes)
        }

        viewModel.statusMessage.observe(viewLifecycleOwner) { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
}