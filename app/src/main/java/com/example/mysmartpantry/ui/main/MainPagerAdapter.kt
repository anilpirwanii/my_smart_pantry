package com.example.mysmartpantry.ui.main

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.mysmartpantry.ui.main.pantry.pantry
import com.example.mysmartpantry.ui.main.recipes.recipes
import com.example.mysmartpantry.ui.main.budget.budget

class MainPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    private val fragments = listOf(
        pantry(),
        recipes(),
        budget()
    )


    override fun getItemCount() = fragments.size
    override fun createFragment(position: Int) = fragments[position]
}