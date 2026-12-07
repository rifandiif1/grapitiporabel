package com.rifandi.antigravitypocket.network

import android.util.Base64
import com.rifandi.antigravitypocket.data.GitHubContentItem
import com.rifandi.antigravitypocket.data.GitHubRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class GitHubClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun listRepos(token: String, username: String): Result<List<GitHubRepo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = when {
                    token.isNotBlank() ->
                        "https://api.github.com/user/repos?sort=updated&per_page=50&affiliation=owner,collaborator"
                    username.isNotBlank() ->
                        "https://api.github.com/users/${username.trim()}/repos?sort=updated&per_page=50"
                    else -> error("Masukkan GitHub Token atau Username di Settings terlebih dahulu.")
                }

                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "AntigravityPocket-Android")
                if (token.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer ${token.trim()}")
                }

                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error("GitHub API ${resp.code}: $body")
                    }
                    json.decodeFromString<List<GitHubRepo>>(body)
                }
            }
        }

    suspend fun listContents(
        token: String,
        repoFullName: String,
        path: String,
        branch: String
    ): Result<List<GitHubContentItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = path.trimStart('/')
            val url = if (cleanPath.isEmpty()) {
                "https://api.github.com/repos/$repoFullName/contents?ref=$branch"
            } else {
                "https://api.github.com/repos/$repoFullName/contents/$cleanPath?ref=$branch"
            }
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AntigravityPocket-Android")
            if (token.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${token.trim()}")
            }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("GitHub API ${resp.code}: $body")
                }
                val items = json.decodeFromString<List<GitHubContentItem>>(body)
                items.sortedWith(compareBy({ it.type != "dir" }, { it.name.lowercase() }))
            }
        }
    }

    suspend fun getFileContent(
        token: String,
        repoFullName: String,
        path: String,
        branch: String
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = path.trimStart('/')
            val url = "https://api.github.com/repos/$repoFullName/contents/$cleanPath?ref=$branch"
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AntigravityPocket-Android")
            if (token.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${token.trim()}")
            }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("GitHub API ${resp.code}: $body")
                }
                val item = json.decodeFromString<GitHubContentItem>(body)
                val rawBase64 = item.content?.replace("\n", "").orEmpty()
                val decoded = if (rawBase64.isNotEmpty()) {
                    String(Base64.decode(rawBase64, Base64.DEFAULT), Charsets.UTF_8)
                } else {
                    ""
                }
                decoded to item.sha
            }
        }
    }

    suspend fun commitFile(
        token: String,
        repoFullName: String,
        path: String,
        branch: String,
        newContent: String,
        sha: String,
        commitMessage: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (token.isBlank()) error("GitHub Token (PAT) diperlukan untuk commit file.")
            val cleanPath = path.trimStart('/')
            val encoded = Base64.encodeToString(newContent.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val payload = buildJsonObject {
                put("message", commitMessage.ifBlank { "Update $cleanPath via Antigravity Pocket" })
                put("content", encoded)
                put("branch", branch)
                if (sha.isNotBlank()) put("sha", sha)
            }.toString()

            val request = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/contents/$cleanPath")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AntigravityPocket-Android")
                .header("Authorization", "Bearer ${token.trim()}")
                .put(payload.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("Commit gagal (${resp.code}): $body")
                }
            }
        }
    }
}
