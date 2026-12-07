package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calendar.CalendarDateFormatter
import com.example.data.TileIconStyle
import com.example.data.TileLabelFormat
import com.example.data.TileSubtitleMode
import com.example.data.TileTapAction
import com.example.data.TileVisualState
import com.example.data.WeekStartDay
import com.example.ui.TileCalUiState
import com.example.ui.components.QuickTilePreviewCard
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TileStudioScreen(
    uiState: TileCalUiState,
    onRequestAddTile: () -> Unit,
    onSyncTileNow: () -> Unit,
    onPreviewTileClick: () -> Unit,
    onSelectLabelFormat: (TileLabelFormat) -> Unit,
    onSelectSubtitleMode: (TileSubtitleMode) -> Unit,
    onSelectIconStyle: (TileIconStyle) -> Unit,
    onSelectTapAction: (TileTapAction) -> Unit,
    onSelectVisualState: (TileVisualState) -> Unit,
    onSelectWeekStart: (WeekStartDay) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showManualGuide by remember { mutableStateOf(false) }
    val now = remember { Calendar.getInstance() }
    val settings = uiState.settings

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "live_preview") {
                QuickTilePreviewCard(
                    settings = settings,
                    nextEventSummary = uiState.nextEventSummary,
                    onPreviewTileClick = onPreviewTileClick,
                )
            }

            item(key = "placement_actions") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "QUICK SETTINGS PLACEMENT",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Pin TileCal to your notification shade so today's date, month, and calendar shortcut are one swipe away.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onRequestAddTile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("add_tile_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddToHomeScreen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.action_add_tile))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilledTonalButton(
                                onClick = onSyncTileNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("sync_tile_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.action_refresh_tile))
                            }
                            TextButton(
                                onClick = { showManualGuide = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("manual_guide_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Manual guide")
                            }
                        }
                    }
                }
            }

            item(key = "tap_action_section") {
                StudioOptionCard(
                    eyebrow = "TILE INTERACTION",
                    title = "When you tap the Quick Tile",
                    subtitle = uiState.defaultCalendarAppLabel?.let {
                        "Detected default calendar: $it"
                    } ?: "Opens TileCal if no external calendar app is installed",
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TileTapAction.entries.forEach { action ->
                            val selected = settings.tapAction == action
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectTapAction(action) }
                                    .padding(vertical = 8.dp, horizontal = 6.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("tap_action_${action.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSelectTapAction(action) },
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = action.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = action.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = "Active tap behavior",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "label_format_section") {
                StudioOptionCard(
                    eyebrow = "DATE & MONTH FORMAT",
                    title = "Primary Tile Label",
                    subtitle = "Choose how the date and month appear on the tile.",
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TileLabelFormat.entries.forEach { format ->
                            val preview = CalendarDateFormatter.formatTileLabel(now, format)
                            FilterChip(
                                selected = settings.labelFormat == format,
                                onClick = { onSelectLabelFormat(format) },
                                label = { Text("$preview  •  ${format.displayName}") },
                                modifier = Modifier.testTag("label_format_${format.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            item(key = "subtitle_section") {
                StudioOptionCard(
                    eyebrow = "SECONDARY LINE",
                    title = "Tile Subtitle",
                    subtitle = "Displayed beneath the date on Android 10 and newer.",
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TileSubtitleMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.subtitleMode == mode,
                                onClick = { onSelectSubtitleMode(mode) },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("subtitle_mode_${mode.name.lowercase()}"),
                            )
                        }
                    }
                    if (settings.subtitleMode == TileSubtitleMode.NEXT_EVENT && !uiState.hasCalendarPermission) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = onRequestCalendarPermission,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("studio_grant_calendar_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Allow Calendar access for next event")
                        }
                    }
                }
            }

            item(key = "icon_and_appearance_section") {
                StudioOptionCard(
                    eyebrow = "APPEARANCE",
                    title = "Icon Style & Tile Highlight",
                    subtitle = "Dynamic icons update automatically whenever the day changes.",
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TileIconStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = settings.iconStyle == style,
                                    onClick = { onSelectIconStyle(style) },
                                    label = { Text(style.displayName) },
                                    modifier = Modifier.testTag("icon_style_${style.name.lowercase()}"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Tile State",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TileVisualState.entries.forEach { state ->
                                        FilterChip(
                                            selected = settings.visualState == state,
                                            onClick = { onSelectVisualState(state) },
                                            label = { Text(state.displayName) },
                                            modifier = Modifier.testTag("visual_state_${state.name.lowercase()}"),
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "First Day of Week",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WeekStartDay.entries.forEach { day ->
                                    FilterChip(
                                        selected = settings.weekStartDay == day,
                                        onClick = { onSelectWeekStart(day) },
                                        label = { Text(day.displayName) },
                                        modifier = Modifier.testTag("week_start_${day.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showManualGuide) {
        AlertDialog(
            onDismissRequest = { showManualGuide = false },
            title = { Text("Add TileCal to Quick Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Swipe down twice from the top of your screen to expand Quick Settings.")
                    Text("2. Tap the edit (pencil) icon at the bottom or top-right of the panel.")
                    Text("3. Scroll down to \"From apps you installed\" and find TileCal.")
                    Text("4. Touch and drag the TileCal tile up into your active Quick Settings tiles.")
                    Text("Tip: Long-pressing the tile anytime opens this Tile Studio directly.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showManualGuide = false }) {
                    Text("Got it")
                }
            },
        )
    }
}

@Composable
private fun StudioOptionCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            content()
        }
    }
}
