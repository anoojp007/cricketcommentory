package com.example.cricket_commentory.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class ShotDaoTest {

    private lateinit var db: CricketDatabase
    private lateinit var shotDao: ShotDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, CricketDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        shotDao = db.shotDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    @Throws(Exception::class)
    fun writeShotAndReadInList() = runBlocking {
        val embedding = floatArrayOf(1.0f, 0.0f, 0.0f, 0.5f)
        val shot = ShotEntity(
            shotType = "Cover Drive",
            runs = 4,
            confidence = 0.95f,
            directionAngle = 45.0f,
            commentaryText = "Exquisite cover drive through the covers!",
            poseEmbeddingBlob = embedding.toByteArray(),
            feedbackRating = 5,
            videoUri = "content://media/external/video/media/123",
            batContactTimestamp = 1500L
        )
        val id = shotDao.insertShot(shot)
        val loaded = shotDao.getShotById(id)
        assertNotNull(loaded)
        assertEquals("Cover Drive", loaded?.shotType)
        assertEquals(4, loaded?.runs)
        assertEquals(1500L, loaded?.batContactTimestamp)

        val retrievedEmbedding = loaded!!.poseEmbeddingBlob.toFloatArray()
        assertEquals(embedding.size, retrievedEmbedding.size)
        assertEquals(embedding[0], retrievedEmbedding[0])
    }

    @Test
    fun testVectorSimilaritySearch() = runBlocking {
        val emb1 = floatArrayOf(1.0f, 0.0f, 0.0f)
        val emb2 = floatArrayOf(0.9f, 0.1f, 0.0f)
        val emb3 = floatArrayOf(0.0f, 1.0f, 0.0f)

        shotDao.insertShot(
            ShotEntity(
                shotType = "Shot 1",
                runs = 4,
                confidence = 0.9f,
                directionAngle = 0f,
                commentaryText = "Test 1",
                poseEmbeddingBlob = emb1.toByteArray(),
                feedbackRating = 4,
                videoUri = "uri1",
                batContactTimestamp = 1000L
            )
        )
        shotDao.insertShot(
            ShotEntity(
                shotType = "Shot 2",
                runs = 6,
                confidence = 0.95f,
                directionAngle = 10f,
                commentaryText = "Test 2",
                poseEmbeddingBlob = emb2.toByteArray(),
                feedbackRating = 5,
                videoUri = "uri2",
                batContactTimestamp = 1200L
            )
        )
        shotDao.insertShot(
            ShotEntity(
                shotType = "Shot 3",
                runs = 1,
                confidence = 0.8f,
                directionAngle = 90f,
                commentaryText = "Test 3",
                poseEmbeddingBlob = emb3.toByteArray(),
                feedbackRating = 3,
                videoUri = "uri3",
                batContactTimestamp = 1400L
            )
        )

        // Query embedding close to emb1 and emb2
        val queryEmbedding = floatArrayOf(1.0f, 0.05f, 0.0f)
        val topK = shotDao.getTopKSimilarShots(queryEmbedding, 2)

        assertEquals(2, topK.size)
        assertEquals("Shot 1", topK[0].shot.shotType)
    }
}
