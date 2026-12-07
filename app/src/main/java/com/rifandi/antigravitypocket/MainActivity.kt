package com.rifandi.antigravitypocket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rifandi.antigravitypocket.ui.AccentCyan
import com.rifandi.antigravitypocket.ui.AntigravityTheme
import com.rifandi.antigravitypocket.ui.MainViewModel
import com.rifandi.antigravitypocket.ui.ProjectsScreen
import com.rifandi.antigravitypocket.ui.SurfaceDark
import com.rifandi.antigravitypocket.ui.TextSecondary
import com.rifandi.antigravitypocket.ui.WebPortalScreen
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AntigravityTheme {
                val mainViewModel: MainViewModel = viewModel()
                var selectedTab by remember { mutableIntStateOf(0) }

                Scaffold(
                    bottomBar = {
                        NavigationBar(containerColor = SurfaceDark) {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Default.Language, contentDescription = "Antigravity") },
                                label = { Text("Antigravity") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Default.Code, contentDescription = "Proyek") },
                                label = { Text("Proyek") }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            0 -> WebPortalScreen(
                                hasUpdate = mainViewModel.updateInfo?.isNewer == true,
                                onOpenUpdater = { mainViewModel.openUpdaterDialog() }
                            )
                            1 -> ProjectsScreen(mainViewModel)
                        }
                    }

                    if (mainViewModel.showUpdateDialog) {
                        InAppUpdateDialog(mainViewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun InAppUpdateDialog(viewModel: MainViewModel) {
    val info = viewModel.updateInfo
    AlertDialog(
        onDismissRequest = { viewModel.dismissUpdateDialog() },
        title = { Text("Update Aplikasi (Multi-Download)") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Versi saat ini: v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                when {
                    viewModel.isCheckingUpdate -> {
                        Text("Memeriksa rilis terbaru dari GitHub...")
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = AccentCyan)
                    }
                    viewModel.isDownloadingUpdate -> {
                        val dlMb = viewModel.downloadedBytes / (1024f * 1024f)
                        val totMb = viewModel.totalDownloadBytes / (1024f * 1024f)
                        val pct = (viewModel.downloadProgress * 100).toInt()
                        Text(
                            String.format(
                                Locale.US,
                                "Mengunduh cepat (4 koneksi): %d%% (%.1f / %.1f MB)",
                                pct,
                                dlMb,
                                totMb
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { viewModel.downloadProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = AccentCyan
                        )
                    }
                    info != null -> {
                        Text(
                            text = if (info.isNewer) {
                                "Versi baru tersedia: v${info.versionName}"
                            } else {
                                "Aplikasi sudah versi terbaru (v${info.versionName})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = AccentCyan
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = info.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                viewModel.updateError?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            if (!viewModel.isDownloadingUpdate && info != null) {
                Button(onClick = { viewModel.downloadAndInstallUpdate() }) {
                    Text(if (info.isNewer) "Update Sekarang" else "Unduh Ulang")
                }
            }
        },
        dismissButton = {
            if (!viewModel.isDownloadingUpdate) {
                TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                    Text("Tutup")
                }
            }
        }
    )
}
