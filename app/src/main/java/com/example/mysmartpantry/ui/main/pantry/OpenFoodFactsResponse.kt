// app/src/main/java/com/example/mysmartpantry/data/remote/RemoteModels.kt
package com.example.mysmartpantry.data.remote

data class OpenFoodFactsResponse(
    val status: Int?,
    val status_verbose: String?,
    val product: OpenFoodProduct?
)

data class OpenFoodProduct(
    val product_name: String?,
    val brands: String?,
    val quantity: String?,
    val categories: String?,
)

data class ReceiptItem(
    val name: String,
    val price: Double,
    val quantity: Double= 1.0
)

data class PantryItem(
    val id: String = "",
    val name: String = "",
    val purchaseDate: Long? = null,
    val expirationDate: Long? = null,
    val barcode: String? = null,
    val price: Double? = null,
    val quantity: Int? = null,
    val category: String? = null,
    val brand: String? = null,
    val weight: String? = null,
    val notes: String? = null,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)
data class ParseReceiptRequest(
    val imageBase64: String
)

data class ParsedReceipt(
    val items: List<ReceiptItem>,
    val storeName: String?,
    val purchaseDate: String?,
    val totalAmount: Double?,
    val totalTax: Double?,
    val netAmount: Double?,
    val itemCount: Int
)
