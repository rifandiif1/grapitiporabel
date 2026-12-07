package com.rifandi.antigravitypocket.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class AppSettings(
    val geminiApiKey: String = "",
    val githubToken: String = "",
    val githubUsername: String = "",
    val geminiModel: String = "gemini-2.5-flash",
    val pcBridgeUrl: String = ""
)

data class ChatSession(
    val id: Long,
    val title: String,
    val repoFullName: String?,
    val updatedAt: Long
)

data class ChatMessage(
    val id: Long,
    val sessionId: Long,
    val role: String, // "user" or "model"
    val content: String,
    val timestamp: Long
)

data class PinnedContextFile(
    val repoFullName: String,
    val path: String,
    val content: String
)

@Serializable
data class GitHubRepo(
    val id: Long,
    val name: String,
    @SerialName("full_name") val fullName: String,
    val description: String? = null,
    val private: Boolean = false,
    @SerialName("default_branch") val defaultBranch: String = "main",
    val language: String? = null,
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class GitHubContentItem(
    val name: String,
    val path: String,
    val sha: String = "",
    val size: Long = 0,
    val type: String, // "file" or "dir"
    val content: String? = null,
    val encoding: String? = null
)
