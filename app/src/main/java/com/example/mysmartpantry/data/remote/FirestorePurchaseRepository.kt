package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.domain.Purchase
import com.example.mysmartpantry.domain.PurchaseItem
import com.example.mysmartpantry.domain.PurchaseRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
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

    override suspend fun getMonthlyTotals(): List<Double> {
        val uid = auth.currentUser?.uid ?: return List(12) { 0.0 }

        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)

        val startOfYear = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val endOfYear = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val snap = db.collection("purchases")
            .whereEqualTo("userId", uid)
            .whereGreaterThanOrEqualTo("date", startOfYear)
            .whereLessThanOrEqualTo("date", endOfYear)
            .get()
            .await()

        val totals = MutableList(12) { 0.0 }

        for (doc in snap.documents) {
            val amount = doc.getDouble("amount") ?: 0.0
            val date = doc.getLong("date") ?: continue

            val cal = Calendar.getInstance()
            cal.timeInMillis = date
            val month = cal.get(Calendar.MONTH)

            totals[month] += amount
        }

        return totals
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
