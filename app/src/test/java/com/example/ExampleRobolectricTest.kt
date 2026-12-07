package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.calendar.CalendarDateFormatter
import com.example.calendar.CalendarIntentHelper
import com.example.data.TileLabelFormat
import com.example.data.TileSubtitleMode
import com.example.data.WeekStartDay
import java.util.Calendar
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("TileCal", appName)
    }

    @Test
    fun `tile label formats date and month accurately`() {
        val cal = Calendar.getInstance(Locale.US).apply {
            clear()
            set(2026, Calendar.DECEMBER, 7, 9, 0, 0)
        }
        assertEquals("Dec 7", CalendarDateFormatter.formatTileLabel(cal, TileLabelFormat.SHORT_MONTH_DAY, Locale.US))
        assertEquals("7 Dec", CalendarDateFormatter.formatTileLabel(cal, TileLabelFormat.DAY_SHORT_MONTH, Locale.US))
        assertEquals("Mon, Dec 7", CalendarDateFormatter.formatTileLabel(cal, TileLabelFormat.WEEKDAY_MONTH_DAY, Locale.US))
        assertEquals("December 7", CalendarDateFormatter.formatTileLabel(cal, TileLabelFormat.FULL_MONTH_DAY, Locale.US))
        assertEquals("12/7", CalendarDateFormatter.formatTileLabel(cal, TileLabelFormat.NUMERIC_DATE, Locale.US))
    }

    @Test
    fun `tile subtitle formats weekday and week or hides cleanly`() {
        val cal = Calendar.getInstance(Locale.US).apply {
            clear()
            set(2026, Calendar.DECEMBER, 7, 9, 0, 0)
        }
        val subtitle = CalendarDateFormatter.formatTileSubtitle(cal, TileSubtitleMode.MONTH_AND_YEAR, locale = Locale.US)
        assertEquals("December 2026", subtitle)
        assertNull(CalendarDateFormatter.formatTileSubtitle(cal, TileSubtitleMode.NONE, locale = Locale.US))
    }

    @Test
    fun `month grid includes all days in December 2026`() {
        val cells = CalendarDateFormatter.buildMonthGrid(
            year = 2026,
            monthZeroBased = Calendar.DECEMBER,
            weekStart = WeekStartDay.SUNDAY,
        )
        val decDays = cells.filter { it.isCurrentMonth }.map { it.dayOfMonth }
        assertEquals((1..31).toList(), decDays)
        assertTrue(cells.size % 7 == 0)
    }

    @Test
    fun `default calendar intent resolves safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = CalendarIntentHelper.createDefaultCalendarIntent(context, 1796640000000L)
        assertNotNull(intent)
        assertTrue((intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    }
}
