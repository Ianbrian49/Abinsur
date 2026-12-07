package com.example.tile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Icon
import com.example.R
import com.example.data.TileIconStyle

object TileIconRenderer {

    fun createTileIcon(
        context: Context,
        dayOfMonth: Int,
        style: TileIconStyle,
    ): Icon {
        return when (style) {
            TileIconStyle.CLASSIC_VECTOR -> Icon.createWithResource(context, R.drawable.ic_tile_calendar)
            TileIconStyle.CALENDAR_BADGE -> Icon.createWithBitmap(renderCalendarBadgeBitmap(dayOfMonth))
            TileIconStyle.BOLD_NUMERAL -> Icon.createWithBitmap(renderBoldNumeralBitmap(dayOfMonth))
        }
    }

    fun renderCalendarBadgeBitmap(dayOfMonth: Int, sizePx: Int = 96): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = sizePx / 96f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 6.5f * s
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        // Outer calendar frame
        val frameRect = RectF(14f * s, 20f * s, 82f * s, 84f * s)
        canvas.drawRoundRect(frameRect, 12f * s, 12f * s, strokePaint)

        // Top calendar binding pins
        canvas.drawLine(32f * s, 11f * s, 32f * s, 25f * s, strokePaint)
        canvas.drawLine(64f * s, 11f * s, 64f * s, 25f * s, strokePaint)

        // Top header divider bar
        canvas.drawRect(14f * s, 33f * s, 82f * s, 39f * s, fillPaint)

        // Crisp centered day numeral
        val text = dayOfMonth.toString()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = if (text.length == 1) 36f * s else 32f * s
        }
        val textBoundsOffset = -(textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(text, 48f * s, 61.5f * s + textBoundsOffset, textPaint)

        return bitmap
    }

    fun renderBoldNumeralBitmap(dayOfMonth: Int, sizePx: Int = 96): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = sizePx / 96f

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 6f * s
        }
        canvas.drawCircle(48f * s, 48f * s, 37f * s, ringPaint)

        val text = dayOfMonth.toString()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = if (text.length == 1) 46f * s else 40f * s
        }
        val textBoundsOffset = -(textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(text, 48f * s, 48f * s + textBoundsOffset, textPaint)

        return bitmap
    }
}
