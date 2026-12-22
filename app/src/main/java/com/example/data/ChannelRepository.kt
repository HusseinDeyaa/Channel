package com.example.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ChannelRepository(private val context: Context) {

    @Volatile
    private var cached: DirectoryData? = null

    suspend fun loadDirectory(): DirectoryData = withContext(Dispatchers.IO) {
        cached?.let { return@withContext it }
        val loaded = parseFromAssets()
        cached = loaded
        loaded
    }

    private fun parseFromAssets(): DirectoryData {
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

        context.assets.open(ASSET_NAME).use { rawStream ->
            JsonReader(BufferedReader(InputStreamReader(rawStream, Charsets.UTF_8), 65_536)).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    val channel = readChannel(reader)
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
                        if (channel.hasNetwork) {
                            withNetworkReg++
                            regByNetwork.getOrPut(channel.network!!) { ArrayList() }.add(channel)
                        }
                        if (CountryLocalization.isArab(channel.country)) {
                            arabList.add(channel)
                        }
                        val cats = channel.categories.ifEmpty { listOf(CategoryLocalization.UNCATEGORIZED_KEY) }
                        for (cat in cats) {
                            regByCategory.getOrPut(cat) { ArrayList() }.add(channel)
                        }
                        regByCountry.getOrPut(channel.country) { ArrayList() }.add(channel)
                    }
                }
                reader.endArray()
            }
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
        const val ASSET_NAME = "channels.json"
        const val ADULT_PIN = "12345"
    }
}
