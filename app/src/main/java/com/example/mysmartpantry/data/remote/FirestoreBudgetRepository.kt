package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.domain.BudgetRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirestoreBudgetRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : BudgetRepository {

    private fun doc() = db.collection("budget")
        .document(auth.currentUser?.uid ?: error("Not signed in"))

    override suspend fun getBudget(): Double {
        val uid = auth.currentUser!!.uid
        val snap = db.collection("users").document(uid).get().await()
        return snap.getDouble("budgetLimit") ?: 0.0
    }

    override suspend fun setBudget(limit: Double) {
        val uid = auth.currentUser!!.uid
        db.collection("users").document(uid)
            .update(
                mapOf(
                    "budgetLimit" to limit,
                    "budgetUpdatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }
}
