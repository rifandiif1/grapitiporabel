package com.rifandi.antigravitypocket.network

import com.rifandi.antigravitypocket.data.ChatMessage
import com.rifandi.antigravitypocket.data.PinnedContextFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class GeminiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun generateReply(
        apiKey: String,
        model: String,
        history: List<ChatMessage>,
        pinnedFiles: List<PinnedContextFile>,
        activeRepo: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (apiKey.isBlank()) {
                error("Gemini API Key belum diisi. Buka tab Settings untuk mengisinya.")
            }

            val systemText = buildString {
                appendLine("You are Antigravity Pocket, an expert AI coding assistant running on Android.")
                appendLine("Answer clearly, concisely, and accurately in the user's language (Indonesian or English).")
                if (!activeRepo.isNullOrBlank()) {
                    appendLine("Active GitHub Repository: $activeRepo")
                }
                if (pinnedFiles.isNotEmpty()) {
                    appendLine("\nAttached Repository Files for Context:")
                    pinnedFiles.forEach { file ->
                        val snippet = if (file.content.length > 12000) {
                            file.content.take(12000) + "\n... [truncated]"
                        } else {
                            file.content
                        }
                        appendLine("--- FILE: ${file.repoFullName}/${file.path} ---")
                        appendLine(snippet)
                        appendLine("--- END FILE ---")
                    }
                }
            }

            val contentsArray = buildJsonArray {
                history.takeLast(20).forEach { msg ->
                    add(buildJsonObject {
                        put("role", if (msg.role == "user") "user" else "model")
                        put("parts", buildJsonArray {
                            add(buildJsonObject {
                                put("text", msg.content)
                            })
                        })
                    })
                }
            }

            val payload = buildJsonObject {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject {
                            put("text", systemText)
                        })
                    })
                })
                put("contents", contentsArray)
            }.toString()

            val cleanModel = model.ifBlank { "gemini-2.5-flash" }.trim()
            val url =
                "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=${apiKey.trim()}"

            val request = Request.Builder()
                .url(url)
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("Gemini API ${resp.code}: $bodyStr")
                }
                val root = json.parseToJsonElement(bodyStr).jsonObject
                val candidates: JsonArray = root["candidates"]?.jsonArray
                    ?: error("Tidak ada respons dari model.")
                val first = candidates.firstOrNull()?.jsonObject
                    ?: error("Respons kosong dari Gemini.")
                val contentObj: JsonObject = first["content"]?.jsonObject
                    ?: error("Konten respons tidak ditemukan.")
                val parts = contentObj["parts"]?.jsonArray
                    ?: error("Parts respons tidak ditemukan.")
                parts.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }.joinToString("\n")
            }
        }
    }
}
