package com.example.mysmartpantry.ui.main

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.mysmartpantry.ui.main.pantry.PantryFragment
import com.example.mysmartpantry.ui.main.recipes.RecipesFragment
import com.example.mysmartpantry.ui.main.budget.BudgetFragment

class MainPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    private val fragments = listOf(
        PantryFragment(),
        RecipesFragment(),
        BudgetFragment()
    )

    override fun getItemCount() = fragments.size
    override fun createFragment(position: Int) = fragments[position]
}