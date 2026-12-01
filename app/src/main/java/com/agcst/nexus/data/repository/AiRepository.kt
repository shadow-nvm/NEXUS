package com.agcst.nexus.data.repository

import android.content.Context
import com.agcst.nexus.BuildConfig
import com.agcst.nexus.core.isOnline
import com.agcst.nexus.data.model.ChatMessage
import com.agcst.nexus.data.model.ChatRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AiReply(
    val text: String,
    val remote: Boolean,
)

class AiRepository(private val context: Context) {

    val isConfigured: Boolean
        get() = BuildConfig.GEMINI_API_KEY.isNotBlank()

    suspend fun reply(prompt: String, history: List<ChatMessage>): AiReply =
        withContext(Dispatchers.IO) {
            val local = LocalGuidance.answer(prompt)
            if (!isConfigured || !context.isOnline()) {
                return@withContext AiReply(local, remote = false)
            }
            val remoteText = runCatching { requestRemote(prompt, history) }.getOrNull()
            if (remoteText.isNullOrBlank()) {
                AiReply(local, remote = false)
            } else {
                AiReply(remoteText.trim(), remote = true)
            }
        }

    private fun requestRemote(prompt: String, history: List<ChatMessage>): String {
        val key = BuildConfig.GEMINI_API_KEY
        val model = BuildConfig.GEMINI_MODEL.ifBlank { "gemini-2.5-flash" }
        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent",
        )
        val body = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(
                        JSONObject().put(
                            "text",
                            SYSTEM_INSTRUCTION,
                        ),
                    ),
                ),
            )
            val contents = JSONArray()
            // Gemini expects a conversation to open with a user turn. Drop the welcome
            // message (and any other leading assistant turns) before sending.
            history.takeLast(8).dropWhile { it.role == ChatRole.ASSISTANT }.forEach { message ->
                if (message.text.isBlank() || message.role == ChatRole.ASSISTANT && message.isError) {
                    return@forEach
                }
                contents.put(
                    JSONObject()
                        .put("role", if (message.role == ChatRole.USER) "user" else "model")
                        .put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", message.text)),
                        ),
                )
            }
            contents.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", prompt))),
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.35)
                    .put("maxOutputTokens", 600)
                    .put("topP", 0.9)
                    .apply {
                        // 2.5+ models support disabling thinking so a phone reply cannot be
                        // starved of output tokens. Older models reject the field entirely.
                        if (model.contains("2.5") || model.contains("gemini-3")) {
                            put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                        }
                    },
            )
        }

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            // Send the key as a header so it never appears in request URLs or logs.
            setRequestProperty("x-goog-api-key", key)
        }
        try {
            connection.outputStream.use { output ->
                output.write(body.toString().toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("Gemini HTTP $code")
            }
            val candidates = JSONObject(response).optJSONArray("candidates") ?: return ""
            val parts = candidates.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: return ""
            val builder = StringBuilder()
            for (index in 0 until parts.length()) {
                builder.append(parts.optJSONObject(index)?.optString("text").orEmpty())
            }
            return builder.toString()
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val SYSTEM_INSTRUCTION = """
            You are NEXUS, a calm emergency-preparedness assistant for people in India.
            Give short, practical, numbered steps (3 to 6). Never diagnose a medical condition.
            For any life-threatening situation, tell the user to call 112 (or 108 for an ambulance)
            immediately. Do not give dosages for medicines. Do not claim to have contacted anyone.
            Keep answers under 200 words, plain text, no markdown tables or code.
        """
    }
}
