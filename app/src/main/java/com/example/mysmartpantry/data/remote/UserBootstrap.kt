package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.domain.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

object UserBootstrap {

    suspend fun ensureUserDocument(
        auth: FirebaseAuth = FirebaseAuth.getInstance(),
        db: FirebaseFirestore = FirebaseFirestore.getInstance()
    ) {
        val user = auth.currentUser ?: return
        val uid = user.uid
        val docRef = db.collection("users").document(uid)

        val defaults = UserProfile(
            displayName = user.displayName ?: "",
            email = user.email ?: "",
            photoUrl = user.photoUrl?.toString() ?: "",
            dietary = DietaryPrefs(),
            domainPrefs = DomainPrefs(units = "metric")
        )

        // Create domainPrefs map with notificationsEnabled
        val domainPrefs = hashMapOf<String, Any?>(
            "units" to defaults.domainPrefs.units,
            "notificationsEnabled" to true
        )

        val data = hashMapOf(
            "displayName" to defaults.displayName,
            "email" to defaults.email,
            "age" to defaults.age,
            "phone" to defaults.phone,
            "gender" to defaults.gender,
            "photoUrl" to defaults.photoUrl,
            "dietary" to defaults.dietary,
            "domainPrefs" to domainPrefs,
            "theme" to "system",
            "sortDefault" to "expiry",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val snap = docRef.get().await()
        if (snap.exists()) {
            // don't overwrite user data; just touch updatedAt
            docRef.set(mapOf("updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge()).await()
            return
        }

        // first-time create
        docRef.set(data, SetOptions.merge()).await()
    }
}
