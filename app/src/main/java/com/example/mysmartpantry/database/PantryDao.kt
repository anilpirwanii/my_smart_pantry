package com.example.mysmartpantry.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {

    @Insert
    suspend fun insertItem(item: PantryItem)

    @Query("DELETE FROM pantry_table WHERE id = :key")
    suspend fun deleteItem(key: Long)

    @Query("DELETE FROM pantry_table")
    suspend fun deleteAll()

    // Using Flow allows the UI to automatically update whenever the data changes
    @Query("SELECT * FROM pantry_table ORDER BY expiration_date ASC")
    fun getAllItems(): Flow<List<PantryItem>>

    @Query("SELECT * FROM pantry_table")
    suspend fun getAllPantryItemsOnce(): List<PantryItem>

    @Query("SELECT * FROM pantry_table")
    suspend fun getAllItemsOnce(): List<PantryItem>
}