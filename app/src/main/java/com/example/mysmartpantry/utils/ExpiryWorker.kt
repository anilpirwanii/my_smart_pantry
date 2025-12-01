package com.example.mysmartpantry.utils

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log // Import Logging
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.mysmartpantry.database.PantryDatabase
import com.example.mysmartpantry.database.PantryItem
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class ExpiryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        Log.d("ExpiryWorker", "--- WORKER STARTED ---")

        // 1. Get the Database
        val database = PantryDatabase.getInstance(applicationContext)
        val dao = database.pantryDao

        // 2. Setup time range
        val now = System.currentTimeMillis()
        val threeDaysInMillis = TimeUnit.DAYS.toMillis(3)
        val threeDaysFromNow = now + threeDaysInMillis

        Log.d("ExpiryWorker", "Checking items between: $now and $threeDaysFromNow")

        // 3. Fetch Items
        try {
            // We use .first() to grab the current list from the Flow
            val allItems: List<PantryItem> = dao.getAllItems().first()
            Log.d("ExpiryWorker", "Total items in Database: ${allItems.size}")

            // Print out dates to debug
            allItems.forEach {
                Log.d("ExpiryWorker", "Item: ${it.name}, Expiry: ${it.expirationDate}")
            }

            // 4. Filter for items expiring soon
            val expiringItems = allItems.filter { item ->
                item.expirationDate in now..threeDaysFromNow
            }

            Log.d("ExpiryWorker", "Found ${expiringItems.size} items expiring soon.")

            if (expiringItems.isEmpty()) {
                Log.d("ExpiryWorker", "No items expiring soon. Worker finished.")
                return Result.success()
            }

            // 5. Send Notification
            Log.d("ExpiryWorker", "Attempting to send notification...")
            val context = applicationContext

            if (expiringItems.size == 1) {
                val item = expiringItems.first()
                val daysLeft = TimeUnit.MILLISECONDS.toDays(item.expirationDate - now).toInt()
                NotificationHelper.sendExpiryWarning(context, item.name, daysLeft)
            } else {
                NotificationHelper.sendNotification(
                    context,
                    "Pantry Alert",
                    "You have ${expiringItems.size} items expiring soon!"
                )
            }
            Log.d("ExpiryWorker", "Notification request sent to Helper.")

        } catch (e: Exception) {
            Log.e("ExpiryWorker", "Error in Worker", e)
            return Result.failure()
        }

        return Result.success()
    }
}