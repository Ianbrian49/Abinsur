package com.example.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceCalendarEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val location: String?,
    val displayColor: Int,
) {
    fun formatTimeRange(locale: Locale = Locale.getDefault()): String {
        if (allDay) return "All day"
        val timeFmt = SimpleDateFormat("h:mm a", locale)
        return "${timeFmt.format(Date(startMillis))} – ${timeFmt.format(Date(endMillis))}"
    }

    fun formatShortStart(locale: Locale = Locale.getDefault()): String {
        if (allDay) return "All day"
        return SimpleDateFormat("h:mm a", locale).format(Date(startMillis))
    }
}

class DeviceCalendarRepository(private val context: Context) {

    fun hasCalendarPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun queryEventsForRange(
        startMillis: Long,
        endMillis: Long,
    ): List<DeviceCalendarEvent> = withContext(Dispatchers.IO) {
        if (!hasCalendarPermission()) return@withContext emptyList()
        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, startMillis)
        ContentUris.appendId(uriBuilder, endMillis)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DISPLAY_COLOR,
        )

        val events = mutableListOf<DeviceCalendarEvent>()
        runCatching {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)

                while (cursor.moveToNext()) {
                    val title = cursor.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: "Untitled event"
                    events.add(
                        DeviceCalendarEvent(
                            id = cursor.getLong(idIdx),
                            title = title,
                            startMillis = cursor.getLong(beginIdx),
                            endMillis = cursor.getLong(endIdx),
                            allDay = cursor.getInt(allDayIdx) == 1,
                            location = cursor.getString(locIdx)?.takeIf { it.isNotBlank() },
                            displayColor = cursor.getInt(colorIdx),
                        ),
                    )
                }
            }
        }
        events
    }

    suspend fun getEventsForMonth(year: Int, monthZeroBased: Int): Map<Long, List<DeviceCalendarEvent>> {
        val start = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
            add(Calendar.DAY_OF_MONTH, -7)
        }
        val end = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 23, 59, 59)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            add(Calendar.DAY_OF_MONTH, 7)
        }

        val events = queryEventsForRange(start.timeInMillis, end.timeInMillis)
        if (events.isEmpty()) return emptyMap()

        val grouped = HashMap<Long, MutableList<DeviceCalendarEvent>>()
        val cal = Calendar.getInstance()
        for (event in events) {
            cal.timeInMillis = event.startMillis
            val key = CalendarDateFormatter.toDayKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
            )
            grouped.getOrPut(key) { mutableListOf() }.add(event)
        }
        return grouped
    }

    suspend fun getNextUpcomingEventSummary(): String? {
        if (!hasCalendarPermission()) return null
        val now = System.currentTimeMillis()
        val endOfTomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 2)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
        }.timeInMillis

        val upcoming = queryEventsForRange(now, endOfTomorrow)
            .firstOrNull { !it.allDay && it.endMillis >= now }
            ?: queryEventsForRange(now, endOfTomorrow).firstOrNull()
            ?: return null

        val prefix = upcoming.formatShortStart()
        return "$prefix • ${upcoming.title}".take(32)
    }
}
