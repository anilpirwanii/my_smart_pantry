package com.example.mysmartpantry.data.remote

import com.google.gson.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path


// Retrofit service for talking to the Open Food Facts public API.
interface ProductApiService {
    @GET("api/v0/product/{barcode}.json")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String
    ): OpenFoodFactsResponse
}

// Retrofit service for our own backend that parses receipts using Document AI or similar.
interface ReceiptParseApi {
    @POST("parseReceipt")
    suspend fun parseReceipt(
        @Body body: ParseReceiptRequest
    ): JsonObject
}
