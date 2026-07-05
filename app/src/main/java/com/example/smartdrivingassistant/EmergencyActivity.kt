package com.example.smartdrivingassistant

import android.os.Bundle
import android.os.CountDownTimer
import androidx.appcompat.app.AppCompatActivity
import com.example.smartdrivingassistant.databinding.ActivityEmergencyBinding
import com.example.smartdrivingassistant.sos.SOSManager

class EmergencyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEmergencyBinding
    private var timer: CountDownTimer? = null
    private lateinit var sosManager: SOSManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmergencyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sosManager = SOSManager(this)
        val location = intent.getStringExtra("LOCATION") ?: "Unknown Location"
        
        startTimer(location)

        binding.btnCancelSos.setOnClickListener {
            timer?.cancel()
            finish()
        }
    }

    private fun startTimer(location: String) {
        timer = object : CountDownTimer(10000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                binding.tvTimer.text = (millisUntilFinished / 1000).toString()
            }

            override fun onFinish() {
                sendSos(location)
            }
        }.start()
    }

    private fun sendSos(location: String) {
        sosManager.sendSOS(location)
        
        binding.tvEmergencyMsg.text = "SOS SENT!"
        binding.tvSubMsg.text = "Emergency services have been notified."
        binding.tvTimer.text = "DONE"
        binding.btnCancelSos.text = "CLOSE"
        binding.btnCancelSos.setOnClickListener { finish() }
    }
}
