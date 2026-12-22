package com.example.ui

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppTab
import com.example.data.SubScreen
import com.example.ui.components.ChannelDetailSheet
import com.example.ui.components.CustomStreamDialog
import com.example.ui.components.PinLockDialog
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.ChannelListScreen
import com.example.ui.screens.CountriesScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NetworksScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MyApplicationTheme

private data class NavTabItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navItems = listOf(
    NavTabItem(AppTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTabItem(AppTab.CATEGORIES, R.string.nav_categories, Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_categories"),
    NavTabItem(AppTab.COUNTRIES, R.string.nav_countries, Icons.Rounded.Public, Icons.Outlined.Public, "nav_countries"),
    NavTabItem(AppTab.SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
    NavTabItem(AppTab.FAVORITES, R.string.nav_favorites, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_favorites"),
)

@Composable
fun ChannelsApp(viewModel: ChannelsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.userNotice) {
        state.userNotice?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearUserNotice()
        }
    }

    val isPlayerOpen = state.backStack.lastOrNull() is SubScreen.Player
    val showSplashOverlay = state.showSplash || state.directoryState !is DirectoryUiState.Ready

    MyApplicationTheme(darkTheme = state.isDarkTheme) {
        Crossfade(
            targetState = showSplashOverlay,
            label = "splash_to_app",
        ) { inSplash ->
            if (inSplash) {
                val errorMsg = (state.directoryState as? DirectoryUiState.Error)?.message
                SplashScreen(
                    statusMessage = state.splashStatusMessage,
                    errorMessage = errorMsg,
                    onRetry = { viewModel.loadDirectory(forceRefresh = true, fromSplash = true) },
                )
            } else {
                val dir = state.directoryState as DirectoryUiState.Ready
                val data = dir.data

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (!useRail && state.backStack.isEmpty()) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp,
                                ) {
                                    navItems.forEach { item ->
                                        val selected = state.activeTab == item.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(item.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = stringResource(item.labelRes),
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(item.labelRes),
                                                    maxLines = 1,
                                                )
                                            },
                                            modifier = Modifier.testTag(item.testTag),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            if (useRail && !isPlayerOpen) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxHeight(),
                                ) {
                                    Spacer(modifier = Modifier.weight(1f))
                                    navItems.forEach { item ->
                                        val selected = state.activeTab == item.tab && state.backStack.isEmpty()
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(item.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = stringResource(item.labelRes),
                                                )
                                            },
                                            label = { Text(stringResource(item.labelRes)) },
                                            modifier = Modifier.testTag(item.testTag),
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 960.dp),
                                ) {
                                    val topSubScreen = state.backStack.lastOrNull()

                                    if (topSubScreen != null) {
                                        when (topSubScreen) {
                                            is SubScreen.ChannelList -> {
                                                ChannelListScreen(
                                                    screen = topSubScreen,
                                                    listState = state.channelListState,
                                                    adultSubCategories = data.adultSubCategories,
                                                    favoriteIds = state.favoriteIds,
                                                    liveChannelIds = state.liveChannelIds,
                                                    logoUrls = state.logoUrls,
                                                    showLogos = state.showChannelLogos,
                                                    onBack = { viewModel.navigateBack() },
                                                    onQueryChange = viewModel::updateListQuery,
                                                    onStatusFilterChange = viewModel::updateListStatusFilter,
                                                    onSortOrderChange = viewModel::updateListSortOrder,
                                                    onAdultSubCategoryChange = viewModel::updateAdultSubCategory,
                                                    onChannelClick = viewModel::selectChannel,
                                                    onPlayChannel = viewModel::playChannel,
                                                    onToggleFavorite = viewModel::toggleFavorite,
                                                    onLockAdultSection = viewModel::lockAdultSection,
                                                )
                                            }

                                            SubScreen.Networks -> {
                                                NetworksScreen(
                                                    networks = data.networks,
                                                    query = state.networkSearchQuery,
                                                    onQueryChange = viewModel::updateNetworkSearchQuery,
                                                    onNetworkClick = viewModel::openNetwork,
                                                    onBack = { viewModel.navigateBack() },
                                                )
                                            }

                                            SubScreen.Settings -> {
                                                SettingsScreen(
                                                    isDarkTheme = state.isDarkTheme,
                                                    isAdultUnlocked = state.isAdultUnlocked,
                                                    adultChannelsCount = data.stats.totalAdultChannels,
                                                    totalChannelsCount = data.stats.totalRegularChannels,
                                                    logosCount = state.logoUrls.size,
                                                    liveChannelsCount = state.liveChannelIds.size,
                                                    showChannelLogos = state.showChannelLogos,
                                                    defaultEngine = state.defaultPlayerEngine,
                                                    vlcHardwareDecoding = state.vlcHardwareDecoding,
                                                    networkCacheLevel = state.networkCacheLevel,
                                                    lastSyncTimeMillis = state.lastSyncTimeMillis,
                                                    isRefreshing = state.isRefreshingAllData,
                                                    onBack = { viewModel.navigateBack() },
                                                    onToggleTheme = viewModel::toggleTheme,
                                                    onToggleAdultEnabled = viewModel::toggleAdultFromSettings,
                                                    onOpenAdultSection = viewModel::requestOpenAdultSection,
                                                    onToggleShowLogos = viewModel::setShowChannelLogos,
                                                    onSelectDefaultEngine = viewModel::setDefaultPlayerEngine,
                                                    onToggleVlcHwDecoding = viewModel::setVlcHardwareDecoding,
                                                    onSelectCacheLevel = viewModel::setNetworkCacheLevel,
                                                    onRefreshAllData = viewModel::refreshAllFromApi,
                                                    onClearCache = viewModel::clearAllCache,
                                                    onOpenCustomStreamDialog = viewModel::openCustomStreamDialog,
                                                )
                                            }

                                            is SubScreen.Player -> {
                                                PlayerScreen(
                                                    session = topSubScreen.session,
                                                    relatedChannels = viewModel.getRelatedChannels(topSubScreen.session.channel),
                                                    favoriteIds = state.favoriteIds,
                                                    liveChannelIds = state.liveChannelIds,
                                                    logoUrls = state.logoUrls,
                                                    showLogos = state.showChannelLogos,
                                                    defaultEngine = state.defaultPlayerEngine,
                                                    vlcHardwareDecoding = state.vlcHardwareDecoding,
                                                    networkCachingMs = state.networkCacheLevel.cachingMs,
                                                    onBack = { viewModel.navigateBack() },
                                                    onSelectStreamIndex = viewModel::selectPlayerStreamIndex,
                                                    onOpenCustomStreamDialog = viewModel::openCustomStreamDialog,
                                                    onToggleFavorite = viewModel::toggleFavorite,
                                                    onPlayRelatedChannel = viewModel::playChannel,
                                                )
                                            }
                                        }
                                    } else {
                                        Crossfade(
                                            targetState = state.activeTab,
                                            label = "tab_crossfade",
                                        ) { tab ->
                                            when (tab) {
                                                AppTab.HOME -> HomeScreen(
                                                    data = data,
                                                    isDarkTheme = state.isDarkTheme,
                                                    isAdultUnlocked = state.isAdultUnlocked,
                                                    streamsLoadState = state.streamsLoadState,
                                                    onToggleTheme = viewModel::toggleTheme,
                                                    onOpenSettings = viewModel::openSettings,
                                                    onSearchBarClick = { viewModel.selectTab(AppTab.SEARCH) },
                                                    onOpenCustomStreamDialog = viewModel::openCustomStreamDialog,
                                                    onOpenLiveChannels = viewModel::openLiveChannels,
                                                    onOpenAllChannels = viewModel::openAllChannels,
                                                    onOpenArabChannels = viewModel::openArabChannels,
                                                    onOpenCategory = viewModel::openCategory,
                                                    onOpenAllCategories = { viewModel.selectTab(AppTab.CATEGORIES) },
                                                    onOpenCountry = viewModel::openCountry,
                                                    onOpenAllCountries = { viewModel.selectTab(AppTab.COUNTRIES) },
                                                    onOpenNetworks = viewModel::openNetworksDirectory,
                                                    onOpenAdultSection = viewModel::requestOpenAdultSection,
                                                    onLockAdultSection = viewModel::lockAdultSection,
                                                )

                                                AppTab.CATEGORIES -> CategoriesScreen(
                                                    data = data,
                                                    isAdultUnlocked = state.isAdultUnlocked,
                                                    onOpenAllChannels = viewModel::openAllChannels,
                                                    onOpenNetworks = viewModel::openNetworksDirectory,
                                                    onOpenCategory = viewModel::openCategory,
                                                    onOpenAdultSection = viewModel::requestOpenAdultSection,
                                                    onLockAdultSection = viewModel::lockAdultSection,
                                                    onOpenSettings = viewModel::openSettings,
                                                )

                                                AppTab.COUNTRIES -> CountriesScreen(
                                                    countries = data.countries,
                                                    query = state.countrySearchQuery,
                                                    filter = state.countryFilter,
                                                    sortOrder = state.countrySortOrder,
                                                    onQueryChange = viewModel::updateCountrySearchQuery,
                                                    onFilterChange = viewModel::updateCountryFilter,
                                                    onSortOrderChange = viewModel::updateCountrySortOrder,
                                                    onCountryClick = viewModel::openCountry,
                                                )

                                                AppTab.SEARCH -> SearchScreen(
                                                    categories = data.categories,
                                                    searchState = state.searchState,
                                                    isAdultUnlocked = state.isAdultUnlocked,
                                                    favoriteIds = state.favoriteIds,
                                                    liveChannelIds = state.liveChannelIds,
                                                    logoUrls = state.logoUrls,
                                                    showLogos = state.showChannelLogos,
                                                    onQueryChange = viewModel::updateGlobalSearchQuery,
                                                    onCategoryChange = viewModel::updateGlobalSearchCategory,
                                                    onStatusChange = viewModel::updateGlobalSearchStatus,
                                                    onIncludeAdultChange = viewModel::updateGlobalSearchIncludeAdult,
                                                    onChannelClick = viewModel::selectChannel,
                                                    onPlayChannel = viewModel::playChannel,
                                                    onToggleFavorite = viewModel::toggleFavorite,
                                                )

                                                AppTab.FAVORITES -> FavoritesScreen(
                                                    data = data,
                                                    favoriteIds = state.favoriteIds,
                                                    liveChannelIds = state.liveChannelIds,
                                                    logoUrls = state.logoUrls,
                                                    showLogos = state.showChannelLogos,
                                                    isAdultUnlocked = state.isAdultUnlocked,
                                                    onChannelClick = viewModel::selectChannel,
                                                    onPlayChannel = viewModel::playChannel,
                                                    onToggleFavorite = viewModel::toggleFavorite,
                                                    onRequestUnlockAdult = viewModel::requestOpenAdultSection,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Password / PIN Gate Dialog for Adult (+18) Section
                    if (state.showPinDialog) {
                        PinLockDialog(
                            isError = state.pinError,
                            onSubmitPin = viewModel::submitAdultPin,
                            onDismiss = viewModel::dismissPinDialog,
                        )
                    }

                    // Channel Detail Modal Bottom Sheet
                    val selected = state.selectedChannel
                    if (selected != null) {
                        val replacementExists = selected.replacedBy?.let { data.channelsById.containsKey(it) } == true
                        ChannelDetailSheet(
                            channel = selected,
                            isFavorite = selected.id in state.favoriteIds,
                            liveStreamCount = viewModel.getStreamCountForChannel(selected.id),
                            logoUrl = state.logoUrls[selected.id],
                            showLogo = state.showChannelLogos,
                            replacementExists = replacementExists,
                            onDismiss = viewModel::dismissChannelDetail,
                            onPlayClick = { viewModel.playChannel(selected) },
                            onToggleFavorite = { viewModel.toggleFavorite(selected.id) },
                            onCategoryClick = viewModel::openCategoryFromDetail,
                            onCountryClick = viewModel::openCountryFromDetail,
                            onNetworkClick = viewModel::openNetworkFromDetail,
                            onReplacementClick = viewModel::openChannelById,
                        )
                    }

                    // Custom Stream URL / M3U Playlist Dialog
                    if (state.showCustomStreamDialog) {
                        CustomStreamDialog(
                            onSubmitUrl = viewModel::playCustomStreamUrl,
                            onPickLocalUri = viewModel::playLocalUri,
                            onDismiss = viewModel::dismissCustomStreamDialog,
                        )
                    }
                }
            }
        }
    }
}
