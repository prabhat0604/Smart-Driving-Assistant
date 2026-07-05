package com.example.smartdrivingassistant.camera

import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.smartdrivingassistant.ml.drowsiness.FaceAnalyzer
import com.example.smartdrivingassistant.databinding.ActivityDrowsinessBinding
import com.example.smartdrivingassistant.utils.AlertUtils
import com.example.smartdrivingassistant.viewmodel.DriveViewModel
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class DrowsinessActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDrowsinessBinding
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var viewModel: DriveViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDrowsinessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Use the shared instance so updates are visible in MainActivity
        viewModel = DriveViewModel.getInstance()
        cameraExecutor = Executors.newSingleThreadExecutor()

        startCamera()

        viewModel.isDrowsy.observe(this) { isDrowsy ->
            if (isDrowsy) {
                binding.overlay.visibility = View.VISIBLE
                binding.tvStatus.text = "⚠️ DROWSY DETECTED! WAKE UP!"
                AlertUtils.playAlertSound(this)
                AlertUtils.vibrate(this)
            } else {
                binding.overlay.visibility = View.GONE
                binding.tvStatus.text = "Monitoring Driver..."
            }
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor, FaceAnalyzer(
                        onDrowsyDetected = { drowsy ->
                            viewModel.updateDrowsiness(drowsy)
                        },
                        onYawnDetected = {
                            runOnUiThread {
                                binding.tvStatus.text = "🥱 YAWN DETECTED!"
                                AlertUtils.vibrate(this)
                            }
                        }
                    ))
                }

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalyzer)
            } catch (exc: Exception) {
                Log.e("DrowsinessActivity", "Use case binding failed", exc)
            }

        }, ContextCompat.getMainExecutor(this))
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}
