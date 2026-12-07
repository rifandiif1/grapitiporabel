package com.rifandi.antigravitypocket.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProjectsScreen(viewModel: MainViewModel) {
    var usernameInput by remember { mutableStateOf(viewModel.githubUsername) }
    val clipboard = LocalClipboardManager.current

    BackHandler(enabled = viewModel.selectedRepo != null) {
        viewModel.navigateUp()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Surface(color = SurfaceDark, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (viewModel.selectedRepo != null) {
                    IconButton(onClick = { viewModel.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = AccentCyan)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = viewModel.selectedRepo?.name ?: "Proyek GitHub (${viewModel.githubUsername})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = viewModel.openedFilePath
                            ?: viewModel.currentPath.ifEmpty { "Langsung pakai • Tanpa setting" },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (viewModel.openedFilePath != null) {
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(viewModel.openedFileContent))
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Salin Kode", tint = AccentCyan)
                    }
                } else {
                    IconButton(onClick = {
                        if (viewModel.selectedRepo == null) {
                            viewModel.loadRepos(usernameInput)
                        } else {
                            viewModel.navigateToPath(viewModel.currentPath)
                        }
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang", tint = AccentCyan)
                    }
                }
            }
        }

        if (viewModel.selectedRepo == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = usernameInput,
                    onValueChange = { usernameInput = it },
                    placeholder = { Text("Username GitHub") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = { viewModel.loadRepos(usernameInput) }) {
                    Icon(Icons.Default.Search, contentDescription = "Cari", tint = AccentCyan)
                }
            }
        }

        viewModel.repoMessage?.let { msg ->
            Surface(
                color = CardDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.clearRepoMessage() }
            ) {
                Text(
                    text = "$msg (Ketuk untuk tutup)",
                    style = MaterialTheme.typography.bodySmall,
                    color = AccentCyan,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (viewModel.repoLoading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AccentCyan)
            }
        }

        HorizontalDivider(color = CardDark)

        when {
            viewModel.openedFilePath != null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .background(SurfaceDark, RoundedCornerShape(10.dp))
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = viewModel.openedFileContent.ifEmpty { "(File kosong)" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                }
            }

            viewModel.selectedRepo != null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(viewModel.contents, key = { it.path }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (item.type == "dir") {
                                        viewModel.navigateToPath(item.path)
                                    } else {
                                        viewModel.openFile(item.path)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (item.type == "dir") Icons.Default.Folder else Icons.Default.Description,
                                    contentDescription = null,
                                    tint = if (item.type == "dir") AccentCyan else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(viewModel.repos, key = { it.id }) { repo ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openRepo(repo) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = repo.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentCyan
                                )
                                if (!repo.description.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = repo.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${repo.language ?: "Code"} • branch: ${repo.defaultBranch}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
