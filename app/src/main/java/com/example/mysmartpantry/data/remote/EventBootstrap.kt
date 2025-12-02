package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.domain.Purchase
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore

object EventBootstrap {

    private var purchaseCreatedCallback: (() -> Unit)? = null

    fun setOnPurchaseCreatedCallback(callback: () -> Unit) {
        purchaseCreatedCallback = callback
    }

    fun startListeners(
        userId: String,
        db: FirebaseFirestore = FirebaseFirestore.getInstance()
    ) {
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

                    when (change.type) {

                        DocumentChange.Type.ADDED -> {
                            createPurchaseFromPantry(db, userId, item, pantryId)
                        }

                        DocumentChange.Type.MODIFIED -> {
                            updatePurchaseFromPantry(db, userId, item, pantryId)
                        }

                        DocumentChange.Type.REMOVED -> {
                            deletePurchaseFromPantry(db, pantryId)
                        }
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

                if (!snap.isEmpty) {
                    updatePurchaseFromPantry(db, userId, item, pantryId)
                    return@addOnSuccessListener
                }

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
                    .addOnSuccessListener { purchaseCreatedCallback?.invoke() }
            }
    }

    private fun updatePurchaseFromPantry(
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

                if (snap.isEmpty) {
                    createPurchaseFromPantry(db, userId, item, pantryId)
                    return@addOnSuccessListener
                }

                val doc = snap.documents.first()

                val updated = mapOf(
                    "store" to item.brand,
                    "category" to listOfNotNull(item.category, item.name)
                        .filter { it.isNotBlank() }
                        .joinToString(" - "),
                    "date" to item.purchaseDate,
                    "amount" to item.price
                )

                db.collection("purchases")
                    .document(doc.id)
                    .update(updated)
                    .addOnSuccessListener { purchaseCreatedCallback?.invoke() }
            }
    }


    private fun deletePurchaseFromPantry(
        db: FirebaseFirestore,
        pantryId: String
    ) {
        db.collection("purchases")
            .whereEqualTo("pantryId", pantryId)
            .get()
            .addOnSuccessListener { snap ->
                for (doc in snap.documents) {
                    db.collection("purchases")
                        .document(doc.id)
                        .delete()
                        .addOnSuccessListener { purchaseCreatedCallback?.invoke() }
                }
            }
    }
}
