package com.example.smartdrivingassistant.data.remote

import com.example.smartdrivingassistant.data.remote.models.PlacesResponse
import retrofit2.Response

class PlacesRepository(private val apiService: ApiService) {

    suspend fun getNearbyPetrolPumps(location: String, apiKey: String): Response<PlacesResponse> {
        val url = "https://maps.googleapis.com/maps/api/place/nearbysearch/json"
        return apiService.getNearbyPlaces(
            url = url,
            location = location,
            radius = 5000,
            type = "gas_station",
            apiKey = apiKey
        )
    }
}
