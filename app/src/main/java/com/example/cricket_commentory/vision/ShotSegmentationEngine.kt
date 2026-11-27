package com.example.cricket_commentory.vision

import kotlin.math.sqrt

data class ShotSegment(
    val startTimeMs: Long,
    val batContactTimestamp: Long,
    val endTimeMs: Long,
    val keyframes: List<PoseFrame>
)

class ShotSegmentationEngine {

    /**
     * Detects bat contact timestamp and segments delivery frames from a sequence of PoseFrames.
     */
    fun segmentShot(frames: List<PoseFrame>): ShotSegment {
        if (frames.isEmpty()) {
            return ShotSegment(0L, 0L, 0L, emptyList())
        }

        if (frames.size < 3) {
            return ShotSegment(
                startTimeMs = frames.first().timestampMs,
                batContactTimestamp = frames[frames.size / 2].timestampMs,
                endTimeMs = frames.last().timestampMs,
                keyframes = frames
            )
        }

        var maxVelocity = -1f
        var contactIndex = frames.size / 2

        for (i in 1 until frames.size) {
            val prev = frames[i - 1]
            val curr = frames[i]

            val prevWrist = prev.keypoints["RIGHT_WRIST"] ?: prev.keypoints["LEFT_WRIST"]
            val currWrist = curr.keypoints["RIGHT_WRIST"] ?: curr.keypoints["LEFT_WRIST"]

            if (prevWrist != null && currWrist != null) {
                val dt = (curr.timestampMs - prev.timestampMs).coerceAtLeast(1L).toFloat() / 1000f
                val dx = currWrist.x - prevWrist.x
                val dy = currWrist.y - prevWrist.y
                val velocity = sqrt(dx * dx + dy * dy) / dt

                if (velocity > maxVelocity) {
                    maxVelocity = velocity
                    contactIndex = i
                }
            }
        }

        val contactFrame = frames[contactIndex]
        return ShotSegment(
            startTimeMs = frames.first().timestampMs,
            batContactTimestamp = contactFrame.timestampMs,
            endTimeMs = frames.last().timestampMs,
            keyframes = frames
        )
    }

    /**
     * Detects bat contact timestamp from a timestamped list of pose frames.
     */
    fun detectBatContact(frames: List<PoseFrame>): Long {
        return segmentShot(frames).batContactTimestamp
    }
}
