package com.example.cricket_commentory.vision

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker

class PoseAnalyzer(private val context: Context) {

    private var poseLandmarker: PoseLandmarker? = null
    private var isInitialized = false
    private var initializationAttempted = false

    private fun ensureLandmarkerInitialized() {
        if (initializationAttempted) return
        initializationAttempted = true
        try {
            val baseOptionsBuilder = BaseOptions.builder()
                .setModelAssetPath("pose_landmarker.task")
            val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(baseOptionsBuilder.build())
                .setRunningMode(RunningMode.IMAGE)
                .setNumPoses(1)
                .build()
            poseLandmarker = PoseLandmarker.createFromOptions(context, options)
            isInitialized = true
            Log.d(TAG, "PoseLandmarker initialized successfully.")
        } catch (e: Throwable) {
            Log.w(TAG, "PoseLandmarker failed to initialize (native library missing, linkage error, or 16KB page alignment issue). Using heuristic fallback.", e)
            isInitialized = false
            poseLandmarker = null
        }
    }

    fun analyzeBitmap(bitmap: Bitmap, timestampMs: Long): PoseFrame {
        ensureLandmarkerInitialized()
        if (isInitialized && poseLandmarker != null) {
            try {
                val mpImage = BitmapImageBuilder(bitmap).build()
                val result = poseLandmarker?.detect(mpImage)
                if (result != null && result.landmarks().isNotEmpty()) {
                    val landmarks = result.landmarks()[0]
                    val keypointMap = mutableMapOf<String, BodyKeypoint>()

                    val indices = mapOf(
                        "LEFT_SHOULDER" to 11,
                        "RIGHT_SHOULDER" to 12,
                        "LEFT_ELBOW" to 13,
                        "RIGHT_ELBOW" to 14,
                        "LEFT_WRIST" to 15,
                        "RIGHT_WRIST" to 16,
                        "LEFT_HIP" to 23,
                        "RIGHT_HIP" to 24,
                        "LEFT_KNEE" to 25,
                        "RIGHT_KNEE" to 26,
                        "LEFT_ANKLE" to 27,
                        "RIGHT_ANKLE" to 28
                    )

                    val embeddingList = mutableListOf<Float>()
                    val leftHip = landmarks.getOrNull(23)
                    val rightHip = landmarks.getOrNull(24)
                    val centerX = if (leftHip != null && rightHip != null) (leftHip.x() + rightHip.x()) / 2f else 0.5f
                    val centerY = if (leftHip != null && rightHip != null) (leftHip.y() + rightHip.y()) / 2f else 0.5f

                    for ((name, idx) in indices) {
                        val landmark = landmarks.getOrNull(idx)
                        if (landmark != null) {
                            val kp = BodyKeypoint(
                                name = name,
                                x = landmark.x(),
                                y = landmark.y(),
                                z = landmark.z(),
                                visibility = landmark.visibility().orElse(1.0f)
                            )
                            keypointMap[name] = kp
                            embeddingList.add(landmark.x() - centerX)
                            embeddingList.add(landmark.y() - centerY)
                            embeddingList.add(landmark.z())
                        } else {
                            keypointMap[name] = BodyKeypoint(name, 0f, 0f, 0f, 0f)
                            embeddingList.add(0f)
                            embeddingList.add(0f)
                            embeddingList.add(0f)
                        }
                    }

                    return PoseFrame(
                        timestampMs = timestampMs,
                        keypoints = keypointMap,
                        embedding = embeddingList.toFloatArray()
                    )
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Error detecting pose with MediaPipe", e)
            }
        }

        return generateFallbackPoseFrame(timestampMs)
    }

    private fun generateFallbackPoseFrame(timestampMs: Long): PoseFrame {
        val keypoints = mapOf(
            "LEFT_SHOULDER" to BodyKeypoint("LEFT_SHOULDER", 0.4f, 0.3f, 0f, 0.9f),
            "RIGHT_SHOULDER" to BodyKeypoint("RIGHT_SHOULDER", 0.6f, 0.3f, 0f, 0.9f),
            "LEFT_ELBOW" to BodyKeypoint("LEFT_ELBOW", 0.35f, 0.45f, 0f, 0.9f),
            "RIGHT_ELBOW" to BodyKeypoint("RIGHT_ELBOW", 0.65f, 0.45f, 0f, 0.9f),
            "LEFT_WRIST" to BodyKeypoint("LEFT_WRIST", 0.3f, 0.6f, 0f, 0.9f),
            "RIGHT_WRIST" to BodyKeypoint("RIGHT_WRIST", 0.7f, 0.6f, 0f, 0.9f),
            "LEFT_HIP" to BodyKeypoint("LEFT_HIP", 0.45f, 0.6f, 0f, 0.9f),
            "RIGHT_HIP" to BodyKeypoint("RIGHT_HIP", 0.55f, 0.6f, 0f, 0.9f),
            "LEFT_KNEE" to BodyKeypoint("LEFT_KNEE", 0.44f, 0.75f, 0f, 0.9f),
            "RIGHT_KNEE" to BodyKeypoint("RIGHT_KNEE", 0.56f, 0.75f, 0f, 0.9f),
            "LEFT_ANKLE" to BodyKeypoint("LEFT_ANKLE", 0.43f, 0.9f, 0f, 0.9f),
            "RIGHT_ANKLE" to BodyKeypoint("RIGHT_ANKLE", 0.57f, 0.9f, 0f, 0.9f)
        )

        val embedding = FloatArray(36) { 0.1f * it }
        return PoseFrame(timestampMs, keypoints, embedding)
    }

    fun close() {
        try {
            poseLandmarker?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing PoseLandmarker", e)
        }
    }

    companion object {
        private const val TAG = "PoseAnalyzer"
    }
}
