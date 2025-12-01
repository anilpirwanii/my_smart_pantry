package com.example.mysmartpantry.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestorePantryRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    // users/{uid}/pantryItems collection
    private fun col() = db.collection("users")
        .document(auth.currentUser?.uid ?: error("Not signed in"))
        .collection("pantryItems")

    /**
     * Live stream of all pantry items for the current user.
     */
    val items: Flow<List<PantryItem>> = callbackFlow {
        val reg = col().addSnapshotListener { snap, e ->
            if (e != null) {
                close(e)
                return@addSnapshotListener
            }
            val docs = snap?.documents.orEmpty()
            val list = docs.mapNotNull { it.toPantryItemOrNull() }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    /**
     * Add a new item (used by ManualEntryActivity).
     */
    suspend fun addItem(item: PantryItem) {
        col().add(item.toFirestoreMap()).await()
    }

    /**
     * Update an existing item by its document ID.
     * (You'll use this later when you hook up editing.)
     */
    suspend fun updateItem(docId: String, item: PantryItem) {
        col().document(docId).set(item.toFirestoreMap()).await()
    }

    /**
     * Delete an item by document ID.
     */
    suspend fun deleteItem(docId: String) {
        col().document(docId).delete().await()
    }

    /**
     * Optionally fetch a single item once.
     */
    suspend fun getItemOnce(docId: String): PantryItem? {
        val snap = col().document(docId).get().await()
        return snap.toPantryItemOrNull()
    }
}

/* ---------- Mapping helpers ---------- */

private fun PantryItem.toFirestoreMap(): Map<String, Any?> = mapOf(
    "name" to name,
    "quantity" to quantity,
    "expirationDate" to expirationDate,
    "purchaseDate" to purchaseDate,
    "price" to price,
    "category" to category,
    "brand" to brand,
    "weight" to weight,
    "notes" to notes,
    "barcode" to barcode,
    "receiptId" to receiptId
)

private fun DocumentSnapshot.toPantryItemOrNull(): PantryItem? {
    val name = getString("name") ?: return null
    val quantity = getLong("quantity")?.toInt() ?: 1
    val expirationDate = getLong("expirationDate") ?: 0L
    val purchaseDate = getLong("purchaseDate") ?: 0L
    val price = getDouble("price") ?: 0.0
    val category = getString("category") ?: ""
    val brand = getString("brand") ?: ""
    val weight = getString("weight") ?: ""
    val notes = getString("notes") ?: ""
    val barcode = getString("barcode") ?: ""
    val receiptId = getString("receiptId")

    return PantryItem(
        id = this.id,
        name = name,
        quantity = quantity,
        expirationDate = expirationDate,
        purchaseDate = purchaseDate,
        price = price,
        category = category,
        brand = brand,
        weight = weight,
        notes = notes,
        barcode = barcode,
        receiptId = receiptId
    )
}
