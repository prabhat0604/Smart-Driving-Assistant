package com.example.smartdrivingassistant.viewmodel

import android.location.Location
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.smartdrivingassistant.data.repository.FirebaseRepo

class DriveViewModel : ViewModel() {
    // In a real app, use Dependency Injection. For now, we'll use the repository instance.
    private val repository = FirebaseRepo()

    private var harshBrakesCount = 0
    private var overspeedCount = 0
    private var drowsinessCount = 0

    private val _driverScore = MutableLiveData(100)
    val driverScore: LiveData<Int> = _driverScore

    private val _isDrowsy = MutableLiveData(false)
    val isDrowsy: LiveData<Boolean> = _isDrowsy

    private val _totalDistance = MutableLiveData(0.0) // in km
    val totalDistance: LiveData<Double> = _totalDistance

    private val _fuelConsumed = MutableLiveData(0.0) // in Liters
    val fuelConsumed: LiveData<Double> = _fuelConsumed

    private var lastLocation: Location? = null
    private val FUEL_EFFICIENCY = 15.0 // Assume 15 km/L

    fun updateLocation(newLocation: Location) {
        lastLocation?.let {
            val distanceInMeters = it.distanceTo(newLocation)
            val distanceInKm = distanceInMeters / 1000.0
            val newTotal = (_totalDistance.value ?: 0.0) + distanceInKm
            _totalDistance.postValue(newTotal)
            _fuelConsumed.postValue(newTotal / FUEL_EFFICIENCY)
        }
        lastLocation = newLocation
    }

    fun reportOverspeeding() {
        overspeedCount++
        calculateScore()
        repository.saveAlert(mapOf("type" to "OVERSPEED", "timestamp" to System.currentTimeMillis()))
    }

    fun updateDrowsiness(drowsy: Boolean) {
        if (drowsy != _isDrowsy.value) {
            if (drowsy) {
                drowsinessCount++
                calculateScore()
                repository.saveAlert(mapOf("type" to "DROWSY", "timestamp" to System.currentTimeMillis()))
            }
            _isDrowsy.postValue(drowsy)
        }
    }

    fun reportHarshBraking() {
        harshBrakesCount++
        calculateScore()
        repository.saveAlert(mapOf("type" to "HARSH_BRAKING", "timestamp" to System.currentTimeMillis()))
    }

    private fun calculateScore() {
        val score = 100 - (harshBrakesCount * 2 + overspeedCount * 3 + drowsinessCount * 5)
        _driverScore.postValue(score.coerceAtLeast(0))
    }

    // Companion object to allow access to the same instance across Activities if needed, 
    // though a better way is a Shared ViewModel or DI.
    companion object {
        private var instance: DriveViewModel? = null
        fun getInstance(): DriveViewModel {
            if (instance == null) instance = DriveViewModel()
            return instance!!
        }
    }
}
