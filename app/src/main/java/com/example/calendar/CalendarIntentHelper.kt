package com.example.calendar

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import com.example.MainActivity

object CalendarIntentHelper {

    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val TAB_CALENDAR = "calendar"
    const val TAB_TILE_STUDIO = "tile_studio"

    /**
     * Resolves an intent to open the default calendar application installed on the device
     * at the given timestamp, falling back to TileCal's Calendar view if no external
     * calendar app is installed.
     */
    fun createDefaultCalendarIntent(
        context: Context,
        epochMillis: Long = System.currentTimeMillis(),
    ): Intent {
        val pm = context.packageManager

        val viewTimeIntent = Intent(Intent.ACTION_VIEW).apply {
            data = CalendarContract.CONTENT_URI
                .buildUpon()
                .appendPath("time")
                .appendPath(epochMillis.toString())
                .build()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolvedView = pm.resolveActivity(viewTimeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        if (resolvedView != null && resolvedView.activityInfo?.packageName != context.packageName) {
            return viewTimeIntent
        }

        val categoryIntent = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALENDAR,
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolvedCategory = pm.resolveActivity(categoryIntent, PackageManager.MATCH_DEFAULT_ONLY)
        if (resolvedCategory != null && resolvedCategory.activityInfo?.packageName != context.packageName) {
            return categoryIntent
        }

        return createOpenTileCalIntent(context, TAB_CALENDAR)
    }

    fun hasExternalCalendarApp(context: Context): Boolean {
        val pm = context.packageManager
        val viewTimeIntent = Intent(Intent.ACTION_VIEW).apply {
            data = CalendarContract.CONTENT_URI
                .buildUpon()
                .appendPath("time")
                .appendPath(System.currentTimeMillis().toString())
                .build()
        }
        val resolvedView = pm.resolveActivity(viewTimeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        if (resolvedView != null && resolvedView.activityInfo?.packageName != context.packageName) {
            return true
        }
        val categoryIntent = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALENDAR,
        )
        val resolvedCategory = pm.resolveActivity(categoryIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolvedCategory != null && resolvedCategory.activityInfo?.packageName != context.packageName
    }

    fun getDefaultCalendarAppLabel(context: Context): String? {
        val pm = context.packageManager
        val viewTimeIntent = Intent(Intent.ACTION_VIEW).apply {
            data = CalendarContract.CONTENT_URI
                .buildUpon()
                .appendPath("time")
                .appendPath(System.currentTimeMillis().toString())
                .build()
        }
        val resolved = pm.resolveActivity(viewTimeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?: pm.resolveActivity(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR),
                PackageManager.MATCH_DEFAULT_ONLY,
            )
        if (resolved == null || resolved.activityInfo?.packageName == context.packageName) {
            return null
        }
        return resolved.loadLabel(pm)?.toString()
    }

    fun createNewEventIntent(beginTimeMillis: Long): Intent {
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginTimeMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, beginTimeMillis + 3_600_000L)
        }
    }

    fun createOpenTileCalIntent(
        context: Context,
        tab: String = TAB_CALENDAR,
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_TAB, tab)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
    }
}
