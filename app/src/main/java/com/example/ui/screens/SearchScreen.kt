package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategorySummary
import com.example.data.Channel
import com.example.data.ChannelStatusFilter
import com.example.ui.GlobalSearchState
import com.example.ui.components.ChannelCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SearchInputField
import com.example.ui.components.formatCount
import com.example.ui.theme.LocalStudioColors

@Composable
fun SearchScreen(
    categories: List<CategorySummary>,
    searchState: GlobalSearchState,
    isAdultUnlocked: Boolean,
    favoriteIds: Set<String>,
    liveChannelIds: Set<String>,
    logoUrls: Map<String, String>,
    showLogos: Boolean,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (String?) -> Unit,
    onStatusChange: (ChannelStatusFilter) -> Unit,
    onIncludeAdultChange: (Boolean) -> Unit,
    onChannelClick: (Channel) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val studio = LocalStudioColors.current

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.nav_search),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${formatCount(searchState.results.size)} نتيجة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (isAdultUnlocked) {
                    FilterChip(
                        selected = searchState.includeAdult,
                        onClick = { onIncludeAdultChange(!searchState.includeAdult) },
                        label = { Text(stringResource(R.string.filter_include_adult)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = studio.adultContainer,
                            selectedLabelColor = studio.adult,
                            selectedLeadingIconColor = studio.adult,
                        ),
                        modifier = Modifier.testTag("search_include_adult_chip"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            SearchInputField(
                query = searchState.query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(R.string.search_placeholder),
                testTag = "global_search_input",
            )
        }

        // Category chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = searchState.selectedCategory == null,
                    onClick = { onCategoryChange(null) },
                    label = { Text(stringResource(R.string.filter_all)) },
                )
            }
            items(categories, key = { it.key }) { cat ->
                FilterChip(
                    selected = searchState.selectedCategory == cat.key,
                    onClick = {
                        onCategoryChange(if (searchState.selectedCategory == cat.key) null else cat.key)
                    },
                    label = { Text(cat.arabicName) },
                )
            }
        }

        // Status filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val statuses = listOf(
                ChannelStatusFilter.ALL to R.string.filter_all,
                ChannelStatusFilter.LIVE_AVAILABLE to R.string.player_filter_live,
                ChannelStatusFilter.ACTIVE to R.string.filter_active,
                ChannelStatusFilter.CLOSED to R.string.filter_closed,
                ChannelStatusFilter.WITH_WEBSITE to R.string.filter_website,
                ChannelStatusFilter.WITH_NETWORK to R.string.filter_network,
            )
            items(statuses, key = { it.first.name }) { (filter, labelRes) ->
                FilterChip(
                    selected = searchState.statusFilter == filter,
                    onClick = { onStatusChange(filter) },
                    label = { Text(stringResource(labelRes)) },
                )
            }
        }

        if (searchState.isSearching) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
            )
        } else {
            Spacer(modifier = Modifier.height(2.dp))
        }

        if (!searchState.isSearching && searchState.results.isEmpty()) {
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
                    items = searchState.results,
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
