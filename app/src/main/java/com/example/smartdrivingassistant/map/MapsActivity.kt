package com.example.smartdrivingassistant.map

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.smartdrivingassistant.R
import com.example.smartdrivingassistant.data.remote.RetrofitClient
import com.example.smartdrivingassistant.data.remote.repositories.PlacesRepository
import com.example.smartdrivingassistant.data.remote.repositories.WeatherRepository
import com.example.smartdrivingassistant.databinding.ActivityMapsBinding
import com.example.smartdrivingassistant.sos.SOSManager
import com.example.smartdrivingassistant.ui.map.MapViewModel
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.util.Locale

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityMapsBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var sosManager: SOSManager
    private lateinit var viewModel: MapViewModel
    private var lastLocation: Location? = null

    // API Keys
    private val GOOGLE_MAPS_API_KEY = "AIzaSyCfWDZfXjkbyAFdaGYsgPZ3JA9CPKUWQjg"
    // Note: You still need a valid OpenWeather API key for weather updates
    private val WEATHER_API_KEY = "84077884784949493929292" // Placeholder, please replace with real key

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewModel()
        setupServices()
        setupUI()
        setupObservers()
    }

    private fun setupViewModel() {
        val apiService = RetrofitClient.instance
        val placesRepo = PlacesRepository(apiService)
        val weatherRepo = WeatherRepository(apiService)
        
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return MapViewModel(placesRepo, weatherRepo) as T
            }
        }
        viewModel = ViewModelProvider(this, factory)[MapViewModel::class.java]
    }

    private fun setupServices() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        sosManager = SOSManager(this)
        
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    private fun setupUI() {
        binding.fabSos.setOnClickListener {
            lastLocation?.let {
                sosManager.sendSOS("${it.latitude},${it.longitude}")
            }
        }
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupObservers() {
        viewModel.petrolPumps.observe(this) { places ->
            places.forEach { place ->
                val pos = LatLng(place.geometry.location.lat, place.geometry.location.lng)
                mMap.addMarker(MarkerOptions()
                    .position(pos)
                    .title(place.name)
                    .snippet(place.address)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE))
                )
            }
            if (places.isNotEmpty()) {
                Toast.makeText(this, "Found ${places.size} petrol pumps nearby", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.weather.observe(this) { weather ->
            val info = "Temp: ${weather.main.temp}°C, ${weather.weather.firstOrNull()?.description}"
            binding.tvLocationTitle.text = "Weather in ${weather.name}"
            binding.tvLocationInfo.text = info
            
            val condition = weather.weather.firstOrNull()?.main?.lowercase(Locale.ROOT) ?: ""
            if (condition.contains("rain") || condition.contains("storm") || condition.contains("fog")) {
                Toast.makeText(this, "⚠️ CAUTION: $condition detected. Drive safely!", Toast.LENGTH_LONG).show()
            }
        }

        viewModel.error.observe(this) { error ->
            Toast.makeText(this, error, Toast.LENGTH_LONG).show()
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.isTrafficEnabled = true

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        
        mMap.isMyLocationEnabled = true
        
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                lastLocation = location
                val current = LatLng(location.latitude, location.longitude)
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(current, 14f))
                
                viewModel.fetchNearbyPetrolPumps(location.latitude, location.longitude, GOOGLE_MAPS_API_KEY)
                viewModel.fetchWeather(location.latitude, location.longitude, WEATHER_API_KEY)
            }
        }
    }
}
