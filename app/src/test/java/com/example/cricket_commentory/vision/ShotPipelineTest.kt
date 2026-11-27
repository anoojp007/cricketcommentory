package com.example.cricket_commentory.vision

import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import org.junit.Test

class ShotPipelineTest {

    @Test
    fun testShotSegmentationAndClassification() {
        val keypoints1 = mapOf(
            "RIGHT_WRIST" to BodyKeypoint("RIGHT_WRIST", 0.3f, 0.5f, 0f, 1f)
        )
        val keypoints2 = mapOf(
            "RIGHT_WRIST" to BodyKeypoint("RIGHT_WRIST", 0.6f, 0.3f, 0f, 1f) // high velocity movement
        )
        val keypoints3 = mapOf(
            "RIGHT_WRIST" to BodyKeypoint("RIGHT_WRIST", 0.8f, 0.2f, 0f, 1f)
        )

        val frames = listOf(
            PoseFrame(0L, keypoints1, FloatArray(36)),
            PoseFrame(33L, keypoints2, FloatArray(36)),
            PoseFrame(66L, keypoints3, FloatArray(36))
        )

        val segmentationEngine = ShotSegmentationEngine()
        val segment = segmentationEngine.segmentShot(frames)
        assertNotNull(segment)
        assertEquals(33L, segment.batContactTimestamp)

        val classifier = ShotClassifier()
        val result = classifier.classifyShot(segment)
        assertNotNull(result)
        assertNotNull(result.shotType)
        assertNotNull(result.commentaryText)
    }
}
