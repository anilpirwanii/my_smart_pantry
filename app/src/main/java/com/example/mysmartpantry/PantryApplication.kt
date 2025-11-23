package com.example.mysmartpantry

import android.app.Application
import com.example.mysmartpantry.database.PantryDatabase
import com.example.mysmartpantry.repository.PantryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class PantryApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob())

    val database by lazy { PantryDatabase.getInstance(this) }
    val repository by lazy { PantryRepository(database.pantryDao) }
}