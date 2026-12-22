package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DirectoryData
import com.example.ui.components.AdultLockedSectionCard
import com.example.ui.components.CategoryGridCard
import com.example.ui.components.formatCount
import androidx.compose.foundation.background

@Composable
fun CategoriesScreen(
    data: DirectoryData,
    isAdultUnlocked: Boolean,
    onOpenAllChannels: () -> Unit,
    onOpenNetworks: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenAdultSection: () -> Unit,
    onLockAdultSection: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = data.stats

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.section_all_categories),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    val subtitle = if (isAdultUnlocked) {
                        "${stats.categoriesCount} قسماً عاماً + قسم الكبار (+18) • ${formatCount(stats.totalAllChannels)} قناة"
                    } else {
                        "${stats.categoriesCount} قسماً • ${formatCount(stats.totalRegularChannels)} قناة"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("categories_settings_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                    )
                }
            }
        }

        // Quick action row: All Channels & Networks Directory
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SpecialDirectoryCard(
                    title = stringResource(R.string.section_all_channels),
                    countLabel = "${formatCount(stats.totalRegularChannels)} قناة",
                    icon = Icons.Rounded.LiveTv,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAllChannels,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_all_channels_card"),
                )
                SpecialDirectoryCard(
                    title = stringResource(R.string.stat_networks),
                    countLabel = "${formatCount(stats.networksCount)} شبكة",
                    icon = Icons.Rounded.Hub,
                    accent = Color(0xFFA855F7),
                    onClick = onOpenNetworks,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_networks_card"),
                )
            }
        }

        // Dedicated Adult Section Card (+18) — only shown when enabled via Settings + PIN
        if (isAdultUnlocked) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                AdultLockedSectionCard(
                    adultCount = stats.totalAdultChannels,
                    isUnlocked = true,
                    onClick = onOpenAdultSection,
                    onLockClick = onLockAdultSection,
                )
            }
        }

        // All 29 regular categories + Uncategorized
        items(data.categories, key = { it.key }) { category ->
            CategoryGridCard(
                category = category,
                onClick = { onOpenCategory(category.key) },
            )
        }
    }
}

@Composable
private fun SpecialDirectoryCard(
    title: String,
    countLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
