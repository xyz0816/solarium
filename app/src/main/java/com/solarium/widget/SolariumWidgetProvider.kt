package com.solarium.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.solarium.MainActivity
import com.solarium.R
import com.solarium.data.SolariumPrefs

/**
 * Native Android Home-Screen Widget for Solana Seeker.
 * Displays live Solarium Sanctuary status, portfolio value, SOL price & weed alert right on the home screen.
 */
class SolariumWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, SolariumWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        private fun updateWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val snap = SolariumPrefs.readWidgetSnapshot(context)
            val views = RemoteViews(context.packageName, R.layout.widget_solarium)
            views.setTextViewText(R.id.widget_state, snap["state"] ?: "Serene Balance")
            views.setTextViewText(R.id.widget_usd, snap["usd"] ?: "$1.50M")
            val weeds = snap["weeds"]?.toIntOrNull() ?: 0
            val subtitle = if (weeds > 0) {
                "${snap["sol"]} (${snap["delta"]}) · $weeds weeds"
            } else {
                "${snap["sol"]} (${snap["delta"]}) · Clean glass"
            }
            views.setTextViewText(R.id.widget_meta, subtitle)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(widgetId, views)
        }
    }
}
