package com.example.mysmartpantry.data.remote

import com.example.mysmartpantry.domain.SavedRecipe
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class FirestoreRecipeRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun getRecipeCollection() = auth.currentUser?.uid?.let { uid ->
        db.collection("users").document(uid).collection("saved_recipes")
    } ?: throw IllegalStateException("User not logged in")

    suspend fun saveRecipe(recipe: SavedRecipe) {
        getRecipeCollection().add(recipe).await()
    }

    suspend fun deleteRecipe(recipeId: String) {
        getRecipeCollection().document(recipeId).delete().await()
    }

    suspend fun getAllSavedRecipes(): List<SavedRecipe> {
        val snapshot = getRecipeCollection()
            .orderBy("createdAt", Query.Direction.DESCENDING) // Newest first
            .get()
            .await()

        return snapshot.toObjects(SavedRecipe::class.java)
    }
}