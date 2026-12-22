package com.example.ui.components

import androidx.annotation.OptIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.example.R

private data class TrackOption(
    val label: String,
    val selected: Boolean,
    val group: Tracks.Group,
    val trackIndex: Int,
)

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
fun PlayerTrackSheet(
    player: Player,
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tracks = player.currentTracks
    val params = player.trackSelectionParameters

    val videoOptions = remember(tracks, params) {
        buildTrackOptions(tracks, C.TRACK_TYPE_VIDEO) { group, idx ->
            val fmt = group.getTrackFormat(idx)
            when {
                fmt.height > 0 && fmt.bitrate > 0 -> "${fmt.height}p • ${fmt.bitrate / 1000} kbps"
                fmt.height > 0 -> "${fmt.height}p"
                fmt.bitrate > 0 -> "${fmt.bitrate / 1000} kbps"
                else -> "Track ${idx + 1}"
            }
        }
    }
    val audioOptions = remember(tracks, params) {
        buildTrackOptions(tracks, C.TRACK_TYPE_AUDIO) { group, idx ->
            val fmt = group.getTrackFormat(idx)
            listOfNotNull(fmt.label, fmt.language?.uppercase(), fmt.channelCount.takeIf { it > 0 }?.let { "${it}ch" })
                .joinToString(" • ")
                .ifBlank { "Audio ${idx + 1}" }
        }
    }
    val textOptions = remember(tracks, params) {
        buildTrackOptions(tracks, C.TRACK_TYPE_TEXT) { group, idx ->
            val fmt = group.getTrackFormat(idx)
            listOfNotNull(fmt.label, fmt.language?.uppercase())
                .joinToString(" • ")
                .ifBlank { "Sub ${idx + 1}" }
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.player_tracks_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            // Playback speed
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                Text(stringResource(R.string.player_speed), style = MaterialTheme.typography.titleSmall)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                    FilterChip(
                        selected = currentSpeed == speed,
                        onClick = {
                            onSpeedSelected(speed)
                            onDismiss()
                        },
                        label = { Text("${speed}x") },
                    )
                }
            }

            if (videoOptions.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                    Text(stringResource(R.string.player_track_video), style = MaterialTheme.typography.titleSmall)
                }
                TrackRow(
                    label = stringResource(R.string.player_track_auto),
                    selected = videoOptions.none { it.selected } || params.overrides.values.none { it.type == C.TRACK_TYPE_VIDEO },
                    onClick = {
                        player.trackSelectionParameters = params.buildUpon()
                            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                            .build()
                        onDismiss()
                    },
                )
                videoOptions.forEach { option ->
                    TrackRow(
                        label = option.label,
                        selected = option.selected && params.overrides.values.any { it.type == C.TRACK_TYPE_VIDEO },
                        onClick = {
                            player.trackSelectionParameters = params.buildUpon()
                                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                                .addOverride(TrackSelectionOverride(option.group.mediaTrackGroup, option.trackIndex))
                                .build()
                            onDismiss()
                        },
                    )
                }
            }

            if (audioOptions.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Audiotrack, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                    Text(stringResource(R.string.player_track_audio), style = MaterialTheme.typography.titleSmall)
                }
                audioOptions.forEach { option ->
                    TrackRow(
                        label = option.label,
                        selected = option.selected,
                        onClick = {
                            player.trackSelectionParameters = params.buildUpon()
                                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                .addOverride(TrackSelectionOverride(option.group.mediaTrackGroup, option.trackIndex))
                                .build()
                            onDismiss()
                        },
                    )
                }
            }

            if (textOptions.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                    Text(stringResource(R.string.player_track_text), style = MaterialTheme.typography.titleSmall)
                }
                val textDisabled = params.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
                TrackRow(
                    label = stringResource(R.string.player_track_off),
                    selected = textDisabled || textOptions.none { it.selected },
                    onClick = {
                        player.trackSelectionParameters = params.buildUpon()
                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                        onDismiss()
                    },
                )
                textOptions.forEach { option ->
                    TrackRow(
                        label = option.label,
                        selected = option.selected && !textDisabled,
                        onClick = {
                            player.trackSelectionParameters = params.buildUpon()
                                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .addOverride(TrackSelectionOverride(option.group.mediaTrackGroup, option.trackIndex))
                                .build()
                            onDismiss()
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(UnstableApi::class)
private fun buildTrackOptions(
    tracks: Tracks,
    trackType: Int,
    labelBuilder: (Tracks.Group, Int) -> String,
): List<TrackOption> {
    val list = mutableListOf<TrackOption>()
    for (group in tracks.groups) {
        if (group.type != trackType) continue
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            list.add(
                TrackOption(
                    label = labelBuilder(group, i),
                    selected = group.isTrackSelected(i),
                    group = group,
                    trackIndex = i,
                )
            )
        }
    }
    return list
}

@Composable
private fun TrackRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
