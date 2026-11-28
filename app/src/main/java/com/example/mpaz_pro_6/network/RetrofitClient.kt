package com.example.mpaz_pro_6.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    // Dirección del backend durante desarrollo
    private const val BASE_URL =
        "http://127.0.0.1:3001/"

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(
            GsonConverterFactory.create()
        )
        .build()

    val authApi: AuthApi =
        retrofit.create(AuthApi::class.java)
}
