package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.domain.Purchase
import com.example.mysmartpantry.domain.PurchaseItem
import com.example.mysmartpantry.domain.PurchaseRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await
import java.util.*

class FirestorePurchaseRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
): PurchaseRepository {

    private val purchasesRef
        get() = db.collection("purchases")

    override suspend fun addPurchase(purchase: Purchase) {
        purchasesRef.add(purchase).await()
    }

    override suspend fun getPurchasesForCurrentMonth(): List<PurchaseItem> {
        val uid = auth.currentUser?.uid ?: return emptyList()

        val start = getStartOfMonth()
        val end = getEndOfMonth()

        val snapshot = purchasesRef
            .whereEqualTo("userId", uid)
            .whereGreaterThanOrEqualTo("date", start)
            .whereLessThanOrEqualTo("date", end)
            .get()
            .await()

        return snapshot.documents.map { doc ->
            PurchaseItem(
                id = doc.id,
                purchase = doc.toObject(Purchase::class.java)!!
            )
        }
    }

    override suspend fun getAllPurchases(): List<Purchase> {
        val uid = auth.currentUser?.uid ?: return emptyList()

        return try {
            // Try with orderBy first (requires index)
            val snapshot = purchasesRef
                .whereEqualTo("userId", uid)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .await()
            snapshot.toObjects(Purchase::class.java)
        } catch (e: Exception) {
            // If orderBy fails (missing index), try without it
            try {
                val snapshot = purchasesRef
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()
                snapshot.toObjects(Purchase::class.java).sortedByDescending { it.date }
            } catch (e2: Exception) {
                emptyList()
            }
        }
    }

    override suspend fun updatePurchase(id: String, purchase: Purchase) {
        purchasesRef.document(id).set(purchase).await()
    }


    override suspend fun getPurchasesByStore(storeName: String): List<Purchase> {
        val uid = auth.currentUser?.uid ?: return emptyList()

        val snapshot = purchasesRef
            .whereEqualTo("userId", uid)
            .whereEqualTo("store", storeName)
            .orderBy("date", Query.Direction.DESCENDING)
            .get()
            .await()

        return snapshot.toObjects(Purchase::class.java)
    }

    override suspend fun deletePurchase(id: String) {
        db.collection("purchases").document(id).delete().await()
    }

    private fun getStartOfMonth(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun getEndOfMonth(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }
}
