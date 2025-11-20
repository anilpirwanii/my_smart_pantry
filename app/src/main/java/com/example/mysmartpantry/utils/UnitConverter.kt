package com.example.mysmartpantry.utils

import com.example.mysmartpantry.domain.AppPreferences


object UnitConverter {
    
    // Converts weight from metric (kg) to US (lb) or vice versa
    fun convertWeight(value: Double, fromMetric: Boolean, toMetric: Boolean): Double {
        if (fromMetric == toMetric) return value
        return if (toMetric) {
            // US to Metric: lb to kg
            value * 0.453592
        } else {
            // Metric to US: kg to lb
            value * 2.20462
        }
    }
    
    // Converts volume from metric (L) to US (cups/fl oz) or vice versa
    fun convertVolume(value: Double, fromMetric: Boolean, toMetric: Boolean): Double {
        if (fromMetric == toMetric) return value
        return if (toMetric) {
            // US to Metric: cups to L (1 cup = 0.236588 L)
            value * 0.236588
        } else {
            // Metric to US: L to cups
            value * 4.22675
        }
    }
    
    // Formats weight with appropriate unit based on preferences
    fun formatWeight(value: Double, preferences: AppPreferences): String {
        val isMetric = preferences.units == "metric"
        
        if (isMetric) {
            // Metric: use kg, g, or mg
            return when {
                value >= 1.0 -> "%.2f kg".format(value)
                value >= 0.001 -> "%.2f g".format(value * 1000)
                else -> "%.2f mg".format(value * 1000000)
            }
        } else {
            // US: convert to lb or oz
            val pounds = convertWeight(value, fromMetric = true, toMetric = false)
            return when {
                pounds >= 1.0 -> "%.2f lb".format(pounds)
                else -> "%.2f oz".format(pounds * 16)
            }
        }
    }
    
    // Formats volume with appropriate unit based on preferences
    fun formatVolume(value: Double, preferences: AppPreferences): String {
        val isMetric = preferences.units == "metric"
        
        if (isMetric) {
            // Metric: use L or mL
            return when {
                value >= 1.0 -> "%.2f L".format(value)
                else -> "%.2f mL".format(value * 1000)
            }
        } else {
            // US: convert to cups or fl oz
            val cups = convertVolume(value, fromMetric = true, toMetric = false)
            return when {
                cups >= 1.0 -> "%.2f cups".format(cups)
                else -> "%.2f fl oz".format(cups * 8) // 1 cup = 8 fl oz
            }
        }
    }
    
    // Gets the weight unit symbol based on preferences
    fun getWeightUnit(preferences: AppPreferences): String {
        return if (preferences.units == "metric") "kg" else "lb"
    }
    
    // Gets the volume unit symbol based on preferences
    fun getVolumeUnit(preferences: AppPreferences): String {
        return if (preferences.units == "metric") "L" else "cups"
    }
    
    // Gets the small weight unit symbol (for smaller quantities)
    fun getSmallWeightUnit(preferences: AppPreferences): String {
        return if (preferences.units == "metric") "g" else "oz"
    }
    
    // Gets the small volume unit symbol (for smaller quantities)
    fun getSmallVolumeUnit(preferences: AppPreferences): String {
        return if (preferences.units == "metric") "mL" else "fl oz"
    }
}

