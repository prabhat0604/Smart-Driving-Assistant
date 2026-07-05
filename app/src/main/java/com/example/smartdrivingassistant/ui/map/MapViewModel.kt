package com.example.smartdrivingassistant.ui.map

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartdrivingassistant.data.remote.models.Place
import com.example.smartdrivingassistant.data.remote.models.WeatherResponse
import com.example.smartdrivingassistant.data.remote.repositories.PlacesRepository
import com.example.smartdrivingassistant.data.remote.repositories.WeatherRepository
import kotlinx.coroutines.launch

class MapViewModel(
    private val placesRepository: PlacesRepository,
    private val weatherRepository: WeatherRepository
) : ViewModel() {

    private val _petrolPumps = MutableLiveData<List<Place>>()
    val petrolPumps: LiveData<List<Place>> = _petrolPumps

    private val _weather = MutableLiveData<WeatherResponse>()
    val weather: LiveData<WeatherResponse> = _weather

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    fun fetchNearbyPetrolPumps(lat: Double, lng: Double, apiKey: String) {
        val location = "$lat,$lng"
        viewModelScope.launch {
            try {
                val response = placesRepository.getNearbyPetrolPumps(location, apiKey)
                if (response.isSuccessful) {
                    _petrolPumps.value = response.body()?.results ?: emptyList()
                } else {
                    _error.value = "Places Error: ${response.message()}"
                }
            } catch (e: Exception) {
                _error.value = "Places Failure: ${e.message}"
            }
        }
    }

    fun fetchWeather(lat: Double, lng: Double, apiKey: String) {
        viewModelScope.launch {
            try {
                val response = weatherRepository.getWeatherData(lat, lon = lng, apiKey = apiKey)
                if (response.isSuccessful) {
                    _weather.value = response.body()
                } else {
                    _error.value = "Weather Error: ${response.message()}"
                }
            } catch (e: Exception) {
                _error.value = "Weather Failure: ${e.message}"
            }
        }
    }
}
