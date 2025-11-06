package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.domain.UserRepository
import com.example.mysmartpantry.domain.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreUserRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : UserRepository {

    private fun doc() = db.collection("users")
        .document(auth.currentUser?.uid ?: error("Not signed in"))

    override fun profile(): Flow<UserProfile> = callbackFlow {
        val reg = doc().addSnapshotListener { snap, e ->
            if (e != null) { close(e); return@addSnapshotListener }
            val p = snap?.toObject(UserProfile::class.java)
                ?: UserProfile( // only a READ fallback; we do not write this
                    displayName = auth.currentUser?.displayName.orEmpty(),
                    email = auth.currentUser?.email.orEmpty(),
                    photoUrl = auth.currentUser?.photoUrl?.toString().orEmpty()
                )
            trySend(p)
        }
        awaitClose { reg.remove() }
    }

    override suspend fun updateProfile(p: UserProfile) {
        val map = hashMapOf<String, Any?>(
            "displayName" to p.displayName,
            "email" to p.email,
            "age" to p.age,
            "phone" to p.phone,
            "gender" to p.gender,
            "photoUrl" to p.photoUrl,
            "dietary" to p.dietary,
            "domainPrefs" to p.domainPrefs,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        // MERGE so we never wipe keys the user already has
        doc().set(map, SetOptions.merge()).await()
    }
}
