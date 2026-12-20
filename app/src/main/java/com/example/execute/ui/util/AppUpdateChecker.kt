package com.example.execute.ui.util

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** GitHub Releases updater matching the provided example. */
object AppUpdateChecker {
    private const val API_URL =
        "https://api.github.com/repos/917813zx/KernelSU-UI/releases/latest"

    private const val CONNECT_TIMEOUT_MS = 7_000
    private const val READ_TIMEOUT_MS = 10_000

    data class Result(
        val versionCode: Int,
        val downloadUrl: String,
        val changelog: String,
    )

    fun fetchLatest(): Result? {
        val connection = (URL(API_URL).openConnection() as? HttpURLConnection) ?: return null
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "KernelSU-UI-UpdateChecker")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")

            if (connection.responseCode !in 200..299) return null

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            val releaseBody = json.optString("body").trim()
            val versionCode = parseVersionCode(releaseBody, tagName) ?: return null
            val htmlUrl = json.optString("html_url").trim()
            if (htmlUrl.isBlank()) return null

            Result(
                versionCode = versionCode,
                downloadUrl = htmlUrl,
                changelog = releaseBody.ifBlank { tagName },
            )
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun parseVersionCode(body: String, tagName: String): Int? {
        Regex("""(?im)^\s*version(?:code|_code)\s*[:=]\s*(\d+)\s*$""")
            .find(body)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?.let { return it }

        Regex("""(?i)^v?(\d+)\.(\d+)\.(\d+)-(\d+)(?:-g?[0-9a-f]+)?$""")
            .find(tagName.trim())
            ?.let { match ->
                val major = match.groupValues[1].toIntOrNull() ?: return@let
                val minor = match.groupValues[2].toIntOrNull() ?: return@let
                val patch = match.groupValues[3].toIntOrNull() ?: return@let
                val build = match.groupValues[4].toIntOrNull() ?: return@let
                return major * 10_000 + minor * 1_000 + patch + build
            }

        Regex("""^\s*v?(\d{4,7})\s*$""")
            .find(tagName)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?.let { return it }

        Regex("""(?i)-(\d+)(?:-g?[0-9a-f]+)?$""")
            .find(tagName)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?.let { return it }

        return null
    }
}
