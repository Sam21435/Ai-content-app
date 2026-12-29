package com.sami.aicontentstudio.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class GeminiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    /**
     * Uses Gemini's SSE streamGenerateContent endpoint.
     * onText is called as text chunks arrive. A 429/503 is retried once.
     */
    suspend fun streamReply(
        apiKey: String,
        history: List<ChatMessage>,
        answerLanguage: String,
        onText: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val contents = JSONArray()
        history.takeLast(20).forEach { message ->
            if (message.text.isNotBlank()) {
                val role = if (message.role == "assistant") "model" else "user"
                contents.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", message.text)))
                )
            }
        }

        val systemInstruction = if (answerLanguage == "am") {
            "You are SAMI AI CONTENT STUDIO assistant. Reply in clear, natural Amharic unless the user asks for English. Be helpful and concise."
        } else {
            "You are SAMI AI CONTENT STUDIO assistant. Reply in clear English unless the user asks for Amharic. Be helpful and concise."
        }

        val body = JSONObject()
            .put("systemInstruction", JSONObject().put(
                "parts", JSONArray().put(JSONObject().put("text", systemInstruction))
            ))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048))
            .toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:streamGenerateContent?alt=sse"
        var attempt = 0
        while (true) {
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", apiKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            try {
                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errorBody = response.body?.string().orEmpty()
                        if ((response.code == 429 || response.code == 503) && attempt == 0) {
                            attempt++
                            delay(2000)
                            return@use
                        }
                        val message = when (response.code) {
                            400, 401, 403 -> "API key or request problem. Check your Gemini API key and model access."
                            429 -> "Free API limit reached. Please wait and try again later."
                            503 -> "Gemini is temporarily busy. Please try again shortly."
                            else -> "Gemini request failed (${response.code}). ${errorBody.take(240)}"
                        }
                        throw IOException(message)
                    }

                    val source = response.body?.source() ?: throw IOException("Empty response from Gemini.")
                    while (!source.exhausted()) {
                        val line = source.readUtf8Line() ?: continue
                        if (!line.startsWith("data:")) continue
                        val payload = line.removePrefix("data:").trim()
                        if (payload.isEmpty() || payload == "[DONE]") continue
                        try {
                            val json = JSONObject(payload)
                            val parts = json.optJSONArray("candidates")
                                ?.optJSONObject(0)
                                ?.optJSONObject("content")
                                ?.optJSONArray("parts")
                            if (parts != null) {
                                for (i in 0 until parts.length()) {
                                    val piece = parts.optJSONObject(i)?.optString("text").orEmpty()
                                    if (piece.isNotEmpty()) onText(piece)
                                }
                            }
                        } catch (_: Exception) {
                            // Ignore malformed keep-alive or partial SSE records.
                        }
                    }
                }
                return@withContext
            } catch (e: IOException) {
                if (attempt > 0 || (e.message?.contains("Free API limit") == true)) throw e
                // Do not retry ordinary network or authentication failures.
                throw e
            }
            // Retry branch after the response body was closed.
            if (attempt == 1) continue
        }
    }
}
