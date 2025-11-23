package com.example.mysmartpantry.repository

import androidx.annotation.WorkerThread
import com.example.mysmartpantry.database.PantryDao
import com.example.mysmartpantry.database.PantryItem
import kotlinx.coroutines.flow.Flow

class PantryRepository(private val pantryDao: PantryDao) {

    val allPantryItems: Flow<List<PantryItem>> = pantryDao.getAllItems()


    @Suppress("RedundantSuspendModifier")
    @WorkerThread
    suspend fun insert(pantryItem: PantryItem) {
        pantryDao.insertItem(pantryItem)
    }

    @Suppress("RedundantSuspendModifier")
    @WorkerThread
    suspend fun delete(id: Long) {
        pantryDao.deleteItem(id)
    }

    @Suppress("RedundantSuspendModifier")
    @WorkerThread
    suspend fun deleteAll() {
        pantryDao.deleteAll()
    }
}