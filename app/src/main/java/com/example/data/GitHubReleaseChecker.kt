package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.example.R
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String
)

object GitHubReleaseChecker {

    suspend fun checkForUpdate(
        context: Context,
        currentVersionName: String = BuildConfig.VERSION_NAME,
        lastAcknowledgedTag: String? = null
    ): GitHubReleaseInfo? = withContext(Dispatchers.IO) {
        val repoSlug = context.getString(R.string.github_repo)
        val cleanRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/')
        if (cleanRepo.isBlank() || !cleanRepo.contains("/") || cleanRepo.contains(" ")) {
            return@withContext null
        }

        val endpoint = "https://api.github.com/repos/$cleanRepo/releases/latest"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "TechSoporte-Android")
            }

            if (connection.responseCode !in 200..299) {
                return@withContext null
            }

            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)

            if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
                return@withContext null
            }

            val tagName = json.optString("tag_name", "").trim()
            val htmlUrl = json.optString("html_url", "").trim()
            if (tagName.isEmpty() || !htmlUrl.startsWith("https://")) {
                return@withContext null
            }

            if (!isRemoteVersionNewer(remoteTag = tagName, currentVersion = currentVersionName)) {
                return@withContext null
            }

            if (!lastAcknowledgedTag.isNullOrBlank() &&
                !isRemoteVersionNewer(remoteTag = tagName, currentVersion = lastAcknowledgedTag)
            ) {
                return@withContext null
            }

            val title = json.optString("name", tagName).trim().ifBlank { tagName }
            val notes = json.optString("body", "").trim()
                .ifBlank { "Mejoras de estabilidad, rendimiento y correcciones generales en TechSoporte." }

            GitHubReleaseInfo(
                tagName = tagName,
                title = title,
                releaseNotes = notes,
                htmlUrl = htmlUrl
            )
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun isRemoteVersionNewer(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val currentParts = parseVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false

        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (index in 0 until maxLen) {
            val remoteVal = remoteParts.getOrElse(index) { 0 }
            val currentVal = currentParts.getOrElse(index) { 0 }
            if (remoteVal > currentVal) return true
            if (remoteVal < currentVal) return false
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        val cleaned = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return cleaned.split(".")
            .mapNotNull { part -> part.filter { it.isDigit() }.toIntOrNull() }
    }
}
