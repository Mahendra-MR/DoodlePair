package com.doodlepair.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.doodlepair.app.R
import com.doodlepair.app.analytics.DrawSource
import com.doodlepair.app.shortcut.DrawShortcutActivity

/** A one-tap "Draw" button for the home screen; it opens drawing the same way the other shortcuts do. */
class DrawWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = RemoteViews(context.packageName, R.layout.widget_draw).apply {
            setOnClickPendingIntent(R.id.widget_root, drawPendingIntent(context))
        }
        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    private fun drawPendingIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        DrawShortcutActivity.newIntent(context, DrawSource.Widget),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
