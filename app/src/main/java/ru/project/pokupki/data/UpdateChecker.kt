package ru.project.pokupki.data

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.project.pokupki.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class RemoteUpdate(
    val version: String,
    val date: String,
    val url: String,
)

sealed class UpdateResult {
    data object UpToDate : UpdateResult()
    data class Available(val remote: RemoteUpdate) : UpdateResult()
    data class Failed(val message: String) : UpdateResult()
}

object UpdateChecker {
    private val json = Json { ignoreUnknownKeys = true }

    fun check(): UpdateResult {
        val connection = open(BuildConfig.UPDATE_URL)
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        return try {
            connection.connect()
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return UpdateResult.Failed("Не удалось проверить обновления")
            }
            val release = json.decodeFromString<GithubRelease>(connection.inputStream.bufferedReader().readText())
            val version = release.tagName.removePrefix("v").removePrefix("V")
            if (version.isBlank()) return UpdateResult.Failed("Не удалось проверить обновления")
            if (!isNewer(version, BuildConfig.VERSION_NAME)) return UpdateResult.UpToDate
            val apk = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: return UpdateResult.Failed("В релизе нет файла установки")
            UpdateResult.Available(RemoteUpdate(version, formatDate(release.publishedAt), apk.url))
        } catch (error: IOException) {
            UpdateResult.Failed("Нет соединения")
        } catch (error: IllegalArgumentException) {
            UpdateResult.Failed("Не удалось проверить обновления")
        } finally {
            connection.disconnect()
        }
    }

    fun download(context: Context, url: String): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val dest = File(dir, "korzinka-update.apk")
        val connection = open(url)
        connection.setRequestProperty("Accept", "application/octet-stream")
        try {
            connection.connect()
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("download ${connection.responseCode}")
            }
            connection.inputStream.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
        } finally {
            connection.disconnect()
        }
        if (!dest.exists() || dest.length() == 0L) throw IOException("empty apk")
        return dest
    }

    private fun open(url: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = true
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        connection.setRequestProperty("User-Agent", "Korzinka")
        return connection
    }
}

internal fun isNewer(remote: String, local: String): Boolean {
    val left = remote.split('.').map { it.toIntOrNull() ?: 0 }
    val right = local.split('.').map { it.toIntOrNull() ?: 0 }
    val count = maxOf(left.size, right.size)
    for (index in 0 until count) {
        val difference = left.getOrElse(index) { 0 } - right.getOrElse(index) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

private fun formatDate(publishedAt: String): String {
    val day = publishedAt.take(10).split('-')
    return if (day.size == 3) "${day[2]}.${day[1]}.${day[0]}" else publishedAt
}

@Serializable
private data class GithubRelease(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val assets: List<GithubAsset> = emptyList(),
)

@Serializable
private data class GithubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val url: String = "",
)
