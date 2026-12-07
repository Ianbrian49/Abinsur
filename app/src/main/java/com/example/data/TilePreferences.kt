package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tileDataStore: DataStore<Preferences> by preferencesDataStore(name = "tilecal_prefs")

enum class TileLabelFormat(val displayName: String, val examplePattern: String) {
    SHORT_MONTH_DAY("Month & Date", "Dec 7"),
    DAY_SHORT_MONTH("Date & Month", "7 Dec"),
    WEEKDAY_MONTH_DAY("Weekday & Date", "Mon, Dec 7"),
    FULL_MONTH_DAY("Full Month", "December 7"),
    NUMERIC_DATE("Numeric", "12/7"),
}

enum class TileSubtitleMode(val displayName: String, val description: String) {
    WEEKDAY_AND_WEEK("Weekday & Week", "Monday • Wk 50"),
    MONTH_AND_YEAR("Month & Year", "December 2026"),
    DAY_OF_YEAR("Day Progress", "Day 341 of 365"),
    NEXT_EVENT("Next Event", "Upcoming event or weekday"),
    NONE("Hidden", "Minimal single-line tile"),
}

enum class TileIconStyle(val displayName: String, val description: String) {
    CALENDAR_BADGE("Calendar Badge", "Calendar frame with today's date"),
    BOLD_NUMERAL("Bold Numeral", "Large day number in a crisp ring"),
    CLASSIC_VECTOR("Classic Icon", "Static system calendar icon"),
}

enum class TileTapAction(val displayName: String, val description: String) {
    OPEN_DEFAULT_CALENDAR("Open Default Calendar", "Launches the device's default calendar app"),
    OPEN_TILECAL("Open TileCal", "Opens TileCal's monthly view and agenda"),
    SHOW_QUICK_DIALOG("Quick Calendar Popup", "Shows an instant date summary dialog"),
}

enum class TileVisualState(val displayName: String) {
    ACTIVE("Highlighted"),
    INACTIVE("Subtle"),
}

enum class WeekStartDay(val displayName: String) {
    SUNDAY("Sunday"),
    MONDAY("Monday"),
}

data class TileSettings(
    val labelFormat: TileLabelFormat = TileLabelFormat.SHORT_MONTH_DAY,
    val subtitleMode: TileSubtitleMode = TileSubtitleMode.WEEKDAY_AND_WEEK,
    val iconStyle: TileIconStyle = TileIconStyle.CALENDAR_BADGE,
    val tapAction: TileTapAction = TileTapAction.OPEN_DEFAULT_CALENDAR,
    val visualState: TileVisualState = TileVisualState.ACTIVE,
    val weekStartDay: WeekStartDay = WeekStartDay.SUNDAY,
)

class TilePreferencesRepository(private val context: Context) {

    private object Keys {
        val LABEL_FORMAT = stringPreferencesKey("label_format")
        val SUBTITLE_MODE = stringPreferencesKey("subtitle_mode")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val TAP_ACTION = stringPreferencesKey("tap_action")
        val VISUAL_STATE = stringPreferencesKey("visual_state")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
    }

    val settingsFlow: Flow<TileSettings> = context.tileDataStore.data.map { prefs ->
        TileSettings(
            labelFormat = enumOrDefault(prefs[Keys.LABEL_FORMAT], TileLabelFormat.SHORT_MONTH_DAY),
            subtitleMode = enumOrDefault(prefs[Keys.SUBTITLE_MODE], TileSubtitleMode.WEEKDAY_AND_WEEK),
            iconStyle = enumOrDefault(prefs[Keys.ICON_STYLE], TileIconStyle.CALENDAR_BADGE),
            tapAction = enumOrDefault(prefs[Keys.TAP_ACTION], TileTapAction.OPEN_DEFAULT_CALENDAR),
            visualState = enumOrDefault(prefs[Keys.VISUAL_STATE], TileVisualState.ACTIVE),
            weekStartDay = enumOrDefault(prefs[Keys.WEEK_START_DAY], WeekStartDay.SUNDAY),
        )
    }

    suspend fun getCurrentSettings(): TileSettings = settingsFlow.first()

    suspend fun updateLabelFormat(format: TileLabelFormat) {
        context.tileDataStore.edit { it[Keys.LABEL_FORMAT] = format.name }
    }

    suspend fun updateSubtitleMode(mode: TileSubtitleMode) {
        context.tileDataStore.edit { it[Keys.SUBTITLE_MODE] = mode.name }
    }

    suspend fun updateIconStyle(style: TileIconStyle) {
        context.tileDataStore.edit { it[Keys.ICON_STYLE] = style.name }
    }

    suspend fun updateTapAction(action: TileTapAction) {
        context.tileDataStore.edit { it[Keys.TAP_ACTION] = action.name }
    }

    suspend fun updateVisualState(state: TileVisualState) {
        context.tileDataStore.edit { it[Keys.VISUAL_STATE] = state.name }
    }

    suspend fun updateWeekStartDay(day: WeekStartDay) {
        context.tileDataStore.edit { it[Keys.WEEK_START_DAY] = day.name }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
