package com.example.mysmartpantry.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.preference.PreferenceManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
//import com.example.mysmartpantry.database.PantryDatabase
//import com.example.mysmartpantry.database.PantryItem
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class ExpiryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        // TODO: Re-implement using Firestore later
        return Result.success()
    }
//    override suspend fun doWork(): Result {
//        Log.d("ExpiryWorker", "--- WORKER STARTED ---")
//
//        val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
//
//        val areNotificationsEnabled = prefs.getBoolean("notifications_enabled", true)
//
//        if (!areNotificationsEnabled) {
//            Log.d("ExpiryWorker", "User has disabled notifications in App Settings. Aborting.")
//            return Result.success()
//        }
//        // -------------------------------------------
//
//        // Get the other settings
//        val expiryDaysSetting = getIntFromPrefs(prefs, "warn_days_before_expiry", defaultVal = 3)
//        val lowStockLimit = getIntFromPrefs(prefs, "low_stock_threshold", defaultVal = 1)
//
//        Log.d("ExpiryWorker", "Settings -> Enabled: $areNotificationsEnabled, Days: $expiryDaysSetting, Low Stock: $lowStockLimit")
//
//        // Setup Database & Time
//        val database = PantryDatabase.getInstance(applicationContext)
//        val dao = database.pantryDao
//        val now = System.currentTimeMillis()
//        val daysInMillis = TimeUnit.DAYS.toMillis(expiryDaysSetting.toLong())
//        val cutoffDate = now + daysInMillis
//
//        try {
//            val allItems: List<PantryItem> = dao.getAllItems().first()
//
//            // 1. Check Expiry
//            val expiringItems = allItems.filter { item ->
//                item.expirationDate > now && item.expirationDate <= cutoffDate
//            }
//
//            if (expiringItems.isNotEmpty()) {
//                val context = applicationContext
//                if (expiringItems.size == 1) {
//                    val item = expiringItems.first()
//                    val daysLeft = TimeUnit.MILLISECONDS.toDays(item.expirationDate - now).toInt()
//                    NotificationHelper.sendExpiryWarning(context, item.name, daysLeft)
//                } else {
//                    NotificationHelper.sendNotification(
//                        context,
//                        "Expiry Warning",
//                        "You have ${expiringItems.size} items expiring within $expiryDaysSetting days!"
//                    )
//                }
//            }
//
//            // 2. Check Low Stock (excluding items already expiring)
//            val lowStockItems = allItems.filter { item ->
//                item.quantity <= lowStockLimit && !expiringItems.contains(item)
//            }
//
//            if (lowStockItems.isNotEmpty()) {
//                val context = applicationContext
//                if (lowStockItems.size == 1) {
//                    NotificationHelper.sendLowStockAlert(context, lowStockItems.first().name)
//                } else {
//                    NotificationHelper.sendNotification(
//                        context,
//                        "Low Stock Alert",
//                        "You are running low on ${lowStockItems.size} items."
//                    )
//                }
//            }
//
//        } catch (e: Exception) {
//            Log.e("ExpiryWorker", "Error in Worker", e)
//            return Result.failure()
//        }
//
//        return Result.success()
//    }

    private fun getIntFromPrefs(prefs: SharedPreferences, key: String, defaultVal: Int): Int {
        return try {
            prefs.getInt(key, defaultVal)
        } catch (e: ClassCastException) {
            try {
                prefs.getString(key, defaultVal.toString())?.toIntOrNull() ?: defaultVal
            } catch (e2: Exception) {
                defaultVal
            }
        }
    }
}