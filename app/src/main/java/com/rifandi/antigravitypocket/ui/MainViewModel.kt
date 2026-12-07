package com.rifandi.antigravitypocket.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rifandi.antigravitypocket.data.GitHubContentItem
import com.rifandi.antigravitypocket.data.GitHubRepo
import com.rifandi.antigravitypocket.network.AppUpdater
import com.rifandi.antigravitypocket.network.GitHubClient
import com.rifandi.antigravitypocket.network.UpdateInfo
import kotlinx.coroutines.launch
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val gitHubClient = GitHubClient()
    private val appUpdater = AppUpdater()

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

    // In-App Updater state
    var updateInfo by mutableStateOf<UpdateInfo?>(null)
        private set
    var showUpdateDialog by mutableStateOf(false)
        private set
    var isCheckingUpdate by mutableStateOf(false)
        private set
    var isDownloadingUpdate by mutableStateOf(false)
        private set
    var downloadProgress by mutableFloatStateOf(0f)
        private set
    var downloadedBytes by mutableLongStateOf(0L)
        private set
    var totalDownloadBytes by mutableLongStateOf(0L)
        private set
    var updateError by mutableStateOf<String?>(null)
        private set

    init {
        loadRepos("rifandiif1")
        checkForUpdates(autoOpenIfNewer = true)
    }

    fun openUpdaterDialog() {
        showUpdateDialog = true
        if (updateInfo == null && !isCheckingUpdate) {
            checkForUpdates(autoOpenIfNewer = false)
        }
    }

    fun dismissUpdateDialog() {
        if (!isDownloadingUpdate) {
            showUpdateDialog = false
        }
    }

    fun checkForUpdates(autoOpenIfNewer: Boolean = false) {
        isCheckingUpdate = true
        updateError = null
        viewModelScope.launch {
            appUpdater.checkLatestRelease()
                .onSuccess { info ->
                    updateInfo = info
                    if (autoOpenIfNewer && info.isNewer) {
                        showUpdateDialog = true
                    }
                }
                .onFailure { err ->
                    if (!autoOpenIfNewer) {
                        updateError = err.message ?: "Gagal memeriksa pembaruan."
                    }
                }
            isCheckingUpdate = false
        }
    }

    fun downloadAndInstallUpdate() {
        val info = updateInfo ?: return
        if (isDownloadingUpdate) return

        isDownloadingUpdate = true
        updateError = null
        downloadProgress = 0f
        downloadedBytes = 0L
        totalDownloadBytes = info.sizeBytes

        val destFile = File(getApplication<Application>().cacheDir, "antigravity-update.apk")

        viewModelScope.launch {
            appUpdater.downloadApkMultiThread(
                url = info.downloadUrl,
                destFile = destFile,
                threads = 4,
                onProgress = { dl, total ->
                    downloadedBytes = dl
                    totalDownloadBytes = total
                    if (total > 0) {
                        downloadProgress = (dl.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    }
                }
            ).onSuccess { apkFile ->
                isDownloadingUpdate = false
                appUpdater.installApk(getApplication(), apkFile)
            }.onFailure { err ->
                isDownloadingUpdate = false
                updateError = err.message ?: "Gagal mengunduh update."
            }
        }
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
