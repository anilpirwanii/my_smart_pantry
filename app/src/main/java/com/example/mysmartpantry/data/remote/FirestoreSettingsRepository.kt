package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.domain.AppPreferences
import com.example.mysmartpantry.domain.SettingsRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreSettingsRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : SettingsRepository {

    private fun doc() = db.collection("users")
        .document(auth.currentUser?.uid ?: error("Not signed in"))

    override val prefs: Flow<AppPreferences> = callbackFlow {
        val reg = doc().addSnapshotListener { snap, e ->
            if (e != null) { close(e); return@addSnapshotListener }
            val d = snap?.data ?: emptyMap<String, Any?>()
            val units = ((d["domainPrefs"] as? Map<*, *>)?.get("units") as? String) ?: "metric"
            val theme = (d["theme"] as? String) ?: "system"
            val sort = (d["sortDefault"] as? String) ?: "expiry"
            // Read notificationsEnabled from domainPrefs (where it's actually stored)
            val notif = ((d["domainPrefs"] as? Map<*, *>)?.get("notificationsEnabled") as? Boolean) 
                ?: (d["notificationsEnabled"] as? Boolean) // Fallback to root level for backward compatibility
                ?: true
            val warnDays = (d["warnDaysBeforeExpiry"] as? Number)?.toInt() ?: 3
            val lowStock = (d["lowStockThreshold"] as? Number)?.toInt() ?: 1
            trySend(AppPreferences(
                units = units,
                theme = theme,
                sortDefault = sort,
                notificationsEnabled = notif,
                warnDaysBeforeExpiry = warnDays,
                lowStockThreshold = lowStock
            ))
        }
        awaitClose { reg.remove() }
    }

    override suspend fun setTheme(v: String) {
        doc().update(mapOf("theme" to v, "updatedAt" to FieldValue.serverTimestamp())).await()
    }
    override suspend fun setUnits(v: String) {
        doc().update(mapOf("domainPrefs.units" to v, "updatedAt" to FieldValue.serverTimestamp())).await()
    }
    override suspend fun setSortDefault(v: String) {
        doc().update(mapOf("sortDefault" to v, "updatedAt" to FieldValue.serverTimestamp())).await()
    }
    override suspend fun setNotificationsEnabled(v: Boolean) {
        // Use dot notation like setUnits - this is the simplest and most reliable approach
        doc().update(mapOf("domainPrefs.notificationsEnabled" to v, "updatedAt" to FieldValue.serverTimestamp())).await()
    }

    override suspend fun setWarnDays(v: Int) {
        doc().update(mapOf("warnDaysBeforeExpiry" to v, "updatedAt" to FieldValue.serverTimestamp())).await()
    }
    
    override suspend fun setLowStock(v: Int) {
        doc().update(mapOf("lowStockThreshold" to v, "updatedAt" to FieldValue.serverTimestamp())).await()
    }
    
    suspend fun getThemeOnce(): String {
        return try {
            val snap = doc().get().await()
            val data = snap.data ?: emptyMap<String, Any?>()
            (data["theme"] as? String) ?: "system"
        } catch (e: Exception) {
            "system" // Default to system if error
        }
    }
}
