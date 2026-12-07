package com.example.tile

import android.app.AlertDialog
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.calendar.CalendarDateFormatter
import com.example.calendar.CalendarIntentHelper
import com.example.calendar.DeviceCalendarRepository
import com.example.data.TilePreferencesRepository
import com.example.data.TileSettings
import com.example.data.TileSubtitleMode
import com.example.data.TileTapAction
import com.example.data.TileVisualState
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class CalendarTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        serviceScope.launch {
            val prefsRepo = TilePreferencesRepository(applicationContext)
            val settings = prefsRepo.getCurrentSettings()
            applyTileSnapshot(settings)

            when (settings.tapAction) {
                TileTapAction.OPEN_DEFAULT_CALENDAR -> {
                    val intent = CalendarIntentHelper.createDefaultCalendarIntent(applicationContext)
                    launchIntentAndCollapse(intent)
                }
                TileTapAction.OPEN_TILECAL -> {
                    val intent = CalendarIntentHelper.createOpenTileCalIntent(
                        applicationContext,
                        CalendarIntentHelper.TAB_CALENDAR,
                    )
                    launchIntentAndCollapse(intent)
                }
                TileTapAction.SHOW_QUICK_DIALOG -> {
                    if (!isLocked) {
                        showQuickCalendarDialog()
                    } else {
                        val intent = CalendarIntentHelper.createDefaultCalendarIntent(applicationContext)
                        launchIntentAndCollapse(intent)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun refreshTile() {
        serviceScope.launch {
            val settings = TilePreferencesRepository(applicationContext).getCurrentSettings()
            applyTileSnapshot(settings)
        }
    }

    private suspend fun applyTileSnapshot(settings: TileSettings) {
        val tile = qsTile ?: return
        val now = Calendar.getInstance()
        val label = CalendarDateFormatter.formatTileLabel(now, settings.labelFormat)
        val nextEventSummary = if (settings.subtitleMode == TileSubtitleMode.NEXT_EVENT) {
            DeviceCalendarRepository(applicationContext).getNextUpcomingEventSummary()
        } else {
            null
        }
        val subtitle = CalendarDateFormatter.formatTileSubtitle(
            calendar = now,
            mode = settings.subtitleMode,
            nextEventSummary = nextEventSummary,
        )

        tile.label = label
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitle
        }
        tile.contentDescription = buildString {
            append(label)
            if (!subtitle.isNullOrBlank()) {
                append(", ")
                append(subtitle)
            }
        }
        tile.icon = TileIconRenderer.createTileIcon(
            context = applicationContext,
            dayOfMonth = now.get(Calendar.DAY_OF_MONTH),
            style = settings.iconStyle,
        )
        tile.state = if (settings.visualState == TileVisualState.ACTIVE) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }

    private fun launchIntentAndCollapse(intent: Intent) {
        val safeLaunch = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pendingIntent = PendingIntent.getActivity(
                    applicationContext,
                    1001,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                startActivityAndCollapse(pendingIntent)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }

        if (isSecure && isLocked) {
            unlockAndRun { safeLaunch() }
        } else {
            safeLaunch()
        }
    }

    private fun showQuickCalendarDialog() {
        val now = Calendar.getInstance()
        val meta = CalendarDateFormatter.getDayMetadata(now)
        val message = buildString {
            appendLine("${meta.weekdayFull}, ${meta.monthFull} ${meta.dayOfMonth}, ${meta.year}")
            appendLine("Week ${meta.weekOfYear}  •  Day ${meta.dayOfYear} of ${meta.daysInYear}")
            append("ISO Date: ${meta.isoDate}")
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.app_name))
            .setMessage(message)
            .setPositiveButton(getString(R.string.action_open_system_calendar)) { _, _ ->
                val intent = CalendarIntentHelper.createDefaultCalendarIntent(applicationContext)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }
            .setNeutralButton(getString(R.string.nav_calendar)) { _, _ ->
                val intent = CalendarIntentHelper.createOpenTileCalIntent(
                    applicationContext,
                    CalendarIntentHelper.TAB_CALENDAR,
                )
                startActivity(intent)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()

        showDialog(dialog)
    }

    companion object {
        fun requestRefresh(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, CalendarTileService::class.java),
                )
            }
        }
    }
}
