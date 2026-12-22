package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategorySummary
import com.example.data.Channel
import com.example.data.ChannelSortOrder
import com.example.data.ChannelStatusFilter
import com.example.data.SubScreen
import com.example.ui.ChannelListState
import com.example.ui.components.ChannelCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SearchInputField
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCount
import com.example.ui.theme.LocalStudioColors

@Composable
fun ChannelListScreen(
    screen: SubScreen.ChannelList,
    listState: ChannelListState,
    adultSubCategories: List<CategorySummary>,
    favoriteIds: Set<String>,
    liveChannelIds: Set<String>,
    logoUrls: Map<String, String>,
    showLogos: Boolean,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (ChannelStatusFilter) -> Unit,
    onSortOrderChange: (ChannelSortOrder) -> Unit,
    onAdultSubCategoryChange: (String?) -> Unit,
    onChannelClick: (Channel) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onLockAdultSection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val studio = LocalStudioColors.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Bar
        Surface(
            color = if (screen.isAdult) studio.adultContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.background,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("channel_list_back_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }

                if (!screen.flagOrBadge.isNullOrBlank()) {
                    if (screen.isAdult) {
                        StatusPill(
                            text = screen.flagOrBadge,
                            color = studio.adult,
                            container = studio.adultContainer,
                        )
                    } else {
                        Text(
                            text = screen.flagOrBadge,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = screen.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${formatCount(listState.items.size)} نتيجة • ${screen.subtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (screen.isAdult) {
                    IconButton(
                        onClick = onLockAdultSection,
                        modifier = Modifier.testTag("adult_lock_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.section_adult_lock),
                            tint = studio.adult,
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier.testTag("sort_menu_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = stringResource(R.string.cd_filter),
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_name_asc)) },
                            onClick = {
                                onSortOrderChange(ChannelSortOrder.NAME_ASC)
                                sortMenuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_name_desc)) },
                            onClick = {
                                onSortOrderChange(ChannelSortOrder.NAME_DESC)
                                sortMenuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_launched_desc)) },
                            onClick = {
                                onSortOrderChange(ChannelSortOrder.LAUNCHED_DESC)
                                sortMenuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_country)) },
                            onClick = {
                                onSortOrderChange(ChannelSortOrder.COUNTRY_ASC)
                                sortMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }

        // In-section search bar
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            SearchInputField(
                query = listState.query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(R.string.search_in_section),
                testTag = "section_search_input",
            )
        }

        // Adult sub-category filter chips when inside +18
        if (screen.isAdult && adultSubCategories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = listState.adultSubCategory == null,
                        onClick = { onAdultSubCategoryChange(null) },
                        label = { Text(stringResource(R.string.filter_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = studio.adultContainer,
                            selectedLabelColor = studio.adult,
                        ),
                    )
                }
                items(adultSubCategories, key = { it.key }) { sub ->
                    FilterChip(
                        selected = listState.adultSubCategory == sub.key,
                        onClick = { onAdultSubCategoryChange(sub.key) },
                        label = { Text("${sub.arabicName} (${sub.count})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = studio.adultContainer,
                            selectedLabelColor = studio.adult,
                        ),
                    )
                }
            }
        }

        // Status filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val filters = listOf(
                ChannelStatusFilter.ALL to R.string.filter_all,
                ChannelStatusFilter.LIVE_AVAILABLE to R.string.player_filter_live,
                ChannelStatusFilter.ACTIVE to R.string.filter_active,
                ChannelStatusFilter.CLOSED to R.string.filter_closed,
                ChannelStatusFilter.WITH_WEBSITE to R.string.filter_website,
                ChannelStatusFilter.WITH_NETWORK to R.string.filter_network,
            )
            items(filters, key = { it.first.name }) { (filter, labelRes) ->
                FilterChip(
                    selected = listState.statusFilter == filter,
                    onClick = { onStatusFilterChange(filter) },
                    label = { Text(stringResource(labelRes)) },
                )
            }
        }

        if (listState.isFiltering) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = if (screen.isAdult) studio.adult else MaterialTheme.colorScheme.primary,
            )
        } else {
            Spacer(modifier = Modifier.height(2.dp))
        }

        if (!listState.isFiltering && listState.items.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.SearchOff,
                title = stringResource(R.string.empty_search_title),
                subtitle = stringResource(R.string.empty_search_subtitle),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(
                    items = listState.items,
                    key = { it.id },
                ) { channel ->
                    ChannelCard(
                        channel = channel,
                        isFavorite = channel.id in favoriteIds,
                        hasLiveStream = channel.id in liveChannelIds,
                        logoUrl = logoUrls[channel.id],
                        showLogo = showLogos,
                        onClick = { onChannelClick(channel) },
                        onPlayClick = { onPlayChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel.id) },
                    )
                }
            }
        }
    }
}
