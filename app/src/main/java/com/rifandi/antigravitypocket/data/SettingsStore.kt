package com.rifandi.antigravitypocket.data

import android.content.Context

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("antigravity_pocket_prefs", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        geminiApiKey = prefs.getString(KEY_GEMINI_API_KEY, "") ?: "",
        githubToken = prefs.getString(KEY_GITHUB_TOKEN, "") ?: "",
        githubUsername = prefs.getString(KEY_GITHUB_USERNAME, "") ?: "",
        geminiModel = prefs.getString(KEY_GEMINI_MODEL, "gemini-2.5-flash") ?: "gemini-2.5-flash",
        pcBridgeUrl = prefs.getString(KEY_PC_BRIDGE_URL, "") ?: ""
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_GEMINI_API_KEY, settings.geminiApiKey.trim())
            .putString(KEY_GITHUB_TOKEN, settings.githubToken.trim())
            .putString(KEY_GITHUB_USERNAME, settings.githubUsername.trim())
            .putString(KEY_GEMINI_MODEL, settings.geminiModel.trim())
            .putString(KEY_PC_BRIDGE_URL, settings.pcBridgeUrl.trim())
            .apply()
    }

    companion object {
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GITHUB_TOKEN = "github_token"
        private const val KEY_GITHUB_USERNAME = "github_username"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_PC_BRIDGE_URL = "pc_bridge_url"
    }
}
