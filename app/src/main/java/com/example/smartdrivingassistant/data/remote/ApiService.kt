package com.example.smartdrivingassistant.data.remote

import com.example.smartdrivingassistant.data.remote.models.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @POST
    suspend fun getAiResponse(
        @Url url: String,
        @Body request: GeminiRequest
    ): Response<GeminiResponse>

    @GET
    suspend fun getNearbyPlaces(
        @Url url: String,
        @Query("location") location: String,
        @Query("radius") radius: Int,
        @Query("type") type: String,
        @Query("key") apiKey: String
    ): Response<PlacesResponse>

    @GET
    suspend fun getWeatherData(
        @Url url: String,
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric"
    ): Response<WeatherResponse>
}
