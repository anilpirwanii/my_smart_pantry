package com.example.mysmartpantry.domain

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class SavedRecipe(
    @DocumentId
    val id: String = "",
    val name: String = "",
    val ingredients: String = "",
    val instructions: String = "",
    @ServerTimestamp
    val createdAt: Date? = null
)