package com.rifandi.antigravitypocket.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.rifandi.antigravitypocket.data.AppSettings

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    var geminiKey by remember { mutableStateOf(viewModel.settings.geminiApiKey) }
    var githubToken by remember { mutableStateOf(viewModel.settings.githubToken) }
    var githubUsername by remember { mutableStateOf(viewModel.settings.githubUsername) }
    var selectedModel by remember { mutableStateOf(viewModel.settings.geminiModel) }
    var pcBridgeUrl by remember { mutableStateOf(viewModel.settings.pcBridgeUrl) }
    var savedNotice by remember { mutableStateOf(false) }

    val models = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Pengaturan Antigravity Pocket",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "Cara Kerja Saat PC Mati",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AccentCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "• Chat AI & Proyek GitHub berjalan langsung via Cloud API (Gemini API + GitHub API), sehingga tetap 100% aktif saat PC mati.\n" +
                        "• Tab Portal membuka antigravity.google untuk Remote Agents Cloud (atau Remote Control saat PC menyala).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        OutlinedTextField(
            value = geminiKey,
            onValueChange = {
                geminiKey = it
                savedNotice = false
            },
            label = { Text("Gemini API Key (Google AI Studio)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            "Model Gemini",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            models.forEach { model ->
                FilterChip(
                    selected = selectedModel == model,
                    onClick = {
                        selectedModel = model
                        savedNotice = false
                    },
                    label = { Text(model, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        OutlinedTextField(
            value = githubUsername,
            onValueChange = {
                githubUsername = it
                savedNotice = false
            },
            label = { Text("GitHub Username (opsional jika pakai Token)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = githubToken,
            onValueChange = {
                githubToken = it
                savedNotice = false
            },
            label = { Text("GitHub Personal Access Token (untuk repo private & commit)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = pcBridgeUrl,
            onValueChange = {
                pcBridgeUrl = it
                savedNotice = false
            },
            label = { Text("URL Bridge PC (Opsional, saat PC menyala)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                viewModel.saveSettings(
                    AppSettings(
                        geminiApiKey = geminiKey,
                        githubToken = githubToken,
                        githubUsername = githubUsername,
                        geminiModel = selectedModel,
                        pcBridgeUrl = pcBridgeUrl
                    )
                )
                savedNotice = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Simpan Pengaturan")
        }

        if (savedNotice) {
            Text(
                "Pengaturan tersimpan!",
                style = MaterialTheme.typography.bodyMedium,
                color = AccentCyan
            )
        }
    }
}
