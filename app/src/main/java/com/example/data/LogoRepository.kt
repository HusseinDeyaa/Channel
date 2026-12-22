package com.example.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fetches and caches channel logos from https://iptv-org.github.io/api/logos.json.
 * The main channels.json endpoint in iptv-org intentionally omits logo URLs,
 * so logos must be fetched separately from logos.json and matched by channel id.
 */
class LogoRepository(private val context: Context) {

    @Volatile
    private var logosByChannel: Map<String, String> = emptyMap()

    @Volatile
    private var isLoaded: Boolean = false

    private val cacheFile: File
        get() = File(context.filesDir, CACHE_FILE_NAME)

    fun hasLocalCache(): Boolean = cacheFile.exists() && cacheFile.length() > 100L

    fun getLogoUrl(channelId: String): String? = logosByChannel[channelId]

    fun getAllLogos(): Map<String, String> = logosByChannel

    fun clearCache() {
        logosByChannel = emptyMap()
        isLoaded = false
        runCatching {
            if (cacheFile.exists()) cacheFile.delete()
        }
    }

    suspend fun fetchLogos(forceRefresh: Boolean = false): Map<String, String> =
        withContext(Dispatchers.IO) {
            if (isLoaded && !forceRefresh && logosByChannel.isNotEmpty()) {
                return@withContext logosByChannel
            }

            if (!forceRefresh && hasLocalCache()) {
                try {
                    val cached = FileInputStream(cacheFile).use { parseLogosStream(it) }
                    if (cached.isNotEmpty()) {
                        logosByChannel = cached
                        isLoaded = true
                        return@withContext cached
                    }
                } catch (_: Exception) {
                    runCatching { cacheFile.delete() }
                }
            }

            downloadToCache()
            val parsed = FileInputStream(cacheFile).use { parseLogosStream(it) }
            logosByChannel = parsed
            isLoaded = true
            parsed
        }

    private fun downloadToCache() {
        val tempFile = File(context.filesDir, "$CACHE_FILE_NAME.tmp")
        val conn = (URL(IPTV_ORG_LOGOS_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 45_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", StreamRepository.DEFAULT_USER_AGENT)
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(32_768)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (tempFile.length() < 100L) {
                throw IllegalStateException("Logos response empty")
            }
            if (cacheFile.exists()) cacheFile.delete()
            if (!tempFile.renameTo(cacheFile)) {
                tempFile.copyTo(cacheFile, overwrite = true)
                tempFile.delete()
            }
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            throw e
        } finally {
            conn.disconnect()
        }
    }

    fun parseLogosStream(rawStream: InputStream): Map<String, String> {
        val bestUrl = HashMap<String, String>(24_000)
        val bestScore = HashMap<String, Int>(24_000)

        JsonReader(BufferedReader(InputStreamReader(rawStream, Charsets.UTF_8), 65_536)).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var channelId: String? = null
                var url: String? = null
                var format: String? = null
                var inUse = true
                var isDefaultFeed = true
                var width = 0

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "channel" -> channelId = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                        "url" -> url = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                        "format" -> format = reader.nextNullableString()?.uppercase(Locale.ROOT)
                        "feed" -> isDefaultFeed = reader.nextNullableString().isNullOrBlank()
                        "in_use" -> inUse = if (reader.peek() == JsonToken.BOOLEAN) {
                            reader.nextBoolean()
                        } else {
                            reader.skipValue()
                            true
                        }
                        "width" -> width = if (reader.peek() == JsonToken.NUMBER) {
                            runCatching { reader.nextInt() }.getOrDefault(0)
                        } else {
                            reader.skipValue()
                            0
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                if (channelId == null || url == null) continue
                if (!url.startsWith("http://") && !url.startsWith("https://")) continue

                val score = scoreLogo(inUse, isDefaultFeed, format, width)
                val prev = bestScore[channelId]
                if (prev == null || score > prev) {
                    bestScore[channelId] = score
                    bestUrl[channelId] = url
                }
            }
            reader.endArray()
        }
        return bestUrl
    }

    private fun scoreLogo(inUse: Boolean, isDefaultFeed: Boolean, format: String?, width: Int): Int {
        var score = 0
        if (inUse) score += 100
        if (isDefaultFeed) score += 40
        // Prefer PNG/WebP/JPEG for crisp, ultra-fast decoding; SVG is also supported via coil-svg
        score += when (format) {
            "PNG" -> 30
            "WEBP" -> 28
            "JPG", "JPEG" -> 22
            "SVG" -> 18
            else -> 10
        }
        if (width in 128..1024) score += 8
        return score
    }

    private fun JsonReader.nextNullableString(): String? {
        return when (peek()) {
            JsonToken.NULL -> {
                nextNull()
                null
            }
            JsonToken.STRING -> nextString()
            else -> {
                skipValue()
                null
            }
        }
    }

    companion object {
        const val IPTV_ORG_LOGOS_URL = "https://iptv-org.github.io/api/logos.json"
        const val CACHE_FILE_NAME = "logos_cache.json"
    }
}
