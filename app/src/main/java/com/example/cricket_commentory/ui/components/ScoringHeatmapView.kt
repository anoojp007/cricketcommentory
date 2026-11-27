package com.example.cricket_commentory.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cricket_commentory.data.ShotEntity
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ScoringHeatmapView(
    shots: List<ShotEntity>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val minDim = minOf(size.width, size.height)
            val radius = (minDim / 2f) * 0.85f

            // Aggregate runs into 8 sectors (0-45, 45-90, etc.)
            val sectorRuns = FloatArray(8) { 0f }
            for (shot in shots) {
                val normalizedAngle = (shot.directionAngle % 360f + 360f) % 360f
                val sectorIndex = ((normalizedAngle / 45f).toInt()) % 8
                sectorRuns[sectorIndex] += shot.runs.toFloat()
            }

            val maxRuns = sectorRuns.maxOrNull()?.coerceAtLeast(1f) ?: 1f

            // Draw 8 angular heatmap sectors
            for (i in 0 until 8) {
                val startAngle = i * 45f - 90f // start from top (-90 deg)
                val intensity = (sectorRuns[i] / maxRuns).coerceIn(0.1f, 1.0f)
                val sectorColor = Color(
                    red = 1.0f,
                    green = (1.0f - intensity * 0.7f).coerceIn(0.0f, 1.0f),
                    blue = 0.2f,
                    alpha = 0.6f + intensity * 0.4f
                )

                drawArc(
                    color = sectorColor,
                    startAngle = startAngle,
                    sweepAngle = 45f,
                    useCenter = true,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f)
                )

                drawArc(
                    color = Color.White.copy(alpha = 0.5f),
                    startAngle = startAngle,
                    sweepAngle = 45f,
                    useCenter = true,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 2f)
                )
            }

            // Draw inner pitch ring
            drawCircle(
                color = Color.DarkGray,
                radius = radius * 0.25f,
                center = center,
                style = Stroke(width = 3f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ScoringHeatmapViewPreview() {
    val sampleShots = listOf(
        ShotEntity(id = 1, shotType = "Cover Drive", runs = 4, confidence = 0.95f, directionAngle = 75f, commentaryText = "Brilliant cover drive!", poseEmbeddingBlob = ByteArray(0), feedbackRating = 5, videoUri = "", batContactTimestamp = 1000L),
        ShotEntity(id = 2, shotType = "Straight Drive", runs = 6, confidence = 0.98f, directionAngle = 0f, commentaryText = "Straight for six!", poseEmbeddingBlob = ByteArray(0), feedbackRating = 5, videoUri = "", batContactTimestamp = 1000L),
        ShotEntity(id = 3, shotType = "Pull Shot", runs = 4, confidence = 0.90f, directionAngle = 220f, commentaryText = "Pulled to square leg!", poseEmbeddingBlob = ByteArray(0), feedbackRating = 4, videoUri = "", batContactTimestamp = 1000L)
    )
    MaterialTheme {
        ScoringHeatmapView(
            shots = sampleShots,
            modifier = Modifier.size(300.dp)
        )
    }
}
