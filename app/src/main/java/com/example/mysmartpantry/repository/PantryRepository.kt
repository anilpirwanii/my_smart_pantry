package com.example.mysmartpantry.repository

import android.util.Log
import androidx.annotation.WorkerThread
import com.example.mysmartpantry.database.PantryDao
import com.example.mysmartpantry.database.PantryItem
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

class PantryRepository(private val pantryDao: PantryDao) {

    val allPantryItems: Flow<List<PantryItem>> = pantryDao.getAllItems()

    // Initialize Firebase services
    private val db = Firebase.firestore
    private val auth = Firebase.auth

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

    // --- SYNC FUNCTIONS (New) ---

    /**
     * UPLOAD: Takes all local items and overwrites the cloud data for the current user.
     */
    suspend fun syncToCloud() {
        val user = auth.currentUser
        if (user == null) {
            Log.w("Sync", "User not logged in, cannot sync.")
            return
        }

        try {
            // 1. Get current list of items from local Room DB
            val localItems = allPantryItems.first()

            // 2. Reference the user's specific pantry collection in Firestore
            val pantryRef = db.collection("users").document(user.uid).collection("pantry")

            // 3. Delete existing cloud data to ensure a clean overwrite (Manual Sync strategy)
            val snapshot = pantryRef.get().await()
            val batch = db.batch()
            for (document in snapshot.documents) {
                batch.delete(document.reference)
            }
            batch.commit().await()

            // 4. Upload all local items to Firestore
            for (item in localItems) {
                val itemMap = hashMapOf(
                    "name" to item.name,
                    "quantity" to item.quantity,
                    "expirationDate" to item.expirationDate,
                    "purchaseDate" to item.purchaseDate,
                    "price" to item.price,
                    "category" to item.category,
                    "brand" to item.brand,
                    "weight" to item.weight,
                    "notes" to item.notes,
                    "barcode" to item.barcode
                )
                // Add to Firestore (auto-generated ID)
                pantryRef.add(itemMap).await()
            }
            Log.d("Sync", "Upload successful: ${localItems.size} items synced to cloud.")

        } catch (e: Exception) {
            Log.e("Sync", "Error syncing to cloud", e)
            throw e // Rethrow to handle in ViewModel
        }
    }

    /**
     * DOWNLOAD: Fetches cloud data and overwrites the local Room DB.
     */
    suspend fun restoreFromCloud() {
        val user = auth.currentUser
        if (user == null) return

        try {
            val pantryRef = db.collection("users").document(user.uid).collection("pantry")
            val snapshot = pantryRef.get().await()

            // 1. Clear local database to prevent duplicates
            pantryDao.deleteAll()

            // 2. Insert each item from cloud into local Room DB
            for (document in snapshot.documents) {
                val item = PantryItem(
                    name = document.getString("name") ?: "",
                    quantity = (document.getLong("quantity")?.toInt() ?: 1),
                    expirationDate = document.getLong("expirationDate") ?: 0L,
                    purchaseDate = document.getLong("purchaseDate") ?: 0L,
                    price = document.getDouble("price") ?: 0.0,
                    category = document.getString("category") ?: "",
                    brand = document.getString("brand") ?: "",
                    weight = document.getString("weight") ?: "",
                    notes = document.getString("notes") ?: "",
                    barcode = document.getString("barcode") ?: ""
                )
                pantryDao.insertItem(item)
            }
            Log.d("Sync", "Restore successful: ${snapshot.size()} items restored from cloud.")

        } catch (e: Exception) {
            Log.e("Sync", "Error restoring from cloud", e)
            throw e
        }
    }
}