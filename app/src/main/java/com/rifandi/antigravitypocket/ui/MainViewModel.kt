package com.rifandi.antigravitypocket.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rifandi.antigravitypocket.data.AppSettings
import com.rifandi.antigravitypocket.data.ChatDatabase
import com.rifandi.antigravitypocket.data.ChatMessage
import com.rifandi.antigravitypocket.data.ChatSession
import com.rifandi.antigravitypocket.data.GitHubContentItem
import com.rifandi.antigravitypocket.data.GitHubRepo
import com.rifandi.antigravitypocket.data.PinnedContextFile
import com.rifandi.antigravitypocket.data.SettingsStore
import com.rifandi.antigravitypocket.network.GeminiClient
import com.rifandi.antigravitypocket.network.GitHubClient
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val chatDb = ChatDatabase(application)
    private val gitHubClient = GitHubClient()
    private val geminiClient = GeminiClient()

    var settings by mutableStateOf(settingsStore.load())
        private set

    // Chat state
    var sessions by mutableStateOf<List<ChatSession>>(emptyList())
        private set
    var activeSessionId by mutableStateOf<Long?>(null)
        private set
    var messages by mutableStateOf<List<ChatMessage>>(emptyList())
        private set
    var isGenerating by mutableStateOf(false)
        private set
    var chatError by mutableStateOf<String?>(null)
        private set

    // GitHub Projects state
    var repos by mutableStateOf<List<GitHubRepo>>(emptyList())
        private set
    var selectedRepo by mutableStateOf<GitHubRepo?>(null)
        private set
    var currentPath by mutableStateOf("")
        private set
    var contents by mutableStateOf<List<GitHubContentItem>>(emptyList())
        private set
    var openedFilePath by mutableStateOf<String?>(null)
        private set
    var openedFileContent by mutableStateOf("")
        private set
    var openedFileSha by mutableStateOf("")
        private set
    var repoLoading by mutableStateOf(false)
        private set
    var repoMessage by mutableStateOf<String?>(null)
        private set

    var pinnedFiles by mutableStateOf<List<PinnedContextFile>>(emptyList())
        private set

    init {
        refreshSessions()
    }

    fun saveSettings(newSettings: AppSettings) {
        settingsStore.save(newSettings)
        settings = newSettings
    }

    private fun refreshSessions() {
        val loaded = chatDb.getSessions()
        if (loaded.isEmpty()) {
            val created = chatDb.createSession("Obrolan Baru", selectedRepo?.fullName)
            sessions = listOf(created)
            activeSessionId = created.id
            messages = emptyList()
        } else {
            sessions = loaded
            if (activeSessionId == null || loaded.none { it.id == activeSessionId }) {
                activeSessionId = loaded.first().id
            }
            messages = activeSessionId?.let { chatDb.getMessages(it) } ?: emptyList()
        }
    }

    fun createNewSession() {
        val created = chatDb.createSession("Obrolan Baru", selectedRepo?.fullName)
        sessions = chatDb.getSessions()
        activeSessionId = created.id
        messages = emptyList()
        chatError = null
    }

    fun selectSession(sessionId: Long) {
        activeSessionId = sessionId
        messages = chatDb.getMessages(sessionId)
        chatError = null
    }

    fun deleteSession(sessionId: Long) {
        chatDb.deleteSession(sessionId)
        if (activeSessionId == sessionId) {
            activeSessionId = null
        }
        refreshSessions()
    }

    fun sendMessage(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || isGenerating) return
        val sessionId = activeSessionId ?: run {
            val created = chatDb.createSession(trimmed.take(36), selectedRepo?.fullName)
            activeSessionId = created.id
            created.id
        }

        if (messages.isEmpty()) {
            chatDb.updateSessionTitle(sessionId, trimmed.take(40))
        }

        chatDb.addMessage(sessionId, "user", trimmed)
        messages = chatDb.getMessages(sessionId)
        sessions = chatDb.getSessions()
        chatError = null
        isGenerating = true

        viewModelScope.launch {
            val result = geminiClient.generateReply(
                apiKey = settings.geminiApiKey,
                model = settings.geminiModel,
                history = messages,
                pinnedFiles = pinnedFiles,
                activeRepo = selectedRepo?.fullName
            )
            result.onSuccess { reply ->
                chatDb.addMessage(sessionId, "model", reply)
                messages = chatDb.getMessages(sessionId)
                sessions = chatDb.getSessions()
            }.onFailure { err ->
                chatError = err.message ?: "Gagal menghubungi Gemini API."
            }
            isGenerating = false
        }
    }

    fun clearChatError() {
        chatError = null
    }

    fun loadRepos() {
        repoLoading = true
        repoMessage = null
        viewModelScope.launch {
            gitHubClient.listRepos(settings.githubToken, settings.githubUsername)
                .onSuccess { list ->
                    repos = list
                    if (list.isEmpty()) {
                        repoMessage = "Tidak ada repository ditemukan."
                    }
                }
                .onFailure { err ->
                    repoMessage = err.message ?: "Gagal memuat repository."
                }
            repoLoading = false
        }
    }

    fun openRepo(repo: GitHubRepo) {
        selectedRepo = repo
        currentPath = ""
        openedFilePath = null
        loadDirectory(repo, "")
    }

    fun closeRepo() {
        selectedRepo = null
        currentPath = ""
        contents = emptyList()
        openedFilePath = null
        openedFileContent = ""
    }

    fun navigateToPath(path: String) {
        val repo = selectedRepo ?: return
        openedFilePath = null
        loadDirectory(repo, path)
    }

    fun navigateUp() {
        val repo = selectedRepo ?: return
        if (openedFilePath != null) {
            openedFilePath = null
            return
        }
        if (currentPath.isEmpty()) {
            closeRepo()
            return
        }
        val parent = currentPath.substringBeforeLast('/', "")
        loadDirectory(repo, parent)
    }

    private fun loadDirectory(repo: GitHubRepo, path: String) {
        repoLoading = true
        repoMessage = null
        viewModelScope.launch {
            gitHubClient.listContents(settings.githubToken, repo.fullName, path, repo.defaultBranch)
                .onSuccess { items ->
                    currentPath = path
                    contents = items
                }
                .onFailure { err ->
                    repoMessage = err.message ?: "Gagal membuka folder."
                }
            repoLoading = false
        }
    }

    fun openFile(path: String) {
        val repo = selectedRepo ?: return
        repoLoading = true
        repoMessage = null
        viewModelScope.launch {
            gitHubClient.getFileContent(settings.githubToken, repo.fullName, path, repo.defaultBranch)
                .onSuccess { (text, sha) ->
                    openedFilePath = path
                    openedFileContent = text
                    openedFileSha = sha
                }
                .onFailure { err ->
                    repoMessage = err.message ?: "Gagal membaca file."
                }
            repoLoading = false
        }
    }

    fun pinCurrentFile() {
        val repo = selectedRepo ?: return
        val path = openedFilePath ?: return
        val existing = pinnedFiles.filterNot { it.repoFullName == repo.fullName && it.path == path }
        pinnedFiles = existing + PinnedContextFile(repo.fullName, path, openedFileContent)
        repoMessage = "File '$path' ditambahkan ke konteks Chat AI."
    }

    fun unpinFile(file: PinnedContextFile) {
        pinnedFiles = pinnedFiles.filterNot {
            it.repoFullName == file.repoFullName && it.path == file.path
        }
    }

    fun commitFile(newContent: String, commitMessage: String, onDone: () -> Unit) {
        val repo = selectedRepo ?: return
        val path = openedFilePath ?: return
        repoLoading = true
        repoMessage = null
        viewModelScope.launch {
            gitHubClient.commitFile(
                token = settings.githubToken,
                repoFullName = repo.fullName,
                path = path,
                branch = repo.defaultBranch,
                newContent = newContent,
                sha = openedFileSha,
                commitMessage = commitMessage
            ).onSuccess {
                openedFileContent = newContent
                repoMessage = "Berhasil commit '$path' ke branch ${repo.defaultBranch}."
                // Refresh SHA
                gitHubClient.getFileContent(settings.githubToken, repo.fullName, path, repo.defaultBranch)
                    .onSuccess { (_, newSha) -> openedFileSha = newSha }
                onDone()
            }.onFailure { err ->
                repoMessage = err.message ?: "Gagal commit ke GitHub."
            }
            repoLoading = false
        }
    }

    fun clearRepoMessage() {
        repoMessage = null
    }
}
