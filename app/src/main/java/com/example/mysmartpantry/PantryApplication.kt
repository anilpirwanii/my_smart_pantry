package com.example.mysmartpantry

import android.app.Application
import com.example.mysmartpantry.utils.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class PantryApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Create notification channel on app startup
        NotificationHelper.createNotificationChannel(this)
    }
}