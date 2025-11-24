// file: ProductApiService.kt
package com.example.mysmartpantry.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

interface ProductApiService {

    @GET("api/v0/product/{barcode}.json")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String
    ): OpenFoodFactsResponse
}
