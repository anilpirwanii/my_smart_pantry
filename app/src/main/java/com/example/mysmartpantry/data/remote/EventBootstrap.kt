package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.domain.Purchase
import com.google.firebase.firestore.FirebaseFirestore

object EventBootstrap {
    private var purchaseCreatedCallback: (() -> Unit)? = null
    fun setOnPurchaseCreatedCallback(callback: () -> Unit) {
        purchaseCreatedCallback = callback
    }
    fun startListeners(userId: String, db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
        db.collection("users")
            .document(userId)
            .collection("pantryItems")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                for (change in snapshot.documentChanges) {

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
                    category = listOfNotNull(item.category, item.name)
                        .filter { it.isNotBlank() }
                        .joinToString(" - "),
                    date = item.purchaseDate,
                    amount = item.price,
                    userId = userId,
                    pantryId = pantryId
                )

                db.collection("purchases")
                    .add(purchase)
                    .addOnSuccessListener {
                        purchaseCreatedCallback?.invoke()
                    }
            }
    }
}
