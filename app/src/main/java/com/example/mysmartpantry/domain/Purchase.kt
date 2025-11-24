package com.example.mysmartpantry.domain

data class Purchase(
    val store: String = "",
    val category: String = "",
    val date: Long = 0L,
    val amount: Double = 0.0,
    val userId: String = ""
)
