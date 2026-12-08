package com.doodlepair.app.rendering

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader

/** Dark sketchbook ground with a faint dot grid, drawn from one small repeating tile. */
class DotGridBackground(density: Float) {

    private val groundPaint = Paint().apply { color = GROUND_COLOR }
    private val dotPaint = Paint().apply { shader = createDotTileShader(density) }

    fun draw(canvas: Canvas, width: Float, height: Float) {
        canvas.drawRect(0f, 0f, width, height, groundPaint)
        canvas.drawRect(0f, 0f, width, height, dotPaint)
    }

    private fun createDotTileShader(density: Float): BitmapShader {
        val tileSize = (DOT_SPACING_DP * density).toInt().coerceAtLeast(1)
        val tile = Bitmap.createBitmap(tileSize, tileSize, Bitmap.Config.ARGB_8888)
        val center = tileSize / 2f
        Canvas(tile).drawCircle(
            center,
            center,
            DOT_RADIUS_DP * density,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DOT_COLOR },
        )
        return BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    private companion object {
        const val GROUND_COLOR = 0xFF111317.toInt()
        const val DOT_COLOR = 0x1AF4EFE6
        const val DOT_SPACING_DP = 24f
        const val DOT_RADIUS_DP = 1.2f
    }
}
