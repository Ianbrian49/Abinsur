package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.calendar.CalendarCell
import com.example.calendar.CalendarDateFormatter
import com.example.calendar.CalendarIntentHelper
import com.example.calendar.DayMetadata
import com.example.calendar.DeviceCalendarEvent
import com.example.calendar.DeviceCalendarRepository
import com.example.data.TileIconStyle
import com.example.data.TileLabelFormat
import com.example.data.TilePreferencesRepository
import com.example.data.TileSettings
import com.example.data.TileSubtitleMode
import com.example.data.TileTapAction
import com.example.data.TileVisualState
import com.example.data.WeekStartDay
import com.example.tile.CalendarTileService
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TileCalUiState(
    val settings: TileSettings = TileSettings(),
    val todayMeta: DayMetadata = CalendarDateFormatter.getDayMetadata(Calendar.getInstance()),
    val displayedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val displayedMonthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val selectedDayKey: Long = CalendarDateFormatter.toDayKey(
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH),
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
    ),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val selectedDayOfMonth: Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
    val monthTitle: String = CalendarDateFormatter.formatMonthYearHeader(
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH),
    ),
    val selectedDateHeader: String = CalendarDateFormatter.formatSelectedDayHeader(
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH),
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
    ),
    val weekdayHeaders: List<String> = CalendarDateFormatter.weekdayHeaders(WeekStartDay.SUNDAY),
    val monthCells: List<CalendarCell> = CalendarDateFormatter.buildMonthGrid(
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH),
        WeekStartDay.SUNDAY,
    ),
    val hasCalendarPermission: Boolean = false,
    val eventsByDay: Map<Long, List<DeviceCalendarEvent>> = emptyMap(),
    val selectedDayEvents: List<DeviceCalendarEvent> = emptyList(),
    val nextEventSummary: String? = null,
    val defaultCalendarAppLabel: String? = null,
    val hasExternalCalendarApp: Boolean = false,
    val isLoadingEvents: Boolean = false,
)

class TileCalViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = TilePreferencesRepository(application)
    private val calendarRepo = DeviceCalendarRepository(application)

    private val _uiState = MutableStateFlow(TileCalUiState())
    val uiState: StateFlow<TileCalUiState> = _uiState.asStateFlow()

    init {
        refreshDeviceEnvironment()
        observeSettings()
        loadMonthEvents()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { settings ->
                _uiState.update { current ->
                    current.copy(
                        settings = settings,
                        weekdayHeaders = CalendarDateFormatter.weekdayHeaders(settings.weekStartDay),
                        monthCells = CalendarDateFormatter.buildMonthGrid(
                            current.displayedYear,
                            current.displayedMonthZeroBased,
                            settings.weekStartDay,
                        ),
                    )
                }
            }
        }
    }

    fun refreshDeviceEnvironment() {
        val app = getApplication<Application>()
        val now = Calendar.getInstance()
        val hasPerm = calendarRepo.hasCalendarPermission()
        val hasExternal = CalendarIntentHelper.hasExternalCalendarApp(app)
        val externalLabel = CalendarIntentHelper.getDefaultCalendarAppLabel(app)
        _uiState.update {
            it.copy(
                todayMeta = CalendarDateFormatter.getDayMetadata(now),
                hasCalendarPermission = hasPerm,
                hasExternalCalendarApp = hasExternal,
                defaultCalendarAppLabel = externalLabel,
            )
        }
        loadMonthEvents()
    }

    fun changeMonth(deltaMonths: Int) {
        val state = _uiState.value
        val cal = Calendar.getInstance().apply {
            clear()
            set(state.displayedYear, state.displayedMonthZeroBased, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        val newYear = cal.get(Calendar.YEAR)
        val newMonth = cal.get(Calendar.MONTH)
        _uiState.update {
            it.copy(
                displayedYear = newYear,
                displayedMonthZeroBased = newMonth,
                monthTitle = CalendarDateFormatter.formatMonthYearHeader(newYear, newMonth),
                monthCells = CalendarDateFormatter.buildMonthGrid(
                    newYear,
                    newMonth,
                    it.settings.weekStartDay,
                ),
            )
        }
        loadMonthEvents()
    }

    fun jumpToToday() {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH)
        val day = now.get(Calendar.DAY_OF_MONTH)
        val todayKey = CalendarDateFormatter.toDayKey(year, month, day)

        _uiState.update { state ->
            state.copy(
                todayMeta = CalendarDateFormatter.getDayMetadata(now),
                displayedYear = year,
                displayedMonthZeroBased = month,
                selectedYear = year,
                selectedMonthZeroBased = month,
                selectedDayOfMonth = day,
                selectedDayKey = todayKey,
                monthTitle = CalendarDateFormatter.formatMonthYearHeader(year, month),
                selectedDateHeader = CalendarDateFormatter.formatSelectedDayHeader(year, month, day),
                monthCells = CalendarDateFormatter.buildMonthGrid(year, month, state.settings.weekStartDay),
                selectedDayEvents = state.eventsByDay[todayKey].orEmpty(),
            )
        }
        loadMonthEvents()
    }

    fun selectDay(cell: CalendarCell) {
        val needsMonthSwitch = cell.year != _uiState.value.displayedYear ||
            cell.monthZeroBased != _uiState.value.displayedMonthZeroBased
        _uiState.update { state ->
            state.copy(
                displayedYear = cell.year,
                displayedMonthZeroBased = cell.monthZeroBased,
                selectedYear = cell.year,
                selectedMonthZeroBased = cell.monthZeroBased,
                selectedDayOfMonth = cell.dayOfMonth,
                selectedDayKey = cell.dayKey,
                monthTitle = CalendarDateFormatter.formatMonthYearHeader(cell.year, cell.monthZeroBased),
                selectedDateHeader = CalendarDateFormatter.formatSelectedDayHeader(
                    cell.year,
                    cell.monthZeroBased,
                    cell.dayOfMonth,
                ),
                monthCells = if (needsMonthSwitch) {
                    CalendarDateFormatter.buildMonthGrid(
                        cell.year,
                        cell.monthZeroBased,
                        state.settings.weekStartDay,
                    )
                } else {
                    state.monthCells
                },
                selectedDayEvents = state.eventsByDay[cell.dayKey].orEmpty(),
            )
        }
        if (needsMonthSwitch) {
            loadMonthEvents()
        }
    }

    private fun loadMonthEvents() {
        val hasPerm = calendarRepo.hasCalendarPermission()
        if (!hasPerm) {
            _uiState.update {
                it.copy(
                    hasCalendarPermission = false,
                    eventsByDay = emptyMap(),
                    selectedDayEvents = emptyList(),
                    nextEventSummary = null,
                    isLoadingEvents = false,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEvents = true, hasCalendarPermission = true) }
            val current = _uiState.value
            val eventsMap = calendarRepo.getEventsForMonth(
                current.displayedYear,
                current.displayedMonthZeroBased,
            )
            val nextSummary = calendarRepo.getNextUpcomingEventSummary()
            _uiState.update { latest ->
                latest.copy(
                    eventsByDay = eventsMap,
                    selectedDayEvents = eventsMap[latest.selectedDayKey].orEmpty(),
                    nextEventSummary = nextSummary,
                    isLoadingEvents = false,
                )
            }
        }
    }

    fun updateLabelFormat(format: TileLabelFormat) {
        viewModelScope.launch {
            prefsRepo.updateLabelFormat(format)
            CalendarTileService.requestRefresh(getApplication())
        }
    }

    fun updateSubtitleMode(mode: TileSubtitleMode) {
        viewModelScope.launch {
            prefsRepo.updateSubtitleMode(mode)
            CalendarTileService.requestRefresh(getApplication())
        }
    }

    fun updateIconStyle(style: TileIconStyle) {
        viewModelScope.launch {
            prefsRepo.updateIconStyle(style)
            CalendarTileService.requestRefresh(getApplication())
        }
    }

    fun updateTapAction(action: TileTapAction) {
        viewModelScope.launch {
            prefsRepo.updateTapAction(action)
            CalendarTileService.requestRefresh(getApplication())
        }
    }

    fun updateVisualState(state: TileVisualState) {
        viewModelScope.launch {
            prefsRepo.updateVisualState(state)
            CalendarTileService.requestRefresh(getApplication())
        }
    }

    fun updateWeekStartDay(day: WeekStartDay) {
        viewModelScope.launch {
            prefsRepo.updateWeekStartDay(day)
            CalendarTileService.requestRefresh(getApplication())
        }
    }

    fun selectedDayStartMillis(): Long {
        val state = _uiState.value
        return Calendar.getInstance().apply {
            set(state.selectedYear, state.selectedMonthZeroBased, state.selectedDayOfMonth, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
