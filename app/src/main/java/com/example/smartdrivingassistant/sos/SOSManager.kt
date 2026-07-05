package com.example.smartdrivingassistant.sos

import android.content.Context
import android.os.Build
import android.telephony.SmsManager
import com.example.smartdrivingassistant.data.repository.FirebaseRepo

class SOSManager(private val context: Context) {
    private val firebaseRepo = FirebaseRepo()

    fun sendSOS(location: String, contactNumber: String = "911") {
        val message = "EMERGENCY! I have been in an accident at: https://www.google.com/maps/search/?api=1&query=$location"
        
        try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            smsManager.sendTextMessage(contactNumber, null, message, null, null)
            
            // Log to Firebase
            val emergencyData = mapOf(
                "location" to location,
                "timestamp" to System.currentTimeMillis(),
                "type" to "ACCIDENT_SOS",
                "status" to "SENT"
            )
            firebaseRepo.logEmergency(emergencyData)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
