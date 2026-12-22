package com.example.data

import android.content.Context
import android.net.Uri
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object M3uParser {

    fun parseText(content: String): List<StreamSource> {
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val result = ArrayList<StreamSource>()

        var pendingTitle: String? = null
        var pendingGroup: String? = null
        var pendingUserAgent: String? = null
        var pendingReferrer: String? = null

        val groupRegex = Regex("""group-title="([^"]*)"""", RegexOption.IGNORE_CASE)
        val uaRegex = Regex("""user-agent="([^"]*)"""", RegexOption.IGNORE_CASE)
        val refRegex = Regex("""referrer="([^"]*)"""", RegexOption.IGNORE_CASE)

        for (line in lines) {
            when {
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    pendingTitle = line.substringAfterLast(',', "").trim().ifEmpty { null }
                    pendingGroup = groupRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                    pendingUserAgent = uaRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                    pendingReferrer = refRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                }

                line.startsWith("#EXTVLCOPT:http-user-agent=", ignoreCase = true) -> {
                    pendingUserAgent = line.substringAfter('=').trim().takeIf { it.isNotBlank() }
                }

                line.startsWith("#EXTVLCOPT:http-referrer=", ignoreCase = true) -> {
                    pendingReferrer = line.substringAfter('=').trim().takeIf { it.isNotBlank() }
                }

                line.startsWith("#EXTVLCOPT:http-referer=", ignoreCase = true) -> {
                    pendingReferrer = line.substringAfter('=').trim().takeIf { it.isNotBlank() }
                }

                line.startsWith("#") -> Unit

                else -> {
                    // Stream URL line
                    val url = line
                    val title = pendingTitle ?: "قناة ${result.size + 1}"
                    result.add(
                        StreamSource(
                            url = url,
                            title = title,
                            group = pendingGroup,
                            userAgent = pendingUserAgent,
                            referrer = pendingReferrer,
                            format = detectStreamFormat(url),
                        )
                    )
                    pendingTitle = null
                    pendingGroup = null
                    pendingUserAgent = null
                    pendingReferrer = null
                }
            }
        }
        return result
    }

    suspend fun loadFromUrl(url: String, userAgent: String? = null, referrer: String? = null): List<StreamSource> =
        withContext(Dispatchers.IO) {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 20_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", userAgent ?: StreamRepository.DEFAULT_USER_AGENT)
                if (!referrer.isNullOrBlank()) {
                    setRequestProperty("Referer", referrer)
                }
            }
            try {
                val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                if (text.contains("#EXTM3U", ignoreCase = true) || text.contains("#EXTINF", ignoreCase = true)) {
                    parseText(text)
                } else {
                    emptyList()
                }
            } finally {
                conn.disconnect()
            }
        }

    suspend fun loadFromContentUri(context: Context, uri: Uri): List<StreamSource> =
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                parseText(text)
            }.orEmpty()
        }
}
