package com.example.mysmartpantry.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirestoreReceiptRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    // users/{uid}/receipts collection
    private fun col() = db.collection("users")
        .document(auth.currentUser?.uid ?: error("Not signed in"))
        .collection("receipts")

    /**
     * Save only the summary fields of a receipt and return the new document id.
     */
    suspend fun addReceiptSummary(
        storeName: String?,
        purchaseDateRaw: String?,   // e.g. "12/03/2019"
        purchaseDateMillis: Long,   // for sorting / querying
        totalAmount: Double?,
        totalTax: Double?,
        netAmount: Double?,
        itemCount: Int
    ): String {
        val receiptMap = hashMapOf(
            "storeName" to storeName,
            "purchaseDate" to purchaseDateMillis,
            "purchaseDateRaw" to purchaseDateRaw,
            "totalAmount" to totalAmount,
            "totalTax" to totalTax,
            "netAmount" to netAmount,
            "itemCount" to itemCount,
            "createdAt" to System.currentTimeMillis()
        )

        val docRef = col().add(receiptMap).await()
        return docRef.id
    }

    // Later: getReceipts(), getReceipt(id), etc.
}
