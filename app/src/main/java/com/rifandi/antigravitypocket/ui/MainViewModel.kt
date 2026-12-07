package com.rifandi.antigravitypocket.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rifandi.antigravitypocket.data.GitHubContentItem
import com.rifandi.antigravitypocket.data.GitHubRepo
import com.rifandi.antigravitypocket.network.GitHubClient
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val gitHubClient = GitHubClient()

    var githubUsername by mutableStateOf("rifandiif1")
        private set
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
    var repoLoading by mutableStateOf(false)
        private set
    var repoMessage by mutableStateOf<String?>(null)
        private set

    init {
        loadRepos("rifandiif1")
    }

    fun loadRepos(username: String = githubUsername) {
        val clean = username.trim().ifBlank { "rifandiif1" }
        githubUsername = clean
        repoLoading = true
        repoMessage = null
        viewModelScope.launch {
            gitHubClient.listRepos(token = "", username = clean)
                .onSuccess { list ->
                    repos = list
                    if (list.isEmpty()) {
                        repoMessage = "Tidak ada repository publik untuk '$clean'."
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
        if (openedFilePath != null) {
            openedFilePath = null
            return
        }
        val repo = selectedRepo ?: return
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
            gitHubClient.listContents("", repo.fullName, path, repo.defaultBranch)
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
            gitHubClient.getFileContent("", repo.fullName, path, repo.defaultBranch)
                .onSuccess { (text, _) ->
                    openedFilePath = path
                    openedFileContent = text
                }
                .onFailure { err ->
                    repoMessage = err.message ?: "Gagal membaca file."
                }
            repoLoading = false
        }
    }

    fun clearRepoMessage() {
        repoMessage = null
    }
}
