package com.example.aiassistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiApi {
    private const val MODEL = "gemini-3.8-flash"
    private val client = OkHttpClient.Builder().readTimeout(60, TimeUnit.SECONDS).build()

    suspend fun chat(apiKey: String, system: String, history: List<Pair<String, String>>, image: String? = null): String =
        withContext(Dispatchers.IO) {
            val contents = JSONArray()
            history.forEach { (r, t) ->
                contents.put(
                    JSONObject()
                        .put("role", if (r == "assistant") "model" else "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", t)))
                )
            }
            if (image != null && contents.length() > 0) {
                contents.getJSONObject(contents.length() - 1).getJSONArray("parts").put(
                    JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg").put("data", image))
                )
            }
            val body = JSONObject()
                .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                .put("contents", contents)
            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent")
                .header("x-goog-api-key", apiKey)
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { res ->
                val txt = res.body?.string().orEmpty()
                if (!res.isSuccessful) error("API error ${res.code}: $txt")
                JSONObject(txt).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
            }
        }
}
