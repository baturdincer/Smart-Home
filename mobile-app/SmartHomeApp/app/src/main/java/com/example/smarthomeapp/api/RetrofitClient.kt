package com.example.smarthomeapp.api


import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // Bilgisayarının IP adresini buraya yaz (CMD -> ipconfig)
    private const val BASE_URL = "http://192.168.219.236:8085/"

    val api: SmartHomeApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SmartHomeApi::class.java)
    }
}