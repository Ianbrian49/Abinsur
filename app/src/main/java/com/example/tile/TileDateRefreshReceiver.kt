package com.example.tile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TileDateRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        CalendarTileService.requestRefresh(context)
    }
}
