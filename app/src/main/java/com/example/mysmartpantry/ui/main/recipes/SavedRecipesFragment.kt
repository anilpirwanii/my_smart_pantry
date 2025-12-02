package com.example.mysmartpantry.ui.main.recipes

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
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

        // Show and set up toolbar with back arrow (hidden by default in layout)
        val appBarLayout = view.findViewById<com.google.android.material.appbar.AppBarLayout>(R.id.appBarLayout)
        appBarLayout.visibility = View.VISIBLE
        
        val toolbar = view.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        (requireActivity() as? AppCompatActivity)?.setSupportActionBar(toolbar)
        (requireActivity() as? AppCompatActivity)?.supportActionBar?.title = "My Cookbook"
        (requireActivity() as? AppCompatActivity)?.supportActionBar?.setDisplayHomeAsUpEnabled(true)
        (requireActivity() as? AppCompatActivity)?.supportActionBar?.setDisplayShowHomeEnabled(true)
        
        toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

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
    
    override fun onDestroyView() {
        super.onDestroyView()
        // Restore MainActivity's toolbar when this fragment is destroyed
        restoreMainActivityToolbar()
    }
    
    private fun restoreMainActivityToolbar() {
        // The MainActivity's back stack listener will handle restoring the toolbar
        // We just need to trigger MainFragment to update the title
        val fragmentManager = requireActivity().supportFragmentManager
        val navHostFragment = fragmentManager.findFragmentById(R.id.nav_host_fragment_content_main)
        val mainFragment = navHostFragment?.childFragmentManager?.fragments?.firstOrNull { 
            it is com.example.mysmartpantry.ui.main.MainFragment 
        } as? com.example.mysmartpantry.ui.main.MainFragment
        mainFragment?.view?.post {
            val position = mainFragment.getCurrentViewPagerPosition()
            mainFragment.updateToolbarTitle(position)
        }
    }
}