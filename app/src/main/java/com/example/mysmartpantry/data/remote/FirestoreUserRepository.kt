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
            if (e != null) { 
                android.util.Log.e("FirestoreUserRepository", "Error reading profile", e)
                close(e); 
                return@addSnapshotListener 
            }
            val data = snap?.data
            android.util.Log.d("FirestoreUserRepository", "Profile data from Firestore: $data")
            
            val p = if (data != null && snap.exists()) {
                // Manually parse to ensure nested objects are handled correctly
                val dietaryData = data["dietary"] as? Map<*, *> ?: emptyMap<String, Any?>()
                val domainPrefsData = data["domainPrefs"] as? Map<*, *> ?: emptyMap<String, Any?>()
                
                val profile = UserProfile(
                    displayName = (data["displayName"] as? String) ?: "",
                    email = (data["email"] as? String) ?: auth.currentUser?.email.orEmpty(),
                    age = (data["age"] as? Number)?.toInt(),
                    phone = (data["phone"] as? String) ?: "",
                    gender = (data["gender"] as? String) ?: "",
                    photoUrl = (data["photoUrl"] as? String) ?: "",
                    dietary = com.example.mysmartpantry.domain.DietaryPrefs(
                        vegetarian = (dietaryData["vegetarian"] as? Boolean) ?: false,
                        vegan = (dietaryData["vegan"] as? Boolean) ?: false,
                        glutenFree = (dietaryData["glutenFree"] as? Boolean) ?: false,
                        nutAllergy = (dietaryData["nutAllergy"] as? Boolean) ?: false,
                        halal = (dietaryData["halal"] as? Boolean) ?: false,
                        kosher = (dietaryData["kosher"] as? Boolean) ?: false,
                        lowCarb = (dietaryData["lowCarb"] as? Boolean) ?: false
                    ),
                    domainPrefs = com.example.mysmartpantry.domain.DomainPrefs(
                        units = (domainPrefsData["units"] as? String) ?: "metric"
                    )
                )
                android.util.Log.d("FirestoreUserRepository", "Parsed profile: $profile")
                profile
            } else {
                android.util.Log.d("FirestoreUserRepository", "No data found, using defaults")
                UserProfile(
                    displayName = auth.currentUser?.displayName.orEmpty(),
                    email = auth.currentUser?.email.orEmpty(),
                    photoUrl = auth.currentUser?.photoUrl?.toString().orEmpty()
                )
            }
            trySend(p)
        }
        awaitClose { reg.remove() }
    }

    override suspend fun updateProfile(p: UserProfile) {
        android.util.Log.d("FirestoreUserRepository", "Updating profile: $p")
        
        // Convert nested objects to maps for Firestore
        val dietaryMap = hashMapOf<String, Any?>(
            "vegetarian" to p.dietary.vegetarian,
            "vegan" to p.dietary.vegan,
            "glutenFree" to p.dietary.glutenFree,
            "nutAllergy" to p.dietary.nutAllergy,
            "halal" to p.dietary.halal,
            "kosher" to p.dietary.kosher,
            "lowCarb" to p.dietary.lowCarb
        )
        
        val domainPrefsMap = hashMapOf<String, Any?>(
            "units" to p.domainPrefs.units
        )
        
        // Build the complete map with all fields
        val fullMap = hashMapOf<String, Any?>(
            "displayName" to p.displayName,
            "email" to p.email,
            "phone" to p.phone,
            "gender" to p.gender,
            "photoUrl" to p.photoUrl,
            "dietary" to dietaryMap,
            "domainPrefs" to domainPrefsMap,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        
        // Add age only if it's not null
        if (p.age != null) {
            fullMap["age"] = p.age
        }
        
        android.util.Log.d("FirestoreUserRepository", "Saving map: $fullMap")
        
        // Use set() with merge - this will create if doesn't exist, or update if it does
        // This is more reliable than update() which requires document to exist
        val docRef = doc()
        android.util.Log.d("FirestoreUserRepository", "Document path: ${docRef.path}")
        
        docRef.set(fullMap, SetOptions.merge()).await()
        
        android.util.Log.d("FirestoreUserRepository", "Profile saved successfully")
    }
}
