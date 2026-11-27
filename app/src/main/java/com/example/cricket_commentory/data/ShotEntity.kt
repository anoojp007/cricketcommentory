package com.example.cricket_commentory.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.nio.ByteBuffer
import java.nio.ByteOrder

@Entity(tableName = "shots")
data class ShotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val shotType: String,
    val runs: Int,
    val confidence: Float,
    val directionAngle: Float,
    val commentaryText: String,
    val poseEmbeddingBlob: ByteArray,
    val feedbackRating: Int, // e.g., 1 to 5
    val videoUri: String,
    val batContactTimestamp: Long // Timestamp in milliseconds where bat contacts ball
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ShotEntity

        if (id != other.id) return false
        if (timestamp != other.timestamp) return false
        if (shotType != other.shotType) return false
        if (runs != other.runs) return false
        if (confidence != other.confidence) return false
        if (directionAngle != other.directionAngle) return false
        if (commentaryText != other.commentaryText) return false
        if (!poseEmbeddingBlob.contentEquals(other.poseEmbeddingBlob)) return false
        if (feedbackRating != other.feedbackRating) return false
        if (videoUri != other.videoUri) return false
        if (batContactTimestamp != other.batContactTimestamp) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + timestamp.hashCode()
        result = 31 * result + shotType.hashCode()
        result = 31 * result + runs
        result = 31 * result + confidence.hashCode()
        result = 31 * result + directionAngle.hashCode()
        result = 31 * result + commentaryText.hashCode()
        result = 31 * result + poseEmbeddingBlob.contentHashCode()
        result = 31 * result + feedbackRating
        result = 31 * result + videoUri.hashCode()
        result = 31 * result + batContactTimestamp.hashCode()
        return result
    }
}

/**
 * Extension helpers to convert FloatArray embeddings to/from ByteArray BLOBs for Room storage.
 */
fun FloatArray.toByteArray(): ByteArray {
    val buffer = ByteBuffer.allocate(this.size * 4).order(ByteOrder.LITTLE_ENDIAN)
    for (f in this) {
        buffer.putFloat(f)
    }
    return buffer.array()
}

fun ByteArray.toFloatArray(): FloatArray {
    val buffer = ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN)
    val floatArray = FloatArray(this.size / 4)
    for (i in floatArray.indices) {
        floatArray[i] = buffer.getFloat()
    }
    return floatArray
}
