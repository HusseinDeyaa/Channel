package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Channel
import com.example.data.DirectoryData
import com.example.ui.components.ChannelCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.formatCount

@Composable
fun FavoritesScreen(
    data: DirectoryData,
    favoriteIds: Set<String>,
    liveChannelIds: Set<String>,
    logoUrls: Map<String, String>,
    showLogos: Boolean,
    onChannelClick: (Channel) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleFavorites = remember(data, favoriteIds) {
        favoriteIds.mapNotNull { data.channelsById[it] }
            .sortedBy { it.name.lowercase() }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.nav_favorites),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${formatCount(visibleFavorites.size)} قناة محفوظة",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (visibleFavorites.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.FavoriteBorder,
                title = stringResource(R.string.empty_favorites_title),
                subtitle = stringResource(R.string.empty_favorites_subtitle),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(visibleFavorites, key = { it.id }) { channel ->
                    ChannelCard(
                        channel = channel,
                        isFavorite = true,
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
