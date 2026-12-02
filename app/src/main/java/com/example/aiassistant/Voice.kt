package com.example.aiassistant

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Gemini TTS, Leda voice. Pehla model fail ho to doosra try hota hai. */
object Voice {
    private val models = listOf("gemini-3.1-flash-tts-preview", "gemini-2.5-flash-preview-tts")
    private val client = OkHttpClient.Builder().readTimeout(60, TimeUnit.SECONDS).build()
    private var track: AudioTrack? = null

    suspend fun speak(apiKey: String, text: String) = withContext(Dispatchers.IO) {
        stop()
        val pcm = models.firstNotNullOfOrNull { m -> runCatching { fetch(apiKey, m, text.take(600)) }.getOrNull() }
            ?: return@withContext
        play(pcm)
        val t = track
        val frames = pcm.size / 2
        while (t != null && track === t && runCatching { t.playbackHeadPosition }.getOrDefault(frames) < frames) delay(100)
        if (track === t) stop()
    }

    private fun fetch(apiKey: String, model: String, text: String): ByteArray {
        val voice = JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", "Leda"))
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", text)))))
            .put("generationConfig", JSONObject()
                .put("responseModalities", JSONArray().put("AUDIO"))
                .put("speechConfig", JSONObject().put("voiceConfig", voice)))
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .header("x-goog-api-key", apiKey)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { res ->
            val txt = res.body?.string().orEmpty()
            if (!res.isSuccessful) error("TTS ${res.code}")
            val data = JSONObject(txt).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                .getJSONObject("inlineData").getString("data")
            return Base64.decode(data, Base64.DEFAULT)
        }
    }

    private fun play(pcm: ByteArray) {
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(24000)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(pcm.size)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(pcm, 0, pcm.size)
        t.play()
        track = t
    }

    fun stop() {
        track?.let { runCatching { it.stop() }; it.release() }
        track = null
    }
}
