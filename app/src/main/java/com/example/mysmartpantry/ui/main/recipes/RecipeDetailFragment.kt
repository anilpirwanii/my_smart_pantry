package com.example.mysmartpantry.ui.main.recipes

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mysmartpantry.R

class RecipeDetailFragment : Fragment(R.layout.fragment_recipe_detail) {

    private val viewModel by activityViewModels<RecipesViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set up toolbar with back arrow
        val toolbar = view.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        (requireActivity() as? AppCompatActivity)?.setSupportActionBar(toolbar)
        (requireActivity() as? AppCompatActivity)?.supportActionBar?.setDisplayHomeAsUpEnabled(true)
        (requireActivity() as? AppCompatActivity)?.supportActionBar?.setDisplayShowHomeEnabled(true)
        
        toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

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