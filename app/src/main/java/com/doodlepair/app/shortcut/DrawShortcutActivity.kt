package com.doodlepair.app.shortcut

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import com.doodlepair.app.analytics.DrawSource
import com.doodlepair.app.overlay.OverlayService
import com.doodlepair.app.ui.MainActivity

/**
 * Invisible screen that opens (or finishes) the drawing layer and closes at once. Shortcuts go through it
 * because an activity can start the drawing service from anywhere, and opening it also closes
 * the notification shade so the drawing layer isn't hidden behind it.
 */
class DrawShortcutActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Settings.canDrawOverlays(this)) {
            val source = DrawSource.fromValue(intent.getStringExtra(EXTRA_SOURCE))
            OverlayService.toggleDrawing(this, source)
        } else {
            // Without the permission there's nothing to draw on; Home shows how to allow it.
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        finish()
    }

    companion object {
        private const val EXTRA_SOURCE = "source"

        fun newIntent(context: Context, source: DrawSource): Intent =
            Intent(context, DrawShortcutActivity::class.java)
                .putExtra(EXTRA_SOURCE, source.value)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
