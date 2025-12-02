package com.example.mysmartpantry.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory




// Retrofit client singleton for talking to the Open Food Facts API
object ApiClient {


    // base URL for all Open Food Facts requests.
    private const val BASE_URL = "https://world.openfoodfacts.org/"

    // by lazy means this Retrofit service is only created the first time you use it, not at app start.
    val openFoodFactsApi: ProductApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ProductApiService ::class.java)
    }
}

// Retrofit client singleton for talking to the Google Processor for receipt parsing.
object ReceiptParseService {

    // Retrofit client for our own backend receipt parser Backend
    private const val BASE_URL =
        "https://us-central1-my-smart-pantry-836b0.cloudfunctions.net/"



    val api: ReceiptParseApi by lazy {

        // Adds logging of request/response bodies to Logcat
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        //The HTTP client Retrofit uses under the hood
        val client = OkHttpClient.Builder()
            //interceptor sees every HTTP request and response and logs details
            .addInterceptor(logging)
            .build()

        // by lazy means this Retrofit service is only created the first time you use it, not at app start.
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ReceiptParseApi::class.java)
    }
}