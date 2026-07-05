package com.example.smartdrivingassistant.data

import com.google.firebase.database.FirebaseDatabase

class DrivingRepository {
    private val database = FirebaseDatabase.getInstance().reference

    fun saveTrip(tripData: Map<String, Any>) {
        val tripId = database.child("trips").push().key ?: return
        database.child("trips").child(tripId).setValue(tripData)
    }

    fun saveAlert(alertData: Map<String, Any>) {
        val alertId = database.child("alerts").push().key ?: return
        database.child("alerts").child(alertId).setValue(alertData)
    }
}
