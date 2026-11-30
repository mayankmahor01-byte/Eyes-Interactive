package com.mayank.eyesinteractive.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.mayank.eyesinteractive.MainActivity
import com.mayank.eyesinteractive.R

/**
 * Non-rooted / non-hooked fallback 1x1 home-screen live AnalogClock widget
 * paired with [LauncherAliasManager] for theme icon switching.
 */
class LiveClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_live_clock)
            val launchIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchIntent)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
