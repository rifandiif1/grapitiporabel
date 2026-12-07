package com.rifandi.antigravitypocket

import com.rifandi.antigravitypocket.data.GitHubRepo
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ModelsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parseGitHubRepoJson() {
        val sample = """
            {
              "id": 123,
              "name": "grapitiporabel",
              "full_name": "rifandiif1/grapitiporabel",
              "private": false,
              "default_branch": "main",
              "language": "Kotlin"
            }
        """.trimIndent()
        val repo = json.decodeFromString<GitHubRepo>(sample)
        assertEquals("rifandiif1/grapitiporabel", repo.fullName)
        assertEquals("main", repo.defaultBranch)
    }
}
