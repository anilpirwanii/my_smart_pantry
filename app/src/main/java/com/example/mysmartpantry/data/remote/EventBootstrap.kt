package com.example.mysmartpantry.data.remote

import android.util.Log
import com.example.mysmartpantry.database.PantryItem
import com.example.mysmartpantry.domain.Purchase
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore

object EventBootstrap {
    fun startListeners(userId: String, db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
        Log.d("EventBootstrap", "🔥 startListeners called with UID = $userId")
        db.collection("users")
            .document(userId)
            .collection("pantry")
            .addSnapshotListener { snapshot, error ->
                Log.d("EventBootstrap", "📡 Pantry listener ATTACHED")
                if (error != null || snapshot == null) return@addSnapshotListener

                for (change in snapshot.documentChanges) {
                    if (change.type == DocumentChange.Type.ADDED) {

                        val pantryId = change.document.id
                        val d = change.document.data

                        val item = PantryItem(
                            name = d["name"] as? String ?: "",
                            brand = d["brand"] as? String ?: "",
                            category = d["category"] as? String ?: "",
                            price = (d["price"] as? Number)?.toDouble() ?: 0.0,
                            purchaseDate = (d["purchaseDate"] as? Number)?.toLong()
                                ?: System.currentTimeMillis()
                        )

                        createPurchaseFromPantry(db, userId, item, pantryId)
                    }
                }
            }
    }

    private fun createPurchaseFromPantry(
        db: FirebaseFirestore,
        userId: String,
        item: PantryItem,
        pantryId: String
    ) {

        db.collection("purchases")
            .whereEqualTo("pantryId", pantryId)
            .limit(1)
            .get()
            .addOnSuccessListener { snap ->

                if (!snap.isEmpty) return@addOnSuccessListener

                val purchase = Purchase(
                    store = item.brand,
                    category = listOf(item.category, item.name)
                        .filter { it.isNotBlank() }
                        .joinToString(" - "),
                    date = item.purchaseDate,
                    amount = item.price,
                    userId = userId,
                    pantryId = pantryId
                )

                db.collection("purchases")
                    .add(purchase)
            }
    }
}
