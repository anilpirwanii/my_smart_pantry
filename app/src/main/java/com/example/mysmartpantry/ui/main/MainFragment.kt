package com.example.mysmartpantry.ui.main

import android.os.Bundle
import android.view.View
import com.example.mysmartpantry.R
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.example.mysmartpantry.BuildConfig
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainFragment : Fragment(R.layout.fragment_main) {
    private lateinit var viewPager: ViewPager2
    private lateinit var bottomNav: BottomNavigationView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewPager = view.findViewById(R.id.viewPager)
        bottomNav = view.findViewById(R.id.bottomNav)

        val pagerAdapter = MainPagerAdapter(this)
        viewPager.adapter = pagerAdapter

        // bottom nav clicks
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_pantry -> viewPager.currentItem = 0
                R.id.nav_recipes -> viewPager.currentItem = 1
                R.id.nav_budget -> viewPager.currentItem = 2
            }
            true
        }

        // swipe updates bottom nav
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                bottomNav.menu.getItem(position).isChecked = true
            }
        })
    }
}