package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.database.PantryItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirestorePantryRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun getPantryCollection() = auth.currentUser?.uid?.let { uid ->
        db.collection("users").document(uid).collection("pantry")
    }

    suspend fun getAllPantryItems(): List<PantryItem> {
        return try {
            val snapshot = getPantryCollection()?.get()?.await()

            snapshot?.documents?.mapNotNull { doc ->
                val item = doc.toObject(PantryItem::class.java)
                item?.apply { id = 0 }
            } ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}