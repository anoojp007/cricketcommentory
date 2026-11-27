package com.example.cricket_commentory.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kotlin.math.sqrt

data class ShotWithSimilarity(
    val shot: ShotEntity,
    val similarityScore: Float // Cosine similarity score [-1.0, 1.0] or [0.0, 1.0]
)

@Dao
interface ShotDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShot(shot: ShotEntity): Long

    @Query("SELECT * FROM shots WHERE id = :id")
    suspend fun getShotById(id: Long): ShotEntity?

    @Query("SELECT * FROM shots ORDER BY timestamp DESC")
    fun getAllShots(): Flow<List<ShotEntity>>

    @Query("SELECT * FROM shots ORDER BY timestamp DESC")
    suspend fun getAllShotsList(): List<ShotEntity>

    @Delete
    suspend fun deleteShot(shot: ShotEntity)

    @Query("DELETE FROM shots")
    suspend fun deleteAllShots()

    /**
     * Vector Similarity Search: retrieves top-K most similar past shots based on cosine similarity
     * of their pose embedding vectors.
     */
    @Transaction
    suspend fun getTopKSimilarShots(queryEmbedding: FloatArray, k: Int): List<ShotWithSimilarity> {
        val allShots = getAllShotsList()
        if (allShots.isEmpty() || queryEmbedding.isEmpty()) return emptyList()

        val results = mutableListOf<ShotWithSimilarity>()
        for (shot in allShots) {
            val embedding = shot.poseEmbeddingBlob.toFloatArray()
            val score = cosineSimilarity(queryEmbedding, embedding)
            results.add(ShotWithSimilarity(shot, score))
        }

        // Sort by similarity descending (highest score / closest to 1.0 first)
        return results.sortedByDescending { it.similarityScore }.take(k)
    }

    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dotProduct = 0f
        var normA = 0f
        var normB = 0f
        for (i in a.indices) {
            dotProduct += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denominator = sqrt(normA) * sqrt(normB)
        return if (denominator == 0f) 0f else dotProduct / denominator
    }
}
