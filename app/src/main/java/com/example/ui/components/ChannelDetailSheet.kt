package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategoryLocalization
import com.example.data.Channel
import com.example.data.CountryLocalization
import com.example.ui.theme.LocalStudioColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChannelDetailSheet(
    channel: Channel,
    isFavorite: Boolean,
    liveStreamCount: Int,
    replacementExists: Boolean,
    onDismiss: () -> Unit,
    onPlayClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onCountryClick: (String) -> Unit,
    onNetworkClick: (String) -> Unit,
    onReplacementClick: (String) -> Unit,
) {
    val context = LocalContext.current
    val studio = LocalStudioColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val flag = CountryLocalization.getFlagEmoji(channel.country)
    val countryArabic = CountryLocalization.getArabicName(channel.country)
    val countryEnglish = CountryLocalization.getEnglishName(channel.country)
    val noneText = stringResource(R.string.none_value)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (channel.isAdult) studio.adultContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = channel.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (channel.isAdult) studio.adult else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            text = stringResource(
                                if (channel.isClosed) R.string.channel_status_closed else R.string.channel_status_active
                            ),
                            color = if (channel.isClosed) studio.closed else studio.active,
                            container = if (channel.isClosed) studio.closedContainer else studio.activeContainer,
                        )
                        if (channel.isAdult) {
                            StatusPill(
                                text = "+18",
                                color = studio.adult,
                                container = studio.adultContainer,
                            )
                        }
                        Text(
                            text = "$flag $countryArabic",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Play Channel CTA inside built-in universal player
            Button(
                onClick = onPlayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("detail_play_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (liveStreamCount > 0) studio.active else MaterialTheme.colorScheme.primary,
                    contentColor = androidx.compose.ui.graphics.Color.White,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (liveStreamCount > 0) {
                        "${stringResource(R.string.player_open_cta)} • $liveStreamCount ${stringResource(R.string.player_live_available)}"
                    } else {
                        stringResource(R.string.player_open_cta)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_favorite_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFavorite) studio.amberContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isFavorite) studio.amber else MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isFavorite) R.string.channel_action_unfavorite else R.string.channel_action_favorite
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = { shareChannel(context, channel, countryArabic) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("detail_share_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.cd_share),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.channel_action_share))
                }
            }

            if (channel.hasWebsite) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { openWebsite(context, channel.website!!) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("detail_visit_website_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.channel_action_visit_website))
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // All 12 JSON fields panel
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DetailRow(
                        icon = Icons.Rounded.Fingerprint,
                        label = stringResource(R.string.channel_detail_id),
                        value = channel.id,
                        trailingAction = {
                            IconButton(
                                onClick = { copyText(context, "channel_id", channel.id) },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    )
                    DetailDivider()

                    DetailRow(
                        icon = Icons.Rounded.Public,
                        label = stringResource(R.string.channel_detail_country),
                        value = "$flag $countryArabic ($countryEnglish • ${channel.country})",
                        onClick = if (!channel.isAdult) {
                            { onCountryClick(channel.country) }
                        } else null,
                    )
                    DetailDivider()

                    DetailRow(
                        icon = Icons.Rounded.Hub,
                        label = stringResource(R.string.channel_detail_network),
                        value = channel.network ?: noneText,
                        onClick = if (!channel.isAdult && !channel.network.isNullOrBlank()) {
                            { onNetworkClick(channel.network) }
                        } else null,
                    )
                    DetailDivider()

                    DetailRow(
                        icon = Icons.Rounded.CalendarToday,
                        label = stringResource(R.string.channel_detail_launched),
                        value = channel.launched ?: noneText,
                    )
                    DetailDivider()

                    DetailRow(
                        icon = Icons.Rounded.EventBusy,
                        label = stringResource(R.string.channel_detail_closed),
                        value = channel.closed ?: noneText,
                    )
                    DetailDivider()

                    DetailRow(
                        icon = Icons.Rounded.SwapHoriz,
                        label = stringResource(R.string.channel_detail_replaced_by),
                        value = channel.replacedBy ?: noneText,
                        valueColor = if (replacementExists) MaterialTheme.colorScheme.primary else null,
                        onClick = if (replacementExists && !channel.replacedBy.isNullOrBlank()) {
                            { onReplacementClick(channel.replacedBy) }
                        } else null,
                    )
                    DetailDivider()

                    DetailRow(
                        icon = Icons.Rounded.Shield,
                        label = stringResource(R.string.channel_detail_nsfw),
                        value = stringResource(
                            if (channel.isNsfw) R.string.channel_detail_nsfw_yes else R.string.channel_detail_nsfw_no
                        ),
                        valueColor = if (channel.isNsfw) studio.adult else studio.active,
                    )
                    DetailDivider()

                    DetailRow(
                        icon = Icons.Rounded.Language,
                        label = stringResource(R.string.channel_detail_website),
                        value = channel.website ?: noneText,
                        valueColor = if (channel.hasWebsite) MaterialTheme.colorScheme.primary else null,
                        onClick = channel.website?.let { url -> { openWebsite(context, url) } },
                        trailingAction = channel.website?.let { url ->
                            {
                                IconButton(
                                    onClick = { copyText(context, "website", url) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                    )
                }
            }

            // Categories chips
            Spacer(modifier = Modifier.height(16.dp))
            DetailSectionHeader(
                icon = Icons.Rounded.Category,
                title = stringResource(R.string.channel_detail_categories),
            )
            Spacer(modifier = Modifier.height(8.dp))
            val cats = channel.categories.ifEmpty { listOf(CategoryLocalization.UNCATEGORIZED_KEY) }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                cats.forEach { catKey ->
                    val visual = CategoryLocalization.getVisual(catKey)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !channel.isAdult) {
                                onCategoryClick(catKey)
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = visual.accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = visual.icon,
                                contentDescription = null,
                                tint = visual.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${visual.arabicName} (${visual.englishName})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Alt names
            if (channel.altNames.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                DetailSectionHeader(
                    icon = Icons.Rounded.Subtitles,
                    title = stringResource(R.string.channel_detail_alt_names),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    channel.altNames.forEach { alt ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = alt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // Owners
            if (channel.owners.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                DetailSectionHeader(
                    icon = Icons.Rounded.Groups,
                    title = stringResource(R.string.channel_detail_owners),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    channel.owners.forEach { owner ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = owner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSectionHeader(
    icon: ImageVector,
    title: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color? = null,
    onClick: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 14.dp, end = if (trailingAction != null) 4.dp else 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = valueColor ?: MaterialTheme.colorScheme.onSurface,
                fontWeight = if (onClick != null) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailingAction?.invoke()
    }
}

@Composable
private fun DetailDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        thickness = 1.dp,
    )
}

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, context.getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
}

private fun openWebsite(context: Context, rawUrl: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.cannot_open_link), Toast.LENGTH_SHORT).show()
    }
}

private fun shareChannel(context: Context, channel: Channel, countryArabic: String) {
    val summary = buildString {
        appendLine("📺 ${channel.name}")
        appendLine("🆔 ${channel.id}")
        appendLine("🌍 $countryArabic (${channel.country})")
        if (channel.categories.isNotEmpty()) {
            appendLine("📂 ${channel.categories.joinToString { CategoryLocalization.getArabicName(it) }}")
        }
        channel.network?.let { appendLine("📡 $it") }
        channel.website?.let { appendLine("🔗 $it") }
    }.trim()
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, summary)
    }
    context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.channel_action_share)))
}
