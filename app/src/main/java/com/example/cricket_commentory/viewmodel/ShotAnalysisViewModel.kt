package com.example.cricket_commentory.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cricket_commentory.data.ShotEntity
import com.example.cricket_commentory.data.ShotRepository
import com.example.cricket_commentory.data.toByteArray
import com.example.cricket_commentory.vision.PoseAnalyzer
import com.example.cricket_commentory.vision.PoseFrame
import com.example.cricket_commentory.vision.ShotClassifier
import com.example.cricket_commentory.vision.ShotClassificationResult
import com.example.cricket_commentory.vision.ShotSegmentationEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AnalysisState {
    object Idle : AnalysisState
    object Analyzing : AnalysisState
    data class Success(val result: ShotClassificationResult) : AnalysisState
    data class Error(val message: String) : AnalysisState
}

class ShotAnalysisViewModel(
    application: Application,
    private val repository: ShotRepository
) : AndroidViewModel(application) {

    private val poseAnalyzer = PoseAnalyzer(application)
    private val segmentationEngine = ShotSegmentationEngine()
    private val shotClassifier = ShotClassifier()

    private val _isAutonomousMode = MutableStateFlow(true)
    val isAutonomousMode: StateFlow<Boolean> = _isAutonomousMode.asStateFlow()

    private val _analysisState = MutableStateFlow<AnalysisState>(AnalysisState.Idle)
    val analysisState: StateFlow<AnalysisState> = _analysisState.asStateFlow()

    private val _currentClassification = MutableStateFlow<ShotClassificationResult?>(null)
    val currentClassification: StateFlow<ShotClassificationResult?> = _currentClassification.asStateFlow()

    val allShots: Flow<List<ShotEntity>> = repository.allShots

    fun setAutonomousMode(enabled: Boolean) {
        _isAutonomousMode.value = enabled
    }

    fun processFramesForAutonomousAnalysis(bitmaps: List<Bitmap>, videoUri: String) {
        viewModelScope.launch {
            _analysisState.value = AnalysisState.Analyzing
            try {
                val poseFrames = mutableListOf<PoseFrame>()
                var timeMs = 0L
                for (bmp in bitmaps) {
                    val frame = poseAnalyzer.analyzeBitmap(bmp, timeMs)
                    poseFrames.add(frame)
                    timeMs += 33L
                }

                val segment = segmentationEngine.segmentShot(poseFrames)
                val classification = shotClassifier.classifyShot(segment)
                _currentClassification.value = classification
                _analysisState.value = AnalysisState.Success(classification)

                if (_isAutonomousMode.value && poseFrames.isNotEmpty()) {
                    val embedding = poseFrames[segment.keyframes.size / 2].embedding
                    val shotEntity = ShotEntity(
                        shotType = classification.shotType,
                        runs = classification.runs,
                        confidence = classification.confidence,
                        directionAngle = classification.directionAngle,
                        commentaryText = classification.commentaryText,
                        poseEmbeddingBlob = embedding.toByteArray(),
                        feedbackRating = 5,
                        videoUri = videoUri,
                        batContactTimestamp = segment.batContactTimestamp
                    )
                    repository.insertShot(shotEntity)
                }
            } catch (e: Exception) {
                _analysisState.value = AnalysisState.Error(e.message ?: "Unknown analysis error")
            }
        }
    }

    fun saveInteractiveShot(
        shotType: String,
        runs: Int,
        directionAngle: Float,
        commentaryText: String,
        batContactTimestamp: Long,
        videoUri: String,
        embedding: FloatArray = FloatArray(36) { 0f }
    ) {
        viewModelScope.launch {
            val shotEntity = ShotEntity(
                shotType = shotType,
                runs = runs,
                confidence = 1.0f,
                directionAngle = directionAngle,
                commentaryText = commentaryText,
                poseEmbeddingBlob = embedding.toByteArray(),
                feedbackRating = 5,
                videoUri = videoUri,
                batContactTimestamp = batContactTimestamp
            )
            repository.insertShot(shotEntity)
        }
    }

    suspend fun findSimilarShots(queryEmbedding: FloatArray, k: Int = 5) =
        repository.findTopKSimilarShots(queryEmbedding, k)

    fun deleteShot(shot: ShotEntity) {
        viewModelScope.launch {
            repository.deleteShot(shot)
        }
    }

    override fun onCleared() {
        super.onCleared()
        poseAnalyzer.close()
    }
}
