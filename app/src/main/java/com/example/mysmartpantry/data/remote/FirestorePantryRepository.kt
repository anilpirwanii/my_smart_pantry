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
    suspend fun getAllPantryItems(): List<PantryItem> {

        val snapshot = col().get().await()

        return snapshot.documents.mapNotNull { it.toPantryItemOrNull() }

    }
    // users/{uid}/pantryItems collection
    private fun col() = db.collection("users")
        .document(auth.currentUser?.uid ?: error("Not signed in"))
        .collection("pantryItems")

    // Live stream of all pantry items for the current user.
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

    // adding a new item in the Pantry collection
    suspend fun addItem(item: PantryItem) {
        col().add(item.toFirestoreMap()).await()
    }

    // Update an existing item in the Pantry collection
    suspend fun updateItem(docId: String, item: PantryItem) {
        col().document(docId).set(item.toFirestoreMap()).await()
    }

    // Delete an item in the pantry
    suspend fun deleteItem(docId: String) {
        col().document(docId).delete().await()
    }

    // Get an item from collection based on the ID
    suspend fun getItemOnce(docId: String): PantryItem? {
        val snap = col().document(docId).get().await()
        return snap.toPantryItemOrNull()
    }

    // Batch delete multiple pantry items
    suspend fun deletePantryItems(ids: List<String>) {
        // Start a new write batch on this Firestore instance
        val batch = db.batch()

        // For each id, add a delete operation to the batch
        ids.forEach { id ->
            val docRef = col().document(id)
            batch.delete(docRef)
        }

        // Commit the batch and suspend until it completes
        batch.commit().await()
    }

}

// Data object of Pantry object to help mapping to firestore the values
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

// extension function on DocumentSnapshot to turn a single Firestore document into your PantryItem data class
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