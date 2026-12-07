package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calendar.CalendarDateFormatter
import com.example.data.TileIconStyle
import com.example.data.TileSettings
import com.example.data.TileVisualState
import com.example.tile.TileIconRenderer
import com.example.ui.theme.QuickShadeBackdrop
import com.example.ui.theme.QuickTileActive
import com.example.ui.theme.QuickTileInactive
import com.example.ui.theme.QuickTileOnActive
import com.example.ui.theme.QuickTileOnInactive
import java.util.Calendar

@Composable
fun QuickTilePreviewCard(
    settings: TileSettings,
    nextEventSummary: String?,
    onPreviewTileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = remember(settings) { Calendar.getInstance() }
    val dayOfMonth = now.get(Calendar.DAY_OF_MONTH)
    val label = remember(settings.labelFormat, dayOfMonth) {
        CalendarDateFormatter.formatTileLabel(now, settings.labelFormat)
    }
    val subtitle = remember(settings.subtitleMode, nextEventSummary, dayOfMonth) {
        CalendarDateFormatter.formatTileSubtitle(now, settings.subtitleMode, nextEventSummary)
    }

    val isActive = settings.visualState == TileVisualState.ACTIVE
    val tileContainerColor by animateColorAsState(
        targetValue = if (isActive) QuickTileActive else QuickTileInactive,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tile_container_color",
    )
    val tileContentColor by animateColorAsState(
        targetValue = if (isActive) QuickTileOnActive else QuickTileOnInactive,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tile_content_color",
    )

    val dynamicBitmap = remember(dayOfMonth, settings.iconStyle) {
        when (settings.iconStyle) {
            TileIconStyle.CALENDAR_BADGE -> TileIconRenderer.renderCalendarBadgeBitmap(dayOfMonth).asImageBitmap()
            TileIconStyle.BOLD_NUMERAL -> TileIconRenderer.renderBoldNumeralBitmap(dayOfMonth).asImageBitmap()
            TileIconStyle.CLASSIC_VECTOR -> null
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = QuickShadeBackdrop,
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "QUICK SETTINGS PREVIEW",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.65f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Tap tile to test",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Live TileCal Interactive Preview Tile
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onPreviewTileClick)
                        .testTag("preview_quick_tile"),
                    shape = RoundedCornerShape(24.dp),
                    color = tileContainerColor,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (dynamicBitmap != null) {
                            Image(
                                bitmap = dynamicBitmap,
                                contentDescription = "Live Quick Tile icon showing day $dayOfMonth",
                                colorFilter = ColorFilter.tint(tileContentColor),
                                modifier = Modifier.size(26.dp),
                            )
                        } else {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_tile_calendar),
                                contentDescription = "Calendar Quick Tile icon",
                                tint = tileContentColor,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = tileContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tileContentColor.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Authentic ambient companion tile for visual context
                Surface(
                    modifier = Modifier
                        .weight(0.78f)
                        .height(74.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = QuickTileInactive.copy(alpha = 0.72f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = QuickTileOnInactive.copy(alpha = 0.55f),
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Internet",
                                style = MaterialTheme.typography.labelLarge,
                                color = QuickTileOnInactive.copy(alpha = 0.55f),
                                maxLines = 1,
                            )
                            Text(
                                text = "Connected",
                                style = MaterialTheme.typography.labelSmall,
                                color = QuickTileOnInactive.copy(alpha = 0.4f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Subtle second row strip to evoke the Android QS shade
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f)),
                )
                Icon(
                    imageVector = Icons.Rounded.FlashlightOff,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(16.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
