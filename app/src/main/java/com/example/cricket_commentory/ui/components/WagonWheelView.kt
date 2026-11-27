package com.example.cricket_commentory.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cricket_commentory.data.ShotEntity
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun WagonWheelView(
    shots: List<ShotEntity>,
    modifier: Modifier = Modifier,
    onShotSelected: (ShotEntity) -> Unit = {}
) {
    val fieldGrassColor = Color(0xFF2E7D32)
    val pitchColor = Color(0xFFD7CCC8)
    val lineColor = Color.White.copy(alpha = 0.7f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(shots) {
                    detectTapGestures { tapOffset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val minDim = minOf(size.width, size.height)
                        val radius = (minDim / 2f) * 0.85f

                        var closestShot: ShotEntity? = null
                        var minDistance = Float.MAX_VALUE

                        for (shot in shots) {
                            val angleRad = Math.toRadians(shot.directionAngle.toDouble())
                            val endX = center.x + radius * sin(angleRad).toFloat()
                            val endY = center.y - radius * cos(angleRad).toFloat()
                            val endOffset = Offset(endX, endY)

                            val dist = pointToSegmentDistance(tapOffset, center, endOffset)
                            if (dist < 35f && dist < minDistance) {
                                minDistance = dist
                                closestShot = shot
                            }
                        }

                        if (closestShot != null) {
                            onShotSelected(closestShot)
                        }
                    }
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val minDim = minOf(size.width, size.height)
            val radius = (minDim / 2f) * 0.85f

            // 1. Draw Field Background (Oval/Circle)
            drawCircle(
                color = fieldGrassColor,
                radius = radius,
                center = center
            )

            // 2. Draw 30-yard circle
            drawCircle(
                color = lineColor,
                radius = radius * 0.5f,
                center = center,
                style = Stroke(width = 2f)
            )

            // 3. Draw Boundary Ring
            drawCircle(
                color = Color.White,
                radius = radius,
                center = center,
                style = Stroke(width = 4f)
            )

            // 4. Draw Pitch Strip in center
            val pitchWidth = radius * 0.15f
            val pitchHeight = radius * 0.4f
            drawRect(
                color = pitchColor,
                topLeft = Offset(center.x - pitchWidth / 2f, center.y - pitchHeight / 2f),
                size = Size(pitchWidth, pitchHeight)
            )

            // 5. Draw Shot Rays / Wagon Wheel lines
            for (shot in shots) {
                val angleRad = Math.toRadians(shot.directionAngle.toDouble())
                val endX = center.x + radius * sin(angleRad).toFloat()
                val endY = center.y - radius * cos(angleRad).toFloat()
                val endOffset = Offset(endX, endY)

                val rayColor = when (shot.runs) {
                    4 -> Color(0xFF00E5FF) // Cyan for 4s
                    6 -> Color(0xFFFFD700) // Gold for 6s
                    1, 2, 3 -> Color(0xFF76FF03) // Green for runs
                    else -> Color(0xFFB0BEC5) // Gray for dot
                }

                drawLine(
                    color = rayColor,
                    start = center,
                    end = endOffset,
                    strokeWidth = if (shot.runs >= 4) 5f else 3f
                )

                drawCircle(
                    color = rayColor,
                    radius = if (shot.runs >= 4) 8f else 5f,
                    center = endOffset
                )
            }
        }
    }
}

private fun pointToSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
    val abX = b.x - a.x
    val abY = b.y - a.y
    val apX = p.x - a.x
    val apY = p.y - a.y
    val abLenSq = abX * abX + abY * abY
    if (abLenSq == 0f) return sqrt((p.x - a.x) * (p.x - a.x) + (p.y - a.y) * (p.y - a.y))
    var t = (apX * abX + apY * abY) / abLenSq
    t = t.coerceIn(0f, 1f)
    val projX = a.x + t * abX
    val projY = a.y + t * abY
    val dx = p.x - projX
    val dy = p.y - projY
    return sqrt(dx * dx + dy * dy)
}

@Preview(showBackground = true)
@Composable
fun WagonWheelViewPreview() {
    val sampleShots = listOf(
        ShotEntity(id = 1, shotType = "Cover Drive", runs = 4, confidence = 0.95f, directionAngle = 75f, commentaryText = "Brilliant cover drive!", poseEmbeddingBlob = ByteArray(0), feedbackRating = 5, videoUri = "", batContactTimestamp = 1000L),
        ShotEntity(id = 2, shotType = "Straight Drive", runs = 6, confidence = 0.98f, directionAngle = 0f, commentaryText = "Straight for six!", poseEmbeddingBlob = ByteArray(0), feedbackRating = 5, videoUri = "", batContactTimestamp = 1000L),
        ShotEntity(id = 3, shotType = "Pull Shot", runs = 4, confidence = 0.90f, directionAngle = 220f, commentaryText = "Pulled to square leg!", poseEmbeddingBlob = ByteArray(0), feedbackRating = 4, videoUri = "", batContactTimestamp = 1000L)
    )
    MaterialTheme {
        WagonWheelView(
            shots = sampleShots,
            modifier = Modifier.size(300.dp)
        )
    }
}
