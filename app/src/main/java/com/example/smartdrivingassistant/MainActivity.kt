package com.example.smartdrivingassistant

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.smartdrivingassistant.camera.DashcamActivity
import com.example.smartdrivingassistant.camera.DrowsinessActivity
import com.example.smartdrivingassistant.databinding.ActivityMainBinding
import com.example.smartdrivingassistant.map.MapsActivity
import com.example.smartdrivingassistant.ui.chat.ChatActivity
import com.example.smartdrivingassistant.viewmodel.DriveViewModel
import com.example.smartdrivingassistant.data.repository.FirebaseRepo
import com.example.smartdrivingassistant.services.LocationService
import com.example.smartdrivingassistant.services.SensorService
import com.example.smartdrivingassistant.utils.VoiceAssistant
import com.google.android.gms.location.*
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var viewModel: DriveViewModel
    private lateinit var voiceAssistant: VoiceAssistant
    private val firebaseRepo = FirebaseRepo()

    private val PERMISSION_REQUEST_CODE = 100
    private val HARSH_BRAKING_THRESHOLD = 15.0f 
    private val ACCIDENT_THRESHOLD = 50.0f 

    private var lastLocation: Location? = null
    private var currentSpeed = 0f

    private val crashReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "CRASH_DETECTED") {
                triggerEmergency()
            }
        }
    }

    private val locationUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "LOCATION_UPDATE") {
                val location = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra("location", Location::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra("location")
                }
                location?.let { handleLocationUpdate(it) }
            }
        }
    }

    private val speechResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val data: Intent? = result.data
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val command = results?.get(0)?.lowercase() ?: ""
            handleVoiceCommand(command)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        viewModel = DriveViewModel.getInstance()
        voiceAssistant = VoiceAssistant(this)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            insets
        }

        cameraExecutor = Executors.newSingleThreadExecutor()

        setupSensors()
        setupLocation()
        checkPermissions()
        setupObservers()

        binding.btnAiAssistant.setOnClickListener {
            startActivity(Intent(this, DrowsinessActivity::class.java))
        }

        binding.btnMaps.setOnClickListener {
            startActivity(Intent(this, MapsActivity::class.java))
        }

        binding.btnDashcam.setOnClickListener {
            startActivity(Intent(this, DashcamActivity::class.java))
        }

        binding.btnGemini.setOnClickListener {
            startVoiceRecognition()
        }
        
        startAdminUpdates()
        startBackgroundServices()
    }

    private fun startBackgroundServices() {
        startService(Intent(this, SensorService::class.java))
        startService(Intent(this, LocationService::class.java))
        
        val crashFilter = IntentFilter("CRASH_DETECTED")
        val locFilter = IntentFilter("LOCATION_UPDATE")
        
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Context.RECEIVER_NOT_EXPORTED
        } else {
            0
        }
        
        registerReceiver(crashReceiver, crashFilter, flags)
        registerReceiver(locationUpdateReceiver, locFilter, flags)
    }

    private fun startVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a command (e.g., 'Open Map', 'Emergency')")
        }
        try {
            speechResultLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Voice Recognition not supported", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleVoiceCommand(command: String) {
        when {
            command.contains("map") || command.contains("navigation") -> {
                voiceAssistant.speak("Opening Navigation")
                startActivity(Intent(this, MapsActivity::class.java))
            }
            command.contains("chat") || command.contains("ask") || command.contains("ai") || command.contains("gemini") -> {
                voiceAssistant.speak("Opening AI Assistant")
                startActivity(Intent(this, ChatActivity::class.java))
            }
            command.contains("camera") || command.contains("drowsy") -> {
                voiceAssistant.speak("Starting Drowsiness Detection")
                startActivity(Intent(this, DrowsinessActivity::class.java))
            }
            command.contains("video") || command.contains("dashcam") || command.contains("record") -> {
                voiceAssistant.speak("Opening Dashcam")
                startActivity(Intent(this, DashcamActivity::class.java))
            }
            command.contains("emergency") || command.contains("sos") -> {
                voiceAssistant.speak("Triggering Emergency SOS")
                triggerEmergency()
            }
            command.contains("score") -> {
                voiceAssistant.speak("Your current safety score is ${viewModel.driverScore.value}")
            }
            else -> {
                voiceAssistant.speak("I didn't quite get that, but please focus on the road.")
            }
        }
    }

    private fun startAdminUpdates() {
        binding.root.postDelayed(object : Runnable {
            override fun run() {
                firebaseRepo.updateDriverStatus(
                    name = "Prabhat Singh",
                    score = viewModel.driverScore.value ?: 100,
                    speed = currentSpeed
                )
                binding.root.postDelayed(this, 5000)
            }
        }, 5000)
    }

    private fun setupObservers() {
        viewModel.driverScore.observe(this) { score ->
            binding.tvDriverScore.text = score.toString()
            if (score < 70) {
                binding.tvDriverScore.setTextColor(ContextCompat.getColor(this, R.color.accentRed))
            } else {
                binding.tvDriverScore.setTextColor(ContextCompat.getColor(this, R.color.secondaryColor))
            }
        }
        
        viewModel.isDrowsy.observe(this) { isDrowsy ->
            if (isDrowsy) {
                binding.tvDriverStatus.text = "Drowsy!"
                binding.tvDriverStatus.setTextColor(ContextCompat.getColor(this, R.color.accentRed))
                voiceAssistant.speak("Warning: Drowsiness detected. Please take a break.")
                showAlert("⚠️ WAKE UP! DROWSINESS DETECTED")
            } else {
                binding.tvDriverStatus.text = "Attentive"
                binding.tvDriverStatus.setTextColor(ContextCompat.getColor(this, R.color.accentBlue))
            }
        }

        viewModel.totalDistance.observe(this) { distance ->
            binding.tvDistance.text = String.format(Locale.getDefault(), "%.2f km", distance)
        }

        viewModel.fuelConsumed.observe(this) { fuel ->
            binding.tvFuel.text = String.format(Locale.getDefault(), "%.2f L", fuel)
        }
    }

    private fun setupSensors() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    private fun setupLocation() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {
                    handleLocationUpdate(location)
                }
            }
        }
    }

    private fun handleLocationUpdate(location: Location) {
        lastLocation = location
        currentSpeed = (location.speed * 3.6f)
        binding.speedometer.setSpeed(currentSpeed)
        viewModel.updateLocation(location)
        
        if (currentSpeed > 80) {
            binding.tvSpeedStatus.text = "Over Speeding!"
            binding.tvSpeedStatus.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.accentRed))
            voiceAssistant.speak("You are over speeding. Please slow down.")
            showAlert("⚠️ Speed Limit Exceeded: ${currentSpeed.toInt()} km/h")
            viewModel.reportOverspeeding()
        } else {
            binding.tvSpeedStatus.text = "Safe Speed"
            binding.tvSpeedStatus.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.secondaryColor))
        }
    }

    private fun checkPermissions() {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.SEND_SMS,
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
        val listPermissionsNeeded = mutableListOf<String>()
        for (p in permissions) {
            if (ActivityCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                listPermissionsNeeded.add(p)
            }
        }
        if (listPermissionsNeeded.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, listPermissionsNeeded.toTypedArray(), PERMISSION_REQUEST_CODE)
        } else {
            startLocationUpdates()
        }
    }

    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
            .setWaitForAccurateLocation(false)
            .setMinUpdateIntervalMillis(500)
            .setMaxUpdateDelayMillis(1000)
            .build()

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, null)
        }
    }

    private fun showAlert(message: String) {
        binding.alertCard.visibility = View.VISIBLE
        binding.tvAlertMessage.text = message
        binding.root.postDelayed({
            binding.alertCard.visibility = View.GONE
        }, 5000)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            val acceleration = sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH
            
            if (acceleration > ACCIDENT_THRESHOLD) {
                triggerEmergency()
            } else if (acceleration > HARSH_BRAKING_THRESHOLD) {
                viewModel.reportHarshBraking()
                voiceAssistant.speak("Harsh braking detected.")
                showAlert("⚠️ Sudden Braking Detected!")
            }
        }
    }

    private fun triggerEmergency() {
        val intent = Intent(this, EmergencyActivity::class.java)
        val locString = lastLocation?.let { "${it.latitude}, ${it.longitude}" } ?: "Unknown"
        intent.putExtra("LOCATION", locString)
        startActivity(intent)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        voiceAssistant.shutdown()
        try { 
            unregisterReceiver(crashReceiver) 
            unregisterReceiver(locationUpdateReceiver)
        } catch (e: Exception) {}
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                startLocationUpdates()
            }
        }
    }
}
