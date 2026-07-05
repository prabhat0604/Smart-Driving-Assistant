package com.example.smartdrivingassistant.ai

import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlin.math.hypot

class FaceAnalyzer(
    private val onDrowsyDetected: (Boolean) -> Unit,
    private val onYawnDetected: () -> Unit
) : ImageAnalysis.Analyzer {

    private val options = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .build()

    private val detector = FaceDetection.getClient(options)

    private var eyesClosedTimestamp: Long? = null
    private val DROWSY_THRESHOLD_MS = 1500L 
    private val EYE_OPEN_PROB_THRESHOLD = 0.35f 
    
    private var lastYawnTimestamp = 0L
    private val YAWN_COOLDOWN_MS = 5000L

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            detector.process(image)
                .addOnSuccessListener { faces ->
                    if (faces.isEmpty()) {
                        if (eyesClosedTimestamp != null) {
                            eyesClosedTimestamp = null
                            onDrowsyDetected(false)
                        }
                        return@addOnSuccessListener
                    }

                    for (face in faces) {
                        // 1. Drowsiness Detection (Eyes)
                        val leftEyeOpen = face.leftEyeOpenProbability ?: 1.0f
                        val rightEyeOpen = face.rightEyeOpenProbability ?: 1.0f
                        val eyesClosed = leftEyeOpen < EYE_OPEN_PROB_THRESHOLD && rightEyeOpen < EYE_OPEN_PROB_THRESHOLD

                        if (eyesClosed) {
                            if (eyesClosedTimestamp == null) {
                                eyesClosedTimestamp = System.currentTimeMillis()
                            } else {
                                val duration = System.currentTimeMillis() - eyesClosedTimestamp!!
                                if (duration >= DROWSY_THRESHOLD_MS) {
                                    onDrowsyDetected(true)
                                }
                            }
                        } else {
                            if (eyesClosedTimestamp != null) {
                                eyesClosedTimestamp = null
                                onDrowsyDetected(false)
                            }
                        }

                        // 2. Yawning Detection (Mouth Aspect Ratio)
                        detectYawn(face)
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("FaceAnalyzer", "Detection error", e)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    private fun detectYawn(face: com.google.mlkit.vision.face.Face) {
        val upperLipBottom = face.getContour(FaceContour.UPPER_LIP_BOTTOM)?.points
        val lowerLipTop = face.getContour(FaceContour.LOWER_LIP_TOP)?.points
        
        if (upperLipBottom != null && lowerLipTop != null && upperLipBottom.isNotEmpty() && lowerLipTop.isNotEmpty()) {
            val upperPt = upperLipBottom[upperLipBottom.size / 2]
            val lowerPt = lowerLipTop[lowerLipTop.size / 2]
            val verticalDist = hypot(upperPt.x - lowerPt.x, upperPt.y - lowerPt.y)
            
            val mouthLeft = upperLipBottom.first()
            val mouthRight = upperLipBottom.last()
            val horizontalDist = hypot(mouthLeft.x - mouthRight.x, mouthLeft.y - mouthRight.y)
            
            if (horizontalDist > 0) {
                val mar = verticalDist / horizontalDist
                if (mar > 0.5) {
                    val currentTime = System.currentTimeMillis()
                    if (currentTime - lastYawnTimestamp > YAWN_COOLDOWN_MS) {
                        lastYawnTimestamp = currentTime
                        onYawnDetected()
                    }
                }
            }
        }
    }
}
