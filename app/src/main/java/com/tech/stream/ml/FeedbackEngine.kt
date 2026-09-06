package com.tech.stream.ml

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class FeedbackEngine(context: Context) : TextToSpeech.OnInitListener {

    private var textToSpeech: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false
    private var lastSpokenCue: String? = null
    private var lastSpokenAtMs: Long = 0L

    override fun onInit(status: Int) {
        isReady = status == TextToSpeech.SUCCESS
        if (isReady) {
            textToSpeech?.language = Locale.US
        }
    }

    fun buildCue(
        repFeedback: String,
        accuracyResult: AccuracyScorer.ScoreResult
    ): String {
        return when {
            !accuracyResult.meetsTarget -> accuracyResult.cue
            repFeedback.isBlank() -> accuracyResult.cue
            else -> repFeedback
        }
    }

    fun speak(cue: String) {
        if (!isReady || cue.isBlank()) return

        val now = System.currentTimeMillis()
        val normalizedCue = cue.trim()
        val isCelebrationCue = normalizedCue.startsWith("Rep ", ignoreCase = true)
        val minIntervalMs = if (isCelebrationCue) 2500L else 7000L
        val repeatIntervalMs = if (isCelebrationCue) 5000L else 12000L
        val shouldSpeak = when {
            normalizedCue != lastSpokenCue && now - lastSpokenAtMs >= minIntervalMs -> true
            normalizedCue == lastSpokenCue && now - lastSpokenAtMs >= repeatIntervalMs -> true
            else -> false
        }
        if (!shouldSpeak) return
        if (textToSpeech?.isSpeaking == true && !isCelebrationCue) return

        lastSpokenCue = normalizedCue
        lastSpokenAtMs = now
        textToSpeech?.speak(normalizedCue, TextToSpeech.QUEUE_FLUSH, null, "stream-feedback")
    }

    fun stopSpeaking() {
        textToSpeech?.stop()
    }

    fun shutdown() {
        stopSpeaking()
        textToSpeech?.shutdown()
        textToSpeech = null
        isReady = false
    }
}
