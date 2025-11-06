package com.example.mysmartpantry.utils

import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate

object ThemeUtils {
    fun apply(mode: String) {
        val m = when (mode) {
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        if (AppCompatDelegate.getDefaultNightMode() != m) {
            AppCompatDelegate.setDefaultNightMode(m)
            // No manual recreate here
        }
    }
}

val Int.dp get() = (this * Resources.getSystem().displayMetrics.density).toInt()