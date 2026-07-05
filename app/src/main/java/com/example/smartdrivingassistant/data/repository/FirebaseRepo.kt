package com.example.smartdrivingassistant.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class FirebaseRepo {
    private val database = FirebaseDatabase.getInstance().reference
    private val auth = FirebaseAuth.getInstance()
    
    private val driverId: String
        get() = auth.currentUser?.uid ?: "test_driver_001"

    fun updateDriverStatus(name: String, score: Int, speed: Float) {
        val driverData = mapOf(
            "name" to name,
            "score" to score,
            "currentSpeed" to speed,
            "lastUpdate" to System.currentTimeMillis(),
            "status" to "ACTIVE"
        )
        database.child("drivers").child(driverId).updateChildren(driverData)
    }

    fun saveTrip(tripData: Map<String, Any>) {
        val tripId = database.child("trips").child(driverId).push().key ?: return
        database.child("trips").child(driverId).child(tripId).setValue(tripData)
    }

    fun saveAlert(alertData: Map<String, Any>) {
        val alertId = database.child("alerts").push().key ?: return
        val enrichedData = alertData.toMutableMap().apply {
            put("driverId", driverId)
        }
        database.child("alerts").child(alertId).setValue(enrichedData)
    }

    fun logEmergency(emergencyData: Map<String, Any>) {
        val id = database.child("emergencies").push().key ?: return
        val enrichedData = emergencyData.toMutableMap().apply {
            put("driverId", driverId)
        }
        database.child("emergencies").child(id).setValue(enrichedData)
    }
}
