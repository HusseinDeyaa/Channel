package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.CategoryLocalization
import com.example.data.Channel
import com.example.data.ChannelListSource
import com.example.data.ChannelRepository
import com.example.data.ChannelSortOrder
import com.example.data.ChannelStatusFilter
import com.example.data.CountryFilter
import com.example.data.CountryLocalization
import com.example.data.CountrySortOrder
import com.example.data.DefaultPlayerEngine
import com.example.data.DirectoryData
import com.example.data.ExternalPlayerLauncher
import com.example.data.ExternalPlayerTarget
import com.example.data.IptvClassifier
import com.example.data.LogoRepository
import com.example.data.M3uParser
import com.example.data.NetworkCacheLevel
import com.example.data.PlayerMode
import com.example.data.PlayerSession
import com.example.data.PreferencesRepository
import com.example.data.StreamFormat
import com.example.data.StreamRepository
import com.example.data.StreamSource
import com.example.data.StreamsLoadState
import com.example.data.SubScreen
import com.example.data.detectStreamFormat
import com.example.data.isLikelyM3uPlaylistUrl
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface DirectoryUiState {
    data object Loading : DirectoryUiState
    data class Ready(val data: DirectoryData) : DirectoryUiState
    data class Error(val message: String) : DirectoryUiState
}

data class ChannelListState(
    val query: String = "",
    val statusFilter: ChannelStatusFilter = ChannelStatusFilter.ALL,
    val sortOrder: ChannelSortOrder = ChannelSortOrder.NAME_ASC,
    val adultSubCategory: String? = null,
    val countryCodeFilter: String? = null,
    val items: List<Channel> = emptyList(),
    val isFiltering: Boolean = false,
)

data class GlobalSearchState(
    val query: String = "",
    val selectedCategory: String? = null,
    val statusFilter: ChannelStatusFilter = ChannelStatusFilter.ALL,
    val includeAdult: Boolean = false,
    val results: List<Channel> = emptyList(),
    val isSearching: Boolean = false,
)

data class ChannelsAppUiState(
    val directoryState: DirectoryUiState = DirectoryUiState.Loading,
    val activeTab: AppTab = AppTab.HOME,
    val backStack: List<SubScreen> = emptyList(),
    val isDarkTheme: Boolean = true,
    val favoriteIds: Set<String> = emptySet(),
    val isAdultUnlocked: Boolean = false,
    val showPinDialog: Boolean = false,
    val pinError: Boolean = false,
    val openAdultAfterUnlock: Boolean = false,
    val selectedChannel: Channel? = null,
    val countrySearchQuery: String = "",
    val countryFilter: CountryFilter = CountryFilter.ALL,
    val countrySortOrder: CountrySortOrder = CountrySortOrder.COUNT_DESC,
    val networkSearchQuery: String = "",
    val channelListState: ChannelListState = ChannelListState(),
    val searchState: GlobalSearchState = GlobalSearchState(),
    val streamsLoadState: StreamsLoadState = StreamsLoadState.Idle,
    val liveChannelIds: Set<String> = emptySet(),
    val logoUrls: Map<String, String> = emptyMap(),
    val showChannelLogos: Boolean = true,
    val defaultPlayerEngine: DefaultPlayerEngine = DefaultPlayerEngine.LIBVLC,
    val vlcHardwareDecoding: Boolean = true,
    val networkCacheLevel: NetworkCacheLevel = NetworkCacheLevel.BALANCED,
    val lastSyncTimeMillis: Long = 0L,
    val showSplash: Boolean = true,
    val splashStatusMessage: String = "جاري الاتصال بخادم iptv-org…",
    val isRefreshingAllData: Boolean = false,
    val showCustomStreamDialog: Boolean = false,
    val userNotice: String? = null,
)

class ChannelsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ChannelRepository(application)
    private val streamRepository = StreamRepository(application)
    private val logoRepository = LogoRepository(application)
    private val preferences = PreferencesRepository(application)

    private val _uiState = MutableStateFlow(ChannelsAppUiState())
    val uiState: StateFlow<ChannelsAppUiState> = _uiState.asStateFlow()

    private var listFilterJob: Job? = null
    private var globalSearchJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.isDarkTheme.collect { isDark ->
                _uiState.update { it.copy(isDarkTheme = isDark) }
            }
        }
        viewModelScope.launch {
            preferences.favoriteIds.collect { ids ->
                _uiState.update { it.copy(favoriteIds = ids) }
            }
        }
        viewModelScope.launch {
            preferences.showChannelLogos.collect { show ->
                _uiState.update { it.copy(showChannelLogos = show) }
            }
        }
        viewModelScope.launch {
            preferences.defaultPlayerEngine.collect { engine ->
                _uiState.update { it.copy(defaultPlayerEngine = engine) }
            }
        }
        viewModelScope.launch {
            preferences.vlcHardwareDecoding.collect { hw ->
                _uiState.update { it.copy(vlcHardwareDecoding = hw) }
            }
        }
        viewModelScope.launch {
            preferences.networkCacheLevel.collect { level ->
                _uiState.update { it.copy(networkCacheLevel = level) }
            }
        }
        viewModelScope.launch {
            preferences.lastSyncTimeMillis.collect { ts ->
                _uiState.update { it.copy(lastSyncTimeMillis = ts) }
            }
        }
        loadDirectory(forceRefresh = false, fromSplash = true)
    }

    fun loadDirectory() = loadDirectory(forceRefresh = false, fromSplash = true)

    fun loadDirectory(forceRefresh: Boolean = false, fromSplash: Boolean = false) {
        viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    directoryState = if (fromSplash || it.directoryState !is DirectoryUiState.Ready) {
                        DirectoryUiState.Loading
                    } else {
                        it.directoryState
                    },
                    splashStatusMessage = "جاري جلب القنوات مباشرة من iptv-org API…",
                )
            }
            try {
                val data = repository.loadDirectory(forceRefresh = forceRefresh) { msg ->
                    _uiState.update { it.copy(splashStatusMessage = msg) }
                }
                val lastMod = repository.getLastUpdatedMillis()
                if (lastMod > 0L) {
                    preferences.setLastSyncTimeMillis(lastMod)
                }
                if (fromSplash) {
                    _uiState.update { it.copy(splashStatusMessage = "تم تحميل ${data.stats.totalRegularChannels} قناة — جاري تجهيز الشعارات والبث…") }
                }

                // Kick off logos & streams fetch in parallel so UI appears fast
                loadLiveStreams(forceRefresh = forceRefresh)
                loadChannelLogos(forceRefresh = forceRefresh)

                if (fromSplash) {
                    val elapsed = System.currentTimeMillis() - startTime
                    val minSplashMs = 1350L
                    if (elapsed < minSplashMs) {
                        delay(minSplashMs - elapsed)
                    }
                }

                _uiState.update { state ->
                    state.copy(
                        directoryState = DirectoryUiState.Ready(data),
                        searchState = state.searchState.copy(results = data.regularChannels.take(150)),
                        showSplash = false,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        directoryState = DirectoryUiState.Error(
                            e.localizedMessage ?: "تعذر جلب القنوات من iptv-org API — تأكد من اتصال الإنترنت"
                        ),
                        splashStatusMessage = "فشل الاتصال بالخادم",
                    )
                }
            }
        }
    }

    fun refreshAllFromApi() {
        if (_uiState.value.isRefreshingAllData) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingAllData = true, userNotice = "جاري تحديث القنوات والشعارات والروابط من iptv-org…") }
            try {
                val data = repository.loadDirectory(forceRefresh = true)
                val (chCount, _) = streamRepository.fetchLiveStreams(forceRefresh = true)
                val logos = logoRepository.fetchLogos(forceRefresh = true)
                preferences.setLastSyncTimeMillis(System.currentTimeMillis())
                _uiState.update { state ->
                    state.copy(
                        directoryState = DirectoryUiState.Ready(data),
                        liveChannelIds = streamRepository.getChannelsWithStreams(),
                        streamsLoadState = StreamsLoadState.Ready(chCount, streamRepository.getChannelsWithStreams().size),
                        logoUrls = logos,
                        isRefreshingAllData = false,
                        userNotice = "تم التحديث: ${data.stats.totalRegularChannels} قناة • ${logos.size} شعار • $chCount بث مباشر",
                    )
                }
                val top = _uiState.value.backStack.lastOrNull()
                if (top is SubScreen.ChannelList) {
                    applyListFilter(top.source, debounce = false)
                }
                runGlobalSearch(debounce = false)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isRefreshingAllData = false,
                        userNotice = "تعذر التحديث: ${e.localizedMessage ?: "خطأ في الشبكة"}",
                    )
                }
            }
        }
    }

    fun clearAllCache() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearCache()
            logoRepository.clearCache()
            streamRepository.clearCache()
            preferences.setLastSyncTimeMillis(0L)
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        logoUrls = emptyMap(),
                        liveChannelIds = emptySet(),
                        streamsLoadState = StreamsLoadState.Idle,
                        userNotice = "تم مسح الذاكرة المؤقتة — اضغط تحديث الكل لإعادة التحميل",
                    )
                }
            }
        }
    }

    fun loadChannelLogos(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            try {
                val map = logoRepository.fetchLogos(forceRefresh)
                _uiState.update { it.copy(logoUrls = map) }
            } catch (_: Exception) {
                // Silent fallback to monogram badges if logos.json is unreachable
            }
        }
    }

    fun loadLiveStreams(forceRefresh: Boolean = false) {
        if (_uiState.value.streamsLoadState is StreamsLoadState.Loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(streamsLoadState = StreamsLoadState.Loading) }
            try {
                val (channelCount, streamCount) = streamRepository.fetchLiveStreams(forceRefresh)
                _uiState.update {
                    it.copy(
                        streamsLoadState = StreamsLoadState.Ready(channelCount, streamCount),
                        liveChannelIds = streamRepository.getChannelsWithStreams(),
                    )
                }
                val top = _uiState.value.backStack.lastOrNull()
                if (top is SubScreen.ChannelList) {
                    applyListFilter(top.source, debounce = false)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        streamsLoadState = StreamsLoadState.Failed(e.localizedMessage ?: "network error")
                    )
                }
            }
        }
    }

    fun getStreamCountForChannel(channelId: String): Int =
        streamRepository.getStreamsForChannel(channelId).size

    fun playChannel(channel: Channel) {
        if (channel.isAdult && !_uiState.value.isAdultUnlocked) {
            requestOpenAdultSection()
            return
        }
        val streams = streamRepository.getStreamsForChannel(channel.id)
        val defaultEngine = _uiState.value.defaultPlayerEngine
        if (streams.isNotEmpty() && (defaultEngine == DefaultPlayerEngine.EXTERNAL_VLC || defaultEngine == DefaultPlayerEngine.EXTERNAL_MX)) {
            val target = if (defaultEngine == DefaultPlayerEngine.EXTERNAL_VLC) {
                ExternalPlayerTarget.VLC
            } else {
                ExternalPlayerTarget.MX_PLAYER
            }
            val launched = ExternalPlayerLauncher.launch(getApplication(), streams.first(), target)
            if (launched) {
                _uiState.update { it.copy(selectedChannel = null) }
                return
            }
        }

        val countryName = CountryLocalization.getArabicName(channel.country)
        val primaryCat = channel.categories.firstOrNull()?.let { CategoryLocalization.getArabicName(it) }
        val subtitle = listOfNotNull(countryName, primaryCat, channel.network).joinToString(" • ")

        val session = PlayerSession(
            title = channel.name,
            subtitle = subtitle,
            channel = channel,
            streams = streams,
            activeStreamIndex = 0,
            webUrl = channel.website,
            initialMode = if (streams.isNotEmpty()) PlayerMode.VIDEO else PlayerMode.WEB,
            isAdult = channel.isAdult,
            isPlaylist = false,
        )
        _uiState.update { state ->
            val withoutPrevPlayer = state.backStack.filterNot { it is SubScreen.Player }
            state.copy(
                selectedChannel = null,
                backStack = withoutPrevPlayer + SubScreen.Player(session),
            )
        }
    }

    fun openCustomStreamDialog() {
        _uiState.update { it.copy(showCustomStreamDialog = true) }
    }

    fun dismissCustomStreamDialog() {
        _uiState.update { it.copy(showCustomStreamDialog = false) }
    }

    fun openLiveChannels() {
        val data = currentData() ?: return
        val liveCount = _uiState.value.liveChannelIds.count { id ->
            val ch = data.channelsById[id]
            ch != null && !ch.isAdult
        }
        val screen = SubScreen.ChannelList(
            title = "قنوات لها بث مباشر",
            subtitle = "$liveCount قناة عامة متاحة في iptv-org",
            source = ChannelListSource.AllRegular,
        )
        _uiState.update {
            it.copy(
                backStack = it.backStack + screen,
                channelListState = ChannelListState(
                    statusFilter = ChannelStatusFilter.LIVE_AVAILABLE,
                    isFiltering = true,
                ),
            )
        }
        applyListFilter(screen.source, debounce = false)
    }

    fun playCustomStreamUrl(
        rawUrl: String,
        title: String,
        userAgent: String?,
        referrer: String?,
    ) {
        _uiState.update { it.copy(showCustomStreamDialog = false) }
        viewModelScope.launch {
            val isM3u = isLikelyM3uPlaylistUrl(rawUrl)
            val isM3u8 = rawUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true)
            if (isM3u || isM3u8) {
                try {
                    val entries = M3uParser.loadFromUrl(rawUrl, userAgent, referrer)
                    if (entries.isNotEmpty()) {
                        val (safeStreams, notice) = mergeImportedPlaylist(entries, title.ifBlank { "قائمة IPTV" })
                        _uiState.update { it.copy(userNotice = notice) }
                        if (safeStreams.isNotEmpty()) {
                            pushPlayerSession(
                                PlayerSession(
                                    title = title.ifBlank { "قائمة تشغيل M3U" },
                                    subtitle = "${safeStreams.size} قناة في القائمة",
                                    streams = safeStreams,
                                    activeStreamIndex = 0,
                                    initialMode = PlayerMode.VIDEO,
                                    isPlaylist = true,
                                )
                            )
                        }
                        return@launch
                    }
                } catch (_: Exception) {
                    if (isM3u) {
                        _uiState.update { it.copy(userNotice = "تعذر قراءة قائمة التشغيل، جاري التشغيل كرابط مباشر") }
                    }
                }
            }

            val format = detectStreamFormat(rawUrl)
            val source = StreamSource(
                url = rawUrl,
                title = title.ifBlank { "بث مباشر مخصص" },
                userAgent = userAgent,
                referrer = referrer,
                format = format,
                isWebPage = format == StreamFormat.WEB,
            )
            val classification = IptvClassifier.classify(source)
            if (classification.isAdult && !_uiState.value.isAdultUnlocked) {
                mergeImportedPlaylist(listOf(source), source.title)
                _uiState.update {
                    it.copy(
                        userNotice = "تم عزل هذا الرابط في قسم قنوات الكبار المحمي (+18)",
                        showPinDialog = true,
                        pinError = false,
                        openAdultAfterUnlock = true,
                    )
                }
                return@launch
            }
            mergeImportedPlaylist(listOf(source), source.title)
            pushPlayerSession(
                PlayerSession(
                    title = source.title,
                    subtitle = "${format.badge} • $rawUrl",
                    streams = listOf(source),
                    activeStreamIndex = 0,
                    webUrl = if (format == StreamFormat.WEB) rawUrl else null,
                    initialMode = if (format == StreamFormat.WEB) PlayerMode.WEB else PlayerMode.VIDEO,
                    isAdult = classification.isAdult,
                )
            )
        }
    }

    fun playLocalUri(uri: Uri) {
        viewModelScope.launch {
            val uriString = uri.toString()
            val lastSeg = uri.lastPathSegment?.lowercase(Locale.ROOT).orEmpty()
            val looksLikePlaylist = lastSeg.endsWith(".m3u") || lastSeg.endsWith(".m3u8")

            if (looksLikePlaylist) {
                try {
                    val entries = M3uParser.loadFromContentUri(getApplication(), uri)
                    if (entries.isNotEmpty()) {
                        val (safeStreams, notice) = mergeImportedPlaylist(entries, uri.lastPathSegment ?: "قائمة M3U")
                        _uiState.update { it.copy(userNotice = notice) }
                        if (safeStreams.isNotEmpty()) {
                            pushPlayerSession(
                                PlayerSession(
                                    title = uri.lastPathSegment ?: "قائمة M3U",
                                    subtitle = "${safeStreams.size} قناة محلية",
                                    streams = safeStreams,
                                    activeStreamIndex = 0,
                                    initialMode = PlayerMode.VIDEO,
                                    isPlaylist = true,
                                )
                            )
                        }
                        return@launch
                    }
                } catch (_: Exception) {
                    // Fallback to direct media playback
                }
            }

            val source = StreamSource(
                url = uriString,
                title = uri.lastPathSegment ?: "ملف وسائط محلي",
                format = detectStreamFormat(lastSeg.ifBlank { uriString }),
            )
            pushPlayerSession(
                PlayerSession(
                    title = source.title,
                    subtitle = "ملف محلي • ${source.format.badge}",
                    streams = listOf(source),
                    activeStreamIndex = 0,
                    initialMode = PlayerMode.VIDEO,
                )
            )
        }
    }

    /**
     * Merges imported IPTV entries into the exact same DirectoryData sections and categories.
     * Adult channels are strictly isolated in adultChannels/adultByCategory behind the 12345 PIN lock.
     */
    private suspend fun mergeImportedPlaylist(
        entries: List<StreamSource>,
        sourceLabel: String,
    ): Pair<List<StreamSource>, String> = withContext(Dispatchers.Default) {
        val current = currentData()
        val adultUnlocked = _uiState.value.isAdultUnlocked
        if (current == null) {
            val safe = entries.filter { !IptvClassifier.classify(it).isAdult || adultUnlocked }
            return@withContext safe to "تم تحميل ${entries.size} قناة"
        }

        val regularList = current.regularChannels.toMutableList()
        val adultList = current.adultChannels.toMutableList()
        val arabList = current.arabChannels.toMutableList()
        val byId = HashMap(current.channelsById)
        val byLowerName = HashMap<String, Channel>(byId.size)
        for (ch in byId.values) {
            byLowerName.putIfAbsent(ch.name.trim().lowercase(Locale.ROOT), ch)
        }

        val regByCategory = current.regularByCategory.mapValues { it.value.toMutableList() }.toMutableMap()
        val adultByCategory = current.adultByCategory.mapValues { it.value.toMutableList() }.toMutableMap()
        val regByCountry = current.regularByCountry.mapValues { it.value.toMutableList() }.toMutableMap()
        val regByNetwork = current.regularByNetwork.mapValues { it.value.toMutableList() }.toMutableMap()

        val streamsToAdd = HashMap<String, MutableList<StreamSource>>()
        val visibleForPlayer = ArrayList<StreamSource>(entries.size)

        var addedRegular = 0
        var addedAdult = 0
        var linkedExisting = 0
        var hiddenAdultCount = 0

        for ((idx, rawEntry) in entries.withIndex()) {
            val matchById = rawEntry.channelId?.let { id -> byId[id] }
            val matchByName = byLowerName[rawEntry.title.trim().lowercase(Locale.ROOT)]
            val existing = matchById ?: matchByName
            val cls = IptvClassifier.classify(rawEntry, existing)

            if (cls.isAdult) {
                hiddenAdultCount++
            }
            if (!cls.isAdult || adultUnlocked) {
                visibleForPlayer.add(rawEntry)
            }

            if (existing != null) {
                val targetId = existing.id
                val streamCopy = rawEntry.copy(channelId = targetId)
                streamsToAdd.getOrPut(targetId) { ArrayList() }.add(streamCopy)
                linkedExisting++
                // If an existing regular channel was flagged adult by the imported entry's group, leave its metadata intact
                continue
            }

            val syntheticId = buildString {
                append("m3u_")
                append(rawEntry.url.hashCode().toUInt().toString(16))
                append('_')
                append(idx)
            }
            if (byId.containsKey(syntheticId)) continue

            val newChannel = Channel(
                id = syntheticId,
                name = rawEntry.title.ifBlank { "IPTV ${idx + 1}" },
                altNames = emptyList(),
                network = sourceLabel.takeIf { it.isNotBlank() },
                owners = emptyList(),
                country = cls.countryCode,
                categories = listOf(cls.categoryKey),
                isNsfw = cls.isAdult,
                launched = null,
                closed = null,
                replacedBy = null,
                website = null,
                isAdult = cls.isAdult,
                searchKey = "${rawEntry.title.lowercase(Locale.ROOT)}\u0001${rawEntry.group.orEmpty().lowercase(Locale.ROOT)}\u0001${cls.countryCode.lowercase(Locale.ROOT)}",
            )

            byId[syntheticId] = newChannel
            byLowerName.putIfAbsent(newChannel.name.trim().lowercase(Locale.ROOT), newChannel)
            streamsToAdd.getOrPut(syntheticId) { ArrayList() }.add(rawEntry.copy(channelId = syntheticId))

            if (cls.isAdult) {
                adultList.add(newChannel)
                adultByCategory.getOrPut(cls.categoryKey) { ArrayList() }.add(newChannel)
                addedAdult++
            } else {
                regularList.add(newChannel)
                regByCategory.getOrPut(cls.categoryKey) { ArrayList() }.add(newChannel)
                regByCountry.getOrPut(newChannel.country) { ArrayList() }.add(newChannel)
                if (CountryLocalization.isArab(newChannel.country)) {
                    arabList.add(newChannel)
                }
                newChannel.network?.let { net ->
                    regByNetwork.getOrPut(net) { ArrayList() }.add(newChannel)
                }
                addedRegular++
            }
        }

        streamRepository.addImportedStreams(streamsToAdd)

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
                com.example.data.CategorySummary(
                    key = key,
                    arabicName = visual.arabicName,
                    englishName = visual.englishName,
                    count = list.size,
                    isAdultSection = false,
                )
            }
            .sortedWith(
                compareBy<com.example.data.CategorySummary> { it.key == CategoryLocalization.UNCATEGORIZED_KEY }
                    .thenByDescending { it.count },
            )

        val adultSubCategories = adultByCategory.entries
            .map { (key, list) ->
                val visual = CategoryLocalization.getVisual(key)
                com.example.data.CategorySummary(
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
                com.example.data.CountrySummary(
                    code = code,
                    arabicName = CountryLocalization.getArabicName(code),
                    englishName = CountryLocalization.getEnglishName(code),
                    flagEmoji = CountryLocalization.getFlagEmoji(code),
                    count = list.size,
                    isArab = CountryLocalization.isArab(code),
                )
            }
            .sortedByDescending { it.count }

        val networks = regByNetwork.entries
            .map { (name, list) -> com.example.data.NetworkSummary(name = name, count = list.size) }
            .sortedByDescending { it.count }

        val updatedStats = current.stats.copy(
            totalAllChannels = regularList.size + adultList.size,
            totalRegularChannels = regularList.size,
            totalAdultChannels = adultList.size,
            activeRegularCount = regularList.count { !it.isClosed },
            closedRegularCount = regularList.count { it.isClosed },
            categoriesCount = categories.size,
            countriesCount = countries.size,
            networksCount = networks.size,
            arabChannelsCount = arabList.size,
            arabCountriesCount = countries.count { it.isArab },
        )

        val updatedData = DirectoryData(
            regularChannels = regularList,
            adultChannels = adultList,
            arabChannels = arabList,
            channelsById = byId,
            categories = categories,
            adultSubCategories = adultSubCategories,
            countries = countries,
            countriesByCode = countries.associateBy { it.code },
            networks = networks,
            regularByCategory = regByCategory,
            adultByCategory = adultByCategory,
            regularByCountry = regByCountry,
            regularByNetwork = regByNetwork,
            stats = updatedStats,
        )

        val newLiveIds = streamRepository.getChannelsWithStreams()
        _uiState.update { state ->
            state.copy(
                directoryState = DirectoryUiState.Ready(updatedData),
                liveChannelIds = newLiveIds,
            )
        }

        val top = _uiState.value.backStack.lastOrNull()
        if (top is SubScreen.ChannelList) {
            applyListFilter(top.source, debounce = false)
        }
        runGlobalSearch(debounce = false)

        val notice = buildString {
            append("تم استيراد ${entries.size} قناة وتوزيعها على الأقسام")
            if (linkedExisting > 0) append(" ($linkedExisting رُبطت بقنوات موجودة)")
            if (addedRegular > 0) append(" • $addedRegular جديدة")
            if (addedAdult > 0 || hiddenAdultCount > 0) {
                val n = maxOf(addedAdult, hiddenAdultCount)
                append(" • $n معزولة في قسم الكبار المحمي (+18)")
            }
        }
        visibleForPlayer to notice
    }

    private fun pushPlayerSession(session: PlayerSession) {
        _uiState.update { state ->
            val withoutPrevPlayer = state.backStack.filterNot { it is SubScreen.Player }
            state.copy(backStack = withoutPrevPlayer + SubScreen.Player(session))
        }
    }

    fun selectPlayerStreamIndex(index: Int) {
        _uiState.update { state ->
            val updated = state.backStack.map { screen ->
                if (screen is SubScreen.Player) {
                    val safeIndex = index.coerceIn(0, (screen.session.streams.size - 1).coerceAtLeast(0))
                    screen.copy(session = screen.session.copy(activeStreamIndex = safeIndex))
                } else screen
            }
            state.copy(backStack = updated)
        }
    }

    fun clearUserNotice() {
        _uiState.update { it.copy(userNotice = null) }
    }

    fun getRelatedChannels(channel: Channel?): List<Channel> {
        val data = currentData() ?: return emptyList()
        if (channel == null || channel.isAdult) return emptyList()
        val sameCountry = data.regularByCountry[channel.country].orEmpty()
        val liveIds = _uiState.value.liveChannelIds
        return sameCountry
            .asSequence()
            .filter { it.id != channel.id && !it.isClosed }
            .sortedByDescending { if (it.id in liveIds) 1 else 0 }
            .take(15)
            .toList()
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        viewModelScope.launch { preferences.setDarkTheme(next) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                backStack = emptyList(),
            )
        }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value
        if (current.backStack.isEmpty()) return false
        val nextStack = current.backStack.dropLast(1)
        _uiState.update { it.copy(backStack = nextStack) }
        val top = nextStack.lastOrNull()
        if (top is SubScreen.ChannelList) {
            resetAndFilterList(top.source)
        }
        return true
    }

    fun openAllChannels() {
        val data = currentData() ?: return
        pushChannelList(
            SubScreen.ChannelList(
                title = "جميع القنوات",
                subtitle = "${data.stats.totalRegularChannels} قناة عامة من ${data.stats.countriesCount} دولة",
                source = ChannelListSource.AllRegular,
            )
        )
    }

    fun openArabChannels() {
        val data = currentData() ?: return
        pushChannelList(
            SubScreen.ChannelList(
                title = "القنوات العربية",
                subtitle = "${data.stats.arabChannelsCount} قناة من ${data.stats.arabCountriesCount} دولة عربية",
                source = ChannelListSource.Arab,
                flagOrBadge = "🌍",
            )
        )
    }

    fun openCategory(key: String) {
        if (key.equals(CategoryLocalization.ADULT_KEY, ignoreCase = true)) {
            requestOpenAdultSection()
            return
        }
        val data = currentData() ?: return
        val visual = CategoryLocalization.getVisual(key)
        val count = data.regularByCategory[key]?.size ?: 0
        pushChannelList(
            SubScreen.ChannelList(
                title = visual.arabicName,
                subtitle = "$count قناة · ${visual.englishName}",
                source = ChannelListSource.Category(key),
            )
        )
    }

    fun openCountry(code: String) {
        val data = currentData() ?: return
        val summary = data.countriesByCode[code]
        val arabic = summary?.arabicName ?: CountryLocalization.getArabicName(code)
        val english = summary?.englishName ?: CountryLocalization.getEnglishName(code)
        val flag = summary?.flagEmoji ?: CountryLocalization.getFlagEmoji(code)
        val count = summary?.count ?: (data.regularByCountry[code]?.size ?: 0)
        pushChannelList(
            SubScreen.ChannelList(
                title = arabic,
                subtitle = "$count قناة · $english ($code)",
                source = ChannelListSource.Country(code),
                flagOrBadge = flag,
            )
        )
    }

    fun openNetwork(networkName: String) {
        val data = currentData() ?: return
        val count = data.regularByNetwork[networkName]?.size ?: 0
        pushChannelList(
            SubScreen.ChannelList(
                title = networkName,
                subtitle = "$count قناة ضمن الشبكة",
                source = ChannelListSource.Network(networkName),
            )
        )
    }

    fun openNetworksDirectory() {
        _uiState.update { it.copy(backStack = it.backStack + SubScreen.Networks) }
    }

    fun openSettings() {
        _uiState.update { state ->
            if (state.backStack.lastOrNull() is SubScreen.Settings) state
            else state.copy(backStack = state.backStack + SubScreen.Settings)
        }
    }

    fun setShowChannelLogos(show: Boolean) {
        viewModelScope.launch { preferences.setShowChannelLogos(show) }
    }

    fun setDefaultPlayerEngine(engine: DefaultPlayerEngine) {
        viewModelScope.launch { preferences.setDefaultPlayerEngine(engine) }
    }

    fun setVlcHardwareDecoding(enabled: Boolean) {
        viewModelScope.launch { preferences.setVlcHardwareDecoding(enabled) }
    }

    fun setNetworkCacheLevel(level: NetworkCacheLevel) {
        viewModelScope.launch { preferences.setNetworkCacheLevel(level) }
    }

    fun toggleAdultFromSettings(enable: Boolean) {
        if (enable) {
            if (!_uiState.value.isAdultUnlocked) {
                _uiState.update {
                    it.copy(
                        showPinDialog = true,
                        pinError = false,
                        openAdultAfterUnlock = false,
                    )
                }
            }
        } else {
            lockAdultSection()
            _uiState.update { it.copy(userNotice = "تم إخفاء وقفل قسم قنوات الكبار") }
        }
    }

    fun requestOpenAdultSection() {
        val state = _uiState.value
        if (state.isAdultUnlocked) {
            openAdultChannelList()
        } else {
            _uiState.update {
                it.copy(
                    showPinDialog = true,
                    pinError = false,
                    openAdultAfterUnlock = true,
                )
            }
        }
    }

    fun dismissPinDialog() {
        _uiState.update {
            it.copy(
                showPinDialog = false,
                pinError = false,
                openAdultAfterUnlock = false,
            )
        }
    }

    fun submitAdultPin(pin: String) {
        if (pin == ChannelRepository.ADULT_PIN) {
            val shouldOpen = _uiState.value.openAdultAfterUnlock
            _uiState.update {
                it.copy(
                    isAdultUnlocked = true,
                    showPinDialog = false,
                    pinError = false,
                    openAdultAfterUnlock = false,
                )
            }
            if (shouldOpen) {
                openAdultChannelList()
            }
        } else {
            _uiState.update { it.copy(pinError = true) }
        }
    }

    fun lockAdultSection() {
        _uiState.update { state ->
            val cleanedStack = state.backStack.filterNot {
                (it is SubScreen.ChannelList && it.isAdult) || (it is SubScreen.Player && it.session.isAdult)
            }
            val clearedChannel = state.selectedChannel?.takeUnless { it.isAdult }
            state.copy(
                isAdultUnlocked = false,
                backStack = cleanedStack,
                selectedChannel = clearedChannel,
                searchState = state.searchState.copy(includeAdult = false),
            )
        }
        val top = _uiState.value.backStack.lastOrNull()
        if (top is SubScreen.ChannelList) {
            resetAndFilterList(top.source)
        }
        runGlobalSearch(debounce = false)
    }

    private fun openAdultChannelList() {
        val data = currentData() ?: return
        pushChannelList(
            SubScreen.ChannelList(
                title = "قنوات الكبار (+18)",
                subtitle = "${data.stats.totalAdultChannels} قناة محمية برمز المرور",
                source = ChannelListSource.Adult,
                flagOrBadge = "+18",
                isAdult = true,
            )
        )
    }

    private fun pushChannelList(screen: SubScreen.ChannelList) {
        _uiState.update { it.copy(backStack = it.backStack + screen) }
        resetAndFilterList(screen.source)
    }

    private fun resetAndFilterList(source: ChannelListSource) {
        _uiState.update {
            it.copy(
                channelListState = ChannelListState(isFiltering = true)
            )
        }
        applyListFilter(source, debounce = false)
    }

    fun updateListQuery(query: String) {
        val top = _uiState.value.backStack.lastOrNull() as? SubScreen.ChannelList ?: return
        _uiState.update { it.copy(channelListState = it.channelListState.copy(query = query)) }
        applyListFilter(top.source, debounce = true)
    }

    fun updateListStatusFilter(filter: ChannelStatusFilter) {
        val top = _uiState.value.backStack.lastOrNull() as? SubScreen.ChannelList ?: return
        _uiState.update { it.copy(channelListState = it.channelListState.copy(statusFilter = filter)) }
        applyListFilter(top.source, debounce = false)
    }

    fun updateListSortOrder(order: ChannelSortOrder) {
        val top = _uiState.value.backStack.lastOrNull() as? SubScreen.ChannelList ?: return
        _uiState.update { it.copy(channelListState = it.channelListState.copy(sortOrder = order)) }
        applyListFilter(top.source, debounce = false)
    }

    fun updateAdultSubCategory(categoryKey: String?) {
        val top = _uiState.value.backStack.lastOrNull() as? SubScreen.ChannelList ?: return
        _uiState.update { it.copy(channelListState = it.channelListState.copy(adultSubCategory = categoryKey)) }
        applyListFilter(top.source, debounce = false)
    }

    fun updateListCountryFilter(code: String?) {
        val top = _uiState.value.backStack.lastOrNull() as? SubScreen.ChannelList ?: return
        _uiState.update { it.copy(channelListState = it.channelListState.copy(countryCodeFilter = code)) }
        applyListFilter(top.source, debounce = false)
    }

    private fun applyListFilter(source: ChannelListSource, debounce: Boolean) {
        val data = currentData() ?: return
        listFilterJob?.cancel()
        listFilterJob = viewModelScope.launch {
            if (debounce) delay(120)
            val listState = _uiState.value.channelListState
            val baseList = when (source) {
                ChannelListSource.AllRegular -> data.regularChannels
                ChannelListSource.Arab -> data.arabChannels
                ChannelListSource.Adult -> {
                    val sub = listState.adultSubCategory
                    if (sub == null) data.adultChannels else data.adultByCategory[sub].orEmpty()
                }
                is ChannelListSource.Category -> data.regularByCategory[source.key].orEmpty()
                is ChannelListSource.Country -> data.regularByCountry[source.code].orEmpty()
                is ChannelListSource.Network -> data.regularByNetwork[source.name].orEmpty()
            }

            val filtered = withContext(Dispatchers.Default) {
                filterAndSort(
                    channels = baseList,
                    query = listState.query,
                    statusFilter = listState.statusFilter,
                    sortOrder = listState.sortOrder,
                    countryCodeFilter = listState.countryCodeFilter,
                )
            }
            _uiState.update {
                it.copy(
                    channelListState = it.channelListState.copy(
                        items = filtered,
                        isFiltering = false,
                    )
                )
            }
        }
    }

    fun updateGlobalSearchQuery(query: String) {
        _uiState.update { it.copy(searchState = it.searchState.copy(query = query)) }
        runGlobalSearch(debounce = true)
    }

    fun updateGlobalSearchCategory(key: String?) {
        _uiState.update { it.copy(searchState = it.searchState.copy(selectedCategory = key)) }
        runGlobalSearch(debounce = false)
    }

    fun updateGlobalSearchStatus(filter: ChannelStatusFilter) {
        _uiState.update { it.copy(searchState = it.searchState.copy(statusFilter = filter)) }
        runGlobalSearch(debounce = false)
    }

    fun updateGlobalSearchIncludeAdult(include: Boolean) {
        if (include && !_uiState.value.isAdultUnlocked) {
            _uiState.update {
                it.copy(
                    showPinDialog = true,
                    pinError = false,
                    openAdultAfterUnlock = false,
                )
            }
            return
        }
        _uiState.update { it.copy(searchState = it.searchState.copy(includeAdult = include)) }
        runGlobalSearch(debounce = false)
    }

    private fun runGlobalSearch(debounce: Boolean) {
        val data = currentData() ?: return
        globalSearchJob?.cancel()
        globalSearchJob = viewModelScope.launch {
            _uiState.update { it.copy(searchState = it.searchState.copy(isSearching = true)) }
            if (debounce) delay(150)
            val s = _uiState.value.searchState
            val includeAdult = s.includeAdult && _uiState.value.isAdultUnlocked
            val results = withContext(Dispatchers.Default) {
                val base: List<Channel> = when {
                    s.selectedCategory != null -> {
                        val reg = data.regularByCategory[s.selectedCategory].orEmpty()
                        if (includeAdult) {
                            val ad = data.adultByCategory[s.selectedCategory].orEmpty()
                            if (ad.isEmpty()) reg else reg + ad
                        } else {
                            reg
                        }
                    }
                    includeAdult -> data.regularChannels + data.adultChannels
                    else -> data.regularChannels
                }
                filterAndSort(
                    channels = base,
                    query = s.query,
                    statusFilter = s.statusFilter,
                    sortOrder = ChannelSortOrder.NAME_ASC,
                    countryCodeFilter = null,
                )
            }
            _uiState.update {
                it.copy(
                    searchState = it.searchState.copy(
                        results = results,
                        isSearching = false,
                    )
                )
            }
        }
    }

    fun updateCountrySearchQuery(query: String) {
        _uiState.update { it.copy(countrySearchQuery = query) }
    }

    fun updateCountryFilter(filter: CountryFilter) {
        _uiState.update { it.copy(countryFilter = filter) }
    }

    fun updateCountrySortOrder(order: CountrySortOrder) {
        _uiState.update { it.copy(countrySortOrder = order) }
    }

    fun updateNetworkSearchQuery(query: String) {
        _uiState.update { it.copy(networkSearchQuery = query) }
    }

    fun selectChannel(channel: Channel) {
        if (channel.isAdult && !_uiState.value.isAdultUnlocked) {
            requestOpenAdultSection()
            return
        }
        _uiState.update { it.copy(selectedChannel = channel) }
    }

    fun openChannelById(id: String) {
        val data = currentData() ?: return
        val found = data.channelsById[id] ?: return
        selectChannel(found)
    }

    fun dismissChannelDetail() {
        _uiState.update { it.copy(selectedChannel = null) }
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            preferences.toggleFavorite(channelId)
        }
    }

    fun openCategoryFromDetail(key: String) {
        _uiState.update { it.copy(selectedChannel = null) }
        openCategory(key)
    }

    fun openCountryFromDetail(code: String) {
        _uiState.update { it.copy(selectedChannel = null) }
        openCountry(code)
    }

    fun openNetworkFromDetail(name: String) {
        _uiState.update { it.copy(selectedChannel = null) }
        openNetwork(name)
    }

    private fun currentData(): DirectoryData? =
        (_uiState.value.directoryState as? DirectoryUiState.Ready)?.data

    private fun filterAndSort(
        channels: List<Channel>,
        query: String,
        statusFilter: ChannelStatusFilter,
        sortOrder: ChannelSortOrder,
        countryCodeFilter: String?,
    ): List<Channel> {
        val normalizedQuery = query.trim().lowercase(Locale.ROOT)
        val liveIds = _uiState.value.liveChannelIds
        val filtered = ArrayList<Channel>(minOf(channels.size, 1024))
        for (channel in channels) {
            if (countryCodeFilter != null && channel.country != countryCodeFilter) continue
            when (statusFilter) {
                ChannelStatusFilter.ALL -> Unit
                ChannelStatusFilter.LIVE_AVAILABLE -> if (channel.id !in liveIds) continue
                ChannelStatusFilter.ACTIVE -> if (channel.isClosed) continue
                ChannelStatusFilter.CLOSED -> if (!channel.isClosed) continue
                ChannelStatusFilter.WITH_WEBSITE -> if (!channel.hasWebsite) continue
                ChannelStatusFilter.WITH_NETWORK -> if (!channel.hasNetwork) continue
            }
            if (normalizedQuery.isNotEmpty() && !channel.searchKey.contains(normalizedQuery)) {
                continue
            }
            filtered.add(channel)
        }

        when (sortOrder) {
            ChannelSortOrder.NAME_ASC -> Unit // Already sorted ascending by name
            ChannelSortOrder.NAME_DESC -> filtered.reverse()
            ChannelSortOrder.LAUNCHED_DESC -> filtered.sortWith(
                compareByDescending<Channel> { it.launched ?: "" }
                    .thenBy { it.name.lowercase(Locale.ROOT) }
            )
            ChannelSortOrder.COUNTRY_ASC -> filtered.sortWith(
                compareBy<Channel> { it.country }
                    .thenBy { it.name.lowercase(Locale.ROOT) }
            )
        }
        return filtered
    }
}
