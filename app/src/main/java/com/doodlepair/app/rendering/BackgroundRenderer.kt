package com.doodlepair.app.rendering

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import com.doodlepair.app.data.model.WallpaperBackground

/** Paints the wallpaper ground in any [WallpaperBackground] style, from one small repeating tile. */
class BackgroundRenderer(private val density: Float) {

    private val groundPaint = Paint().apply { color = GROUND_COLOR }
    private val patternPaints = mutableMapOf<WallpaperBackground, Paint?>()

    fun draw(canvas: Canvas, width: Float, height: Float, style: WallpaperBackground) {
        canvas.drawRect(0f, 0f, width, height, groundPaint)
        patternPaint(style)?.let { canvas.drawRect(0f, 0f, width, height, it) }
    }

    private fun patternPaint(style: WallpaperBackground): Paint? = patternPaints.getOrPut(style) {
        when (style) {
            WallpaperBackground.DotGrid -> tilePaint { tile, size -> tile.drawCircle(size / 2f, size / 2f, DOT_RADIUS_DP * density, inkPaint()) }
            WallpaperBackground.GraphPaper -> tilePaint { tile, size ->
                val line = inkPaint().apply { strokeWidth = density }
                tile.drawLine(0f, 0f, size.toFloat(), 0f, line)
                tile.drawLine(0f, 0f, 0f, size.toFloat(), line)
            }
            WallpaperBackground.Plain -> null
        }
    }

    private fun tilePaint(drawTile: (Canvas, Int) -> Unit): Paint {
        val size = (SPACING_DP * density).toInt().coerceAtLeast(1)
        val tile = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawTile(Canvas(tile), size)
        return Paint().apply { shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
    }

    private fun inkPaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PATTERN_COLOR }

    private companion object {
        const val GROUND_COLOR = 0xFF111317.toInt()
        const val PATTERN_COLOR = 0x1AF4EFE6
        const val SPACING_DP = 24f
        const val DOT_RADIUS_DP = 1.2f
    }
}
