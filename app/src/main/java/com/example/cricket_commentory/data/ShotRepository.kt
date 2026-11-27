package com.example.cricket_commentory.data

import kotlinx.coroutines.flow.Flow

class ShotRepository(private val shotDao: ShotDao) {

    val allShots: Flow<List<ShotEntity>> = shotDao.getAllShots()

    suspend fun insertShot(shot: ShotEntity): Long {
        return shotDao.insertShot(shot)
    }

    suspend fun getShotById(id: Long): ShotEntity? {
        return shotDao.getShotById(id)
    }

    suspend fun deleteShot(shot: ShotEntity) {
        shotDao.deleteShot(shot)
    }

    suspend fun findTopKSimilarShots(queryEmbedding: FloatArray, k: Int = 5): List<ShotWithSimilarity> {
        return shotDao.getTopKSimilarShots(queryEmbedding, k)
    }
}
