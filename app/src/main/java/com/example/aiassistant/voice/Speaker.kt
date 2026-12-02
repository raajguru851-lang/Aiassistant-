package com.example.aiassistant.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Abhi phone ki apni voice. Phase 2 me ElevenLabs se badlenge. */
class Speaker(ctx: Context) {
    private var ready = false
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale("hi", "IN")
                ready = true
            }
        }
    }

    fun speak(text: String) { if (ready) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ai") }
    fun stop() { if (ready) tts.stop() }
}
