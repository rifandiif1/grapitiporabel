package com.rifandi.antigravitypocket.network

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.rifandi.antigravitypocket.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

@Serializable
data class GitHubReleaseAsset(
    val name: String,
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String
)

@Serializable
data class GitHubReleaseResponse(
    @SerialName("tag_name") val tagName: String,
    val name: String = "",
    val body: String = "",
    val assets: List<GitHubReleaseAsset> = emptyList()
)

data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val downloadUrl: String,
    val sizeBytes: Long,
    val notes: String,
    val isNewer: Boolean
)

class AppUpdater {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestRelease(): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/rifandiif1/grapitiporabel/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AntigravityPocket-Android")
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("Belum ada rilis tersedia (${resp.code}).")
                }
                val release = json.decodeFromString<GitHubReleaseResponse>(body)
                val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                    ?: error("File APK tidak ditemukan di rilis ${release.tagName}.")

                val cleanTag = release.tagName.removePrefix("v")
                val remoteCode = cleanTag.substringAfterLast('.').toIntOrNull() ?: 0
                UpdateInfo(
                    versionName = cleanTag,
                    versionCode = remoteCode,
                    downloadUrl = apkAsset.browserDownloadUrl,
                    sizeBytes = apkAsset.size,
                    notes = release.body.ifBlank { "Pembaruan Antigravity Pocket v$cleanTag" },
                    isNewer = remoteCode > BuildConfig.VERSION_CODE
                )
            }
        }
    }

    suspend fun downloadApkMultiThread(
        url: String,
        destFile: File,
        threads: Int = 4,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (destFile.exists()) destFile.delete()
            destFile.parentFile?.mkdirs()

            // Probe final URL, total size, and range support
            val probeReq = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-0")
                .header("User-Agent", "AntigravityPocket-Android")
                .build()

            var resolvedUrl = url
            var totalBytes = -1L
            var supportsRanges = false

            client.newCall(probeReq).execute().use { resp ->
                resolvedUrl = resp.request.url.toString()
                val contentRange = resp.header("Content-Range")
                if (resp.code == 206 && contentRange != null && contentRange.contains("/")) {
                    totalBytes = contentRange.substringAfterLast("/").toLongOrNull() ?: -1L
                    supportsRanges = totalBytes > 0L
                } else {
                    totalBytes = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                }
            }

            if (supportsRanges && totalBytes > 512_000L) {
                val downloaded = AtomicLong(0L)
                val partSize = totalBytes / threads
                val partFiles = List(threads) { idx ->
                    File(destFile.parentFile, "${destFile.name}.part$idx")
                }

                try {
                    coroutineScope {
                        (0 until threads).map { idx ->
                            async(Dispatchers.IO) {
                                val start = idx * partSize
                                val end = if (idx == threads - 1) totalBytes - 1 else (start + partSize - 1)
                                val partReq = Request.Builder()
                                    .url(resolvedUrl)
                                    .header("Range", "bytes=$start-$end")
                                    .header("User-Agent", "AntigravityPocket-Android")
                                    .build()

                                client.newCall(partReq).execute().use { resp ->
                                    if (!resp.isSuccessful) {
                                        error("Download segmen $idx gagal (${resp.code})")
                                    }
                                    val input = resp.body?.byteStream() ?: error("Stream kosong")
                                    FileOutputStream(partFiles[idx]).use { out ->
                                        val buf = ByteArray(16 * 1024)
                                        var read: Int
                                        while (input.read(buf).also { read = it } != -1) {
                                            out.write(buf, 0, read)
                                            val totalSoFar = downloaded.addAndGet(read.toLong())
                                            onProgress(totalSoFar, totalBytes)
                                        }
                                    }
                                }
                            }
                        }.awaitAll()
                    }

                    // Merge parts sequentially
                    FileOutputStream(destFile).use { out ->
                        partFiles.forEach { part ->
                            part.inputStream().use { inp -> inp.copyTo(out) }
                        }
                    }
                } finally {
                    partFiles.forEach { if (it.exists()) it.delete() }
                }
            } else {
                // Fallback single-stream download
                val req = Request.Builder()
                    .url(resolvedUrl)
                    .header("User-Agent", "AntigravityPocket-Android")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Download gagal (${resp.code})")
                    val len = resp.body?.contentLength() ?: totalBytes
                    val input = resp.body?.byteStream() ?: error("Stream kosong")
                    var soFar = 0L
                    FileOutputStream(destFile).use { out ->
                        val buf = ByteArray(16 * 1024)
                        var read: Int
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                            soFar += read
                            onProgress(soFar, len)
                        }
                    }
                }
            }

            destFile
        }
    }

    fun installApk(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
