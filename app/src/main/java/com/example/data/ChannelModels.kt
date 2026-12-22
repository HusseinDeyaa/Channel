package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class Channel(
    val id: String,
    val name: String,
    val altNames: List<String>,
    val network: String?,
    val owners: List<String>,
    val country: String,
    val categories: List<String>,
    val isNsfw: Boolean,
    val launched: String?,
    val closed: String?,
    val replacedBy: String?,
    val website: String?,
    val isAdult: Boolean,
    val searchKey: String,
) {
    val isClosed: Boolean get() = !closed.isNullOrBlank()
    val hasWebsite: Boolean get() = !website.isNullOrBlank()
    val hasNetwork: Boolean get() = !network.isNullOrBlank()
}

@Immutable
data class CategorySummary(
    val key: String,
    val arabicName: String,
    val englishName: String,
    val count: Int,
    val isAdultSection: Boolean = false,
)

@Immutable
data class CountrySummary(
    val code: String,
    val arabicName: String,
    val englishName: String,
    val flagEmoji: String,
    val count: Int,
    val isArab: Boolean,
)

@Immutable
data class NetworkSummary(
    val name: String,
    val count: Int,
)

@Immutable
data class DirectoryStats(
    val totalAllChannels: Int,
    val totalRegularChannels: Int,
    val totalAdultChannels: Int,
    val activeRegularCount: Int,
    val closedRegularCount: Int,
    val withWebsiteRegularCount: Int,
    val withNetworkRegularCount: Int,
    val categoriesCount: Int,
    val countriesCount: Int,
    val networksCount: Int,
    val arabChannelsCount: Int,
    val arabCountriesCount: Int,
)

@Immutable
data class DirectoryData(
    val regularChannels: List<Channel>,
    val adultChannels: List<Channel>,
    val arabChannels: List<Channel>,
    val channelsById: Map<String, Channel>,
    val categories: List<CategorySummary>,
    val adultSubCategories: List<CategorySummary>,
    val countries: List<CountrySummary>,
    val countriesByCode: Map<String, CountrySummary>,
    val networks: List<NetworkSummary>,
    val regularByCategory: Map<String, List<Channel>>,
    val adultByCategory: Map<String, List<Channel>>,
    val regularByCountry: Map<String, List<Channel>>,
    val regularByNetwork: Map<String, List<Channel>>,
    val stats: DirectoryStats,
)

enum class ChannelStatusFilter {
    ALL,
    LIVE_AVAILABLE,
    ACTIVE,
    CLOSED,
    WITH_WEBSITE,
    WITH_NETWORK,
}

enum class ChannelSortOrder {
    NAME_ASC,
    NAME_DESC,
    LAUNCHED_DESC,
    COUNTRY_ASC,
}

enum class CountryFilter {
    ALL,
    ARAB,
}

enum class CountrySortOrder {
    COUNT_DESC,
    ALPHA_ASC,
}

enum class AppTab {
    HOME,
    CATEGORIES,
    COUNTRIES,
    SEARCH,
    FAVORITES,
}

sealed interface SubScreen {
    data class ChannelList(
        val title: String,
        val subtitle: String,
        val source: ChannelListSource,
        val flagOrBadge: String? = null,
        val isAdult: Boolean = false,
    ) : SubScreen

    data object Networks : SubScreen

    data object Settings : SubScreen

    data class Player(val session: PlayerSession) : SubScreen
}

enum class DefaultPlayerEngine(val arabicLabel: String, val arabicDescription: String) {
    LIBVLC("LibVLC المدمج (الاحترافي)", "محرك VLC الحقيقي داخل التطبيق — يشغّل HLS/DASH/RTSP/RTMP/TS/MKV/FLV/AC3"),
    EXOPLAYER("ExoPlayer (سريع)", "مشغل Google Media3 الحديث للبث المباشر والويب"),
    EXOPLAYER_VLC_UA("ExoPlayer (هوية VLC)", "يتخطى بعض خوادم IPTV التي تتطلب User-Agent لـ VLC"),
    EXTERNAL_VLC("تطبيق VLC الخارجي", "يفتح القنوات مباشرة في تطبيق VLC المثبت على جهازك"),
    EXTERNAL_MX("تطبيق MX Player", "يفتح القنوات مباشرة في تطبيق MX Player الخارجي"),
}

enum class NetworkCacheLevel(val arabicLabel: String, val cachingMs: Int) {
    FAST("سريع (800ms)", 800),
    BALANCED("متوازن (1500ms)", 1500),
    STRONG("قوي للنت الضعيف (3500ms)", 3500),
}

sealed interface ChannelListSource {
    data object AllRegular : ChannelListSource
    data object Arab : ChannelListSource
    data object Adult : ChannelListSource
    data class Category(val key: String) : ChannelListSource
    data class Country(val code: String) : ChannelListSource
    data class Network(val name: String) : ChannelListSource
}
