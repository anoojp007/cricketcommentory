package com.example.cricket_commentory.engine

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.cricket_commentory.data.ShotRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random

class CommentaryEngine(
    private val context: Context,
    private val repository: ShotRepository? = null
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var isTtsReady = false
    private val recentCommentaries = mutableListOf<String>()
    private val maxHistorySize = 8

    private var currentPitch: Float = 1.0f
    private var currentSpeechRate: Float = 1.0f

    private val templateLibrary = mapOf(
        "Cover Drive" to listOf(
            "Exquisite timing! Drives it elegantly through extra cover for a glorious boundary!",
            "Classy cover drive! Weight transferred perfectly onto the front foot, racing across the turf.",
            "Pure elegance through the off-side! A textbook cover drive that oozes class.",
            "Splendid shot! Pierces the gap in the covers with sublime precision."
        ),
        "Straight Drive" to listOf(
            "Straight down the ground! Launched over the bowler's head for a massive maximum!",
            "Magnificent straight drive! Hit right from the screws, rocketing past the non-striker.",
            "Immaculate technique! Straight as an arrow, absolutely authoritative.",
            "Driven with supreme power straight back past the bowler!"
        ),
        "Pull Shot" to listOf(
            "Hooked and pulled away with authority to the square leg fence!",
            "Short ball dispatched! Rolled wrists and pulled with ferocious power through mid-wicket.",
            "Authoritative pull shot! Deposited into the stands with breathtaking bat speed.",
            "Got into position early and pulled it with sheer disdain!"
        ),
        "Cut Shot" to listOf(
            "Cut away late and brilliantly past point for four runs!",
            "Square cut executed with razor-sharp timing, racing to the boundary rope.",
            "Short and wide, carved away through point with elegance.",
            "Superb hand-eye coordination to guide the cut shot past backward point."
        ),
        "Sweep Shot" to listOf(
            "Swept firmly from outside off, beating deep square leg to perfection!",
            "Traditional sweep shot played with poise, rolling nicely behind square.",
            "Down on one knee and swept with exquisite control!",
            "Swept away with supreme confidence against the spin."
        ),
        "Defense" to listOf(
            "Solid forward defense, playing with a straight bat right under the eyes.",
            "Prudent defensive stroke, deadbatting it safely into the pitch.",
            "Respectful defense to a good length delivery, keeping it securely on the ground.",
            "Solid as a rock! Left alone or defended with utmost composure."
        )
    )

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.ENGLISH)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("CommentaryEngine", "TTS Language not supported or missing data")
            } else {
                isTtsReady = true
                tts?.setPitch(currentPitch)
                tts?.setSpeechRate(currentSpeechRate)
            }
        } else {
            Log.e("CommentaryEngine", "TTS Initialization failed")
        }
    }

    fun setPitch(pitch: Float) {
        currentPitch = pitch
        tts?.setPitch(pitch)
    }

    fun setSpeechRate(rate: Float) {
        currentSpeechRate = rate
        tts?.setSpeechRate(rate)
    }

    fun playCustomSound(soundName: String) {
        try {
            when (soundName) {
                "Crowd Cheer" -> {
                    val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
                    toneGen.startTone(ToneGenerator.TONE_DTMF_1, 300)
                }
                "Bat Crack" -> {
                    val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
                    toneGen.startTone(ToneGenerator.TONE_DTMF_5, 150)
                }
                "Airhorn" -> {
                    val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
                    toneGen.startTone(ToneGenerator.TONE_DTMF_9, 400)
                }
                else -> {
                    // None
                }
            }
        } catch (e: Exception) {
            Log.e("CommentaryEngine", "Error playing custom sound", e)
        }
    }

    suspend fun generateCommentary(
        shotType: String,
        runs: Int,
        embedding: FloatArray? = null
    ): String = withContext(Dispatchers.IO) {
        var retrievedContext = ""
        if (embedding != null && repository != null && embedding.isNotEmpty()) {
            val similarShots = repository.findTopKSimilarShots(embedding, k = 2)
            if (similarShots.isNotEmpty()) {
                val bestMatch = similarShots.first()
                if (bestMatch.similarityScore > 0.85f) {
                    retrievedContext = "Reminds us of that brilliant ${bestMatch.shot.shotType} earlier in the session!"
                }
            }
        }

        val templates = templateLibrary[shotType] ?: templateLibrary["Cover Drive"]!!
        var candidate: String
        var attempts = 0
        do {
            candidate = templates[Random.nextInt(templates.size)]
            attempts++
        } while (recentCommentaries.contains(candidate) && attempts < 5)

        val runSuffix = when (runs) {
            4 -> " That's a cracking boundary!"
            6 -> " That's cleared the ropes for six!"
            1 -> " They rotate the strike well with a quick single."
            2 -> " Excellent running between the wickets picks up a brisk couple."
            3 -> " Superb placement ensures three hard-run runs!"
            else -> " Dot ball, well bowled and defended."
        }

        val fullCommentary = if (retrievedContext.isNotEmpty()) {
            "$retrievedContext $candidate$runSuffix"
        } else {
            "$candidate$runSuffix"
        }

        synchronized(recentCommentaries) {
            recentCommentaries.add(candidate)
            if (recentCommentaries.size > maxHistorySize) {
                recentCommentaries.removeAt(0)
            }
        }

        return@withContext fullCommentary
    }

    fun speak(text: String, customSound: String = "None", queueMode: Int = TextToSpeech.QUEUE_FLUSH) {
        if (customSound != "None") {
            playCustomSound(customSound)
        }
        if (isTtsReady) {
            tts?.speak(text, queueMode, null, null)
        } else {
            Log.w("CommentaryEngine", "TTS not ready yet. Skipping speech.")
        }
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isTtsReady = false
    }
}
