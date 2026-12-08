package com.doodlepair.app.ui.settings

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import com.doodlepair.app.R
import com.doodlepair.app.shortcut.DoodleTileService

/** Android 13+ can add the tile with one system prompt; older versions need manual editing. */
object QuickSettingsTile {

    val canRequestAdd: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun requestAdd(context: Context) {
        if (!canRequestAdd) return
        context.getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(context, DoodleTileService::class.java),
            context.getString(R.string.tile_label),
            Icon.createWithResource(context, R.drawable.ic_pen),
            context.mainExecutor,
        ) { /* The system shows its own confirmation; nothing to do with the result. */ }
    }
}
