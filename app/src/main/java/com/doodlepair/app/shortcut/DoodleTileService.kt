package com.doodlepair.app.shortcut

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.doodlepair.app.R
import com.doodlepair.app.analytics.DrawSource
import com.doodlepair.app.overlay.OverlayService

/** The "Doodle" tile in Quick Settings: tap to draw from any screen, tap again to finish. */
class DoodleTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val isDrawing = OverlayService.isDrawing.value
        qsTile?.apply {
            state = if (isDrawing) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = getString(if (isDrawing) R.string.tile_subtitle_finish else R.string.tile_subtitle_draw)
            }
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated") // The Intent overload is the only one before API 34.
    override fun onClick() {
        super.onClick()
        val intent = DrawShortcutActivity.newIntent(this, DrawSource.QuickSettingsTile)
        // Starting an activity also collapses the shade, so the drawing layer is visible.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
