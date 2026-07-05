package com.example.smartdrivingassistant.data.remote.repositories

import com.example.smartdrivingassistant.data.remote.ApiService
import com.example.smartdrivingassistant.data.remote.models.WeatherResponse
import retrofit2.Response

class WeatherRepository(private val apiService: ApiService) {

    suspend fun getWeatherData(lat: Double, lon: Double, apiKey: String): Response<WeatherResponse> {
        val url = "https://api.openweathermap.org/data/2.5/weather"
        return apiService.getWeatherData(url, lat, lon, apiKey)
    }
}
