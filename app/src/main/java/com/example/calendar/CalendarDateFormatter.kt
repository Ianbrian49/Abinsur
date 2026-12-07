package com.example.calendar

import com.example.data.TileLabelFormat
import com.example.data.TileSubtitleMode
import com.example.data.WeekStartDay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DayMetadata(
    val dayOfMonth: Int,
    val weekdayFull: String,
    val weekdayShort: String,
    val monthFull: String,
    val monthShort: String,
    val year: Int,
    val weekOfYear: Int,
    val dayOfYear: Int,
    val daysInYear: Int,
    val daysRemainingInYear: Int,
    val isoDate: String,
)

data class CalendarCell(
    val year: Int,
    val monthZeroBased: Int,
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val dayKey: Long,
)

object CalendarDateFormatter {

    fun formatTileLabel(
        calendar: Calendar,
        format: TileLabelFormat,
        locale: Locale = Locale.getDefault(),
    ): String {
        val pattern = when (format) {
            TileLabelFormat.SHORT_MONTH_DAY -> "MMM d"
            TileLabelFormat.DAY_SHORT_MONTH -> "d MMM"
            TileLabelFormat.WEEKDAY_MONTH_DAY -> "EEE, MMM d"
            TileLabelFormat.FULL_MONTH_DAY -> "MMMM d"
            TileLabelFormat.NUMERIC_DATE -> "M/d"
        }
        return SimpleDateFormat(pattern, locale).format(calendar.time)
    }

    fun formatTileSubtitle(
        calendar: Calendar,
        mode: TileSubtitleMode,
        nextEventSummary: String? = null,
        locale: Locale = Locale.getDefault(),
    ): String? {
        return when (mode) {
            TileSubtitleMode.WEEKDAY_AND_WEEK -> {
                val weekday = SimpleDateFormat("EEEE", locale).format(calendar.time)
                val week = calendar.get(Calendar.WEEK_OF_YEAR)
                "$weekday • Wk $week"
            }
            TileSubtitleMode.MONTH_AND_YEAR -> {
                SimpleDateFormat("MMMM yyyy", locale).format(calendar.time)
            }
            TileSubtitleMode.DAY_OF_YEAR -> {
                val day = calendar.get(Calendar.DAY_OF_YEAR)
                val total = calendar.getActualMaximum(Calendar.DAY_OF_YEAR)
                "Day $day of $total"
            }
            TileSubtitleMode.NEXT_EVENT -> {
                if (!nextEventSummary.isNullOrBlank()) {
                    nextEventSummary
                } else {
                    val weekday = SimpleDateFormat("EEE", locale).format(calendar.time)
                    val monthYear = SimpleDateFormat("MMM yyyy", locale).format(calendar.time)
                    "$weekday • $monthYear"
                }
            }
            TileSubtitleMode.NONE -> null
        }
    }

    fun getDayMetadata(
        calendar: Calendar,
        locale: Locale = Locale.getDefault(),
    ): DayMetadata {
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        val daysInYear = calendar.getActualMaximum(Calendar.DAY_OF_YEAR)
        return DayMetadata(
            dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
            weekdayFull = SimpleDateFormat("EEEE", locale).format(calendar.time),
            weekdayShort = SimpleDateFormat("EEE", locale).format(calendar.time),
            monthFull = SimpleDateFormat("MMMM", locale).format(calendar.time),
            monthShort = SimpleDateFormat("MMM", locale).format(calendar.time),
            year = calendar.get(Calendar.YEAR),
            weekOfYear = calendar.get(Calendar.WEEK_OF_YEAR),
            dayOfYear = dayOfYear,
            daysInYear = daysInYear,
            daysRemainingInYear = (daysInYear - dayOfYear).coerceAtLeast(0),
            isoDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time),
        )
    }

    fun buildMonthGrid(
        year: Int,
        monthZeroBased: Int,
        weekStart: WeekStartDay,
        today: Calendar = Calendar.getInstance(),
    ): List<CalendarCell> {
        val firstDayOfMonth = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        val firstDayConstant = if (weekStart == WeekStartDay.MONDAY) Calendar.MONDAY else Calendar.SUNDAY
        val dayOfWeek = firstDayOfMonth.get(Calendar.DAY_OF_WEEK)
        val leadingEmptyCount = (dayOfWeek - firstDayConstant + 7) % 7

        val cursor = (firstDayOfMonth.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -leadingEmptyCount)
        }

        val todayYear = today.get(Calendar.YEAR)
        val todayMonth = today.get(Calendar.MONTH)
        val todayDay = today.get(Calendar.DAY_OF_MONTH)

        val daysInTargetMonth = firstDayOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = if (leadingEmptyCount + daysInTargetMonth > 35) 42 else 35

        val cells = ArrayList<CalendarCell>(totalCells)
        repeat(totalCells) {
            val cellYear = cursor.get(Calendar.YEAR)
            val cellMonth = cursor.get(Calendar.MONTH)
            val cellDay = cursor.get(Calendar.DAY_OF_MONTH)
            cells.add(
                CalendarCell(
                    year = cellYear,
                    monthZeroBased = cellMonth,
                    dayOfMonth = cellDay,
                    isCurrentMonth = cellYear == year && cellMonth == monthZeroBased,
                    isToday = cellYear == todayYear && cellMonth == todayMonth && cellDay == todayDay,
                    dayKey = toDayKey(cellYear, cellMonth, cellDay),
                ),
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cells
    }

    fun weekdayHeaders(
        weekStart: WeekStartDay,
        locale: Locale = Locale.getDefault(),
    ): List<String> {
        val base = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 6) // Sunday
        }
        if (weekStart == WeekStartDay.MONDAY) {
            base.add(Calendar.DAY_OF_MONTH, 1)
        }
        val fmt = SimpleDateFormat("EEEEE", locale)
        return List(7) {
            val label = fmt.format(base.time).uppercase(locale)
            base.add(Calendar.DAY_OF_MONTH, 1)
            label
        }
    }

    fun formatMonthYearHeader(
        year: Int,
        monthZeroBased: Int,
        locale: Locale = Locale.getDefault(),
    ): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        return SimpleDateFormat("MMMM yyyy", locale).format(cal.time)
    }

    fun formatSelectedDayHeader(
        year: Int,
        monthZeroBased: Int,
        dayOfMonth: Int,
        locale: Locale = Locale.getDefault(),
    ): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, dayOfMonth)
        }
        return SimpleDateFormat("EEEE, MMMM d", locale).format(cal.time)
    }

    fun toDayKey(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        return year * 10_000L + (monthZeroBased + 1) * 100L + dayOfMonth
    }
}
