package com.example.cricket_commentory.vision

import kotlin.math.atan2

data class ShotClassificationResult(
    val shotType: String,
    val runs: Int,
    val confidence: Float,
    val directionAngle: Float, // in degrees (-180 to 180)
    val commentaryText: String
)

class ShotClassifier {

    /**
     * Classifies a segmented shot based on pose keyframes, bat swing vector, and follow-through.
     */
    fun classifyShot(segment: ShotSegment): ShotClassificationResult {
        if (segment.keyframes.isEmpty()) {
            return ShotClassificationResult(
                shotType = "Defensive Block",
                runs = 0,
                confidence = 0.5f,
                directionAngle = 0f,
                commentaryText = "Blocked safely back to the bowler."
            )
        }

        val contactFrame = segment.keyframes.find { it.timestampMs == segment.batContactTimestamp }
            ?: segment.keyframes[segment.keyframes.size / 2]
        val endFrame = segment.keyframes.last()

        val startWrist = contactFrame.keypoints["RIGHT_WRIST"] ?: contactFrame.keypoints["LEFT_WRIST"]
        val endWrist = endFrame.keypoints["RIGHT_WRIST"] ?: endFrame.keypoints["LEFT_WRIST"]

        val dx = if (startWrist != null && endWrist != null) endWrist.x - startWrist.x else 0f
        val dy = if (startWrist != null && endWrist != null) endWrist.y - startWrist.y else 0.1f

        val angleRad = atan2(dx.toDouble(), -dy.toDouble())
        var angleDeg = Math.toDegrees(angleRad).toFloat()
        if (angleDeg > 180f) angleDeg -= 360f
        if (angleDeg < -180f) angleDeg += 360f

        val (shotType, runs, confidence) = when {
            angleDeg in 45f..135f -> Triple("Cover Drive", 4, 0.92f)
            angleDeg in -135f..-45f -> Triple("Pull Shot", 4, 0.88f)
            angleDeg in -30f..30f -> Triple("Straight Drive", 6, 0.95f)
            angleDeg in 135f..180f || angleDeg in -180f..-135f -> Triple("Sweep Shot", 4, 0.85f)
            angleDeg in 30f..45f -> Triple("Cut Shot", 4, 0.89f)
            else -> Triple("Defensive Block", 0, 0.90f)
        }

        val commentaryText = generateCommentary(shotType, runs, angleDeg)

        return ShotClassificationResult(
            shotType = shotType,
            runs = runs,
            confidence = confidence,
            directionAngle = angleDeg,
            commentaryText = commentaryText
        )
    }

    private fun generateCommentary(shotType: String, runs: Int, angle: Float): String {
        val directionDesc = when {
            angle in 45f..135f -> "through the cover region"
            angle in -135f..-45f -> "pulled powerfully to the leg side"
            angle in -30f..30f -> "straight down the ground"
            angle in 135f..180f || angle in -180f..-135f -> "swept fine around the corner"
            angle in 30f..45f -> "cut sharply past point"
            else -> "defended solidly"
        }

        return if (runs > 0) {
            "Magnificent $shotType! Played $directionDesc, racing away for $runs runs!"
        } else {
            "Solid $shotType, $directionDesc with great control."
        }
    }
}
