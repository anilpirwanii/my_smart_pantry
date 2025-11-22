package com.example.mysmartpantry.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pantry_table")
data class PantryItem(
    @PrimaryKey(autoGenerate = true)
    var id: Long = 0L,

    @ColumnInfo(name = "item_name")
    var name: String = "",

    @ColumnInfo(name = "purchase_date")
    var purchaseDate: Long = 0L,

    @ColumnInfo(name = "expiration_date")
    var expirationDate: Long = 0L,

    @ColumnInfo(name = "barcode")
    var barcode: String = "",

    @ColumnInfo(name = "price")
    var price: Double = 0.0,

    @ColumnInfo(name = "quantity")
    var quantity: Int = 1,

    @ColumnInfo(name = "category")
    var category: String = "",

    @ColumnInfo(name = "brand")
    var brand: String = "",

    @ColumnInfo(name = "weight")
    var weight: String = "",

    @ColumnInfo(name = "notes")
    var notes: String = ""
)