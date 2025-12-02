package com.example.mysmartpantry.ui.main

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.mysmartpantry.R
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.example.mysmartpantry.BuildConfig
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainFragment : Fragment(R.layout.fragment_main) {
    private lateinit var viewPager: ViewPager2
    private lateinit var bottomNav: BottomNavigationView

    private val fragmentTitles = listOf("Pantry", "Recipes", "Budget")

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewPager = view.findViewById(R.id.viewPager)
        bottomNav = view.findViewById(R.id.bottomNav)

        val pagerAdapter = MainPagerAdapter(this)
        viewPager.adapter = pagerAdapter
        
        // Ensure ViewPager starts at position 0 (Pantry)
        viewPager.setCurrentItem(0, false)
        
        // Update toolbar title on initial load - use post to ensure it happens after Navigation sets it
        view.post {
            val currentPosition = viewPager.currentItem
            updateToolbarTitle(currentPosition)
        }
        
        // Also update immediately after adapter is set
        updateToolbarTitle(0)

        // bottom nav clicks
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_pantry -> {
                    viewPager.currentItem = 0
                    updateToolbarTitle(0)
                }
                R.id.nav_recipes -> {
                    viewPager.currentItem = 1
                    updateToolbarTitle(1)
                }
                R.id.nav_budget -> {
                    viewPager.currentItem = 2
                    updateToolbarTitle(2)
                }
            }
            true
        }

        // swipe updates bottom nav and toolbar title
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                bottomNav.menu.getItem(position).isChecked = true
                updateToolbarTitle(position)
            }
        })
    }

    override fun onResume() {
        super.onResume()
        // Ensure toolbar is restored and title is correct when fragment resumes
        if (::viewPager.isInitialized) {
            // Update title based on current ViewPager position
            view?.post {
                updateToolbarTitle(viewPager.currentItem)
            }
        }
    }
    
    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && ::viewPager.isInitialized) {
            // Fragment is now visible, restore toolbar and title
            view?.post {
                updateToolbarTitle(viewPager.currentItem)
            }
        }
    }
    
    fun getCurrentViewPagerPosition(): Int {
        return if (::viewPager.isInitialized) {
            viewPager.currentItem
        } else {
            0 // Default to first position
        }
    }

    fun updateToolbarTitle(position: Int) {
        if (position in fragmentTitles.indices) {
            // Just update the title - MainActivity handles toolbar and navigation setup
            (requireActivity() as? AppCompatActivity)?.supportActionBar?.title = fragmentTitles[position]
        }
    }
}