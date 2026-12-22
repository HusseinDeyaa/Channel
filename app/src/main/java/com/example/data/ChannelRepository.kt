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

class ChannelRepository(private val context: Context) {

    @Volatile
    private var cached: DirectoryData? = null

    private val cacheFile: File
        get() = File(context.filesDir, CACHE_FILE_NAME)

    fun hasLocalCache(): Boolean = cacheFile.exists() && cacheFile.length() > 100L

    fun getLastUpdatedMillis(): Long = if (hasLocalCache()) cacheFile.lastModified() else 0L

    fun clearCache() {
        cached = null
        runCatching {
            if (cacheFile.exists()) cacheFile.delete()
        }
    }

    suspend fun loadDirectory(
        forceRefresh: Boolean = false,
        onStatus: ((String) -> Unit)? = null,
    ): DirectoryData = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            cached?.let { return@withContext it }
        }

        if (!forceRefresh && hasLocalCache()) {
            onStatus?.invoke("جاري قراءة القنوات من الذاكرة المحلية…")
            try {
                val fromCache = FileInputStream(cacheFile).use { parseChannelsStream(it) }
                if (fromCache.stats.totalAllChannels > 0) {
                    cached = fromCache
                    return@withContext fromCache
                }
            } catch (_: Exception) {
                // Corrupt cache — proceed to download fresh copy
                runCatching { cacheFile.delete() }
            }
        }

        onStatus?.invoke("جاري تحميل القنوات مباشرة من iptv-org API…")
        downloadToCache()

        onStatus?.invoke("جاري فرز القنوات وتصنيف الأقسام والدول…")
        val loaded = FileInputStream(cacheFile).use { parseChannelsStream(it) }
        cached = loaded
        loaded
    }

    private fun downloadToCache() {
        val tempFile = File(context.filesDir, "$CACHE_FILE_NAME.tmp")
        val conn = (URL(IPTV_ORG_CHANNELS_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 45_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", StreamRepository.DEFAULT_USER_AGENT)
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("تعذر الاتصال بـ iptv-org (HTTP $code)")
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
                throw IllegalStateException("الملف المستلم فارغ أو غير مكتمل")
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

    fun parseChannelsStream(rawStream: InputStream): DirectoryData {
        val regularList = ArrayList<Channel>(32_000)
        val adultList = ArrayList<Channel>(400)
        val arabList = ArrayList<Channel>(1_200)
        val byId = HashMap<String, Channel>(33_000)

        val regByCategory = HashMap<String, MutableList<Channel>>(32)
        val adultByCategory = HashMap<String, MutableList<Channel>>(16)
        val regByCountry = HashMap<String, MutableList<Channel>>(240)
        val regByNetwork = HashMap<String, MutableList<Channel>>(1_024)

        var activeReg = 0
        var closedReg = 0
        var withWebsiteReg = 0
        var withNetworkReg = 0

        JsonReader(BufferedReader(InputStreamReader(rawStream, Charsets.UTF_8), 65_536)).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                val channel = readChannel(reader)
                if (channel.id.isBlank()) continue
                byId[channel.id] = channel

                if (channel.isAdult) {
                    adultList.add(channel)
                    val cats = channel.categories.ifEmpty { listOf(CategoryLocalization.UNCATEGORIZED_KEY) }
                    for (cat in cats) {
                        adultByCategory.getOrPut(cat) { ArrayList() }.add(channel)
                    }
                } else {
                    regularList.add(channel)
                    if (channel.isClosed) closedReg++ else activeReg++
                    if (channel.hasWebsite) withWebsiteReg++
                    channel.network?.takeIf { it.isNotBlank() }?.let { net ->
                        withNetworkReg++
                        regByNetwork.getOrPut(net) { ArrayList() }.add(channel)
                    }
                    if (CountryLocalization.isArab(channel.country)) {
                        arabList.add(channel)
                    }
                    val cats = channel.categories.ifEmpty { listOf(CategoryLocalization.UNCATEGORIZED_KEY) }
                    for (cat in cats) {
                        regByCategory.getOrPut(cat) { ArrayList() }.add(channel)
                    }
                    if (channel.country.isNotBlank()) {
                        regByCountry.getOrPut(channel.country) { ArrayList() }.add(channel)
                    }
                }
            }
            reader.endArray()
        }

        val nameComparator = compareBy<Channel> { it.name.lowercase(Locale.ROOT) }
        regularList.sortWith(nameComparator)
        adultList.sortWith(nameComparator)
        arabList.sortWith(nameComparator)
        regByCategory.values.forEach { it.sortWith(nameComparator) }
        adultByCategory.values.forEach { it.sortWith(nameComparator) }
        regByCountry.values.forEach { it.sortWith(nameComparator) }
        regByNetwork.values.forEach { it.sortWith(nameComparator) }

        val categories = regByCategory.entries
            .map { (key, list) ->
                val visual = CategoryLocalization.getVisual(key)
                CategorySummary(
                    key = key,
                    arabicName = visual.arabicName,
                    englishName = visual.englishName,
                    count = list.size,
                    isAdultSection = false,
                )
            }
            .sortedWith(
                compareBy<CategorySummary> { it.key == CategoryLocalization.UNCATEGORIZED_KEY }
                    .thenByDescending { it.count },
            )

        val adultSubCategories = adultByCategory.entries
            .map { (key, list) ->
                val visual = CategoryLocalization.getVisual(key)
                CategorySummary(
                    key = key,
                    arabicName = visual.arabicName,
                    englishName = visual.englishName,
                    count = list.size,
                    isAdultSection = true,
                )
            }
            .sortedByDescending { it.count }

        val countries = regByCountry.entries
            .map { (code, list) ->
                CountrySummary(
                    code = code,
                    arabicName = CountryLocalization.getArabicName(code),
                    englishName = CountryLocalization.getEnglishName(code),
                    flagEmoji = CountryLocalization.getFlagEmoji(code),
                    count = list.size,
                    isArab = CountryLocalization.isArab(code),
                )
            }
            .sortedByDescending { it.count }

        val countriesByCode = countries.associateBy { it.code }

        val networks = regByNetwork.entries
            .map { (name, list) -> NetworkSummary(name = name, count = list.size) }
            .sortedByDescending { it.count }

        val arabCountriesPresent = countries.count { it.isArab }

        val stats = DirectoryStats(
            totalAllChannels = regularList.size + adultList.size,
            totalRegularChannels = regularList.size,
            totalAdultChannels = adultList.size,
            activeRegularCount = activeReg,
            closedRegularCount = closedReg,
            withWebsiteRegularCount = withWebsiteReg,
            withNetworkRegularCount = withNetworkReg,
            categoriesCount = categories.size,
            countriesCount = countries.size,
            networksCount = networks.size,
            arabChannelsCount = arabList.size,
            arabCountriesCount = arabCountriesPresent,
        )

        return DirectoryData(
            regularChannels = regularList,
            adultChannels = adultList,
            arabChannels = arabList,
            channelsById = byId,
            categories = categories,
            adultSubCategories = adultSubCategories,
            countries = countries,
            countriesByCode = countriesByCode,
            networks = networks,
            regularByCategory = regByCategory,
            adultByCategory = adultByCategory,
            regularByCountry = regByCountry,
            regularByNetwork = regByNetwork,
            stats = stats,
        )
    }

    private fun readChannel(reader: JsonReader): Channel {
        var id = ""
        var name = ""
        val altNames = mutableListOf<String>()
        var network: String? = null
        val owners = mutableListOf<String>()
        var country = ""
        val categories = mutableListOf<String>()
        var isNsfw = false
        var launched: String? = null
        var closed: String? = null
        var replacedBy: String? = null
        var website: String? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextNullableString().orEmpty()
                "name" -> name = reader.nextNullableString().orEmpty()
                "alt_names" -> reader.readStringList(altNames)
                "network" -> network = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                "owners" -> reader.readStringList(owners)
                "country" -> country = reader.nextNullableString().orEmpty().uppercase(Locale.ROOT)
                "categories" -> reader.readStringList(categories)
                "is_nsfw" -> isNsfw = if (reader.peek() == JsonToken.BOOLEAN) {
                    reader.nextBoolean()
                } else {
                    reader.skipValue()
                    false
                }
                "launched" -> launched = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                "closed" -> closed = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                "replaced_by" -> replacedBy = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                "website" -> website = reader.nextNullableString()?.takeIf { it.isNotBlank() }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val isAdult = isNsfw || categories.any { it.equals(CategoryLocalization.ADULT_KEY, ignoreCase = true) }

        val searchKey = buildString(name.length + id.length + 24) {
            append(name.lowercase(Locale.ROOT))
            append('\u0001')
            append(id.lowercase(Locale.ROOT))
            if (altNames.isNotEmpty()) {
                for (alt in altNames) {
                    append('\u0001')
                    append(alt.lowercase(Locale.ROOT))
                }
            }
            if (!network.isNullOrBlank()) {
                append('\u0001')
                append(network.lowercase(Locale.ROOT))
            }
            if (owners.isNotEmpty()) {
                for (owner in owners) {
                    append('\u0001')
                    append(owner.lowercase(Locale.ROOT))
                }
            }
            append('\u0001')
            append(country.lowercase(Locale.ROOT))
            if (!website.isNullOrBlank()) {
                append('\u0001')
                append(website.lowercase(Locale.ROOT))
            }
        }

        return Channel(
            id = id,
            name = name,
            altNames = altNames,
            network = network,
            owners = owners,
            country = country,
            categories = categories,
            isNsfw = isNsfw,
            launched = launched,
            closed = closed,
            replacedBy = replacedBy,
            website = website,
            isAdult = isAdult,
            searchKey = searchKey,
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

    private fun JsonReader.readStringList(target: MutableList<String>) {
        when (peek()) {
            JsonToken.BEGIN_ARRAY -> {
                beginArray()
                while (hasNext()) {
                    val value = nextNullableString()
                    if (!value.isNullOrBlank()) target.add(value)
                }
                endArray()
            }
            else -> skipValue()
        }
    }

    companion object {
        const val IPTV_ORG_CHANNELS_URL = "https://iptv-org.github.io/api/channels.json"
        const val CACHE_FILE_NAME = "channels_cache.json"
        const val ADULT_PIN = "12345"
    }
}
