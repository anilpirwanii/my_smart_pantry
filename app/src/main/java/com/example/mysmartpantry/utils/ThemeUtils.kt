package com.example.mysmartpantry.utils

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate

object ThemeUtils {
    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_THEME = "theme_mode"
    
    fun apply(mode: String, context: Context? = null) {
        val m = when (mode) {
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        if (AppCompatDelegate.getDefaultNightMode() != m) {
            AppCompatDelegate.setDefaultNightMode(m)
            // No manual recreate here
        }
        
        // Cache theme preference locally for faster startup
        context?.let {
            val prefs: SharedPreferences = it.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_THEME, mode).apply()
        }
    }
    
    fun getCachedTheme(context: Context): String {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_THEME, "system") ?: "system"
    }
}

val Int.dp get() = (this * Resources.getSystem().displayMetrics.density).toInt()