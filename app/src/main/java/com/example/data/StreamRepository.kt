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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StreamRepository(private val context: Context? = null) {

    @Volatile
    private var streamsByChannel: Map<String, List<StreamSource>> = emptyMap()

    @Volatile
    private var isLoaded: Boolean = false

    private val cacheFile: File?
        get() = context?.let { File(it.filesDir, CACHE_FILE_NAME) }

    fun hasLocalCache(): Boolean = cacheFile?.let { it.exists() && it.length() > 100L } == true

    fun getStreamsForChannel(channelId: String): List<StreamSource> =
        streamsByChannel[channelId].orEmpty()

    fun hasStream(channelId: String): Boolean =
        !streamsByChannel[channelId].isNullOrEmpty()

    fun getChannelsWithStreams(): Set<String> = streamsByChannel.keys

    fun clearCache() {
        streamsByChannel = emptyMap()
        isLoaded = false
        runCatching {
            cacheFile?.takeIf { it.exists() }?.delete()
        }
    }

    @Synchronized
    fun addImportedStreams(entries: Map<String, List<StreamSource>>) {
        val merged = HashMap<String, MutableList<StreamSource>>(streamsByChannel.size + entries.size)
        for ((k, v) in streamsByChannel) {
            merged[k] = ArrayList(v)
        }
        for ((channelId, newStreams) in entries) {
            val target = merged.getOrPut(channelId) { ArrayList() }
            for (s in newStreams) {
                if (target.none { it.url == s.url }) {
                    target.add(0, s)
                }
            }
        }
        streamsByChannel = merged
    }

    suspend fun fetchLiveStreams(forceRefresh: Boolean = false): Pair<Int, Int> =
        withContext(Dispatchers.IO) {
            if (isLoaded && !forceRefresh && streamsByChannel.isNotEmpty()) {
                val total = streamsByChannel.values.sumOf { it.size }
                return@withContext streamsByChannel.size to total
            }

            val file = cacheFile
            if (!forceRefresh && file != null && file.exists() && file.length() > 100L) {
                try {
                    val (cachedMap, cachedCount) = FileInputStream(file).use { parseStreamsStream(it) }
                    if (cachedMap.isNotEmpty()) {
                        streamsByChannel = cachedMap
                        isLoaded = true
                        return@withContext cachedMap.size to cachedCount
                    }
                } catch (_: Exception) {
                    runCatching { file.delete() }
                }
            }

            val connection = (URL(IPTV_ORG_STREAMS_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 35_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", DEFAULT_USER_AGENT)
            }

            val result: Pair<Map<String, List<StreamSource>>, Int> = try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code")
                }
                if (file != null) {
                    val tempFile = File(file.parentFile, "$CACHE_FILE_NAME.tmp")
                    try {
                        connection.inputStream.use { input ->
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
                        if (file.exists()) file.delete()
                        if (!tempFile.renameTo(file)) {
                            tempFile.copyTo(file, overwrite = true)
                            tempFile.delete()
                        }
                    } catch (e: Exception) {
                        runCatching { tempFile.delete() }
                        throw e
                    }
                    FileInputStream(file).use { parseStreamsStream(it) }
                } else {
                    connection.inputStream.use { parseStreamsStream(it) }
                }
            } finally {
                connection.disconnect()
            }

            streamsByChannel = result.first
            isLoaded = true
            result.first.size to result.second
        }

    private fun parseStreamsStream(input: InputStream): Pair<Map<String, List<StreamSource>>, Int> {
        val map = HashMap<String, MutableList<StreamSource>>(12_000)
        var totalStreams = 0
        JsonReader(BufferedReader(InputStreamReader(input, Charsets.UTF_8), 65_536)).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                val parsed = readStreamObject(reader)
                if (parsed != null && !parsed.channelId.isNullOrBlank()) {
                    map.getOrPut(parsed.channelId) { ArrayList(2) }.add(parsed)
                    totalStreams++
                }
            }
            reader.endArray()
        }
        // Sort streams per channel so highest quality appears first
        for (list in map.values) {
            list.sortByDescending { qualityRank(it.quality) }
        }
        return map to totalStreams
    }

    private fun readStreamObject(reader: JsonReader): StreamSource? {
        var channelId: String? = null
        var url: String? = null
        var title: String? = null
        var quality: String? = null
        var referrer: String? = null
        var userAgent: String? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "channel" -> channelId = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                "url" -> url = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                "title" -> title = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                "quality" -> quality = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                "referrer", "http_referrer" -> referrer = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                "user_agent" -> userAgent = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val validUrl = url ?: return null
        val displayTitle = title ?: quality ?: detectStreamFormat(validUrl).badge
        return StreamSource(
            url = validUrl,
            title = displayTitle,
            channelId = channelId,
            quality = quality,
            userAgent = userAgent,
            referrer = referrer,
            format = detectStreamFormat(validUrl),
        )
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

    private fun qualityRank(quality: String?): Int {
        if (quality.isNullOrBlank()) return 0
        return quality.filter { it.isDigit() }.toIntOrNull() ?: 0
    }

    companion object {
        const val IPTV_ORG_STREAMS_URL = "https://iptv-org.github.io/api/streams.json"
        const val CACHE_FILE_NAME = "streams_cache.json"
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    }
}
